package com.example.transcriber

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Обёртка над Firebase Auth для входа через Google + Email/Password.
 *
 * Включает approval-gate: после успешного логина создаётся/обновляется
 * pending-документ в Firestore `users/{uid}` и слушается поле `approved`
 * через `addSnapshotListener`. UI использует [approved] StateFlow, чтобы
 * пустить пользователя в приложение только после одобрения администратором.
 *
 * См. docs/MOBILE_AUTH_PLAN.md и docs/AUTH_SKILLS.md (десктоп-репо).
 */
class AuthManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("qaztribber_auth", Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow(loadPersistedUser())
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    /** Реальный approval-статус из Firestore. false пока не подтверждено. */
    private val _approved = MutableStateFlow(false)
    val approved: StateFlow<Boolean> = _approved.asStateFlow()

    private var userDocListener: ListenerRegistration? = null

    val isLoggedIn: Boolean get() = _currentUser.value != null

    /**
     * Восстановление после перезапуска процесса: если пользователь уже был
     * залогинен (persisted uid), переподписываемся на approval-статус.
     * Иначе approved-пользователь застрянет на PendingApprovalScreen.
     * Firebase Auth восстанавливает currentUser автоматически при getInstance().
     */
    init {
        _currentUser.value?.let { attachApprovalListener(it.id) }
    }

    /**
     * Текущий user_id для записи в сессии.
     * Анонимный режим убран — без входа сессии не создаются.
     * Если пользователь не вошёл — возвращает пустую строку.
     */
    fun currentUserId(): String = _currentUser.value?.id ?: ""

    // ---------- Email / Password ----------

    suspend fun signInWithEmail(email: String, password: String): Result<User> = runCatching {
        val result = FirebaseAuth.getInstance()
            .signInWithEmailAndPassword(email, password)
            .await()
        val user = result.user ?: error("Пустой ответ Firebase")
        val domain = toDomainUser(user)
        ensureUserDocAndListen(domain.id, domain.email, domain.displayName, domain.provider)
        persistUser(domain)
        domain
    }.recoverCatching { e -> throw mapAuthError(e) }

    suspend fun signUpWithEmail(email: String, password: String): Result<User> = runCatching {
        val result = FirebaseAuth.getInstance()
            .createUserWithEmailAndPassword(email, password)
            .await()
        val user = result.user ?: error("Пустой ответ Firebase")
        val domain = toDomainUser(user)
        ensureUserDocAndListen(domain.id, domain.email, domain.displayName, domain.provider)
        persistUser(domain)
        domain
    }.recoverCatching { e -> throw mapAuthError(e) }

    // ---------- Google Sign-In (классический GoogleSignInClient) ----------

    /**
     * Возвращает Intent для запуска Google Sign-In через
     * ActivityResultContracts.StartActivityForResult.
     * UI вызывает: `launcher.launch(authManager.googleSignInIntent())`.
     */
    fun googleSignInIntent(): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getWebClientId())
            .requestEmail()
            .build()
        val client: GoogleSignInClient = GoogleSignIn.getClient(context, gso)
        return client.signInIntent
    }

    /** Вызывается UI в обработчике результата ActivityResult. */
    suspend fun completeGoogleSignIn(data: Intent?): Result<User> = runCatching {
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        val account: GoogleSignInAccount = task.getResult(ApiException::class.java)
        val idToken = account.idToken ?: error("Google не вернул ID-токен")
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = FirebaseAuth.getInstance().signInWithCredential(credential).await()
        val user = result.user ?: error("Пустой ответ Firebase")
        val domain = toDomainUser(user)
        ensureUserDocAndListen(domain.id, domain.email, domain.displayName, domain.provider)
        persistUser(domain)
        domain
    }.recoverCatching { e -> throw mapAuthError(e) }

    // ---------- Approval gate ----------

    /**
     * Создаёт/обновляет pending-документ `users/{uid}` в Firestore и
     * подписывается на поле `approved` через addSnapshotListener.
     *
     * Firestore rules (shared с десктопом) разрешают создание только с
     * `approved: false`; update/delete доступны только Admin SDK (VPS).
     *
     * merge() чтобы не затереть существующий документ (returning user).
     * Для returning approved-пользователя merge с `approved: false` будет
     * отклонён rules (нельзя менять approved) — это безопасно: значение
     * останется `true`, listener ниже его и прочитает.
     *
     * Подписка стартует до [persistUser], чтобы UI сразу получал updates.
     */
    private suspend fun ensureUserDocAndListen(
        uid: String, email: String, displayName: String, provider: String
    ) {
        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users").document(uid)

        val userDoc = mapOf(
            "uid" to uid,
            "email" to email,
            "displayName" to displayName,
            "provider" to provider,
            "approved" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )
        try {
            userRef.set(userDoc, SetOptions.merge()).await()
        } catch (e: Exception) {
            // Документ уже существует (returning user) или нет прав — ожидаемо.
            // Подписка всё равно стартует ниже и прочитает актуальный approved.
            Log.w(TAG, "ensureUserDoc: ${e.message}")
        }

        attachApprovalListener(uid)
    }

    /**
     * Подписывается на `users/{uid}.approved` через addSnapshotListener.
     * Вызывается из [ensureUserDocAndListen] (после логина) и из init-блока
     * (при восстановлении persisted-сессии после перезапуска процесса).
     */
    private fun attachApprovalListener(uid: String) {
        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users").document(uid)
        userDocListener?.remove()
        userDocListener = userRef.addSnapshotListener { snap, error ->
            if (error != null || snap == null || !snap.exists()) {
                _approved.value = false
                return@addSnapshotListener
            }
            _approved.value = snap.getBoolean("approved") == true
        }
    }

    // ---------- Sign out ----------

    fun signOut() {
        userDocListener?.remove()
        userDocListener = null
        _approved.value = false
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        runCatching { GoogleSignIn.getClient(context, gso).signOut() }
        runCatching { FirebaseAuth.getInstance().signOut() }
        prefs.edit().remove(KEY_PERSISTED_UID).remove(KEY_PERSISTED_EMAIL).apply()
        _currentUser.value = null
    }

    // ---------- Delete account ----------

    /**
     * Полное удаление аккаунта Firebase. Требует недавнего входа (Firebase policy).
     * Если сессия устарела — вернёт ошибку с предложением перезайти.
     */
    suspend fun deleteAccount(): Result<Unit> = runCatching {
        userDocListener?.remove()
        userDocListener = null
        _approved.value = false
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Нет активного пользователя")
        user.delete().await()
        prefs.edit().clear().apply()
        _currentUser.value = null
    }.recoverCatching { e -> throw mapAuthError(e) }

    // ---------- Helpers ----------

    private fun toDomainUser(fb: FirebaseUser): User = User(
        id = fb.uid,
        email = fb.email ?: "",
        displayName = fb.displayName ?: "",
        isAnonymous = fb.isAnonymous,
        provider = if (fb.providerData.any { it.providerId == "google.com" }) "google" else "email"
    )

    private fun persistUser(user: User) {
        prefs.edit()
            .putString(KEY_PERSISTED_UID, user.id)
            .putString(KEY_PERSISTED_EMAIL, user.email)
            .apply()
        _currentUser.value = user
    }

    private fun loadPersistedUser(): User? {
        val uid = prefs.getString(KEY_PERSISTED_UID, null) ?: return null
        val email = prefs.getString(KEY_PERSISTED_EMAIL, "") ?: ""
        return User(id = uid, email = email, displayName = "", isAnonymous = false, provider = "")
    }

    /**
     * Web Client ID из google-services.json (oauth_client.web). При demo-файле
     * вернёт пустую строку — Google Sign-In будет недоступен до подключения реального проекта.
     */
    private fun getWebClientId(): String = try {
        val resId = context.resources.getIdentifier(
            "default_web_client_id", "string", context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    } catch (e: Exception) {
        Log.w(TAG, "default_web_client_id не найден — Google Sign-In недоступен")
        ""
    }

    private fun mapAuthError(e: Throwable): Throwable = when (e) {
        is FirebaseAuthInvalidCredentialsException ->
            AuthException("Неверный email или пароль", e)
        is FirebaseAuthUserCollisionException ->
            AuthException("Пользователь с таким email уже существует", e)
        is ApiException ->
            AuthException("Ошибка Google Sign-In: код ${e.statusCode}", e)
        else -> AuthException(e.message ?: "Ошибка авторизации", e)
    }

    data class User(
        val id: String,
        val email: String,
        val displayName: String,
        val isAnonymous: Boolean,
        val provider: String
    )

    class AuthException(message: String, cause: Throwable? = null) : Exception(message, cause)

    companion object {
        private const val TAG = "AuthManager"
        private const val KEY_PERSISTED_UID = "persisted_uid"
        private const val KEY_PERSISTED_EMAIL = "persisted_email"
    }
}

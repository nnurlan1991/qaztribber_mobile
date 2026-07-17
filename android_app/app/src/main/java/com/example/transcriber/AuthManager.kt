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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Обёртка над Firebase Auth для входа через Google + Email/Password.
 *
 * ЗАВИСИМОСТИ: нужен файл app/google-services.json (создаётся в Firebase Console).
 * Без валидного файла Firebase-операции будут падать с ошибкой, но приложение
 * продолжит работать в «анонимном» режиме — см. [currentUserId].
 *
 * Google Sign-In использует классический GoogleSignInClient (play-services-auth),
 * стабилен и доступен во всех версиях Google Play Services.
 *
 * См. README_AUTH.md для инструкции по подключению Firebase.
 */
class AuthManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("qaztribber_auth", Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow(loadPersistedUser())
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val isLoggedIn: Boolean get() = _currentUser.value != null

    /** Текущий user_id для записи в сессии. Fallback на локальный анонимный id. */
    fun currentUserId(): String =
        _currentUser.value?.id ?: prefs.getString(KEY_LOCAL_ID, null) ?: run {
            val localId = "local_" + java.util.UUID.randomUUID().toString().take(12)
            prefs.edit().putString(KEY_LOCAL_ID, localId).apply()
            localId
        }

    // ---------- Email / Password ----------

    suspend fun signInWithEmail(email: String, password: String): Result<User> = runCatching {
        val result = FirebaseAuth.getInstance()
            .signInWithEmailAndPassword(email, password)
            .await()
        val user = result.user ?: error("Пустой ответ Firebase")
        toDomainUser(user).also { persistUser(it) }
    }.recoverCatching { e -> throw mapAuthError(e) }

    suspend fun signUpWithEmail(email: String, password: String): Result<User> = runCatching {
        val result = FirebaseAuth.getInstance()
            .createUserWithEmailAndPassword(email, password)
            .await()
        val user = result.user ?: error("Пустой ответ Firebase")
        toDomainUser(user).also { persistUser(it) }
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
        toDomainUser(user).also { persistUser(it) }
    }.recoverCatching { e -> throw mapAuthError(e) }

    // ---------- Sign out ----------

    fun signOut() {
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
        private const val KEY_LOCAL_ID = "local_user_id"
        private const val KEY_PERSISTED_UID = "persisted_uid"
        private const val KEY_PERSISTED_EMAIL = "persisted_email"
    }
}

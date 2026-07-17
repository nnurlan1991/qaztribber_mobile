package com.example.transcriber.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.transcriber.AuthManager
import kotlinx.coroutines.launch

/**
 * Экран входа/регистрации (задача 3). Два режима: вход и регистрация по email,
 * плюс кнопка Google Sign-In через классический GoogleSignInClient.
 *
 * Пока пользователь не вошёл, приложение работает с локальным анонимным user_id
 * (см. [AuthManager.currentUserId]); кнопка «Продолжить без входа» ведёт в приложение.
 */
@Composable
fun AuthScreen(
    authManager: AuthManager,
    onAuthSuccess: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("qaztribber_auth", android.content.Context.MODE_PRIVATE) }
    var isSignUp by remember { mutableStateOf(false) }
    // Восстанавливаем последний email из локального хранилища для автозаполнения.
    var email by remember { mutableStateOf(prefs.getString("last_email", "") ?: "") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val c = MaterialTheme.colorScheme

    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch {
                isLoading = true; errorMsg = null
                val r = authManager.completeGoogleSignIn(result.data)
                isLoading = false
                r.onSuccess { onAuthSuccess() }.onFailure { errorMsg = it.message }
            }
        } else {
            errorMsg = "Google Sign-In отменён"
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = c.primary.copy(alpha = 0.12f)) {
            Text("Q", color = c.primary, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("QazTribber Mobile", style = MaterialTheme.typography.headlineMedium, color = c.onBackground)
        Spacer(Modifier.height(6.dp))
        Text("Локальное распознавание речи", color = c.onSurfaceVariant, fontSize = 13.sp)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMsg = null },
            label = { Text("Email") },
            leadingIcon = { Icon(Icons.Default.Email, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = androidx.compose.ui.text.input.ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMsg = null },
            label = { Text("Пароль") },
            leadingIcon = { Icon(Icons.Default.Lock, null) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                if (email.isNotBlank() && password.length >= 6) {
                    scope.launch {
                        isLoading = true; errorMsg = null
                        val result = if (isSignUp) authManager.signUpWithEmail(email, password)
                                     else authManager.signInWithEmail(email, password)
                        isLoading = false
                        result.onSuccess {
                            prefs.edit().putString("last_email", email).apply()
                            onAuthSuccess()
                        }.onFailure { errorMsg = it.message }
                    }
                }
            }),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { passwordVisible = !passwordVisible }) {
            Text(if (passwordVisible) "Скрыть пароль" else "Показать пароль", fontSize = 12.sp)
        }

        errorMsg?.let {
            Spacer(Modifier.height(4.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = c.error.copy(alpha = 0.1f)) {
                Text(it, color = c.error, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (email.isBlank() || password.length < 6) {
                    errorMsg = "Введите email и пароль (мин. 6 символов)"
                    return@Button
                }
                scope.launch {
                    isLoading = true; errorMsg = null
                    val result = if (isSignUp) authManager.signUpWithEmail(email, password)
                                 else authManager.signInWithEmail(email, password)
                    isLoading = false
                    result.onSuccess {
                        prefs.edit().putString("last_email", email).apply()
                        onAuthSuccess()
                    }
                        .onFailure { errorMsg = it.message }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
        ) {
            if (isLoading) CircularProgressIndicator(Modifier.size(18.dp), color = c.onPrimary, strokeWidth = 2.dp)
            else Text(if (isSignUp) "Создать аккаунт" else "Войти", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { isSignUp = !isSignUp; errorMsg = null }) {
            Text(if (isSignUp) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться", fontSize = 12.sp)
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(c.onSurfaceVariant.copy(alpha = 0.2f)))
            Text("  или  ", color = c.onSurfaceVariant, fontSize = 12.sp)
            Box(Modifier.weight(1f).height(1.dp).background(c.onSurfaceVariant.copy(alpha = 0.2f)))
        }
        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = {
                try {
                    googleLauncher.launch(authManager.googleSignInIntent())
                } catch (e: Exception) {
                    errorMsg = "Google Sign-In недоступен: ${e.message}"
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, c.onSurfaceVariant.copy(alpha = 0.3f))
        ) {
            GoogleG()
            Spacer(Modifier.size(8.dp))
            Text("Войти через Google", fontWeight = FontWeight.SemiBold, color = c.onSurface)
        }

        Spacer(Modifier.weight(1f))
        TextButton(onClick = onSkip) {
            Text("Продолжить без входа", fontSize = 12.sp, color = c.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun GoogleG() {
    // Простая стилизованная буква G вместо ресурса логотипа (без внешних зависимостей).
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF4285F4)) {
        Text("G", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

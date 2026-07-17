# Авторизация (Google + Email) — подключение Firebase

Приложение уже содержит весь код авторизации (`AuthManager.kt`, `LoginScreen.kt`,
`SignUpScreen.kt`) и зависимости в `build.gradle.kts`. Чтобы вход заработал,
осталось подключить реальный Firebase-проект.

## Шаги

1. Перейдите на https://console.firebase.google.com/ и создайте новый проект
   (например `qaztribber`).
2. В проекте добавьте Android-приложение:
   - **Package name:** `com.example.transcriber` (точно как `applicationId` в `app/build.gradle.kts`).
   - SHA-1: получите командой:
     ```
     cd android_app
     ./gradlew signingReport
     ```
     Скопируйте `SHA1` из варианта `debug`.
3. Скачайте файл `google-services.json` и **замените** им файл:
   ```
   android_app/app/google-services.json
   ```
   (там сейчас лежит demo-заглушка; файл в `.gitignore`).
4. В Firebase Console включите способы входа:
   - **Authentication → Sign-in method → Email/Password → Включить.**
   - **Authentication → Sign-in method → Google → Включить.**
     При этом будет создан Web Client ID — он автоматически попадёт в
     `google-services.json` как `default_web_client_id`.
5. Соберите и запустите приложение:
   ```
   cd android_app
   ./gradlew installDebug
   ```
6. На экране входа попробуйте: регистрация по email, вход по email, вход через Google.

## Поведение без валидного Firebase

Если `google-services.json` остался demo-заглушкой:
- Приложение **собирается и запускается**.
- Firebase-операции входа возвращают ошибку (видно в UI).
- `AuthManager.currentUserId()` использует локальный анонимный id из
  SharedPreferences — сессии сохраняются и без входа.

## Что использовать где

| Где | Что |
|---|---|
| `AuthManager.currentUser` | `StateFlow<User?>` — подписка на состояние логина |
| `AuthManager.currentUserId()` | id для записи в `SessionEntity.userId` |
| `AuthManager.buildGoogleSignInRequest()` | запрос для `CredentialManager.getCredential()` |
| `AuthManager.completeGoogleSignIn(credential)` | завершение Google-входа |
| `AuthManager.signOut()` | выход |

## Troubleshooting

- **`default_web_client_id` равен пустой строке** — не включён Google sign-in provider
  в Firebase Console, либо `google-services.json` не заменён.
- **`10: Change need to update the app to use the correct SHA-1`** — не добавили
  SHA-1 от debug-keystore в настройки Android-приложения в Firebase Console.
- **Падает `FirebaseAuth.getInstance()`** — `google-services.json` не валиден.
  Проверьте, что package_name = `com.example.transcriber`.

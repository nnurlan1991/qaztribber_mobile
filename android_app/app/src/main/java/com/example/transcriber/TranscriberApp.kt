package com.example.transcriber

import android.app.Application
import com.example.transcriber.db.AppDatabase

/**
 * Точка инициализации синглтонов: Room-БД, репозиторий сессий, AuthManager.
 * Зарегистрирован в AndroidManifest через android:name=".TranscriberApp".
 */
class TranscriberApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }

    val sessionRepository: SessionRepository by lazy { SessionRepository(this) }

    val authManager: AuthManager by lazy { AuthManager(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        ModelDownloadManager.init(this)
        ModelStorage.cleanupLegacyModels(this)
    }

    companion object {
        @Volatile
        private var instance: TranscriberApp? = null

        fun get(): TranscriberApp =
            instance ?: error("TranscriberApp not initialized yet")
    }
}

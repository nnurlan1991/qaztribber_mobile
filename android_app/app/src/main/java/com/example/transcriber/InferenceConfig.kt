package com.example.transcriber

import android.content.Context
import android.util.Log

/**
 * Гибкая конфигурация провайдера инференса ONNX Runtime.
 *
 * AUTO: проверяет наличие NNAPI-драйвера через системные свойства.
 * Если драйвер есть (Hexagon/EdgeTPU/...) — пробует NNAPI с CPU_DISABLED
 * (NPU не может упасть на медленный nnapi-reference).
 * Если драйвера нет — XNNPACK (оптимизированный CPU).
 *
 * Результат auto-detect кешируется в SharedPreferences — повторная загрузка
 * модели не тратит время на проверку.
 *
 * Пользователь может вручную выбрать провайдер через настройки (KEY_PROVIDER).
 */
object InferenceConfig {
    enum class Provider { AUTO, XNNPACK, NNAPI, CPU_ONLY }

    private const val PREFS = "inference_config"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_RESOLVED = "resolved_provider"

    fun getUserChoice(context: Context): Provider {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PROVIDER, null)
            ?.let { runCatching { Provider.valueOf(it) }.getOrNull() }
            ?: Provider.AUTO
    }

    fun setUserChoice(context: Context, provider: Provider) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROVIDER, provider.name).apply()
    }

    fun getResolved(context: Context): Provider? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_RESOLVED, null)
            ?.let { runCatching { Provider.valueOf(it) }.getOrNull() }
    }

    fun cacheResolved(context: Context, provider: Provider) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RESOLVED, provider.name).apply()
    }

    /**
     * Проверяет наличие реального NNAPI-драйвера (не reference).
     * ro.hardware.neuralnetworks — имя драйвера, регистрируемое вендором.
     * Пустое значение = нет драйвера = nnapi-reference (CPU software).
     */
    fun hasNpuDriver(): Boolean {
        val driver = try {
            val cls = Class.forName("android.os.SystemProperties")
            val get = cls.getMethod("get", String::class.java)
            get.invoke(null, "ro.hardware.neuralnetworks") as String
        } catch (e: Exception) {
            ""
        }
        Log.i("InferenceConfig", "NNAPI driver property: '$driver'")
        return driver.isNotEmpty() && !driver.equals("reference", ignoreCase = true)
    }

    /**
     * Разрешает AUTO → конкретный провайдер.
     * Вызывается один раз, результат кешируется.
     */
    fun resolveAuto(context: Context): Provider {
        val resolved = if (hasNpuDriver()) Provider.NNAPI else Provider.XNNPACK
        Log.i("InferenceConfig", "AUTO resolved to: $resolved")
        cacheResolved(context, resolved)
        return resolved
    }
}

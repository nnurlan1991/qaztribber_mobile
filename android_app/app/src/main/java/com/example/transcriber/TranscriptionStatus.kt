package com.example.transcriber

/**
 * Жизненный цикл одной сессии транскрибации. Используется как в UI-статус-баре
 * (Фаза E), так и в БД-аудите (Фаза B) и воркере (Фаза D).
 *
 * Порядок стадий при нормальном течении:
 *   RECORDING -> BUFFERING -> TRANSCRIBING -> SAVING -> COMPLETED
 *
 * Любая стадия может перейти в ERROR. BATCH-режим (>5 мин) после BUFFERING
 * оставляет сессию в TRANSCRIBING до завершения фоновой обработки.
 */
enum class TranscriptionStatus(val label: String) {
    RECORDING("Запись"),
    BUFFERING("Буферизация"),
    SENDING("Отправка"),
    TRANSCRIBING("Транскрибация"),
    SAVING("Сохранение"),
    ERROR("Ошибка"),
    COMPLETED("Завершено"),
    INTERRUPTED("Прервано");

    val isActive: Boolean get() = this in ACTIVE_SET

    companion object {
        /** Стадии, при которых сессия считается «в работе» — кнопка «Расшифровать» скрыта. */
        val ACTIVE_SET: Set<TranscriptionStatus> = setOf(
            RECORDING, BUFFERING, SENDING, TRANSCRIBING, SAVING
        )

        /** Стадии, при которых при запуске приложения нужно попытаться возобновить задачу. */
        val RESUMABLE_SET: Set<TranscriptionStatus> = setOf(
            RECORDING, BUFFERING, SENDING, TRANSCRIBING, SAVING, INTERRUPTED
        )

        fun fromName(name: String?): TranscriptionStatus =
            entries.firstOrNull { it.name == name } ?: INTERRUPTED
    }
}

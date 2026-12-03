package com.example.transcriber

import org.junit.Assert.assertEquals
import org.junit.Test

/** Тесты детокенизации RNN-T (e2e-голова GigaAM-Multilingual-v2). */
class RnntTextTest {

    private val pieces = listOf(
        "<unk>",   // 0 — спец-токен, отбрасывается
        "▁",       // 1 — одиночный пробел-кусочек
        "▁Привет", // 2
        ",",       // 3
        "▁мир",    // 4
        "!"        // 5
    )

    @Test
    fun `joins pieces and converts underscores to spaces`() {
        assertEquals("Привет, мир!", RnntText.decode(pieces, listOf(2, 3, 4, 5)))
    }

    @Test
    fun `skips special tokens and out-of-range ids`() {
        assertEquals("Привет мир", RnntText.decode(pieces, listOf(0, 2, 0, 4, 99, -1)))
    }

    @Test
    fun `empty input gives empty string`() {
        assertEquals("", RnntText.decode(pieces, emptyList()))
    }

    @Test
    fun `lone underscore piece is a space, leading spaces trimmed`() {
        // Как в настоящем SentencePiece: одиночный ▁ между кусками со своими ▁ даёт двойной пробел.
        assertEquals("Привет  мир", RnntText.decode(pieces, listOf(2, 1, 4)))
        assertEquals("мир", RnntText.decode(pieces, listOf(1, 4)))
    }
}

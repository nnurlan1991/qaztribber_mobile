package com.example.transcriber.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты строк локализации для approval-gate (MOBILE_AUTH_PLAN.md задачи 3 и 6).
 *
 * Гарантируют что:
 * - `auth_skip` удалён (анонимный режим убран)
 * - `auth_pending_*` ключи присутствуют в обоих языках (RU/KK)
 * - Возврат к key при отсутствии перевода работает корректно
 */
class AppStringsTest {

    @Test
    fun `auth_skip removed from both languages`() {
        // Анонимный режим убран — ключа быть не должно ни в RU, ни в KK.
        assertNull("auth_skip не должен быть в RU", AppStrings.get(AppLanguage.RU, "auth_skip").takeIf { it != "auth_skip" })
        assertNull("auth_skip не должен быть в KK", AppStrings.get(AppLanguage.KK, "auth_skip").takeIf { it != "auth_skip" })
    }

    @Test
    fun `auth_pending_title present in RU and KK`() {
        val ru = AppStrings.get(AppLanguage.RU, "auth_pending_title")
        val kk = AppStrings.get(AppLanguage.KK, "auth_pending_title")

        assertEquals("Ожидание подтверждения", ru)
        assertEquals("Растауды күту", kk)
        // fallback: при отсутствии ключа возвращается сам key
        assertTrue("RU не должен возвращать key как fallback", ru != "auth_pending_title")
        assertTrue("KK не должен возвращать key как fallback", kk != "auth_pending_title")
    }

    @Test
    fun `auth_pending_desc present in RU and KK`() {
        val ru = AppStrings.get(AppLanguage.RU, "auth_pending_desc")
        val kk = AppStrings.get(AppLanguage.KK, "auth_pending_desc")

        assertEquals("Ваш запрос отправлен администратору. Ожидайте подтверждения.", ru)
        assertEquals("Сіздің өтінішіңіз әкімшіге жіберілді. Растауды күтіңіз.", kk)
    }

    @Test
    fun `auth_pending_signout present in RU and KK`() {
        val ru = AppStrings.get(AppLanguage.RU, "auth_pending_signout")
        val kk = AppStrings.get(AppLanguage.KK, "auth_pending_signout")

        assertEquals("Выйти", ru)
        assertEquals("Шығу", kk)
    }

    @Test
    fun `existing auth keys still present`() {
        // Регрессия: ключи, которые НЕ должны были измениться, остались.
        assertEquals("Войти", AppStrings.get(AppLanguage.RU, "auth_login"))
        assertEquals("Кіру", AppStrings.get(AppLanguage.KK, "auth_login"))
        assertEquals("Создать аккаунт", AppStrings.get(AppLanguage.RU, "auth_signup"))
        assertEquals("Тіркелгі құру", AppStrings.get(AppLanguage.KK, "auth_signup"))
    }

    @Test
    fun `fallback returns key for missing translation`() {
        // При отсутствии ключа возвращается сам key — контрак AppStrings.get().
        val missing = AppStrings.get(AppLanguage.RU, "non_existent_key_xyz")
        assertEquals("non_existent_key_xyz", missing)
    }

    @Test
    fun `AppLanguage fromCode handles null and unknown`() {
        assertEquals(AppLanguage.RU, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.RU, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.KK, AppLanguage.fromCode("kk"))
    }
}

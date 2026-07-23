package com.example.transcriber

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты data class [AuthManager.User] — контракта, на который опирается
 * approval-gate UI (TranscriberRoot использует currentUser?.email).
 *
 * Не создаёт экземпляр AuthManager (который в init подключается к Firestore),
 * поэтому Firebase инициализация не требуется.
 */
class AuthManagerUserTest {

    @Test
    fun `User holds all fields correctly`() {
        val u = AuthManager.User(
            id = "uid123",
            email = "user@example.com",
            displayName = "Test User",
            isAnonymous = false,
            provider = "google"
        )
        assertEquals("uid123", u.id)
        assertEquals("user@example.com", u.email)
        assertEquals("Test User", u.displayName)
        assertFalse(u.isAnonymous)
        assertEquals("google", u.provider)
    }

    @Test
    fun `User data class equality works`() {
        val a = AuthManager.User("id1", "a@b.c", "A", false, "email")
        val b = AuthManager.User("id1", "a@b.c", "A", false, "email")
        val c = AuthManager.User("id2", "a@b.c", "A", false, "email")
        assertEquals(a, b)
        assertTrue(a != c)
    }

    @Test
    fun `User supports empty email and displayName for toDomainUser fallback`() {
        // toDomainUser использует fb.email ?: "" и fb.displayName ?: ""
        val u = AuthManager.User("id", "", "", false, "email")
        assertEquals("", u.email)
        assertEquals("", u.displayName)
    }

    @Test
    fun `User provider values match AuthManager conventions`() {
        // toDomainUser: "google" если providerData содержит google.com, иначе "email"
        val google = AuthManager.User("id", "e@b.c", "N", false, "google")
        val email = AuthManager.User("id", "e@b.c", "N", false, "email")
        assertEquals("google", google.provider)
        assertEquals("email", email.provider)
    }
}

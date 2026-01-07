package app.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PasswordService (BCrypt hashing).
 */
class PasswordServiceTest {

    @Test
    void testHashAndVerify() {
        PasswordService service = new PasswordService();

        String hash = service.hash("secret123");
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2"));

        assertTrue(service.verify("secret123", hash));
        assertFalse(service.verify("wrong", hash));
    }

    @Test
    void testVerifyWithNulls() {
        PasswordService service = new PasswordService();
        assertFalse(service.verify(null, null));
        assertFalse(service.verify("x", null));
        assertFalse(service.verify(null, "y"));
    }
}

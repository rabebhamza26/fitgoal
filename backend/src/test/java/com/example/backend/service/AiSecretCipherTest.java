package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class AiSecretCipherTest {
    private final String secret = Base64.getEncoder().encodeToString("secret-key-for-tests-0123456789abcdef".getBytes());
    private final AiSecretCipher cipher = new AiSecretCipher(secret);

    @Test void encryptThenDecryptReturnsOriginal() {
        assertEquals("sk-123", cipher.decrypt(cipher.encrypt("sk-123")));
    }
    @Test void encryptUsesRandomNonce() {
        assertNotEquals(cipher.encrypt("same"), cipher.encrypt("same"));
    }
    @Test void decryptInvalidDataThrows() {
        assertThrows(IllegalStateException.class, () -> cipher.decrypt("pas-du-base64-valide!!"));
    }
    @Test void decryptWithOtherKeyThrows() {
        String other = Base64.getEncoder().encodeToString("another-secret-key-0123456789abcdef!".getBytes());
        String encrypted = new AiSecretCipher(other).encrypt("x");
        assertThrows(IllegalStateException.class, () -> cipher.decrypt(encrypted));
    }
    @Test void invalidSecretThrowsAtConstruction() {
        assertThrows(IllegalStateException.class, () -> new AiSecretCipher("%%%"));
    }
}
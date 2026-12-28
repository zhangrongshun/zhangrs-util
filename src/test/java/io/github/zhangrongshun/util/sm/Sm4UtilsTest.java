package io.github.zhangrongshun.util.sm;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Sm4UtilsTest {

    private static final byte[] KEY = "1234567890abcdef".getBytes(StandardCharsets.UTF_8);

    @Test
    void ecbRoundTrip() throws GeneralSecurityException {
        byte[][] plains = {
                new byte[0],
                "a".getBytes(StandardCharsets.UTF_8),
                "0123456789abcdef".getBytes(StandardCharsets.UTF_8),
                "012345678901234567890123456789012".getBytes(StandardCharsets.UTF_8)
        };
        for (byte[] plain : plains) {
            byte[] cipherText = Sm4Utils.encryptEcbPadding(plain, KEY);
            assertTrue(cipherText.length >= 16 && cipherText.length % 16 == 0 && cipherText.length > plain.length);
            assertArrayEquals(plain, Sm4Utils.decryptEcbPadding(cipherText, KEY));
        }
    }

    @Test
    void ecbIsDeterministic() throws GeneralSecurityException {
        byte[] plain = "same".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(Sm4Utils.encryptEcbPadding(plain, KEY), Sm4Utils.encryptEcbPadding(plain, KEY));
    }

    @Test
    void cbcRoundTripWithRandomIv() throws GeneralSecurityException {
        byte[] plain = "hello, 国密 SM4".getBytes(StandardCharsets.UTF_8);
        byte[] cipherText = Sm4Utils.encryptCbcPadding(plain, KEY);
        // IV(16) + PKCS7 填充后的密文
        assertEquals(16 + (plain.length / 16 + 1) * 16, cipherText.length);
        assertArrayEquals(plain, Sm4Utils.decryptCbcPadding(cipherText, KEY));
        // 随机 IV：相同明文两次加密产生不同密文
        assertFalse(Arrays.equals(cipherText, Sm4Utils.encryptCbcPadding(plain, KEY)));
    }

    @Test
    void cbcHandlesEmptyInput() throws GeneralSecurityException {
        byte[] cipherText = Sm4Utils.encryptCbcPadding(new byte[0], KEY);
        assertEquals(32, cipherText.length);
        assertArrayEquals(new byte[0], Sm4Utils.decryptCbcPadding(cipherText, KEY));
    }

    @Test
    void generateKeyProducesRandomUsableKeys() throws GeneralSecurityException {
        byte[] key1 = Sm4Utils.generateKey();
        assertEquals(16, key1.length);
        byte[] key2 = Sm4Utils.generateKey();
        assertEquals(16, key2.length);
        assertFalse(Arrays.equals(key1, key2));

        byte[] plain = "hello".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(plain, Sm4Utils.decryptEcbPadding(Sm4Utils.encryptEcbPadding(plain, key1), key1));
    }

    @Test
    void rejectsInvalidKey() {
        assertThrows(NullPointerException.class, () -> Sm4Utils.encryptEcbPadding(new byte[1], null));
        assertThrows(IllegalArgumentException.class, () -> Sm4Utils.encryptEcbPadding(new byte[1], new byte[8]));
        assertThrows(IllegalArgumentException.class, () -> Sm4Utils.decryptEcbPadding(new byte[8], new byte[8]));
        assertThrows(IllegalArgumentException.class, () -> Sm4Utils.decryptCbcPadding(new byte[10], KEY));
        assertThrows(NullPointerException.class, () -> Sm4Utils.decryptCbcPadding(null, KEY));
    }
}

package io.github.zhangrongshun.util.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AesUtilsTest {

    private static final byte[] KEY = AesUtils.generateKey(128);
    private static final byte[] DATA = "AES 加解密测试数据".getBytes(StandardCharsets.UTF_8);

    @Test
    void generateKeyProducesValidLengths() {
        assertEquals(16, AesUtils.generateKey(128).length);
        assertEquals(24, AesUtils.generateKey(192).length);
        assertEquals(32, AesUtils.generateKey(256).length);
        assertThrows(IllegalArgumentException.class, () -> AesUtils.generateKey(64));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.generateKey(129));
    }

    @Test
    void generateIvProducesRandom() {
        byte[] iv1 = AesUtils.generateIv();
        byte[] iv2 = AesUtils.generateIv();
        assertEquals(16, iv1.length);
        assertFalse(Arrays.equals(iv1, iv2));
    }

    @Test
    void ecbRoundTrip() throws GeneralSecurityException {
        byte[][] plains = {new byte[0], "a".getBytes(StandardCharsets.UTF_8), DATA,
                new byte[16], new byte[17]};
        for (byte[] plain : plains) {
            byte[] cipherText = AesUtils.encryptEcb(plain, KEY);
            assertTrue(cipherText.length > 0 && cipherText.length % 16 == 0);
            assertArrayEquals(plain, AesUtils.decryptEcb(cipherText, KEY));
        }
        // ECB 确定性
        assertArrayEquals(AesUtils.encryptEcb(DATA, KEY), AesUtils.encryptEcb(DATA, KEY));
    }

    @Test
    void cbcExplicitIvRoundTrip() throws GeneralSecurityException {
        byte[] iv = AesUtils.generateIv();
        byte[] cipherText = AesUtils.encryptCbc(DATA, KEY, iv);
        // 纯密文，无 IV 前缀
        assertEquals((DATA.length / 16 + 1) * 16, cipherText.length);
        assertArrayEquals(DATA, AesUtils.decryptCbc(cipherText, KEY, iv));
        // 显式 IV 确定性
        assertArrayEquals(cipherText, AesUtils.encryptCbc(DATA, KEY, iv));
    }

    @Test
    void cbcAutoIvRoundTrip() throws GeneralSecurityException {
        byte[] ivAndCipherText = AesUtils.encryptCbc(DATA, KEY);
        // IV(16) + 密文
        assertTrue(ivAndCipherText.length > 16);
        assertArrayEquals(DATA, AesUtils.decryptCbc(ivAndCipherText, KEY));
        // 自动 IV 随机化
        assertFalse(Arrays.equals(ivAndCipherText, AesUtils.encryptCbc(DATA, KEY)));
        // 错误 IV：CBC 只影响第一个明文块，解密仍会成功但产生错误明文（不抛异常）
        byte[] otherIv = AesUtils.generateIv();
        byte[] corrupted = AesUtils.decryptCbc(AesUtils.encryptCbc(DATA, KEY, otherIv), KEY, AesUtils.generateIv());
        assertFalse(Arrays.equals(DATA, corrupted));
    }

    @Test
    void gcmExplicitIvRoundTripWithAndWithoutAad() throws GeneralSecurityException {
        byte[] iv = new byte[12];
        Arrays.fill(iv, (byte) 1);

        byte[] ctAndTag = AesUtils.encryptGcm(DATA, KEY, iv);
        // 密文 + 16 字节标签
        assertEquals(DATA.length + 16, ctAndTag.length);
        assertArrayEquals(DATA, AesUtils.decryptGcm(ctAndTag, KEY, iv));

        // 带 AAD 往返
        byte[] aad = "header".getBytes(StandardCharsets.UTF_8);
        byte[] ctWithAad = AesUtils.encryptGcm(DATA, KEY, iv, aad);
        assertArrayEquals(DATA, AesUtils.decryptGcm(ctWithAad, KEY, iv, aad));
        // AAD 不匹配 → 认证失败
        byte[] wrongAad = "other".getBytes(StandardCharsets.UTF_8);
        assertThrows(AEADBadTagException.class,
                () -> AesUtils.decryptGcm(ctWithAad, KEY, iv, wrongAad));
    }

    @Test
    void gcmDetectsTampering() throws GeneralSecurityException {
        byte[] iv = AesUtils.generateIv();
        byte[] cipherText = AesUtils.encryptGcm(DATA, KEY, iv);
        cipherText[0] ^= 0x01; // 篡改一个字节
        assertThrows(AEADBadTagException.class, () -> AesUtils.decryptGcm(cipherText, KEY, iv));
    }

    @Test
    void gcmAutoIvRoundTrip() throws GeneralSecurityException {
        byte[] ivAndCipherText = AesUtils.encryptGcm(DATA, KEY);
        assertArrayEquals(DATA, AesUtils.decryptGcm(ivAndCipherText, KEY));
        assertFalse(Arrays.equals(ivAndCipherText, AesUtils.encryptGcm(DATA, KEY)));
    }

    @Test
    void aes256RoundTrip() throws GeneralSecurityException {
        assumeTrue(Cipher.getMaxAllowedKeyLength("AES") >= 256, "JCE 无限强度策略未启用");
        byte[] key256 = AesUtils.generateKey(256);
        byte[] cipherText = AesUtils.encryptCbc(DATA, key256);
        assertArrayEquals(DATA, AesUtils.decryptCbc(cipherText, key256));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> AesUtils.encryptEcb(null, KEY));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.encryptEcb(DATA, new byte[8]));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.decryptEcb(new byte[16], new byte[20]));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.encryptCbc(DATA, KEY, new byte[8]));
        assertThrows(NullPointerException.class, () -> AesUtils.encryptCbc(DATA, KEY, null));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.decryptCbc(new byte[16], KEY));
        assertThrows(NullPointerException.class, () -> AesUtils.decryptCbc(null, KEY));
        assertThrows(NullPointerException.class, () -> AesUtils.encryptGcm(DATA, KEY, null));
        assertThrows(IllegalArgumentException.class, () -> AesUtils.decryptGcm(new byte[10], KEY));
    }
}

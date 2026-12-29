package io.github.zhangrongshun.util.crypto;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RsaUtilsTest {

    private static final byte[] MESSAGE = "RSA 签名与加解密测试".getBytes(StandardCharsets.UTF_8);

    @Test
    void generateKeyPairAndEncode() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        assertEquals("RSA", keyPair.getPublic().getAlgorithm());
        assertEquals(1024, RsaUtils.modulus(keyPair.getPublic()).bitLength());
        assertNotEquals(0, RsaUtils.encodePublicKey(keyPair.getPublic()).length);
        assertNotEquals(0, RsaUtils.encodePrivateKey(keyPair.getPrivate()).length);
        // 非法位数
        assertThrows(IllegalArgumentException.class, () -> RsaUtils.generateKeyPair(100));
        assertThrows(IllegalArgumentException.class, () -> RsaUtils.generateKeyPair(9000));
        assertThrows(IllegalArgumentException.class, () -> RsaUtils.generateKeyPair(1001));
    }

    @Test
    void encryptDecryptRoundTrip() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        // PKCS#1 v1.5：1024 位最多 117 字节明文
        byte[] plain = MESSAGE;
        assertTrue(plain.length <= 117);
        byte[] cipherText = RsaUtils.encrypt(keyPair.getPublic(), plain);
        assertFalse(Arrays.equals(plain, cipherText));
        assertArrayEquals(plain, RsaUtils.decrypt(keyPair.getPrivate(), cipherText));
    }

    @Test
    void decryptWithWrongKeyFails() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        KeyPair other = RsaUtils.generateKeyPair(1024);
        byte[] cipherText = RsaUtils.encrypt(keyPair.getPublic(), MESSAGE);
        assertThrows(Exception.class, () -> RsaUtils.decrypt(other.getPrivate(), cipherText));
    }

    @Test
    void signAndVerify() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        byte[] signature = RsaUtils.sign(keyPair.getPrivate(), MESSAGE);
        assertNotEquals(0, signature.length);
        assertTrue(RsaUtils.verify(keyPair.getPublic(), MESSAGE, signature));
        // 篡改消息 / 他方公钥 → 验证失败
        assertFalse(RsaUtils.verify(keyPair.getPublic(), "被篡改".getBytes(StandardCharsets.UTF_8), signature));
        KeyPair other = RsaUtils.generateKeyPair(1024);
        assertFalse(RsaUtils.verify(other.getPublic(), MESSAGE, signature));
    }

    @Test
    void keyEncodeDecodeRoundTrip() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        PublicKey pub = RsaUtils.decodePublicKey(RsaUtils.encodePublicKey(keyPair.getPublic()));
        PrivateKey priv = RsaUtils.decodePrivateKey(RsaUtils.encodePrivateKey(keyPair.getPrivate()));
        assertArrayEquals(MESSAGE, RsaUtils.decrypt(priv, RsaUtils.encrypt(pub, MESSAGE)));
        assertTrue(RsaUtils.verify(pub, MESSAGE, RsaUtils.sign(priv, MESSAGE)));
    }

    @Test
    void rejectsInvalidArguments() throws Exception {
        KeyPair keyPair = RsaUtils.generateKeyPair(1024);
        assertThrows(NullPointerException.class, () -> RsaUtils.encrypt(null, MESSAGE));
        assertThrows(NullPointerException.class, () -> RsaUtils.encrypt(keyPair.getPublic(), null));
        assertThrows(NullPointerException.class, () -> RsaUtils.decrypt(keyPair.getPrivate(), null));
        assertThrows(NullPointerException.class, () -> RsaUtils.sign(keyPair.getPrivate(), null));
        assertThrows(NullPointerException.class, () -> RsaUtils.verify(keyPair.getPublic(), MESSAGE, null));
        assertThrows(NullPointerException.class, () -> RsaUtils.encodePublicKey(null));
        assertThrows(NullPointerException.class, () -> RsaUtils.decodePublicKey(null));
        assertThrows(NullPointerException.class, () -> RsaUtils.modulus(null));
    }

    @Test
    void modulusRejectsNonRsaKey() {
        PublicKey fake = new PublicKey() {
            @Override
            public String getAlgorithm() {
                return "EC";
            }

            @Override
            public String getFormat() {
                return "X.509";
            }

            @Override
            public byte[] getEncoded() {
                return new byte[0];
            }
        };
        assertThrows(IllegalArgumentException.class, () -> RsaUtils.modulus(fake));
    }
}

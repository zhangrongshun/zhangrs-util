package io.github.zhangrongshun.util.sm;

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

class Sm2UtilsTest {

    private static final byte[] MESSAGE = "国密 SM2 测试消息".getBytes(StandardCharsets.UTF_8);

    @Test
    void generateKeyPairProducesEcKeys() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        assertEquals("EC", keyPair.getPublic().getAlgorithm());
        assertNotEquals(0, Sm2Utils.encodePublicKey(keyPair.getPublic()).length);
        assertNotEquals(0, Sm2Utils.encodePrivateKey(keyPair.getPrivate()).length);
    }

    @Test
    void encryptDecryptRoundTrip() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        byte[] cipherText = Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE);
        assertNotEquals(MESSAGE.length, cipherText.length);
        assertFalse(Arrays.equals(MESSAGE, cipherText));
        assertArrayEquals(MESSAGE, Sm2Utils.decrypt(keyPair.getPrivate(), cipherText));
    }

    @Test
    void encryptDecryptBothModes() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        for (Sm2Utils.CipherMode mode : Sm2Utils.CipherMode.values()) {
            byte[] cipherText = Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE, mode);
            assertArrayEquals(MESSAGE, Sm2Utils.decrypt(keyPair.getPrivate(), cipherText, mode));
        }
    }

    @Test
    void encryptIsRandomized() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        assertFalse(Arrays.equals(Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE),
                Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE)));
    }

    @Test
    void decryptWithWrongKeyFails() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        KeyPair other = Sm2Utils.generateKeyPair();
        byte[] cipherText = Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE);
        assertThrows(Exception.class, () -> Sm2Utils.decrypt(other.getPrivate(), cipherText));
    }

    @Test
    void signAndVerifyDer() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        byte[] signature = Sm2Utils.sign(keyPair.getPrivate(), MESSAGE);
        assertNotEquals(0, signature.length);
        assertTrue(Sm2Utils.verify(keyPair.getPublic(), MESSAGE, signature));
        assertFalse(Sm2Utils.verify(keyPair.getPublic(), "被篡改的消息".getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void signRawProduces64BytesAndVerifies() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        byte[] raw = Sm2Utils.signRaw(keyPair.getPrivate(), MESSAGE);
        assertEquals(64, raw.length);
        assertTrue(Sm2Utils.verifyRaw(keyPair.getPublic(), MESSAGE, raw));
        assertFalse(Sm2Utils.verifyRaw(keyPair.getPublic(), "other".getBytes(StandardCharsets.UTF_8), raw));
        // 长度不是 64 时直接返回 false
        assertFalse(Sm2Utils.verifyRaw(keyPair.getPublic(), MESSAGE, new byte[63]));
    }

    @Test
    void derAndRawRepresentTheSameSignature() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        KeyPair other = Sm2Utils.generateKeyPair();
        byte[] raw = Sm2Utils.signRaw(keyPair.getPrivate(), MESSAGE);
        byte[] der = Sm2Utils.sign(keyPair.getPrivate(), MESSAGE);
        // 两种格式互相独立，但各自可验证
        assertTrue(Sm2Utils.verify(keyPair.getPublic(), MESSAGE, der));
        assertTrue(Sm2Utils.verifyRaw(keyPair.getPublic(), MESSAGE, raw));
        // 裸签名不能直接喂给 DER 验证
        assertFalse(Sm2Utils.verify(keyPair.getPublic(), MESSAGE, raw));
        // 他方公钥验证失败
        assertFalse(Sm2Utils.verify(other.getPublic(), MESSAGE, der));
    }

    @Test
    void keyEncodeDecodeRoundTrip() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        PublicKey decodedPublic = Sm2Utils.decodePublicKey(Sm2Utils.encodePublicKey(keyPair.getPublic()));
        PrivateKey decodedPrivate = Sm2Utils.decodePrivateKey(Sm2Utils.encodePrivateKey(keyPair.getPrivate()));
        assertArrayEquals(MESSAGE, Sm2Utils.decrypt(decodedPrivate, Sm2Utils.encrypt(decodedPublic, MESSAGE)));
        assertTrue(Sm2Utils.verify(decodedPublic, MESSAGE, Sm2Utils.sign(decodedPrivate, MESSAGE)));
    }

    @Test
    void rejectsNullArguments() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        assertThrows(NullPointerException.class, () -> Sm2Utils.encrypt(null, MESSAGE));
        assertThrows(NullPointerException.class, () -> Sm2Utils.encrypt(keyPair.getPublic(), null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.encrypt(keyPair.getPublic(), MESSAGE, null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.decrypt(keyPair.getPrivate(), null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.decrypt(null, MESSAGE, Sm2Utils.CipherMode.C1C3C2));
        assertThrows(NullPointerException.class, () -> Sm2Utils.sign(null, MESSAGE));
        assertThrows(NullPointerException.class, () -> Sm2Utils.sign(keyPair.getPrivate(), null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.verify(keyPair.getPublic(), null, new byte[1]));
        assertThrows(NullPointerException.class, () -> Sm2Utils.verify(keyPair.getPublic(), MESSAGE, null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.signRaw(keyPair.getPrivate(), null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.verifyRaw(null, MESSAGE, new byte[64]));
        assertThrows(NullPointerException.class, () -> Sm2Utils.verifyRaw(keyPair.getPublic(), MESSAGE, null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.encodePublicKey(null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.encodePrivateKey(null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.decodePublicKey(null));
        assertThrows(NullPointerException.class, () -> Sm2Utils.decodePrivateKey(null));
    }

    @Test
    void rejectsNonEcKeys() throws Exception {
        KeyPair keyPair = Sm2Utils.generateKeyPair();
        PublicKey fakePublic = new PublicKey() {
            @Override
            public String getAlgorithm() {
                return "RSA";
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
        PrivateKey fakePrivate = new PrivateKey() {
            @Override
            public String getAlgorithm() {
                return "RSA";
            }

            @Override
            public String getFormat() {
                return "PKCS#8";
            }

            @Override
            public byte[] getEncoded() {
                return new byte[0];
            }
        };
        assertThrows(IllegalArgumentException.class, () -> Sm2Utils.encrypt(fakePublic, MESSAGE));
        assertThrows(IllegalArgumentException.class, () -> Sm2Utils.decrypt(fakePrivate, new byte[64]));
        assertThrows(IllegalArgumentException.class, () -> Sm2Utils.sign(fakePrivate, MESSAGE));
        assertThrows(IllegalArgumentException.class, () -> Sm2Utils.verify(fakePublic, MESSAGE, new byte[64]));
        // 真 EC 密钥仍可用（证明拒绝逻辑只针对非 EC 密钥）
        assertTrue(Sm2Utils.verify(keyPair.getPublic(), MESSAGE, Sm2Utils.sign(keyPair.getPrivate(), MESSAGE)));
    }
}

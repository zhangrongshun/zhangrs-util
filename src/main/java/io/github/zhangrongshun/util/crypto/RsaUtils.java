package io.github.zhangrongshun.util.crypto;

import javax.crypto.Cipher;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Objects;

/**
 * RSA 非对称加解密与数字签名工具（JDK JCE，无需额外依赖或 Provider 注册）。
 *
 * <p>加解密使用 {@code RSA/ECB/PKCS1Padding}（PKCS#1 v1.5），签名使用 {@code SHA256withRSA}。
 * 建议密钥长度 ≥ 2048 位（安全考虑），工具支持 512~8192 位。</p>
 *
 * <p>明文长度受密钥长度限制：PKCS#1 v1.5 加密最多 {@code keySize/8 - 11} 字节，
 * 超过需改用混合加密（如 RSA-OAEP + AES）或分段。</p>
 */
public class RsaUtils {

    private RsaUtils() {
    }

    /**
     * 生成 RSA 密钥对。
     *
     * @param bits 密钥长度（位）：512~8192，建议 ≥ 2048
     * @return 新密钥对
     * @throws GeneralSecurityException 生成失败时抛出
     * @throws IllegalArgumentException 位数非法时抛出
     */
    public static KeyPair generateKeyPair(int bits) throws GeneralSecurityException {
        if (bits < 512 || bits > 8192 || bits % 8 != 0) {
            throw new IllegalArgumentException("RSA key length must be 512~8192 and a multiple of 8, got " + bits);
        }
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(bits);
        return keyPairGenerator.generateKeyPair();
    }

    /**
     * RSA 加密（PKCS#1 v1.5）。
     *
     * @param publicKey 公钥，非空
     * @param plaintext 明文，非空
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encrypt(PublicKey publicKey, byte[] plaintext) throws GeneralSecurityException {
        Objects.requireNonNull(publicKey, "publicKey");
        Objects.requireNonNull(plaintext, "plaintext");
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        return cipher.doFinal(plaintext);
    }

    /**
     * RSA 解密（PKCS#1 v1.5）。
     *
     * @param privateKey 私钥，非空
     * @param cipherText 密文，非空
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decrypt(PrivateKey privateKey, byte[] cipherText) throws GeneralSecurityException {
        Objects.requireNonNull(privateKey, "privateKey");
        Objects.requireNonNull(cipherText, "cipherText");
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        return cipher.doFinal(cipherText);
    }

    /**
     * RSA 签名（SHA256withRSA）。
     *
     * @param privateKey 私钥，非空
     * @param message    待签消息，非空
     * @return 签名
     * @throws GeneralSecurityException 签名失败时抛出
     */
    public static byte[] sign(PrivateKey privateKey, byte[] message) throws GeneralSecurityException {
        Objects.requireNonNull(privateKey, "privateKey");
        Objects.requireNonNull(message, "message");
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(message);
        return signature.sign();
    }

    /**
     * 验证 RSA 签名（SHA256withRSA）。
     *
     * @param publicKey 公钥，非空
     * @param message   待验消息，非空
     * @param signature 签名，非空
     * @return 签名有效返回 true
     * @throws GeneralSecurityException 验证失败时抛出
     */
    public static boolean verify(PublicKey publicKey, byte[] message, byte[] signature) throws GeneralSecurityException {
        Objects.requireNonNull(publicKey, "publicKey");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(signature, "signature");
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(publicKey);
        verifier.update(message);
        return verifier.verify(signature);
    }

    /**
     * 编码公钥为 X.509 字节。
     *
     * @param publicKey 公钥，非空
     * @return X.509 编码字节
     */
    public static byte[] encodePublicKey(PublicKey publicKey) {
        return Objects.requireNonNull(publicKey, "publicKey").getEncoded();
    }

    /**
     * 从 X.509 字节解码公钥。
     *
     * @param x509 X.509 编码字节，非空
     * @return 公钥
     * @throws GeneralSecurityException 解码失败时抛出
     */
    public static PublicKey decodePublicKey(byte[] x509) throws GeneralSecurityException {
        Objects.requireNonNull(x509, "x509");
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(x509));
    }

    /**
     * 编码私钥为 PKCS#8 字节。
     *
     * @param privateKey 私钥，非空
     * @return PKCS#8 编码字节
     */
    public static byte[] encodePrivateKey(PrivateKey privateKey) {
        return Objects.requireNonNull(privateKey, "privateKey").getEncoded();
    }

    /**
     * 从 PKCS#8 字节解码私钥。
     *
     * @param pkcs8 PKCS#8 编码字节，非空
     * @return 私钥
     * @throws GeneralSecurityException 解码失败时抛出
     */
    public static PrivateKey decodePrivateKey(byte[] pkcs8) throws GeneralSecurityException {
        Objects.requireNonNull(pkcs8, "pkcs8");
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    /**
     * 取 RSA 公钥模数（用于密钥指纹/长度判断）。
     *
     * @param publicKey RSA 公钥，非空
     * @return 模数
     * @throws IllegalArgumentException 非 RSA 公钥时抛出
     */
    public static BigInteger modulus(PublicKey publicKey) {
        Objects.requireNonNull(publicKey, "publicKey");
        if (!(publicKey instanceof RSAPublicKey)) {
            throw new IllegalArgumentException("not an RSA public key: " + publicKey.getClass().getName());
        }
        return ((RSAPublicKey) publicKey).getModulus();
    }
}

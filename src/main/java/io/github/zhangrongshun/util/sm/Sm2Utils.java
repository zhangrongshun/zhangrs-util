package io.github.zhangrongshun.util.sm;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.CryptoException;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.params.AsymmetricKeyParameter;
import org.bouncycastle.crypto.params.ECDomainParameters;
import org.bouncycastle.crypto.params.ECPrivateKeyParameters;
import org.bouncycastle.crypto.params.ECPublicKeyParameters;
import org.bouncycastle.crypto.params.ParametersWithID;
import org.bouncycastle.crypto.params.ParametersWithRandom;
import org.bouncycastle.crypto.signers.SM2Signer;
import org.bouncycastle.crypto.signers.StandardDSAEncoding;
import org.bouncycastle.math.ec.ECPoint;
import org.bouncycastle.util.BigIntegers;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Objects;

/**
 * SM2 非对称加解密与数字签名工具（BouncyCastle 底层 API，标准 SM2 曲线 sm2p256v1）。
 *
 * <p>加解密：默认 GM/T 0003.4 的 C1C3C2 密文格式，也提供 C1C2C3 变体（{@link CipherMode}）。
 * 签名：基于 SM3 摘要，用户 ID 采用标准默认值 {@code "1234567812345678"}（{@link #DEFAULT_USER_ID}）；
 * {@link #sign} 返回 DER 编码签名，{@link #signRaw} 返回 64 字节 {@code r||s} 裸签名。</p>
 *
 * <p>密钥对由 {@code KeyPairGenerator} 以 SM2 曲线生成，公/私钥可经
 * {@link #encodePublicKey} / {@link #decodePublicKey} 与 {@link #encodePrivateKey} / {@link #decodePrivateKey}
 * 编码为 X.509 / PKCS#8 字节以便存储与传输。</p>
 */
public class Sm2Utils extends SmBase {

    /** 标准默认用户 ID（GM/T 0003.4：未显式指定时使用）。 */
    public static final byte[] DEFAULT_USER_ID = "1234567812345678".getBytes(StandardCharsets.US_ASCII);

    private static final X9ECParameters X9 = GMNamedCurves.getByName("sm2p256v1");
    private static final ECDomainParameters DOMAIN = new ECDomainParameters(X9.getCurve(), X9.getG(), X9.getN(), X9.getH());
    private static final int FIELD_SIZE_BYTES = (DOMAIN.getCurve().getFieldSize() + 7) / 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Sm2Utils() {
    }

    /** SM2 密文格式。 */
    public enum CipherMode {
        /** C1 || C3 || C2（GM/T 标准默认）。 */
        C1C3C2,
        /** C1 || C2 || C3。 */
        C1C2C3
    }

    /**
     * 生成 SM2 密钥对（sm2p256v1 曲线）。
     *
     * @return 新密钥对
     * @throws GeneralSecurityException 生成失败时抛出
     */
    public static KeyPair generateKeyPair() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("EC", "BC");
        keyPairGenerator.initialize(new ECGenParameterSpec("sm2p256v1"), RANDOM);
        return keyPairGenerator.generateKeyPair();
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
        return KeyFactory.getInstance("EC", "BC").generatePublic(new X509EncodedKeySpec(x509));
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
        return KeyFactory.getInstance("EC", "BC").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    /**
     * SM2 加密（C1C3C2 格式）。
     *
     * @param publicKey 公钥，非空
     * @param plaintext 明文，非空
     * @return 密文（C1 || C3 || C2）
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encrypt(PublicKey publicKey, byte[] plaintext) throws GeneralSecurityException {
        return encrypt(publicKey, plaintext, CipherMode.C1C3C2);
    }

    /**
     * SM2 加密，可指定密文格式。
     *
     * @param publicKey 公钥，非空
     * @param plaintext 明文，非空
     * @param mode      密文格式
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encrypt(PublicKey publicKey, byte[] plaintext, CipherMode mode) throws GeneralSecurityException {
        Objects.requireNonNull(publicKey, "publicKey");
        Objects.requireNonNull(plaintext, "plaintext");
        Objects.requireNonNull(mode, "mode");
        SM2Engine engine = new SM2Engine(toEngineMode(mode));
        engine.init(true, new ParametersWithRandom(toPublicParams(publicKey), RANDOM));
        try {
            return engine.processBlock(plaintext, 0, plaintext.length);
        } catch (InvalidCipherTextException e) {
            throw new GeneralSecurityException("SM2 encryption failed", e);
        }
    }

    /**
     * SM2 解密（C1C3C2 格式）。
     *
     * @param privateKey 私钥，非空
     * @param cipherText 密文（C1 || C3 || C2），非空
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decrypt(PrivateKey privateKey, byte[] cipherText) throws GeneralSecurityException {
        return decrypt(privateKey, cipherText, CipherMode.C1C3C2);
    }

    /**
     * SM2 解密，可指定密文格式。
     *
     * @param privateKey 私钥，非空
     * @param cipherText 密文，非空
     * @param mode       密文格式
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decrypt(PrivateKey privateKey, byte[] cipherText, CipherMode mode) throws GeneralSecurityException {
        Objects.requireNonNull(privateKey, "privateKey");
        Objects.requireNonNull(cipherText, "cipherText");
        Objects.requireNonNull(mode, "mode");
        SM2Engine engine = new SM2Engine(toEngineMode(mode));
        engine.init(false, toPrivateParams(privateKey));
        try {
            return engine.processBlock(cipherText, 0, cipherText.length);
        } catch (InvalidCipherTextException e) {
            throw new GeneralSecurityException("SM2 decryption failed", e);
        }
    }

    /**
     * SM2 签名（SM3 摘要，DER 编码）。
     *
     * @param privateKey 私钥，非空
     * @param message    待签消息，非空
     * @return DER 编码签名（ASN.1 SEQUENCE of INTEGER r, s）
     */
    public static byte[] sign(PrivateKey privateKey, byte[] message) {
        Objects.requireNonNull(privateKey, "privateKey");
        Objects.requireNonNull(message, "message");
        SM2Signer signer = newSigner(true, toPrivateParams(privateKey));
        signer.update(message, 0, message.length);
        try {
            return signer.generateSignature();
        } catch (CryptoException e) {
            throw new IllegalStateException("SM2 signature failed", e);
        }
    }

    /**
     * 验证 SM2 DER 签名。
     *
     * @param publicKey 公钥，非空
     * @param message   待验消息，非空
     * @param signature DER 编码签名，非空
     * @return 签名有效返回 true
     */
    public static boolean verify(PublicKey publicKey, byte[] message, byte[] signature) {
        Objects.requireNonNull(publicKey, "publicKey");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(signature, "signature");
        SM2Signer signer = newSigner(false, toPublicParams(publicKey));
        signer.update(message, 0, message.length);
        try {
            return signer.verifySignature(signature);
        } catch (RuntimeException e) {
            // 畸形/不可解析签名按无效处理
            return false;
        }
    }

    /**
     * SM2 签名，返回 64 字节裸签名 {@code r||s}（各 32 字节，大端无符号）。
     *
     * @param privateKey 私钥，非空
     * @param message    待签消息，非空
     * @return 64 字节 {@code r||s}
     */
    public static byte[] signRaw(PrivateKey privateKey, byte[] message) {
        try {
            BigInteger[] rs = StandardDSAEncoding.INSTANCE.decode(DOMAIN.getN(), sign(privateKey, message));
            byte[] raw = new byte[2 * FIELD_SIZE_BYTES];
            System.arraycopy(BigIntegers.asUnsignedByteArray(FIELD_SIZE_BYTES, rs[0]), 0, raw, 0, FIELD_SIZE_BYTES);
            System.arraycopy(BigIntegers.asUnsignedByteArray(FIELD_SIZE_BYTES, rs[1]), 0, raw, FIELD_SIZE_BYTES, FIELD_SIZE_BYTES);
            return raw;
        } catch (IOException e) {
            throw new IllegalStateException("SM2 raw signature decoding failed", e);
        }
    }

    /**
     * 验证 SM2 裸签名（64 字节 {@code r||s}）。
     *
     * @param publicKey   公钥，非空
     * @param message     待验消息，非空
     * @param rawSignature 64 字节 {@code r||s}；长度不是 64 时返回 false
     * @return 签名有效返回 true
     */
    public static boolean verifyRaw(PublicKey publicKey, byte[] message, byte[] rawSignature) {
        Objects.requireNonNull(publicKey, "publicKey");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(rawSignature, "rawSignature");
        if (rawSignature.length != 2 * FIELD_SIZE_BYTES) {
            return false;
        }
        byte[] rBytes = new byte[FIELD_SIZE_BYTES];
        byte[] sBytes = new byte[FIELD_SIZE_BYTES];
        System.arraycopy(rawSignature, 0, rBytes, 0, FIELD_SIZE_BYTES);
        System.arraycopy(rawSignature, FIELD_SIZE_BYTES, sBytes, 0, FIELD_SIZE_BYTES);
        BigInteger r = new BigInteger(1, rBytes);
        BigInteger s = new BigInteger(1, sBytes);
        try {
            byte[] der = StandardDSAEncoding.INSTANCE.encode(DOMAIN.getN(), r, s);
            return verify(publicKey, message, der);
        } catch (IOException e) {
            return false;
        }
    }

    private static SM2Signer newSigner(boolean forSigning, AsymmetricKeyParameter keyParams) {
        SM2Signer signer = new SM2Signer();
        if (forSigning) {
            signer.init(true, new ParametersWithID(new ParametersWithRandom(keyParams, RANDOM), DEFAULT_USER_ID));
        } else {
            signer.init(false, new ParametersWithID(keyParams, DEFAULT_USER_ID));
        }
        return signer;
    }

    private static SM2Engine.Mode toEngineMode(CipherMode mode) {
        return mode == CipherMode.C1C2C3 ? SM2Engine.Mode.C1C2C3 : SM2Engine.Mode.C1C3C2;
    }

    private static ECPublicKeyParameters toPublicParams(PublicKey publicKey) {
        if (!(publicKey instanceof ECPublicKey)) {
            throw new IllegalArgumentException("not an EC public key: " + publicKey.getClass().getName());
        }
        ECPublicKey ecPublicKey = (ECPublicKey) publicKey;
        byte[] encoded = uncompressed(ecPublicKey.getW().getAffineX(), ecPublicKey.getW().getAffineY());
        ECPoint q = DOMAIN.getCurve().decodePoint(encoded);
        return new ECPublicKeyParameters(q, DOMAIN);
    }

    private static ECPrivateKeyParameters toPrivateParams(PrivateKey privateKey) {
        if (!(privateKey instanceof ECPrivateKey)) {
            throw new IllegalArgumentException("not an EC private key: " + privateKey.getClass().getName());
        }
        return new ECPrivateKeyParameters(((ECPrivateKey) privateKey).getS(), DOMAIN);
    }

    private static byte[] uncompressed(BigInteger x, BigInteger y) {
        byte[] encoded = new byte[1 + 2 * FIELD_SIZE_BYTES];
        encoded[0] = 0x04;
        System.arraycopy(BigIntegers.asUnsignedByteArray(FIELD_SIZE_BYTES, x), 0, encoded, 1, FIELD_SIZE_BYTES);
        System.arraycopy(BigIntegers.asUnsignedByteArray(FIELD_SIZE_BYTES, y), 0, encoded, 1 + FIELD_SIZE_BYTES, FIELD_SIZE_BYTES);
        return encoded;
    }
}

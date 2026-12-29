package io.github.zhangrongshun.util.sm;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

/**
 * SM4 对称加解密工具（BouncyCastle 实现，PKCS7Padding）。
 *
 * <p>ECB 模式不隐藏明文模式，相同明文块得到相同密文块，建议优先使用 CBC；CBC 每次加密生成随机 IV 并前置到密文。</p>
 */
public class Sm4Utils extends SmBase {

    /** SM4 算法名。 */
    public static final String ALGORITHM_NAME = "SM4";
    /** SM4/ECB/PKCS7Padding 变换名。 */
    public static final String ALGORITHM_NAME_ECB_PADDING = "SM4/ECB/PKCS7Padding";
    /** SM4/CBC/PKCS7Padding 变换名。 */
    public static final String ALGORITHM_NAME_CBC_PADDING = "SM4/CBC/PKCS7Padding";

    private static final int BLOCK_SIZE = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Sm4Utils() {
    }

    /**
     * 生成随机 SM4 密钥（16 字节）。
     *
     * @return 16 字节随机密钥
     */
    public static byte[] generateKey() {
        byte[] key = new byte[BLOCK_SIZE];
        RANDOM.nextBytes(key);
        return key;
    }

    /**
     * 生成随机 SM4 IV（16 字节），用于 CBC 等需要 IV 的模式。
     *
     * @return 16 字节随机 IV
     */
    public static byte[] generateIv() {
        byte[] iv = new byte[BLOCK_SIZE];
        RANDOM.nextBytes(iv);
        return iv;
    }

    private static byte[] requireValidKey(byte[] key) {
        Objects.requireNonNull(key, "key");
        if (key.length != BLOCK_SIZE) {
            throw new IllegalArgumentException("SM4 key must be " + BLOCK_SIZE + " bytes, got " + key.length);
        }
        return key;
    }

    private static byte[] requireValidIv(byte[] iv) {
        Objects.requireNonNull(iv, "iv");
        if (iv.length != BLOCK_SIZE) {
            throw new IllegalArgumentException("SM4 IV must be " + BLOCK_SIZE + " bytes, got " + iv.length);
        }
        return iv;
    }

    private static Cipher cipher(String transformation, int mode, byte[] key, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(transformation, "BC");
        if (iv == null) {
            cipher.init(mode, new SecretKeySpec(key, ALGORITHM_NAME));
        } else {
            cipher.init(mode, new SecretKeySpec(key, ALGORITHM_NAME), new IvParameterSpec(iv));
        }
        return cipher;
    }

    /**
     * SM4/ECB/PKCS7Padding 加密。
     *
     * @param data 明文
     * @param key  16 字节密钥
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptEcbPadding(byte[] data, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireValidKey(key);
        Cipher cipher = cipher(ALGORITHM_NAME_ECB_PADDING, Cipher.ENCRYPT_MODE, key, null);
        return cipher.doFinal(data);
    }

    /**
     * SM4/ECB/PKCS7Padding 解密。
     *
     * @param cipherText 密文
     * @param key        16 字节密钥
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptEcbPadding(byte[] cipherText, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(cipherText, "cipherText");
        requireValidKey(key);
        Cipher cipher = cipher(ALGORITHM_NAME_ECB_PADDING, Cipher.DECRYPT_MODE, key, null);
        return cipher.doFinal(cipherText);
    }

    /**
     * SM4/CBC/PKCS7Padding 加密：随机生成 IV 并前置到密文，输出格式为 IV(16 字节) + 密文。
     *
     * @param data 明文
     * @param key  16 字节密钥
     * @return IV + 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptCbcPadding(byte[] data, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireValidKey(key);
        byte[] iv = new byte[BLOCK_SIZE];
        RANDOM.nextBytes(iv);
        Cipher cipher = cipher(ALGORITHM_NAME_CBC_PADDING, Cipher.ENCRYPT_MODE, key, iv);
        byte[] encrypted = cipher.doFinal(data);
        byte[] out = Arrays.copyOf(iv, iv.length + encrypted.length);
        System.arraycopy(encrypted, 0, out, iv.length, encrypted.length);
        return out;
    }

    /**
     * SM4/CBC/PKCS7Padding 解密，入参为 {@link #encryptCbcPadding(byte[], byte[])} 输出的 IV + 密文。
     *
     * @param ivAndCipherText IV + 密文
     * @param key             16 字节密钥
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptCbcPadding(byte[] ivAndCipherText, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(ivAndCipherText, "ivAndCipherText");
        requireValidKey(key);
        if (ivAndCipherText.length < 2 * BLOCK_SIZE) {
            throw new IllegalArgumentException("cipherText too short: " + ivAndCipherText.length);
        }
        byte[] iv = Arrays.copyOf(ivAndCipherText, BLOCK_SIZE);
        Cipher cipher = cipher(ALGORITHM_NAME_CBC_PADDING, Cipher.DECRYPT_MODE, key, iv);
        return cipher.doFinal(ivAndCipherText, BLOCK_SIZE, ivAndCipherText.length - BLOCK_SIZE);
    }

    /**
     * SM4/CBC/PKCS7Padding 加密（调用方显式提供 IV，返回纯密文；不前置 IV）。
     *
     * <p>同一明文与同一 IV 得到相同密文——确定性场景（如密钥派生、协议固定 IV）使用；
     * 一般场景建议使用自动生成 IV 的 {@link #encryptCbcPadding(byte[], byte[])}。</p>
     *
     * @param data 明文
     * @param key  16 字节密钥
     * @param iv   16 字节 IV
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptCbcPadding(byte[] data, byte[] key, byte[] iv) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireValidKey(key);
        requireValidIv(iv);
        Cipher cipher = cipher(ALGORITHM_NAME_CBC_PADDING, Cipher.ENCRYPT_MODE, key, iv);
        return cipher.doFinal(data);
    }

    /**
     * SM4/CBC/PKCS7Padding 解密（调用方显式提供 IV），与 {@link #encryptCbcPadding(byte[], byte[], byte[])} 配对。
     *
     * @param cipherText 密文
     * @param key        16 字节密钥
     * @param iv         16 字节 IV
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptCbcPadding(byte[] cipherText, byte[] key, byte[] iv) throws GeneralSecurityException {
        Objects.requireNonNull(cipherText, "cipherText");
        requireValidKey(key);
        requireValidIv(iv);
        Cipher cipher = cipher(ALGORITHM_NAME_CBC_PADDING, Cipher.DECRYPT_MODE, key, iv);
        return cipher.doFinal(cipherText);
    }

}

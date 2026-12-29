package io.github.zhangrongshun.util.crypto;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

/**
 * AES 对称加解密工具（JDK JCE，无需额外依赖或 Provider 注册）。
 *
 * <p>支持 ECB/CBC/GCM 三种模式，密钥 128/192/256 位（256 位需 JCE 无限强度策略，JDK 8u161+ 默认开启）。</p>
 * <ul>
 *   <li><b>ECB</b>：{@link #encryptEcb}/{@link #decryptEcb}，PKCS5Padding，不推荐用于多块数据（明文模式）。</li>
 *   <li><b>CBC</b>：显式 IV 的 {@link #encryptCbc(byte[], byte[], byte[])}（纯密文），
 *       自动 IV 的 {@link #encryptCbc(byte[], byte[])}（输出 {@code IV || 密文}）。</li>
 *   <li><b>GCM</b>：{@code AES/GCM/NoPadding}，128 位认证标签，支持可选 AAD；
 *       显式 IV 的 {@code encryptGcm(data, key, iv[, aad])}（输出 {@code 密文 || 标签}），
 *       自动 IV 的 {@code encryptGcm(data, key)}（输出 {@code IV || 密文 || 标签}）。</li>
 * </ul>
 */
public class AesUtils {

    /** AES 块大小（字节）。 */
    public static final int BLOCK_SIZE = 16;
    /** GCM 认证标签长度（位）。 */
    public static final int GCM_TAG_BITS = 128;

    private static final SecureRandom RANDOM = new SecureRandom();

    private AesUtils() {
    }

    /**
     * 生成随机 AES 密钥。
     *
     * @param bits 密钥长度：128 / 192 / 256
     * @return 密钥字节（16 / 24 / 32）
     * @throws IllegalArgumentException 位数不是 128/192/256 时抛出
     */
    public static byte[] generateKey(int bits) {
        if (bits != 128 && bits != 192 && bits != 256) {
            throw new IllegalArgumentException("AES key length must be 128, 192 or 256 bits, got " + bits);
        }
        byte[] key = new byte[bits / 8];
        RANDOM.nextBytes(key);
        return key;
    }

    /**
     * 生成随机 AES IV（16 字节），用于 CBC/GCM。
     *
     * @return 16 字节随机 IV
     */
    public static byte[] generateIv() {
        byte[] iv = new byte[BLOCK_SIZE];
        RANDOM.nextBytes(iv);
        return iv;
    }

    /**
     * AES/ECB/PKCS5Padding 加密。
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptEcb(byte[] data, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireKey(key);
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"));
        return cipher.doFinal(data);
    }

    /**
     * AES/ECB/PKCS5Padding 解密。
     *
     * @param cipherText 密文，非空
     * @param key        16/24/32 字节密钥
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptEcb(byte[] cipherText, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(cipherText, "cipherText");
        requireKey(key);
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"));
        return cipher.doFinal(cipherText);
    }

    /**
     * AES/CBC/PKCS5Padding 加密（显式 IV，输出纯密文，不前置 IV）。
     *
     * <p>同一明文与同一 IV 得到相同密文——确定性场景使用；一般建议用自动 IV 的
     * {@link #encryptCbc(byte[], byte[])}。</p>
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @param iv   16 字节 IV
     * @return 密文
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptCbc(byte[] data, byte[] key, byte[] iv) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireKey(key);
        requireIv(iv);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(data);
    }

    /**
     * AES/CBC/PKCS5Padding 解密（显式 IV），与 {@link #encryptCbc(byte[], byte[], byte[])} 配对。
     *
     * @param cipherText 密文，非空
     * @param key        16/24/32 字节密钥
     * @param iv         16 字节 IV
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptCbc(byte[] cipherText, byte[] key, byte[] iv) throws GeneralSecurityException {
        Objects.requireNonNull(cipherText, "cipherText");
        requireKey(key);
        requireIv(iv);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(cipherText);
    }

    /**
     * AES/CBC/PKCS5Padding 加密（自动生成 IV，输出 {@code IV(16) || 密文}）。
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @return {@code IV || 密文}
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptCbc(byte[] data, byte[] key) throws GeneralSecurityException {
        byte[] iv = generateIv();
        byte[] cipherText = encryptCbc(data, key, iv);
        byte[] out = new byte[BLOCK_SIZE + cipherText.length];
        System.arraycopy(iv, 0, out, 0, BLOCK_SIZE);
        System.arraycopy(cipherText, 0, out, BLOCK_SIZE, cipherText.length);
        return out;
    }

    /**
     * AES/CBC/PKCS5Padding 解密，入参为 {@link #encryptCbc(byte[], byte[])} 输出的 {@code IV || 密文}。
     *
     * @param ivAndCipherText {@code IV || 密文}，非空且长度 &gt; 16
     * @param key             16/24/32 字节密钥
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptCbc(byte[] ivAndCipherText, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(ivAndCipherText, "ivAndCipherText");
        requireKey(key);
        if (ivAndCipherText.length <= BLOCK_SIZE) {
            throw new IllegalArgumentException("ivAndCipherText too short: " + ivAndCipherText.length);
        }
        byte[] iv = Arrays.copyOf(ivAndCipherText, BLOCK_SIZE);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(ivAndCipherText, BLOCK_SIZE, ivAndCipherText.length - BLOCK_SIZE);
    }

    /**
     * AES/GCM/NoPadding 加密（显式 IV，可选 AAD，输出 {@code 密文 || 标签(16)}）。
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @param iv   12 字节 GCM IV（推荐）
     * @param aad  附加认证数据，可为 null
     * @return {@code 密文 || 标签}
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptGcm(byte[] data, byte[] key, byte[] iv, byte[] aad) throws GeneralSecurityException {
        Objects.requireNonNull(data, "data");
        requireKey(key);
        Objects.requireNonNull(iv, "iv");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        if (aad != null) {
            cipher.updateAAD(aad);
        }
        return cipher.doFinal(data);
    }

    /**
     * AES/GCM/NoPadding 加密（显式 IV，无 AAD）。
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @param iv   12 字节 GCM IV（推荐）
     * @return {@code 密文 || 标签}
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptGcm(byte[] data, byte[] key, byte[] iv) throws GeneralSecurityException {
        return encryptGcm(data, key, iv, null);
    }

    /**
     * AES/GCM/NoPadding 加密（自动生成 IV，输出 {@code IV(12) || 密文 || 标签(16)}）。
     *
     * @param data 明文，非空
     * @param key  16/24/32 字节密钥
     * @return {@code IV || 密文 || 标签}
     * @throws GeneralSecurityException 加密失败时抛出
     */
    public static byte[] encryptGcm(byte[] data, byte[] key) throws GeneralSecurityException {
        byte[] iv = new byte[12];
        RANDOM.nextBytes(iv);
        byte[] ctAndTag = encryptGcm(data, key, iv, null);
        byte[] out = new byte[iv.length + ctAndTag.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(ctAndTag, 0, out, iv.length, ctAndTag.length);
        return out;
    }

    /**
     * AES/GCM/NoPadding 解密（显式 IV，可选 AAD），与 {@link #encryptGcm(byte[], byte[], byte[], byte[])} 配对。
     *
     * @param cipherText 密文（不含 IV），非空
     * @param key        16/24/32 字节密钥
     * @param iv         12 字节 GCM IV
     * @param aad        附加认证数据，可为 null
     * @return 明文
     * @throws GeneralSecurityException 解密失败（含标签校验失败）时抛出
     */
    public static byte[] decryptGcm(byte[] cipherText, byte[] key, byte[] iv, byte[] aad) throws GeneralSecurityException {
        Objects.requireNonNull(cipherText, "cipherText");
        requireKey(key);
        Objects.requireNonNull(iv, "iv");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        if (aad != null) {
            cipher.updateAAD(aad);
        }
        return cipher.doFinal(cipherText);
    }

    /**
     * AES/GCM/NoPadding 解密（显式 IV，无 AAD）。
     *
     * @param cipherText 密文（不含 IV），非空
     * @param key        16/24/32 字节密钥
     * @param iv         12 字节 GCM IV
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptGcm(byte[] cipherText, byte[] key, byte[] iv) throws GeneralSecurityException {
        return decryptGcm(cipherText, key, iv, null);
    }

    /**
     * AES/GCM/NoPadding 解密，入参为 {@link #encryptGcm(byte[], byte[])} 输出的 {@code IV || 密文 || 标签}。
     *
     * @param ivAndCipherText {@code IV(12) || 密文 || 标签(16)}，非空且长度 &gt; 28
     * @param key             16/24/32 字节密钥
     * @return 明文
     * @throws GeneralSecurityException 解密失败时抛出
     */
    public static byte[] decryptGcm(byte[] ivAndCipherText, byte[] key) throws GeneralSecurityException {
        Objects.requireNonNull(ivAndCipherText, "ivAndCipherText");
        requireKey(key);
        if (ivAndCipherText.length <= 12 + GCM_TAG_BITS / 8) {
            throw new IllegalArgumentException("ivAndCipherText too short: " + ivAndCipherText.length);
        }
        byte[] iv = Arrays.copyOf(ivAndCipherText, 12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher.doFinal(ivAndCipherText, 12, ivAndCipherText.length - 12);
    }

    private static void requireKey(byte[] key) {
        Objects.requireNonNull(key, "key");
        if (key.length != 16 && key.length != 24 && key.length != 32) {
            throw new IllegalArgumentException("AES key must be 16, 24 or 32 bytes, got " + key.length);
        }
    }

    private static void requireIv(byte[] iv) {
        Objects.requireNonNull(iv, "iv");
        if (iv.length != BLOCK_SIZE) {
            throw new IllegalArgumentException("AES IV must be " + BLOCK_SIZE + " bytes, got " + iv.length);
        }
    }
}

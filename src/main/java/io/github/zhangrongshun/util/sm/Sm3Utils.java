package io.github.zhangrongshun.util.sm;

import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.macs.HMac;
import org.bouncycastle.crypto.params.KeyParameter;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Objects;

/**
 * SM3 摘要与 HMAC-SM3 工具（BouncyCastle 实现）。
 */
public class Sm3Utils extends SmBase {

    private Sm3Utils() {
    }

    /**
     * 计算 SM3 摘要（32 字节）。
     *
     * @param data 输入数据
     * @return 32 字节摘要
     */
    public static byte[] hash(byte[] data) {
        Objects.requireNonNull(data, "data");
        SM3Digest sm3Digest = new SM3Digest();
        sm3Digest.update(data, 0, data.length);
        byte[] result = new byte[sm3Digest.getDigestSize()];
        sm3Digest.doFinal(result, 0);
        return result;
    }

    /**
     * 计算字符串的 SM3 摘要（32 字节）。
     *
     * @param text    字符串
     * @param charset 字符集
     * @return 32 字节摘要
     */
    public static byte[] hash(String text, Charset charset) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(charset, "charset");
        return hash(text.getBytes(charset));
    }

    /**
     * 流式计算输入流的 SM3 摘要（分块读取，内存安全，适合大文件）。
     *
     * <p>不会关闭流；流由调用方负责关闭。</p>
     *
     * @param in 输入流，非空
     * @return 32 字节摘要
     * @throws IOException 读取失败时抛出
     */
    public static byte[] hash(InputStream in) throws IOException {
        Objects.requireNonNull(in, "in");
        SM3Digest sm3Digest = new SM3Digest();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            sm3Digest.update(buffer, 0, read);
        }
        byte[] result = new byte[sm3Digest.getDigestSize()];
        sm3Digest.doFinal(result, 0);
        return result;
    }

    /**
     * 计算文件的 SM3 摘要（流式分块读取，内存安全）。
     *
     * @param file 文件，非空
     * @return 32 字节摘要
     * @throws IOException 读取失败时抛出
     */
    public static byte[] hashFile(File file) throws IOException {
        Objects.requireNonNull(file, "file");
        try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
            return hash(in);
        }
    }

    /**
     * 计算 HMAC-SM3（32 字节）。
     *
     * @param key  密钥
     * @param data 输入数据
     * @return 32 字节 MAC
     */
    public static byte[] hmac(byte[] key, byte[] data) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(data, "data");
        HMac hmac = new HMac(new SM3Digest());
        hmac.init(new KeyParameter(key));
        hmac.update(data, 0, data.length);
        byte[] result = new byte[hmac.getMacSize()];
        hmac.doFinal(result, 0);
        return result;
    }

}

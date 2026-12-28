package io.github.zhangrongshun.util.sm;

import org.bouncycastle.crypto.digests.SM3Digest;
import org.bouncycastle.crypto.macs.HMac;
import org.bouncycastle.crypto.params.KeyParameter;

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

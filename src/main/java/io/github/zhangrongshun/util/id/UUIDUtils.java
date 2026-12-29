package io.github.zhangrongshun.util.id;

import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

/**
 * UUID 工具（纯 JDK）：字符串校验/解析、字节与 Base64 编解码、去横线形式。
 *
 * <p>字符串格式为标准 8-4-4-4-12 带横线（如 {@code 550e8400-e29b-41d4-a716-446655440000}）；
 * Base64 使用无填充的 URL 安全变体（22 字符）。</p>
 */
public final class UUIDUtils {

    private UUIDUtils() {
    }

    /**
     * 生成随机 UUID。
     *
     * @return 随机 UUID
     */
    public static UUID randomUuid() {
        return UUID.randomUUID();
    }

    /**
     * 生成随机 UUID 的 32 位十六进制字符串（无横线）。
     *
     * @return 32 个十六进制字符
     */
    public static String randomUuidNoDashes() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 解析标准带横线 UUID 字符串。
     *
     * @param text UUID 字符串，非空
     * @return UUID
     * @throws IllegalArgumentException 格式非法时抛出
     */
    public static UUID fromString(String text) {
        Objects.requireNonNull(text, "text");
        if (!isValid(text)) {
            throw new IllegalArgumentException("invalid UUID: " + text);
        }
        return UUID.fromString(text);
    }

    /**
     * 判断字符串是否为合法标准 UUID（8-4-4-4-12 带横线）。
     *
     * @param text 候选字符串
     * @return 合法返回 true；null 或非法返回 false
     */
    public static boolean isValid(String text) {
        if (text == null || text.length() != 36) {
            return false;
        }
        for (int i = 0; i < 36; i++) {
            char c = text.charAt(i);
            if (i == 8 || i == 13 || i == 18 || i == 23) {
                if (c != '-') {
                    return false;
                }
            } else if (Character.digit(c, 16) < 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把 UUID 编码为 16 字节（最高有效位在前）。
     *
     * @param uuid UUID，非空
     * @return 16 字节
     */
    public static byte[] toBytes(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        long msb = uuid.getMostSignificantBits();
        long lsb = uuid.getLeastSignificantBits();
        byte[] out = new byte[16];
        for (int i = 0; i < 8; i++) {
            out[i] = (byte) (msb >> (56 - i * 8));
            out[8 + i] = (byte) (lsb >> (56 - i * 8));
        }
        return out;
    }

    /**
     * 从 16 字节解码 UUID（最高有效位在前）。
     *
     * @param bytes 16 字节，非空
     * @return UUID
     * @throws IllegalArgumentException 长度不是 16 时抛出
     */
    public static UUID fromBytes(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (bytes.length != 16) {
            throw new IllegalArgumentException("UUID requires 16 bytes, got " + bytes.length);
        }
        long msb = 0;
        long lsb = 0;
        for (int i = 0; i < 8; i++) {
            msb = (msb << 8) | (bytes[i] & 0xff);
            lsb = (lsb << 8) | (bytes[8 + i] & 0xff);
        }
        return new UUID(msb, lsb);
    }

    /**
     * 把 UUID 编码为无填充 URL 安全 Base64（22 字符）。
     *
     * @param uuid UUID，非空
     * @return 22 字符 Base64
     */
    public static String toBase64(UUID uuid) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(toBytes(uuid));
    }

    /**
     * 从无填充 URL 安全 Base64 解码 UUID。
     *
     * @param text Base64 字符串，非空
     * @return UUID
     * @throws IllegalArgumentException 解码失败时抛出
     */
    public static UUID fromBase64(String text) {
        Objects.requireNonNull(text, "text");
        try {
            return fromBytes(Base64.getUrlDecoder().decode(text));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("invalid base64 UUID: " + text, e);
        }
    }
}

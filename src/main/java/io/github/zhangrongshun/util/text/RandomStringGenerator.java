package io.github.zhangrongshun.util.text;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;

/**
 * 指定字母表的随机字符串生成器。
 *
 * <p>与 {@link PasswordGenerator}（密码策略约束）不同，本类只做"从给定字符集均匀随机取字符"，
 * 默认使用 {@link SecureRandom}，可注入自定义 {@link Random}（如固定种子）用于测试或可重现输出。</p>
 */
public final class RandomStringGenerator {

    private static final String ALPHANUMERIC = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final char[] alphabet;
    private final Random random;

    /**
     * 构造一个从给定字符集均匀取字符的生成器。
     *
     * @param alphabet 字符集（允许重复字符以提升权重），不能为空
     * @param random   随机源
     */
    public RandomStringGenerator(String alphabet, Random random) {
        Objects.requireNonNull(alphabet, "alphabet");
        Objects.requireNonNull(random, "random");
        if (alphabet.isEmpty()) {
            throw new IllegalArgumentException("alphabet must not be empty");
        }
        this.alphabet = alphabet.toCharArray();
        this.random = random;
    }

    /**
     * 用 {@link SecureRandom} 从字符集生成字符串。
     *
     * @param alphabet 字符集，不能为空
     * @return 新生成器实例
     */
    public static RandomStringGenerator of(String alphabet) {
        return new RandomStringGenerator(alphabet, new SecureRandom());
    }

    /**
     * 用 {@link SecureRandom} 生成随机字母数字串（0-9 a-z A-Z）。
     *
     * @param length 长度
     * @return 随机字符串
     */
    public static String nextAlphanumeric(int length) {
        return of(ALPHANUMERIC).next(length);
    }

    /**
     * 生成 length 个字符的随机字符串。
     *
     * @param length 长度
     * @return 随机字符串
     * @throws IllegalArgumentException length 为负时抛出
     */
    public String next(int length) {
        if (length < 0) {
            throw new IllegalArgumentException("length must be >= 0: " + length);
        }
        char[] result = new char[length];
        for (int i = 0; i < length; i++) {
            result[i] = alphabet[random.nextInt(alphabet.length)];
        }
        return new String(result);
    }

}

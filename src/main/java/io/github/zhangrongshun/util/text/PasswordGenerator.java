package io.github.zhangrongshun.util.text;

import java.security.SecureRandom;

/**
 * 密码生成工具。
 *
 * <p>策略：{@link SecureRandom} 随机；首字符为字母；至少包含一个小写、一个大写、
 * 一个数字、一个特殊字符；相邻字符不重复。可选排除易混淆字符（i l o I O 0 1）。</p>
 */
public final class PasswordGenerator {

    private PasswordGenerator() {
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String LOWERCASE_CHARACTERS = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPERCASE_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGIT_CHARACTERS = "0123456789";
    private static final String SPECIAL_CHARACTERS = "!@#$%^&*_?";
    private static final String ALPHABETIC_CHARACTERS = LOWERCASE_CHARACTERS + UPPERCASE_CHARACTERS;
    private static final String ALL_CHARACTERS = LOWERCASE_CHARACTERS + UPPERCASE_CHARACTERS + DIGIT_CHARACTERS + SPECIAL_CHARACTERS;
    private static final char EMPTY_CHAR = '\u0000';

    /** 易混淆字符集：i/l/1、I/l、o/O/0。 */
    private static final String CONFUSABLE_CHARACTERS = "iloIO01";

    private static final String LOWERCASE_UNAMBIGUOUS = removeConfusable(LOWERCASE_CHARACTERS);
    private static final String UPPERCASE_UNAMBIGUOUS = removeConfusable(UPPERCASE_CHARACTERS);
    private static final String DIGIT_UNAMBIGUOUS = removeConfusable(DIGIT_CHARACTERS);

    /**
     * 生成指定长度的密码字符串（字符集含易混淆字符）。
     *
     * @param length 密码长度，必须至少为 4
     * @return 密码字符串
     * @throws IllegalArgumentException 长度小于 4 时抛出
     */
    public static String generate(int length) {
        return generate(length, false);
    }

    /**
     * 生成指定长度的密码字符串。
     *
     * @param length                  密码长度，必须至少为 4
     * @param excludeConfusableCharacters true 时排除易混淆字符 i l o I O 0 1
     * @return 密码字符串
     * @throws IllegalArgumentException 长度小于 4 时抛出
     */
    public static String generate(int length, boolean excludeConfusableCharacters) {
        if (length < 4) {
            throw new IllegalArgumentException("Password length must be at least 4.");
        }
        String lowercase = excludeConfusableCharacters ? LOWERCASE_UNAMBIGUOUS : LOWERCASE_CHARACTERS;
        String uppercase = excludeConfusableCharacters ? UPPERCASE_UNAMBIGUOUS : UPPERCASE_CHARACTERS;
        String digits = excludeConfusableCharacters ? DIGIT_UNAMBIGUOUS : DIGIT_CHARACTERS;
        String special = SPECIAL_CHARACTERS;
        String alphabetic = lowercase + uppercase;
        String all = lowercase + uppercase + digits + special;

        char[] chars = new char[length];
        pad(chars, alphabetic, 0);
        pad(chars, isUpperCase(chars[0]) ? lowercase : uppercase, -1);
        pad(chars, digits, -1);
        pad(chars, special, -1);
        if (length > 4) {
            for (int i = 1; i < length; i++) {
                pad(chars, all, i);
            }
        }
        return new String(chars);
    }

    private static String removeConfusable(String characters) {
        StringBuilder builder = new StringBuilder(characters.length());
        for (char c : characters.toCharArray()) {
            if (CONFUSABLE_CHARACTERS.indexOf(c) < 0) {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private static void pad(char[] chars, String str, int targetIndex) {
        if (targetIndex < 0) {
            for (; ; ) {
                int tempIndex = RANDOM.nextInt(chars.length);
                if (chars[tempIndex] == EMPTY_CHAR) {
                    targetIndex = tempIndex;
                    break;
                }
            }
        } else {
            if (chars[targetIndex] != EMPTY_CHAR) {
                return;
            }
        }
        char preceding = targetIndex > 0 ? chars[targetIndex - 1] : EMPTY_CHAR;
        char following = targetIndex < chars.length - 1 ? chars[targetIndex + 1] : EMPTY_CHAR;
        for (; ; ) {
            int i = RANDOM.nextInt(str.length());
            char target = str.charAt(i);
            if (canPlaceChar(preceding, chars[targetIndex], following, target)) {
                chars[targetIndex] = target;
                break;
            }
        }
    }

    private static boolean canPlaceChar(char preceding, char target, char following, char newValue) {
        if (target != EMPTY_CHAR) {
            return false;
        }
        if (preceding == EMPTY_CHAR && following == EMPTY_CHAR) {
            return true;
        }
        return newValue != preceding && newValue != following;
    }

    private static boolean isUpperCase(char c) {
        return (c >= 'A') && (c <= 'Z');
    }

}

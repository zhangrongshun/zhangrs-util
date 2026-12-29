package io.github.zhangrongshun.util.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordGeneratorTest {

    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*_?";
    private static final String ALL = LOWERCASE + UPPERCASE + DIGITS + SPECIAL;

    @Test
    void rejectsLengthBelow4() {
        assertThrows(IllegalArgumentException.class, () -> PasswordGenerator.generate(3));
        assertThrows(IllegalArgumentException.class, () -> PasswordGenerator.generate(0));
        assertThrows(IllegalArgumentException.class, () -> PasswordGenerator.generate(-1));
    }

    @Test
    void generatesPolicyCompliantPasswords() {
        for (int length = 4; length <= 32; length++) {
            for (int i = 0; i < 200; i++) {
                String password = PasswordGenerator.generate(length);
                assertEquals(length, password.length(), password);

                // 首字符为字母
                assertTrue(Character.isLetter(password.charAt(0)), password);
                // 至少一个小写、一个大写、一个数字、一个特殊字符
                assertTrue(containsAny(password, LOWERCASE), password);
                assertTrue(containsAny(password, UPPERCASE), password);
                assertTrue(containsAny(password, DIGITS), password);
                assertTrue(containsAny(password, SPECIAL), password);
                // 相邻字符不重复
                for (int j = 1; j < password.length(); j++) {
                    assertNotEquals(password.charAt(j - 1), password.charAt(j), password);
                }
                // 字符集合法
                for (char c : password.toCharArray()) {
                    assertTrue(ALL.indexOf(c) >= 0, password + " contains " + c);
                }
            }
        }
    }

    private static boolean containsAny(String s, String chars) {
        for (char c : s.toCharArray()) {
            if (chars.indexOf(c) >= 0) {
                return true;
            }
        }
        return false;
    }

    @Test
    void excludesConfusableCharactersWhenRequested() {
        String confusable = "iloIO01";
        for (int length = 4; length <= 32; length++) {
            for (int i = 0; i < 200; i++) {
                String password = PasswordGenerator.generate(length, true);
                assertEquals(length, password.length(), password);

                for (char c : password.toCharArray()) {
                    assertTrue(confusable.indexOf(c) < 0, password + " contains confusable " + c);
                }
                // 排除后四类字符仍然齐备
                assertTrue(containsAny(password, LOWERCASE), password);
                assertTrue(containsAny(password, UPPERCASE), password);
                assertTrue(containsAny(password, DIGITS), password);
                assertTrue(containsAny(password, SPECIAL), password);
                for (int j = 1; j < password.length(); j++) {
                    assertNotEquals(password.charAt(j - 1), password.charAt(j), password);
                }
            }
        }
    }
}

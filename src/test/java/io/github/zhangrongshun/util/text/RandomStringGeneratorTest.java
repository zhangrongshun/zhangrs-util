package io.github.zhangrongshun.util.text;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomStringGeneratorTest {

    private static final String ALPHANUMERIC =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    @Test
    void generatesWithinAlphabet() {
        RandomStringGenerator generator = RandomStringGenerator.of("ab");
        for (int i = 0; i < 200; i++) {
            String s = generator.next(16);
            assertEquals(16, s.length());
            for (char c : s.toCharArray()) {
                assertTrue(c == 'a' || c == 'b', "unexpected char " + c);
            }
        }
    }

    @Test
    void sameSeedProducesSameOutput() {
        RandomStringGenerator g1 = new RandomStringGenerator("0123456789abcdef", new Random(42));
        RandomStringGenerator g2 = new RandomStringGenerator("0123456789abcdef", new Random(42));
        assertEquals(g1.next(32), g2.next(32));
        // 同一种子重置后再生成仍然一致
        assertEquals(new RandomStringGenerator("01", new Random(7)).next(16),
                new RandomStringGenerator("01", new Random(7)).next(16));
    }

    @Test
    void differentSeedsDiffer() {
        String a = new RandomStringGenerator(ALPHANUMERIC, new Random(1)).next(64);
        String b = new RandomStringGenerator(ALPHANUMERIC, new Random(2)).next(64);
        assertNotEquals(a, b);
    }

    @Test
    void zeroLengthYieldsEmptyString() {
        assertEquals("", RandomStringGenerator.of("ab").next(0));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> RandomStringGenerator.of("ab").next(-1));
        assertThrows(IllegalArgumentException.class, () -> new RandomStringGenerator("", new Random()));
        assertThrows(NullPointerException.class, () -> new RandomStringGenerator(null, new Random()));
        assertThrows(NullPointerException.class, () -> new RandomStringGenerator("ab", null));
    }

    @Test
    void nextAlphanumericUsesFullAlphabet() {
        for (int i = 0; i < 100; i++) {
            String s = RandomStringGenerator.nextAlphanumeric(32);
            assertEquals(32, s.length());
            for (char c : s.toCharArray()) {
                assertTrue(ALPHANUMERIC.indexOf(c) >= 0, "unexpected char " + c);
            }
        }
    }
}

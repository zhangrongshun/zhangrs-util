package io.github.zhangrongshun.util.id;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UUIDUtilsTest {

    private static final String SAMPLE = "550e8400-e29b-41d4-a716-446655440000";

    @Test
    void randomUuidIsValid() {
        UUID uuid = UUIDUtils.randomUuid();
        assertTrue(UUIDUtils.isValid(uuid.toString()));
        assertNotEquals(uuid, UUIDUtils.randomUuid());
    }

    @Test
    void randomUuidNoDashesIs32Hex() {
        String noDash = UUIDUtils.randomUuidNoDashes();
        assertEquals(32, noDash.length());
        for (int i = 0; i < noDash.length(); i++) {
            assertTrue(Character.digit(noDash.charAt(i), 16) >= 0);
        }
        assertFalse(UUIDUtils.isValid(noDash));
    }

    @Test
    void fromStringAndIsValid() {
        UUID uuid = UUIDUtils.fromString(SAMPLE);
        assertEquals("550e8400-e29b-41d4-a716-446655440000", uuid.toString());
        assertTrue(UUIDUtils.isValid(SAMPLE));
        assertFalse(UUIDUtils.isValid("550e8400e29b41d4a716446655440000")); // 无横线
        assertFalse(UUIDUtils.isValid("550e8400-e29b-41d4-a716-44665544000")); // 短一位
        assertFalse(UUIDUtils.isValid("550e8400-e29b-41d4-a716-44665544000g")); // 非法 hex
        assertFalse(UUIDUtils.isValid("550e8400e29b-41d4-a716-446655440000")); // 横线位置错
        assertFalse(UUIDUtils.isValid(null));
        assertThrows(IllegalArgumentException.class, () -> UUIDUtils.fromString("not-a-uuid"));
    }

    @Test
    void bytesRoundTrip() {
        UUID uuid = UUID.fromString(SAMPLE);
        assertEquals(uuid, UUIDUtils.fromBytes(UUIDUtils.toBytes(uuid)));
        assertEquals(16, UUIDUtils.toBytes(uuid).length);
        assertThrows(IllegalArgumentException.class, () -> UUIDUtils.fromBytes(new byte[8]));
        assertThrows(NullPointerException.class, () -> UUIDUtils.toBytes(null));
        assertThrows(NullPointerException.class, () -> UUIDUtils.fromBytes(null));
    }

    @Test
    void base64RoundTrip() {
        UUID uuid = UUID.fromString(SAMPLE);
        String b64 = UUIDUtils.toBase64(uuid);
        assertEquals(22, b64.length());
        assertEquals(uuid, UUIDUtils.fromBase64(b64));
        assertThrows(IllegalArgumentException.class, () -> UUIDUtils.fromBase64("!!!!"));
        assertThrows(NullPointerException.class, () -> UUIDUtils.fromBase64(null));
        assertThrows(NullPointerException.class, () -> UUIDUtils.toBase64(null));
    }
}

package io.github.zhangrongshun.util.net;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacUtilsTest {

    private static final String MAC_PATTERN = "^([0-9A-F]{2}:){5}[0-9A-F]{2}$";

    @Test
    void formatMac() {
        byte[] mac = {(byte) 0xAA, 0x0B, 0x1C, 0x2D, 0x3E, (byte) 0xFF};
        assertEquals("AA:0B:1C:2D:3E:FF", MacUtils.format(mac));
        assertEquals("00:00:00:00:00:00", MacUtils.format(new byte[6]));
    }

    @Test
    void formatRejectsBadLength() {
        assertThrows(IllegalArgumentException.class, () -> MacUtils.format(new byte[5]));
        assertThrows(IllegalArgumentException.class, () -> MacUtils.format(new byte[8]));
        assertThrows(NullPointerException.class, () -> MacUtils.format(null));
    }

    @Test
    void localMacsAreFormatted() {
        List<String> macs = MacUtils.getLocalMacAddresses();
        for (String mac : macs) {
            assertTrue(mac.matches(MAC_PATTERN), "bad MAC: " + mac);
        }
    }

    @Test
    void getLocalMacAddressConsistent() {
        String first = MacUtils.getLocalMacAddress();
        if (first != null) {
            assertTrue(first.matches(MAC_PATTERN));
            assertTrue(MacUtils.getLocalMacAddresses().contains(first));
        }
    }

    @Test
    void getMacAddressOfMissingInterface() {
        assertNull(MacUtils.getMacAddress("definitely-not-an-interface-xyz"));
        assertThrows(NullPointerException.class, () -> MacUtils.getMacAddress(null));
    }
}

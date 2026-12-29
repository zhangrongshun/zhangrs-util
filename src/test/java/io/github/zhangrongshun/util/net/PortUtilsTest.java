package io.github.zhangrongshun.util.net;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortUtilsTest {

    @Test
    void findFreePortFromOs() {
        int port = PortUtils.findFreePort();
        assertTrue(port >= 1 && port <= 65535);
        assertTrue(PortUtils.isPortAvailable(port));
    }

    @Test
    void findFreePortInRange() {
        int port = PortUtils.findFreePort(20000, 30000);
        assertTrue(port >= 20000 && port <= 30000);
        assertTrue(PortUtils.isPortAvailable(port));
    }

    @Test
    void isPortAvailableDetectsInUse() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            int port = socket.getLocalPort();
            assertFalse(PortUtils.isPortAvailable(port)); // 占用中 → 不可用
        }
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> PortUtils.isPortAvailable(0));
        assertThrows(IllegalArgumentException.class, () -> PortUtils.isPortAvailable(65536));
        assertThrows(IllegalArgumentException.class, () -> PortUtils.findFreePort(0, 10));
        assertThrows(IllegalArgumentException.class, () -> PortUtils.findFreePort(100, 99));
        assertThrows(IllegalArgumentException.class, () -> PortUtils.findFreePort(65536, 65536));
    }
}

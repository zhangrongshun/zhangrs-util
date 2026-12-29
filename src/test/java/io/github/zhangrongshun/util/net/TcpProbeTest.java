package io.github.zhangrongshun.util.net;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TcpProbeTest {

    @Test
    void connectableWhenListening() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            assertTrue(TcpProbe.isConnectable("127.0.0.1", port, 2000));
            assertTrue(TcpProbe.isConnectable("127.0.0.1", port));
        }
    }

    @Test
    void notConnectableWhenRefused() throws Exception {
        int port;
        try (ServerSocket ss = new ServerSocket(0)) {
            port = ss.getLocalPort();
        }
        // 端口已关闭 → 连接拒绝
        assertFalse(TcpProbe.isConnectable("127.0.0.1", port, 2000));
    }

    @Test
    void notConnectableWhenHostUnresolvable() {
        assertFalse(TcpProbe.isConnectable("host.invalid", 80, 2000));
    }

    @Test
    void probeReturnsLatency() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            TcpProbe.ProbeResult r = TcpProbe.probe("127.0.0.1", port, 2000);
            assertTrue(r.isReachable());
            assertTrue(r.getLatencyMillis() >= 0);
            assertTrue(r.toString().contains("reachable=true"));
        }
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> TcpProbe.isConnectable(null, 80, 1000));
        assertThrows(IllegalArgumentException.class, () -> TcpProbe.isConnectable(" ", 80, 1000));
        assertThrows(IllegalArgumentException.class, () -> TcpProbe.isConnectable("127.0.0.1", 0, 1000));
        assertThrows(IllegalArgumentException.class, () -> TcpProbe.isConnectable("127.0.0.1", 65536, 1000));
        assertThrows(IllegalArgumentException.class, () -> TcpProbe.isConnectable("127.0.0.1", 80, 0));
    }
}

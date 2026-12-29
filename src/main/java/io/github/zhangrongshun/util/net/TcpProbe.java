package io.github.zhangrongshun.util.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

/**
 * 远程 TCP 端口连通性探测工具（纯 JDK）。
 *
 * <p>建立一次 TCP 连接判断远程 {@code ip:port} 是否可连接（如探测 nginx 端口是否可达）。
 * 连接失败（拒绝/超时/DNS 无法解析/网络不可达）一律返回 {@code false}；
 * 探测有超时上限，不会无限阻塞。</p>
 *
 * <pre>
 * boolean ok = TcpProbe.isConnectable("192.168.1.10", 80, 3000);
 * TcpProbe.ProbeResult r = TcpProbe.probe("example.com", 443, 3000);
 * </pre>
 */
public final class TcpProbe {

    /** 默认探测超时（毫秒）。 */
    public static final int DEFAULT_TIMEOUT_MILLIS = 3000;

    private TcpProbe() {
    }

    /**
     * 探测远程主机端口是否可连接（默认超时 {@value #DEFAULT_TIMEOUT_MILLIS} 毫秒）。
     *
     * @param host 主机名或 IP，非空
     * @param port 端口 1~65535
     * @return 可连接返回 true
     */
    public static boolean isConnectable(String host, int port) {
        return isConnectable(host, port, DEFAULT_TIMEOUT_MILLIS);
    }

    /**
     * 探测远程主机端口是否可连接。
     *
     * @param host      主机名或 IP，非空
     * @param port      端口 1~65535
     * @param timeoutMs 连接超时（毫秒），&gt; 0
     * @return 可连接返回 true；拒绝/超时/解析失败/不可达返回 false
     * @throws IllegalArgumentException 端口或超时非法时抛出
     * @throws NullPointerException     host 为 null 时抛出
     */
    public static boolean isConnectable(String host, int port, int timeoutMs) {
        validate(host, port, timeoutMs);
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * 探测远程主机端口是否可连接，并记录连接耗时。
     *
     * @param host      主机名或 IP，非空
     * @param port      端口 1~65535
     * @param timeoutMs 连接超时（毫秒），&gt; 0
     * @return 探测结果（含可达性与耗时毫秒）
     */
    public static ProbeResult probe(String host, int port, int timeoutMs) {
        validate(host, port, timeoutMs);
        long start = System.nanoTime();
        boolean reachable = isConnectable(host, port, timeoutMs);
        long latencyMs = (System.nanoTime() - start) / 1_000_000L;
        return new ProbeResult(reachable, latencyMs);
    }

    /** 探测结果。 */
    public static final class ProbeResult {
        private final boolean reachable;
        private final long latencyMillis;

        ProbeResult(boolean reachable, long latencyMillis) {
            this.reachable = reachable;
            this.latencyMillis = latencyMillis;
        }

        /** 是否可连接。 */
        public boolean isReachable() {
            return reachable;
        }

        /** 连接耗时（毫秒，含建立连接等待；不可达时接近超时上限）。 */
        public long getLatencyMillis() {
            return latencyMillis;
        }

        @Override
        public String toString() {
            return "ProbeResult{reachable=" + reachable + ", latencyMillis=" + latencyMillis + '}';
        }
    }

    private static void validate(String host, int port, int timeoutMs) {
        Objects.requireNonNull(host, "host");
        if (host.trim().isEmpty()) {
            throw new IllegalArgumentException("host must not be blank");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port must be 1..65535, got " + port);
        }
        if (timeoutMs <= 0) {
            throw new IllegalArgumentException("timeoutMs must be > 0, got " + timeoutMs);
        }
    }
}

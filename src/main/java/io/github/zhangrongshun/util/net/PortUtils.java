package io.github.zhangrongshun.util.net;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.Objects;

/**
 * 端口工具（纯 JDK）：探测空闲端口、判断端口是否被占用。
 *
 * <p>基于 {@link ServerSocket} 绑定探测，不发起连接、不修改系统状态。范围校验：
 * 端口 1~65535。</p>
 */
public final class PortUtils {

    private PortUtils() {
    }

    /**
     * 由操作系统分配一个空闲端口（绑定 0 探测）。
     *
     * @return 空闲端口（1~65535）
     * @throws IllegalStateException 无法分配时抛出
     */
    public static int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException("cannot allocate a free port", e);
        }
    }

    /**
     * 判断端口是否可用（未被占用，可绑定）。
     *
     * @param port 端口 1~65535
     * @return 可用返回 true
     * @throws IllegalArgumentException 端口越界时抛出
     */
    public static boolean isPortAvailable(int port) {
        requirePort(port);
        try (ServerSocket socket = new ServerSocket(port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * 在闭区间 [from, to] 内查找第一个可用端口。
     *
     * @param from 下界（含），1~65535
     * @param to   上界（含），1~65535
     * @return 可用端口
     * @throws IllegalArgumentException 范围非法或范围内无可用端口时抛出
     */
    public static int findFreePort(int from, int to) {
        requirePort(from);
        requirePort(to);
        if (from > to) {
            throw new IllegalArgumentException("from must be <= to, got " + from + " > " + to);
        }
        for (int port = from; port <= to; port++) {
            if (isPortAvailable(port)) {
                return port;
            }
        }
        throw new IllegalArgumentException("no free port in range " + from + ".." + to);
    }

    private static void requirePort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port must be 1..65535, got " + port);
        }
    }
}

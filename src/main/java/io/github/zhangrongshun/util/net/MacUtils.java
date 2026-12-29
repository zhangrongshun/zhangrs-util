package io.github.zhangrongshun.util.net;

import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;

/**
 * MAC 地址工具（纯 JDK，基于 {@link NetworkInterface}）。
 *
 * <p>读取本机非回环、非虚拟、有硬件地址的网卡 MAC；格式化为大写冒号分隔（如
 * {@code AA:BB:CC:DD:EE:FF}）。硬件地址非 6 字节（如 InfiniBand）与全零地址跳过。</p>
 */
public final class MacUtils {

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private MacUtils() {
    }

    /**
     * 本机第一个可用网卡的 MAC 地址。
     *
     * @return 格式化 MAC，无可用网卡时返回 null
     */
    public static String getLocalMacAddress() {
        List<String> addresses = getLocalMacAddresses();
        return addresses.isEmpty() ? null : addresses.get(0);
    }

    /** 本机全部可用网卡的 MAC 地址（非回环、非虚拟、6 字节、非全零），只读列表。 */
    public static List<String> getLocalMacAddresses() {
        List<String> result = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (ni.isLoopback()) {
                    continue;
                }
                byte[] mac = ni.getHardwareAddress();
                if (mac == null || mac.length != 6 || isZero(mac)) {
                    continue;
                }
                result.add(format(mac));
            }
        } catch (SocketException e) {
            // 网络接口枚举失败：返回已收集的
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * 指定网络接口的 MAC 地址。
     *
     * @param interfaceName 接口名（如 "eth0"），非空
     * @return 格式化 MAC；接口不存在、无硬件地址或非 6 字节时返回 null
     * @throws NullPointerException interfaceName 为 null 时抛出
     */
    public static String getMacAddress(String interfaceName) {
        Objects.requireNonNull(interfaceName, "interfaceName");
        try {
            NetworkInterface ni = NetworkInterface.getByName(interfaceName);
            if (ni == null) {
                return null;
            }
            byte[] mac = ni.getHardwareAddress();
            if (mac == null || mac.length != 6) {
                return null;
            }
            return format(mac);
        } catch (SocketException e) {
            return null;
        }
    }

    /**
     * 把 6 字节硬件地址格式化为大写冒号分隔字符串。
     *
     * @param mac 6 字节地址，非空
     * @return 如 {@code AA:BB:CC:DD:EE:FF}
     * @throws IllegalArgumentException 长度非 6 时抛出
     * @throws NullPointerException     mac 为 null 时抛出
     */
    public static String format(byte[] mac) {
        Objects.requireNonNull(mac, "mac");
        if (mac.length != 6) {
            throw new IllegalArgumentException("MAC must be 6 bytes, got " + mac.length);
        }
        StringBuilder sb = new StringBuilder(17);
        for (int i = 0; i < 6; i++) {
            if (i > 0) {
                sb.append(':');
            }
            sb.append(HEX[(mac[i] >> 4) & 0xF]).append(HEX[mac[i] & 0xF]);
        }
        return sb.toString();
    }

    private static boolean isZero(byte[] mac) {
        for (byte b : mac) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }
}

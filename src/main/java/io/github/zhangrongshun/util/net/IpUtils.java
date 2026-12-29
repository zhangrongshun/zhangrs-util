package io.github.zhangrongshun.util.net;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * IP 地址解析与子网判断工具（纯 JDK，无 DNS 解析）。
 *
 * <p>IPv4 与 IPv6 均支持。IPv6 采用手工解析（不调用 {@code InetAddress.getByName}），
 * 避免把形如 {@code localhost} 的主机名误判为合法地址，也避免触发域名解析。</p>
 *
 * <p>IPv4 拒绝带前导零的八位组（如 {@code 192.168.001.1}），IPv6 支持 {@code ::} 压缩、
 * IPv4 映射尾部（如 {@code ::ffff:192.168.1.1}）。</p>
 */
public final class IpUtils {

    private IpUtils() {
    }

    /**
     * 判断字符串是否为合法 IPv4 或 IPv6 地址。
     *
     * @param ip 候选地址
     * @return 合法返回 true；null 或非法返回 false
     */
    public static boolean isValid(String ip) {
        return isIpv4(ip) || isIpv6(ip);
    }

    /**
     * 判断字符串是否为合法 IPv4 地址（点分十进制，四段 0~255，拒绝前导零）。
     *
     * @param ip 候选地址
     * @return 合法返回 true；null 或非法返回 false
     */
    public static boolean isIpv4(String ip) {
        if (ip == null) {
            return false;
        }
        try {
            ipv4ToLong(ip);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 判断字符串是否为合法 IPv6 地址（含 {@code ::} 压缩与 IPv4 映射尾部）。
     *
     * @param ip 候选地址
     * @return 合法返回 true；null 或非法返回 false
     */
    public static boolean isIpv6(String ip) {
        if (ip == null || !ip.contains(":")) {
            return false;
        }
        try {
            ipv6ToBytes(ip);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 解析 IP 地址为字节数组（IPv4 为 4 字节，IPv6 为 16 字节）。
     *
     * @param ip IP 地址，非空
     * @return 4 或 16 字节
     * @throws IllegalArgumentException 非法地址时抛出
     */
    public static byte[] toBytes(String ip) {
        Objects.requireNonNull(ip, "ip");
        if (isIpv4(ip)) {
            long v = ipv4ToLong(ip);
            return new byte[]{(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v};
        }
        if (isIpv6(ip)) {
            return ipv6ToBytes(ip);
        }
        throw new IllegalArgumentException("invalid IP address: " + ip);
    }

    /**
     * 解析 IPv4 为无符号长整型（0 ~ 2^32-1）。
     *
     * @param ipv4 点分十进制 IPv4，非空
     * @return 无符号 32 位值
     * @throws IllegalArgumentException 非法 IPv4 时抛出
     */
    public static long ipv4ToLong(String ipv4) {
        Objects.requireNonNull(ipv4, "ipv4");
        String[] parts = ipv4.split("\\.", -1);
        if (parts.length != 4) {
            throw new IllegalArgumentException("invalid IPv4: " + ipv4);
        }
        long value = 0;
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3 || (part.length() > 1 && part.charAt(0) == '0')) {
                throw new IllegalArgumentException("invalid IPv4: " + ipv4);
            }
            int octet;
            try {
                octet = Integer.parseInt(part);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("invalid IPv4: " + ipv4, e);
            }
            if (octet < 0 || octet > 255) {
                throw new IllegalArgumentException("invalid IPv4: " + ipv4);
            }
            value = (value << 8) | octet;
        }
        return value;
    }

    /**
     * 把无符号长整型（0 ~ 2^32-1）格式化为点分十进制 IPv4。
     *
     * @param value 无符号 32 位值
     * @return 点分十进制 IPv4
     * @throws IllegalArgumentException 超出 0~2^32-1 时抛出
     */
    public static String longToIpv4(long value) {
        if (value < 0 || value > 0xffffffffL) {
            throw new IllegalArgumentException("IPv4 value out of range: " + value);
        }
        return ((value >> 24) & 0xff) + "." + ((value >> 16) & 0xff) + "."
                + ((value >> 8) & 0xff) + "." + (value & 0xff);
    }

    /**
     * 解析 IPv6 为 16 字节（大端序），支持 {@code ::} 压缩与 IPv4 映射尾部。
     *
     * @param ipv6 IPv6 地址，非空
     * @return 16 字节
     * @throws IllegalArgumentException 非法 IPv6 时抛出
     */
    public static byte[] ipv6ToBytes(String ipv6) {
        Objects.requireNonNull(ipv6, "ipv6");
        String s = ipv6.trim();
        if (!s.contains(":")) {
            throw new IllegalArgumentException("invalid IPv6: " + ipv6);
        }
        int dcolon = s.indexOf("::");
        if (dcolon != -1 && s.indexOf("::", dcolon + 2) != -1) {
            throw new IllegalArgumentException("invalid IPv6 (multiple ::): " + ipv6);
        }
        String leftPart = dcolon == -1 ? s : s.substring(0, dcolon);
        String rightPart = dcolon == -1 ? null : s.substring(dcolon + 2);

        List<byte[]> left = parseGroups(leftPart, ipv6);
        List<byte[]> right = dcolon == -1 ? new ArrayList<>() : parseGroups(rightPart, ipv6);
        int total = left.size() + right.size();
        if (dcolon == -1) {
            if (total != 8) {
                throw new IllegalArgumentException("invalid IPv6 (expected 8 groups): " + ipv6);
            }
        } else if (total >= 8) {
            throw new IllegalArgumentException("invalid IPv6 (:: must compress a group): " + ipv6);
        }

        byte[] result = new byte[16];
        int idx = 0;
        for (byte[] g : left) {
            result[idx++] = g[0];
            result[idx++] = g[1];
        }
        idx = 16 - right.size() * 2;
        for (byte[] g : right) {
            result[idx++] = g[0];
            result[idx++] = g[1];
        }
        return result;
    }

    /**
     * 把 16 字节格式化为规范 IPv6（RFC 5952 压缩形式，如 {@code 2001:db8::1}）。
     *
     * <p>自实现格式化，不依赖 {@code Inet6Address.getHostAddress()}——后者会把 IPv4 映射地址
     * （{@code ::ffff:a.b.c.d}）折叠为点分 IPv4 串，破坏往返一致性。</p>
     *
     * @param bytes 16 字节，非空
     * @return 规范 IPv6 字符串（小写十六进制，最长零段压缩为 {@code ::}）
     * @throws IllegalArgumentException 长度不是 16 时抛出
     */
    public static String bytesToIpv6(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (bytes.length != 16) {
            throw new IllegalArgumentException("IPv6 requires 16 bytes, got " + bytes.length);
        }
        return formatIpv6(bytes);
    }

    /**
     * 判断 IP 是否落在 CIDR 子网内（IPv4 与 IPv6 均可）。
     *
     * <p>如 {@code isInSubnet("192.168.1.5", "192.168.1.0/24")} 返回 true；
     * {@code isInSubnet("2001:db8::5", "2001:db8::/64")} 同理。</p>
     *
     * @param ip  待判断 IP，非空
     * @param cidr 形如 {@code ip/prefix} 的 CIDR，非空
     * @return 落在子网内返回 true
     * @throws IllegalArgumentException IP/CIDR 非法或地址族不匹配时抛出
     */
    public static boolean isInSubnet(String ip, String cidr) {
        Objects.requireNonNull(ip, "ip");
        Objects.requireNonNull(cidr, "cidr");
        int slash = cidr.indexOf('/');
        if (slash < 0) {
            throw new IllegalArgumentException("CIDR must be ip/prefix: " + cidr);
        }
        String cidrIp = cidr.substring(0, slash);
        int prefix;
        try {
            prefix = Integer.parseInt(cidr.substring(slash + 1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid CIDR prefix: " + cidr, e);
        }

        if (isIpv4(ip) && isIpv4(cidrIp)) {
            if (prefix < 0 || prefix > 32) {
                throw new IllegalArgumentException("IPv4 prefix must be 0..32: " + prefix);
            }
            long mask = prefix == 0 ? 0L : (0xffffffffL << (32 - prefix)) & 0xffffffffL;
            return (ipv4ToLong(ip) & mask) == (ipv4ToLong(cidrIp) & mask);
        }
        if (isIpv6(ip) && isIpv6(cidrIp)) {
            if (prefix < 0 || prefix > 128) {
                throw new IllegalArgumentException("IPv6 prefix must be 0..128: " + prefix);
            }
            return ipv6InSubnet(ipv6ToBytes(ip), ipv6ToBytes(cidrIp), prefix);
        }
        throw new IllegalArgumentException("ip and cidr family mismatch or invalid: " + ip + ", " + cidr);
    }

    /** 解析一侧（不含 ::）为 2 字节组列表；最后一组可为 IPv4（占两组）。 */
    private static List<byte[]> parseGroups(String side, String original) {
        List<byte[]> groups = new ArrayList<>();
        if (side.isEmpty()) {
            return groups;
        }
        String[] parts = side.split(":", -1);
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.contains(".")) {
                if (i != parts.length - 1) {
                    throw new IllegalArgumentException("invalid IPv6 (IPv4 must be last): " + original);
                }
                long v4 = ipv4ToLong(part);
                groups.add(new byte[]{(byte) (v4 >> 24), (byte) (v4 >> 16)});
                groups.add(new byte[]{(byte) (v4 >> 8), (byte) v4});
            } else {
                groups.add(parseHexGroup(part, original));
            }
        }
        return groups;
    }

    private static byte[] parseHexGroup(String part, String original) {
        if (part.isEmpty() || part.length() > 4) {
            throw new IllegalArgumentException("invalid IPv6 group: " + original);
        }
        int v = 0;
        for (char c : part.toCharArray()) {
            int d = Character.digit(c, 16);
            if (d < 0) {
                throw new IllegalArgumentException("invalid IPv6 group: " + original);
            }
            v = (v << 4) | d;
        }
        return new byte[]{(byte) (v >> 8), (byte) v};
    }

    private static boolean ipv6InSubnet(byte[] ip, byte[] network, int prefix) {
        int fullBytes = prefix / 8;
        int remBits = prefix % 8;
        for (int i = 0; i < fullBytes; i++) {
            if (ip[i] != network[i]) {
                return false;
            }
        }
        if (remBits > 0) {
            int mask = 0xff << (8 - remBits);
            if ((ip[fullBytes] & mask) != (network[fullBytes] & mask)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断 IP 是否属于任一给定 CIDR 网段（多网段，任一命中即 true）。
     *
     * <p>基于 {@link CidrTrie}（最短路径/最长前缀匹配）实现，等价于
     * {@link #mostSpecificSubnet(String, String...)} 返回非 null。</p>
     *
     * @param ip    IP 地址（IPv4 或 IPv6）
     * @param cidrs CIDR 网段集合，非空（可为空集合，恒 false）
     * @return 属于任一网段返回 true
     * @throws IllegalArgumentException ip 或任一 cidr 非法时抛出
     */
    public static boolean isInSubnet(String ip, Collection<String> cidrs) {
        Objects.requireNonNull(cidrs, "cidrs");
        return new CidrTrie(cidrs).isInSubnet(ip);
    }

    /**
     * 最长前缀匹配（路由"最短路径"法）：返回包含 ip 的最精确网段（前缀最长、Trie 路径最短），
     * 无命中返回 null。
     *
     * <p>例如给定 {@code 10.0.0.0/8, 10.1.0.0/16, 10.1.2.0/24}，查询 {@code 10.1.2.3}
     * 返回 {@code 10.1.2.0/24}（三个网段都包含该 IP，取前缀最长/最具体者）。</p>
     *
     * @param ip    IP 地址（IPv4 或 IPv6）
     * @param cidrs CIDR 网段
     * @return 最精确匹配的网段字符串；无命中返回 null
     * @throws IllegalArgumentException ip 或任一 cidr 非法时抛出
     */
    public static String mostSpecificSubnet(String ip, String... cidrs) {
        Objects.requireNonNull(cidrs, "cidrs");
        return new CidrTrie(Arrays.asList(cidrs)).mostSpecificSubnet(ip);
    }

    /**
     * 可复用的 CIDR 网段判定 Trie（路由最短路径/最长前缀匹配）。
     *
     * <p>一次构建、多次查询：内部维护 IPv4 与 IPv6 两棵二进制 Trie，插入时按位从高位到低位
     * 记录每个网段的网络节点，查询时沿 IP 位路径下行，命中最深（前缀最长）的网络节点。
     * IPv4 与 IPv6 网段按地址族隔离，v4 地址不会命中 v6 网段，反之亦然。</p>
     */
    public static final class CidrTrie {

        private final Node ipv4Root = new Node();
        private final Node ipv6Root = new Node();

        /**
         * 从 CIDR 集合构建 Trie。
         *
         * @param cidrs CIDR 网段集合，非空
         * @throws IllegalArgumentException 任一 cidr 非法时抛出
         */
        public CidrTrie(Collection<String> cidrs) {
            Objects.requireNonNull(cidrs, "cidrs");
            for (String cidr : cidrs) {
                add(cidr);
            }
        }

        /**
         * 从可变参数 CIDR 构建 Trie。
         *
         * @param cidrs CIDR 网段
         * @return Trie
         */
        public static CidrTrie of(String... cidrs) {
            Objects.requireNonNull(cidrs, "cidrs");
            return new CidrTrie(Arrays.asList(cidrs));
        }

        /**
         * 添加一个 CIDR 网段。
         *
         * @param cidr CIDR 网段，非空
         * @throws IllegalArgumentException cidr 非法时抛出
         */
        public void add(String cidr) {
            Objects.requireNonNull(cidr, "cidr");
            Cidr parsed = parseCidr(cidr);
            Node root = parsed.ipv4 ? ipv4Root : ipv6Root;
            Node cur = root;
            for (int bit = 0; bit < parsed.prefix; bit++) {
                int b = (parsed.address[bit / 8] >> (7 - (bit % 8))) & 1;
                if (b == 0) {
                    if (cur.zero == null) {
                        cur.zero = new Node();
                    }
                    cur = cur.zero;
                } else {
                    if (cur.one == null) {
                        cur.one = new Node();
                    }
                    cur = cur.one;
                }
            }
            cur.network = cidr;
        }

        /**
         * 判断 IP 是否命中任一已添加网段。
         *
         * @param ip IP 地址（IPv4 或 IPv6）
         * @return 命中返回 true
         * @throws IllegalArgumentException ip 非法时抛出
         */
        public boolean isInSubnet(String ip) {
            return mostSpecificSubnet(ip) != null;
        }

        /**
         * 最长前缀匹配（最短路径法）：返回包含 ip 的最精确（前缀最长）网段，无命中返回 null。
         *
         * @param ip IP 地址（IPv4 或 IPv6）
         * @return 最精确匹配网段；无命中返回 null
         * @throws IllegalArgumentException ip 非法时抛出
         */
        public String mostSpecificSubnet(String ip) {
            Objects.requireNonNull(ip, "ip");
            if (isIpv4(ip)) {
                return query(ipv4Bytes(ip), ipv4Root);
            }
            if (isIpv6(ip)) {
                return query(ipv6ToBytes(ip), ipv6Root);
            }
            throw new IllegalArgumentException("invalid IP: " + ip);
        }
    }

    private static String query(byte[] ip, Node root) {
        Node cur = root;
        String best = cur.network;
        int totalBits = ip.length * 8;
        for (int bit = 0; bit < totalBits; bit++) {
            int b = (ip[bit / 8] >> (7 - (bit % 8))) & 1;
            cur = (b == 0) ? cur.zero : cur.one;
            if (cur == null) {
                break;
            }
            if (cur.network != null) {
                best = cur.network;
            }
        }
        return best;
    }

    private static byte[] ipv4Bytes(String ip) {
        long v = ipv4ToLong(ip);
        return new byte[]{(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v};
    }

    private static Cidr parseCidr(String cidr) {
        int slash = cidr.indexOf('/');
        if (slash < 0) {
            throw new IllegalArgumentException("CIDR must contain '/': " + cidr);
        }
        String ipPart = cidr.substring(0, slash);
        String prefixPart = cidr.substring(slash + 1);
        int prefix;
        try {
            prefix = Integer.parseInt(prefixPart);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid CIDR prefix: " + cidr, e);
        }
        if (isIpv4(ipPart)) {
            if (prefix < 0 || prefix > 32) {
                throw new IllegalArgumentException("IPv4 prefix must be 0..32: " + cidr);
            }
            return new Cidr(ipv4Bytes(ipPart), prefix, true);
        }
        if (isIpv6(ipPart)) {
            if (prefix < 0 || prefix > 128) {
                throw new IllegalArgumentException("IPv6 prefix must be 0..128: " + cidr);
            }
            return new Cidr(ipv6ToBytes(ipPart), prefix, false);
        }
        throw new IllegalArgumentException("invalid CIDR: " + cidr);
    }

    private static final class Node {

        private Node zero;
        private Node one;
        private String network;
    }

    private static final class Cidr {

        private final byte[] address;
        private final int prefix;
        private final boolean ipv4;

        private Cidr(byte[] address, int prefix, boolean ipv4) {
            this.address = address;
            this.prefix = prefix;
            this.ipv4 = ipv4;
        }
    }

    /** 按 RFC 5952 把 16 字节格式化为压缩 IPv6（小写十六进制）。 */
    private static String formatIpv6(byte[] bytes) {
        int[] groups = new int[8];
        for (int i = 0; i < 8; i++) {
            groups[i] = ((bytes[2 * i] & 0xff) << 8) | (bytes[2 * i + 1] & 0xff);
        }
        int bestStart = -1;
        int bestLen = 0;
        for (int i = 0; i < 8; ) {
            if (groups[i] == 0) {
                int j = i;
                while (j < 8 && groups[j] == 0) {
                    j++;
                }
                int len = j - i;
                if (len >= 2 && len > bestLen) {
                    bestStart = i;
                    bestLen = len;
                }
                i = j;
            } else {
                i++;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (bestStart == -1) {
            for (int i = 0; i < 8; i++) {
                if (i > 0) {
                    sb.append(':');
                }
                sb.append(Integer.toHexString(groups[i]));
            }
        } else {
            for (int i = 0; i < bestStart; i++) {
                if (i > 0) {
                    sb.append(':');
                }
                sb.append(Integer.toHexString(groups[i]));
            }
            sb.append("::");
            for (int i = bestStart + bestLen; i < 8; i++) {
                if (i > bestStart + bestLen) {
                    sb.append(':');
                }
                sb.append(Integer.toHexString(groups[i]));
            }
        }
        return sb.toString();
    }
}

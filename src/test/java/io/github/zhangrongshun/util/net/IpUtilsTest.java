package io.github.zhangrongshun.util.net;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IpUtilsTest {

    @Test
    void isIpv4Checks() {
        assertTrue(IpUtils.isIpv4("192.168.1.1"));
        assertTrue(IpUtils.isIpv4("0.0.0.0"));
        assertTrue(IpUtils.isIpv4("255.255.255.255"));
        assertFalse(IpUtils.isIpv4("256.1.1.1"));
        assertFalse(IpUtils.isIpv4("192.168.1"));
        assertFalse(IpUtils.isIpv4("192.168.1.1.1"));
        assertFalse(IpUtils.isIpv4("192.168.001.1"));
        assertFalse(IpUtils.isIpv4(""));
        assertFalse(IpUtils.isIpv4(null));
        assertFalse(IpUtils.isIpv4("localhost"));
    }

    @Test
    void isIpv6Checks() {
        assertTrue(IpUtils.isIpv6("::1"));
        assertTrue(IpUtils.isIpv6("2001:db8::1"));
        assertTrue(IpUtils.isIpv6("::ffff:192.168.1.1"));
        assertTrue(IpUtils.isIpv6("2001:0db8:0000:0000:0000:0000:0000:0001"));
        assertFalse(IpUtils.isIpv6("192.168.1.1"));
        assertFalse(IpUtils.isIpv6("2001:db8"));
        assertFalse(IpUtils.isIpv6("2001::db8::1"));
        assertFalse(IpUtils.isIpv6("localhost"));
        assertFalse(IpUtils.isIpv6(null));
        assertFalse(IpUtils.isIpv6(""));
    }

    @Test
    void isValidChecks() {
        assertTrue(IpUtils.isValid("192.168.1.1"));
        assertTrue(IpUtils.isValid("2001:db8::1"));
        assertFalse(IpUtils.isValid("not-an-ip"));
        assertFalse(IpUtils.isValid(null));
    }

    @Test
    void ipv4LongRoundTrip() {
        assertEquals(0L, IpUtils.ipv4ToLong("0.0.0.0"));
        assertEquals(4294967295L, IpUtils.ipv4ToLong("255.255.255.255"));
        assertEquals(3232235777L, IpUtils.ipv4ToLong("192.168.1.1"));
        assertEquals("192.168.1.1", IpUtils.longToIpv4(3232235777L));
        assertEquals("0.0.0.0", IpUtils.longToIpv4(0));
        assertEquals("255.255.255.255", IpUtils.longToIpv4(4294967295L));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.longToIpv4(-1));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.longToIpv4(4294967296L));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.ipv4ToLong("1.2.3"));
    }

    @Test
    void toBytesV4AndV6() {
        assertArrayEquals(new byte[]{(byte) 192, (byte) 168, 1, 1}, IpUtils.toBytes("192.168.1.1"));
        assertArrayEquals(new byte[]{0x20, 0x01, 0x0d, (byte) 0xb8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1},
                IpUtils.toBytes("2001:db8::1"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.toBytes("bad"));
    }

    @Test
    void ipv6BytesParsing() {
        byte[] loopback = IpUtils.ipv6ToBytes("::1");
        assertEquals(16, loopback.length);
        assertEquals(1, loopback[15]);
        for (int i = 0; i < 15; i++) {
            assertEquals(0, loopback[i]);
        }
        // ::ffff:192.168.1.1 → 前缀 96 位零 + ffff + c0a80101
        byte[] mapped = IpUtils.ipv6ToBytes("::ffff:192.168.1.1");
        assertArrayEquals(new byte[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, (byte) 0xff, (byte) 0xff,
                (byte) 0xc0, (byte) 0xa8, 1, 1}, mapped);
        // 完整 8 组
        assertArrayEquals(IpUtils.ipv6ToBytes("2001:db8::1"),
                IpUtils.ipv6ToBytes("2001:0db8:0000:0000:0000:0000:0000:0001"));
        // 非法
        assertThrows(IllegalArgumentException.class, () -> IpUtils.ipv6ToBytes("2001:db8"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.ipv6ToBytes("2001::db8::1"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.ipv6ToBytes("::g1"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.ipv6ToBytes("192.168.1.1"));
    }

    @Test
    void bytesToIpv6RoundTripAndLength() {
        String[] ips = {"::1", "2001:db8::1", "::ffff:192.168.1.1", "fe80::1"};
        for (String ip : ips) {
            String formatted = IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes(ip));
            assertArrayEquals(IpUtils.ipv6ToBytes(ip), IpUtils.ipv6ToBytes(formatted));
        }
        // RFC 5952 精确格式（IPv4 映射地址保持 IPv6 文本，不折叠为点分 IPv4）
        assertEquals("::1", IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes("::1")));
        assertEquals("2001:db8::1", IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes("2001:db8::1")));
        assertEquals("::ffff:c0a8:101", IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes("::ffff:192.168.1.1")));
        assertEquals("fe80::1", IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes("fe80::1")));
        // 无零段（无压缩）路径
        assertEquals("2001:db8:1:2:3:4:5:6", IpUtils.bytesToIpv6(IpUtils.ipv6ToBytes("2001:db8:1:2:3:4:5:6")));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.bytesToIpv6(new byte[4]));
        assertThrows(NullPointerException.class, () -> IpUtils.bytesToIpv6(null));
    }

    @Test
    void ipv4Subnet() {
        assertTrue(IpUtils.isInSubnet("192.168.1.5", "192.168.1.0/24"));
        assertFalse(IpUtils.isInSubnet("192.168.2.5", "192.168.1.0/24"));
        assertTrue(IpUtils.isInSubnet("10.1.2.3", "10.0.0.0/8"));
        assertTrue(IpUtils.isInSubnet("192.168.1.5", "0.0.0.0/0"));
        assertTrue(IpUtils.isInSubnet("192.168.1.5", "192.168.1.5/32"));
        assertFalse(IpUtils.isInSubnet("192.168.1.6", "192.168.1.5/32"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.isInSubnet("192.168.1.5", "192.168.1.0/33"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.isInSubnet("192.168.1.5", "192.168.1.0"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.isInSubnet("2001:db8::5", "192.168.1.0/24"));
    }

    @Test
    void ipv6Subnet() {
        assertTrue(IpUtils.isInSubnet("2001:db8::5", "2001:db8::/64"));
        assertFalse(IpUtils.isInSubnet("2001:db8:0:1::5", "2001:db8::/64"));
        assertTrue(IpUtils.isInSubnet("2001:db8::5", "::/0"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.isInSubnet("2001:db8::5", "2001:db8::/129"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.isInSubnet("192.168.1.5", "2001:db8::/64"));
    }

    @Test
    void isInSubnetAny() {
        assertTrue(IpUtils.isInSubnet("10.1.2.3", Arrays.asList("10.0.0.0/8", "192.168.0.0/16")));
        assertFalse(IpUtils.isInSubnet("172.16.0.1", Arrays.asList("10.0.0.0/8", "192.168.0.0/16")));
        assertFalse(IpUtils.isInSubnet("10.1.2.3", Collections.emptyList()));
        // 地址族隔离：v4 地址不命中 v6 网段
        assertFalse(IpUtils.isInSubnet("192.168.1.1", Arrays.asList("2001:db8::/64")));
    }

    @Test
    void mostSpecificSubnet() {
        assertEquals("10.1.2.0/24",
                IpUtils.mostSpecificSubnet("10.1.2.3", "10.0.0.0/8", "10.1.0.0/16", "10.1.2.0/24"));
        assertEquals("10.1.0.0/16",
                IpUtils.mostSpecificSubnet("10.1.5.5", "10.0.0.0/8", "10.1.0.0/16", "10.1.2.0/24"));
        assertNull(IpUtils.mostSpecificSubnet("172.16.0.1", "10.0.0.0/8"));
        assertNull(IpUtils.mostSpecificSubnet("10.1.2.3"));
        // IPv6 最长前缀
        assertEquals("2001:db8:1::/48",
                IpUtils.mostSpecificSubnet("2001:db8:1::5", "2001:db8::/32", "2001:db8:1::/48"));
        // 前缀 0 网段命中一切
        assertEquals("0.0.0.0/0", IpUtils.mostSpecificSubnet("8.8.8.8", "0.0.0.0/0", "192.168.0.0/16"));
    }

    @Test
    void cidrTrieReusable() {
        IpUtils.CidrTrie trie = IpUtils.CidrTrie.of("10.0.0.0/8", "192.168.1.0/24", "2001:db8::/64");
        assertTrue(trie.isInSubnet("10.1.2.3"));
        assertTrue(trie.isInSubnet("192.168.1.99"));
        assertFalse(trie.isInSubnet("192.168.2.1"));
        assertFalse(trie.isInSubnet("2001:db9::1"));
        assertTrue(trie.isInSubnet("2001:db8::42"));
        assertEquals("192.168.1.0/24", trie.mostSpecificSubnet("192.168.1.99"));
        // 构建后新增网段
        trie.add("172.16.0.0/12");
        assertTrue(trie.isInSubnet("172.16.5.5"));
        assertEquals("172.16.0.0/12", trie.mostSpecificSubnet("172.16.5.5"));
        // 空构建恒 false
        assertFalse(IpUtils.CidrTrie.of().isInSubnet("1.1.1.1"));
    }

    @Test
    void cidrTrieRejectsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("1.2.3.4", "192.168.0.0"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("1.2.3.4", "192.168.0.0/33"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("1.2.3.4", "192.168.0.0/x"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("1.2.3.4", "not-a-cidr/24"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("bad", "192.168.0.0/24"));
        assertThrows(IllegalArgumentException.class, () -> IpUtils.mostSpecificSubnet("1.2.3.4", "2001:db8::/129"));
        assertThrows(NullPointerException.class, () -> IpUtils.mostSpecificSubnet(null, "192.168.0.0/24"));
        assertThrows(NullPointerException.class, () -> IpUtils.isInSubnet("1.2.3.4", (Collection<String>) null));
        assertThrows(NullPointerException.class, () -> new IpUtils.CidrTrie(null));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> IpUtils.toBytes(null));
        assertThrows(NullPointerException.class, () -> IpUtils.ipv4ToLong(null));
        assertThrows(NullPointerException.class, () -> IpUtils.ipv6ToBytes(null));
        assertThrows(NullPointerException.class, () -> IpUtils.isInSubnet(null, "192.168.1.0/24"));
        assertThrows(NullPointerException.class, () -> IpUtils.isInSubnet("192.168.1.5", (Collection<String>) null));
    }
}

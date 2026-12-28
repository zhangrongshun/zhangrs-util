package io.github.zhangrongshun.util.ratelimit;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitInputStreamTest {

    @Test
    void constructorRejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> new RateLimitInputStream(null, 100));
        assertThrows(IllegalArgumentException.class, () -> new RateLimitInputStream(new ByteArrayInputStream(new byte[0]), 0));
        assertThrows(IllegalArgumentException.class, () -> new RateLimitInputStream(new ByteArrayInputStream(new byte[0]), -1));
        assertEquals(100, new RateLimitInputStream(new ByteArrayInputStream(new byte[0]), 100).getMaxBytesPerSecond());
    }

    @Test
    void burstWithinQuotaIsNotDelayed() throws IOException {
        byte[] data = new byte[10_000];
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(data), 1_000_000);
        long start = System.nanoTime();
        byte[] buffer = new byte[4096];
        int total = 0;
        int n;
        while ((n = in.read(buffer, 0, buffer.length)) != -1) {
            total += n;
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(10_000, total);
        assertEquals(10_000, in.getBytesRead());
        // 10 KiB 远小于 1 秒配额（1 MiB），应当几乎立即完成
        assertTrue(elapsedMs < 500, "elapsed=" + elapsedMs + "ms");
    }

    @Test
    void contentIsPreservedAndSingleByteReadWorks() throws IOException {
        byte[] data = "hello world".getBytes(StandardCharsets.UTF_8);
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(data), 1_000_000);
        byte[] first = new byte[5];
        assertEquals(5, in.read(first, 0, 5));
        assertEquals(' ', in.read());
        assertEquals('w', in.read());
        byte[] rest = new byte[data.length - 7];
        int offset = 0;
        int n;
        while (offset < rest.length && (n = in.read(rest, offset, rest.length - offset)) != -1) {
            offset += n;
        }
        byte[] whole = new byte[7 + offset];
        System.arraycopy(first, 0, whole, 0, 5);
        whole[5] = ' ';
        whole[6] = 'w';
        System.arraycopy(rest, 0, whole, 7, offset);
        assertArrayEquals(data, whole);
        assertEquals(-1, in.read());
    }

    @Test
    void emptyStreamReachesEof() throws IOException {
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(new byte[0]), 1);
        assertEquals(-1, in.read());
        byte[] buffer = new byte[16];
        assertEquals(-1, in.read(buffer, 0, buffer.length));
        assertEquals(0, in.getBytesRead());
    }

    @Test
    void sustainedReadIsThrottled() throws IOException {
        // 配额 50_000 B/s，桶容量 50_000：读 120_000 B 理论耗时 ≥ (120_000-50_000)/50_000 = 1.4s
        byte[] data = new byte[120_000];
        Arrays.fill(data, (byte) 'x');
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(data), 50_000);
        long start = System.nanoTime();
        byte[] buffer = new byte[1000];
        int total = 0;
        int n;
        while ((n = in.read(buffer, 0, buffer.length)) != -1) {
            total += n;
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(120_000, total);
        assertEquals(120_000, in.getBytesRead());
        assertTrue(elapsedMs >= 1300, "elapsed=" + elapsedMs + "ms");
        assertTrue(elapsedMs < 4000, "elapsed=" + elapsedMs + "ms");
    }

    @Test
    void skipIsThrottledAndCounted() throws IOException {
        byte[] data = new byte[10_000];
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(data), 1_000_000);
        long skipped = in.skip(5000);
        assertEquals(5000, skipped);
        assertEquals(5000, in.getBytesRead());
        byte[] rest = new byte[5000];
        int n = in.read(rest, 0, rest.length);
        assertEquals(5000, n);
        assertEquals(10_000, in.getBytesRead());
    }

    @Test
    void readRejectsInvalidArguments() throws IOException {
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(new byte[10]), 1_000_000);
        assertThrows(IndexOutOfBoundsException.class, () -> in.read(new byte[8], 4, 8));
        // len = 0 不消耗令牌，返回 0
        assertEquals(0, in.read(new byte[8], 0, 0));
        assertEquals(10, in.available());
    }

    @Test
    void interruptionDuringThrottleThrows() throws IOException {
        RateLimitInputStream in = new RateLimitInputStream(new ByteArrayInputStream(new byte[100]), 1);
        // 先耗掉桶内的 1 个初始突发令牌
        assertEquals(1, in.read(new byte[1]));
        Thread.currentThread().interrupt();
        try {
            assertThrows(IOException.class, () -> in.read(new byte[100]));
        } finally {
            Thread.interrupted(); // 清除中断标记，避免影响后续测试
        }
    }

    @Test
    void availablePassesThrough() throws IOException {
        InputStream raw = new ByteArrayInputStream(new byte[5]);
        RateLimitInputStream in = new RateLimitInputStream(raw, 1_000_000);
        assertEquals(5, in.available());
    }
}

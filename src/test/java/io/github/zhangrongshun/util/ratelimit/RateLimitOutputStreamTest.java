package io.github.zhangrongshun.util.ratelimit;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitOutputStreamTest {

    static class CountingOutputStream extends OutputStream {

        long count;

        @Override
        public void write(int b) {
            count++;
        }

        @Override
        public void write(byte[] b, int off, int len) {
            count += len;
        }
    }

    @Test
    void constructorRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new RateLimitOutputStream(null, 100));
        assertThrows(IllegalArgumentException.class, () -> new RateLimitOutputStream(new CountingOutputStream(), 0));
        assertThrows(IllegalArgumentException.class, () -> new RateLimitOutputStream(new CountingOutputStream(), -1));
        assertEquals(100, new RateLimitOutputStream(new CountingOutputStream(), 100).getMaxBytesPerSecond());
    }

    @Test
    void burstWithinQuotaIsNotDelayed() throws IOException {
        RateLimitOutputStream out = new RateLimitOutputStream(new CountingOutputStream(), 1_000_000);
        long start = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            out.write(new byte[1000]);
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        // 10 KiB 远小于 1 秒配额（1 MiB），应当几乎立即完成
        assertTrue(elapsedMs < 500, "elapsed=" + elapsedMs + "ms");
    }

    @Test
    void sustainedWritingIsThrottled() throws IOException {
        // 配额 50_000 B/s，桶容量 50_000：写 120_000 B 理论耗时 ≥ (120_000-50_000)/50_000 = 1.4s
        CountingOutputStream target = new CountingOutputStream();
        RateLimitOutputStream out = new RateLimitOutputStream(target, 50_000);
        long start = System.nanoTime();
        for (int i = 0; i < 120; i++) {
            out.write(new byte[1000]);
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(120_000, target.count);
        assertEquals(120_000, out.getBytesWritten());
        // 修复前存在重复计费，同样的写入大约要两倍以上时间
        assertTrue(elapsedMs >= 1300, "elapsed=" + elapsedMs + "ms");
        assertTrue(elapsedMs < 4000, "elapsed=" + elapsedMs + "ms");
    }

    @Test
    void bytesWrittenAccumulatesAcrossWrites() throws IOException {
        CountingOutputStream target = new CountingOutputStream();
        RateLimitOutputStream out = new RateLimitOutputStream(target, 1_000_000);
        out.write('x');
        out.write(new byte[10]);
        out.write(new byte[]{1, 2, 3}, 0, 3);
        out.write(new byte[4], 0, 0);
        assertEquals(14, target.count);
        assertEquals(14, out.getBytesWritten());
    }

    @Test
    void interruptionDuringThrottleThrows() throws IOException {
        RateLimitOutputStream out = new RateLimitOutputStream(new CountingOutputStream(), 1);
        Thread.currentThread().interrupt();
        try {
            // 桶中只有 1 字节配额，写 100 字节需等待 ~99 秒
            assertThrows(IOException.class, () -> out.write(new byte[100]));
        } finally {
            Thread.interrupted(); // 清除中断标记，避免影响后续测试
        }
    }
}

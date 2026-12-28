package io.github.zhangrongshun.util.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketTest {

    /** 可手动推进的假时钟（纳秒）。 */
    private static final class FakeClock {
        private final AtomicLong nanos = new AtomicLong(1_000_000_000L);

        long get() {
            return nanos.get();
        }

        void advance(long duration, TimeUnit unit) {
            nanos.addAndGet(unit.toNanos(duration));
        }
    }

    @Test
    void startsFull() {
        TokenBucket bucket = new TokenBucket(10, 5);
        assertEquals(10, bucket.getCapacity());
        assertEquals(5, bucket.getTokensPerSecond());
        assertEquals(10, bucket.available());
    }

    @Test
    void refillsAccordingToElapsed() throws InterruptedException {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(10, 4, clock::get);
        assertTrue(bucket.tryAcquire(10));
        assertEquals(0, bucket.available());

        clock.advance(500, TimeUnit.MILLISECONDS);
        assertEquals(2, bucket.available());

        clock.advance(250, TimeUnit.MILLISECONDS);
        assertEquals(3, bucket.available());
    }

    @Test
    void idleRefillCappedAtCapacity() {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(10, 4, clock::get);
        assertTrue(bucket.tryAcquire(10));
        clock.advance(1, TimeUnit.HOURS);
        assertEquals(10, bucket.available());
    }

    @Test
    void subTokenFractionsAccumulate() {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(10, 2, clock::get); // 1 令牌 = 500ms
        assertTrue(bucket.tryAcquire(10));
        assertEquals(0, bucket.available());

        clock.advance(300, TimeUnit.MILLISECONDS);
        // 不足 1 个令牌：不补充也不丢弃流逝时间
        assertEquals(0, bucket.available());

        clock.advance(300, TimeUnit.MILLISECONDS);
        // 累计 600ms ≥ 500ms：补充 1 个
        assertEquals(1, bucket.available());
    }

    @Test
    void hugeIdleDoesNotOverflow() {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(100, 1000, clock::get);
        assertTrue(bucket.tryAcquire(100));
        // elapsed * tokensPerSecond 必然溢出的超长空闲
        clock.advance(Long.MAX_VALUE / 2, TimeUnit.NANOSECONDS);
        assertEquals(100, bucket.available());
    }

    @Test
    void backwardsClockIsIgnored() {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(10, 1000, clock::get);
        assertTrue(bucket.tryAcquire(10));
        clock.advance(-1, TimeUnit.SECONDS);
        assertEquals(0, bucket.available());
    }

    @Test
    void tryAcquireIsAllOrNothing() throws InterruptedException {
        FakeClock clock = new FakeClock();
        TokenBucket bucket = new TokenBucket(2, 1, clock::get);
        assertTrue(bucket.tryAcquire(2));
        assertFalse(bucket.tryAcquire(1));
        clock.advance(1, TimeUnit.SECONDS);
        assertTrue(bucket.tryAcquire(1));
        assertEquals(0, bucket.available());
    }

    @Test
    void rejectsInvalidArguments() {
        TokenBucket bucket = new TokenBucket(1, 1);
        assertThrows(IllegalArgumentException.class, () -> new TokenBucket(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new TokenBucket(1, 0));
        assertThrows(IllegalArgumentException.class, () -> bucket.acquire(-1));
        assertThrows(IllegalArgumentException.class, () -> bucket.tryAcquire(-1));
    }

    @Test
    void zeroTokenAcquireIsNoOp() throws InterruptedException {
        TokenBucket bucket = new TokenBucket(2, 1);
        bucket.acquire(0);
        assertEquals(2, bucket.available());
        assertTrue(bucket.tryAcquire(0));
        assertEquals(2, bucket.available());
    }

    @Test
    void acquireSpansMultipleBuckets() throws InterruptedException {
        // 容量 2、速率 1000/s：请求 5 个令牌需要分批补足，总耗时 ≥ 5/1000 - 突发
        TokenBucket bucket = new TokenBucket(2, 1000);
        long start = System.nanoTime();
        bucket.acquire(5);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        // 突发 2 + 等待 2 批（2 + 1）：理论 ≥ 3ms
        assertTrue(elapsedMs >= 3, "elapsed=" + elapsedMs + "ms");
        // sleep 粒度可能使最后一批多补充令牌，只需确认没有超容量
        assertTrue(bucket.available() <= 2, "available=" + bucket.available());
    }
}

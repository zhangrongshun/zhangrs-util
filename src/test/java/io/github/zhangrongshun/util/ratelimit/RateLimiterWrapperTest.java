package io.github.zhangrongshun.util.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterWrapperTest {

    @Test
    void builderRejectsNonPositiveRate() {
        assertThrows(IllegalArgumentException.class, () -> RateLimiterWrapper.builder().permitsPerSecond(0));
        assertThrows(IllegalArgumentException.class, () -> RateLimiterWrapper.builder().permitsPerSecond(-1));
        assertThrows(IllegalArgumentException.class, () -> RateLimiterWrapper.builder().build());
    }

    @Test
    void updateRateChangesRate() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(10).build();
        assertEquals(10.0, limiter.getPermitsPerSecond());
        limiter.updateRate(20);
        assertEquals(20.0, limiter.getPermitsPerSecond());
        // 值未变化时不重复设置
        limiter.updateRate(20);
        assertEquals(20.0, limiter.getPermitsPerSecond());
        assertThrows(IllegalArgumentException.class, () -> limiter.updateRate(0));
        assertThrows(IllegalArgumentException.class, () -> limiter.updateRate(-1));
        assertEquals(20.0, limiter.getPermitsPerSecond());
    }

    @Test
    void acquirePacesAccordingToRate() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(100).build();
        long start = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            limiter.acquire();
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        // 10 个许可 @100/s 约 90ms（首个许可可能立即可用）
        assertTrue(elapsedMs >= 60, "elapsed=" + elapsedMs + "ms");
    }

    @Test
    void tryAcquireWithTimeout() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(1_000_000).build();
        assertTrue(limiter.tryAcquire(java.time.Duration.ofSeconds(1)));
        assertTrue(limiter.tryAcquire(1, java.time.Duration.ofSeconds(1)));
    }

    @Test
    void concurrentUpdatesEndWithAValidRate() throws InterruptedException {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(1).build();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 100; i++) {
            pool.execute(() -> limiter.updateRate(5));
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(5.0, limiter.getPermitsPerSecond());
    }

    @Test
    void statusDescribesRate() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(10).build();
        assertEquals("Rate: 10.00 permits/second", limiter.getStatus());
    }

    @Test
    void builderSupportsWarmup() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder()
                .permitsPerSecond(100)
                .warmupPeriod(java.time.Duration.ofSeconds(5))
                .build();
        assertEquals(100.0, limiter.getPermitsPerSecond());
        // 预热模式下桶初始为满，首个许可立即可用
        assertTrue(limiter.tryAcquire(java.time.Duration.ofSeconds(30)));
    }

    @Test
    void acquireAndTryAcquireVariants() {
        RateLimiterWrapper limiter = RateLimiterWrapper.builder().permitsPerSecond(1_000_000).build();
        limiter.acquire(2);
        assertTrue(limiter.tryAcquire());
        assertTrue(limiter.tryAcquire(3));
    }
}

package io.github.zhangrongshun.util.retry;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetryUtilsTest {

    /** 记录退避序列的假 sleeper。 */
    private static final class RecordingSleeper implements java.util.function.LongConsumer {
        final List<Long> delays = new ArrayList<>();

        @Override
        public void accept(long value) {
            delays.add(value);
        }
    }

    @Test
    void succeedsOnFirstAttemptWithoutDelay() throws Exception {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        String result = RetryUtils.execute(3, 100, () -> "ok" + calls.incrementAndGet(), sleeper);
        assertEquals("ok1", result);
        assertEquals(1, calls.get());
        assertTrue(sleeper.delays.isEmpty());
    }

    @Test
    void retriesUntilSuccess() throws Exception {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        String result = RetryUtils.execute(5, 100, () -> {
            if (calls.incrementAndGet() < 3) {
                throw new IllegalStateException("fail " + calls.get());
            }
            return "ok";
        }, sleeper);
        assertEquals("ok", result);
        assertEquals(3, calls.get());
        // 两次失败：退避 100、200
        assertEquals(java.util.Arrays.asList(100L, 200L), sleeper.delays);
    }

    @Test
    void throwsLastFailureAfterAllAttempts() {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(4, 100, () -> {
                    throw new IllegalStateException("fail " + calls.incrementAndGet());
                }, sleeper));
        assertEquals("fail 4", thrown.getMessage());
        assertEquals(4, calls.get());
        assertEquals(java.util.Arrays.asList(100L, 200L, 400L), sleeper.delays);
    }

    @Test
    void singleAttemptDoesNotDelay() {
        RecordingSleeper sleeper = new RecordingSleeper();
        assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(1, 100, () -> { throw new IllegalStateException(); }, sleeper));
        assertTrue(sleeper.delays.isEmpty());
    }

    @Test
    void zeroDelayRetriesWithoutBackoff() throws Exception {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        RetryUtils.execute(3, 0, () -> {
            if (calls.incrementAndGet() < 3) {
                throw new IllegalStateException();
            }
            return "ok";
        }, sleeper);
        assertTrue(sleeper.delays.isEmpty());
    }

    @Test
    void sleeperFailurePropagatesImmediately() {
        // sleeper 抛异常（模拟等待被中断）时应立刻终止重试
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(3, 100, () -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("fail");
                }, delay -> { throw new IllegalStateException("interrupted"); }));
        assertEquals("interrupted", thrown.getMessage());
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> RetryUtils.execute(0, 100, () -> "x"));
        assertThrows(IllegalArgumentException.class, () -> RetryUtils.execute(1, -1, () -> "x"));
        assertThrows(NullPointerException.class, () -> RetryUtils.execute(1, 100, null));
    }

    @Test
    void sameExceptionInstanceRethrown() {
        RecordingSleeper sleeper = new RecordingSleeper();
        IllegalStateException cause = new IllegalStateException("same");
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(2, 10, () -> {
                    calls.incrementAndGet();
                    throw cause;
                }, sleeper));
        assertSame(cause, thrown);
    }

    @Test
    void interruptDuringBackoffAbortsImmediately() {
        // 默认 sleeper：预置中断标记使 sleep 立即失败 → 不重试、恢复中断标记
        Thread.currentThread().interrupt();
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(3, 50, () -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("fail");
                }));
        assertEquals("Retry interrupted", thrown.getMessage());
        assertEquals(1, calls.get(), "中断后不应继续重试");
        assertTrue(Thread.interrupted(), "中断标记应被恢复并消费");
    }

    @Test
    void executeCheckedRetriesOnCheckedException() throws Exception {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        String result = RetryUtils.execute(4, 10, () -> {
            if (calls.incrementAndGet() < 3) {
                throw new java.io.IOException("checked " + calls.get());
            }
            return "ok";
        }, sleeper);
        assertEquals("ok", result);
        assertEquals(3, calls.get());
        assertEquals(java.util.Arrays.asList(10L, 20L), sleeper.delays);
    }

    @Test
    void executeCheckedThrowsLastCheckedException() {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        java.io.IOException thrown = assertThrows(java.io.IOException.class,
                () -> RetryUtils.execute(2, 10, () -> {
                    throw new java.io.IOException("io " + calls.incrementAndGet());
                }, sleeper));
        assertEquals("io 2", thrown.getMessage());
    }

    @Test
    void executeCheckedAbortsOnInterruptFromAction() {
        // 动作抛 InterruptedException 应终止而非重试
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        java.lang.InterruptedException thrown = assertThrows(java.lang.InterruptedException.class,
                () -> RetryUtils.execute(5, 10, () -> {
                    calls.incrementAndGet();
                    throw new java.lang.InterruptedException("stop");
                }, sleeper));
        assertEquals("stop", thrown.getMessage());
        assertEquals(1, calls.get());
        assertTrue(sleeper.delays.isEmpty());
    }

    @Test
    void executeCheckedRejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> RetryUtils.executeChecked(0, 100, () -> "x"));
        assertThrows(IllegalArgumentException.class, () -> RetryUtils.executeChecked(1, -1, () -> "x"));
        assertThrows(NullPointerException.class, () -> RetryUtils.executeChecked(1, 100, null));
    }

    @Test
    void publicSupplierVariantNeverLeaksCheckedException() {
        // Supplier 变体内部不应把受检异常抛到调用方
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> RetryUtils.execute(2, 10, () -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("runtime");
                }, sleeper));
        assertEquals("runtime", thrown.getMessage());
    }

    @Test
    void defaultSleeperBacksOffWhenActionRecovers() {
        // 默认 sleeper 的正常 sleep 路径（区别于中断路径）
        long start = System.nanoTime();
        AtomicInteger calls = new AtomicInteger();
        String result = RetryUtils.execute(3, 10, () -> {
            if (calls.incrementAndGet() < 3) {
                throw new IllegalStateException("fail");
            }
            return "recovered";
        });
        assertEquals("recovered", result);
        assertEquals(3, calls.get());
        long elapsedMs = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        // 指数退避 10ms + 20ms = 30ms
        assertTrue(elapsedMs >= 25, "退避未生效, elapsed=" + elapsedMs + "ms");
    }
}

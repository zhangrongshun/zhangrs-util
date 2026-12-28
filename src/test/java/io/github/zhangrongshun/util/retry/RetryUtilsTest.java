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
    void succeedsOnFirstAttemptWithoutDelay() {
        RecordingSleeper sleeper = new RecordingSleeper();
        AtomicInteger calls = new AtomicInteger();
        String result = RetryUtils.execute(3, 100, () -> "ok" + calls.incrementAndGet(), sleeper);
        assertEquals("ok1", result);
        assertEquals(1, calls.get());
        assertTrue(sleeper.delays.isEmpty());
    }

    @Test
    void retriesUntilSuccess() {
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
    void zeroDelayRetriesWithoutBackoff() {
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
}

package io.github.zhangrongshun.util.resilience;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CircuitBreakerTest {

    private static final Duration TEN_SECONDS = Duration.ofSeconds(10);

    private static AtomicLong clock = new AtomicLong();

    private static CircuitBreaker newBreaker(int threshold, AtomicLong c) {
        return CircuitBreaker.builder()
                .failureThreshold(threshold)
                .openDuration(TEN_SECONDS)
                .clock(c::get)
                .build();
    }

    private static CircuitBreaker.Builder breakerBuilder() {
        clock = new AtomicLong();
        return CircuitBreaker.builder()
                .failureThreshold(2)
                .openDuration(TEN_SECONDS)
                .clock(clock::get);
    }

    @Test
    void closedAllowsRequestsAndStaysClosedOnSuccess() {
        CircuitBreaker cb = breakerBuilder().build();
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertTrue(cb.allowRequest());
        cb.onSuccess();
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }

    @Test
    void opensAfterConsecutiveFailures() {
        CircuitBreaker cb = breakerBuilder().build();
        cb.onFailure(new RuntimeException("1"));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        cb.onFailure(new RuntimeException("2"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        assertFalse(cb.allowRequest());
        // OPEN 下 onSuccess 不改变状态
        cb.onSuccess();
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
    }

    @Test
    void failureBelowThresholdKeepsClosed() {
        CircuitBreaker cb = breakerBuilder().failureThreshold(5).build();
        for (int i = 0; i < 4; i++) {
            cb.onFailure(new RuntimeException("x"));
        }
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertTrue(cb.allowRequest());
    }

    @Test
    void successResetsConsecutiveFailures() {
        CircuitBreaker cb = breakerBuilder().build();
        cb.onFailure(new RuntimeException("1"));
        cb.onSuccess(); // 复位
        cb.onFailure(new RuntimeException("2")); // 仅第 1 次，未达阈值 2
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }

    @Test
    void opensAfterOpenDurationAndRecoversOnSuccess() {
        CircuitBreaker cb = breakerBuilder().build();
        cb.onFailure(new RuntimeException("1"));
        cb.onFailure(new RuntimeException("2"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        // 未到熔断时长：仍拒绝
        clock.addAndGet(TEN_SECONDS.toNanos() - 1);
        assertFalse(cb.allowRequest());
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        // 达到熔断时长：转为 HALF_OPEN 并放行试探
        clock.addAndGet(1);
        assertTrue(cb.allowRequest());
        assertEquals(CircuitBreaker.State.HALF_OPEN, cb.getState());

        // 试探成功：复位为 CLOSED
        cb.onSuccess();
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertTrue(cb.allowRequest());
    }

    @Test
    void halfOpenFailureReopensAndRetimes() {
        CircuitBreaker cb = breakerBuilder().build();
        cb.onFailure(new RuntimeException("1"));
        cb.onFailure(new RuntimeException("2"));
        clock.addAndGet(TEN_SECONDS.toNanos());
        assertTrue(cb.allowRequest());
        assertEquals(CircuitBreaker.State.HALF_OPEN, cb.getState());

        // 试探失败：重新 OPEN 并重新计时
        cb.onFailure(new RuntimeException("reopen"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        assertFalse(cb.allowRequest());

        // 重新计时未满：仍拒绝
        clock.addAndGet(TEN_SECONDS.toNanos() - 1);
        assertFalse(cb.allowRequest());
    }

    @Test
    void executeReturnsResultAndRecordsSuccess() throws Exception {
        CircuitBreaker cb = breakerBuilder().build();
        assertEquals(42, cb.execute(() -> 42));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }

    @Test
    void executeRejectsWhenOpen() {
        CircuitBreaker cb = breakerBuilder().build();
        cb.onFailure(new RuntimeException("1"));
        cb.onFailure(new RuntimeException("2"));
        assertThrows(CircuitBreaker.CircuitOpenException.class, () -> cb.execute(() -> 1));
    }

    @Test
    void executeRethrowsRuntimeException() {
        CircuitBreaker cb = breakerBuilder().build();
        RuntimeException expected = new IllegalStateException("boom");
        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> cb.execute((Callable<Object>) () -> {
                    throw expected;
                }));
        assertSame(expected, thrown);
    }

    @Test
    void executeWrapsCheckedException() {
        CircuitBreaker cb = breakerBuilder().build();
        CircuitBreaker.CircuitBreakerException thrown = assertThrows(
                CircuitBreaker.CircuitBreakerException.class,
                () -> cb.execute(() -> {
                    throw new java.io.IOException("io");
                }));
        assertNotNull(thrown.getCause());
        assertTrue(thrown.getCause() instanceof java.io.IOException);
    }

    @Test
    void builderValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> CircuitBreaker.builder().failureThreshold(0));
        assertThrows(NullPointerException.class,
                () -> CircuitBreaker.builder().openDuration(null));
        assertThrows(NullPointerException.class,
                () -> CircuitBreaker.builder().clock(null));
        assertThrows(NullPointerException.class,
                () -> newBreaker(3, new AtomicLong()).onFailure(null));
        assertThrows(NullPointerException.class,
                () -> newBreaker(3, new AtomicLong()).execute(null));
    }

    @Test
    void executeRecordsFailureOnCheckedException() {
        CircuitBreaker cb = breakerBuilder().build();
        assertThrows(CircuitBreaker.CircuitBreakerException.class,
                () -> cb.execute(() -> {
                    throw new java.io.IOException("io");
                }));
        // 第一次失败未达阈值 2
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }
}

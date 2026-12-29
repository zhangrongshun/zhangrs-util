package io.github.zhangrongshun.util.resilience;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 熔断冒烟测试：验证 resilience4j-core 依赖在类路径上可用，且 CLOSED → OPEN → HALF_OPEN → CLOSED
 * 三态迁移与熔断拒绝行为符合预期。Resilience4j 是第三方依赖，不属于本项目代码，不参与 JaCoCo 插桩。
 *
 * <p>配置取滑动窗口 3、最小调用数 3、失败率阈值 50%：仅 3 次失败时窗口内失败率 100%，
 * 恰好在第 3 次失败后跳闸，便于确定性断言。</p>
 */
class Resilience4jCircuitBreakerTest {

    @Test
    void tripsOpenAndRejectsWhenFailureRateExceeded() {
        CircuitBreaker breaker = newBreaker(Duration.ofMillis(200));
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());

        // 3 次连续失败，每次都放行执行（前 2 次未达最小调用数不评估，第 3 次失败率 100% ≥ 50% → OPEN）
        for (int i = 0; i < 3; i++) {
            assertThrows(RuntimeException.class,
                    () -> breaker.executeSupplier(() -> {
                        throw new RuntimeException("boom");
                    }));
        }
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());

        // 熔断中直接拒绝，不再执行动作
        assertThrows(CallNotPermittedException.class, () -> breaker.executeSupplier(() -> "x"));
    }

    @Test
    void recoversToClosedAfterWaitDurationInOpenState() throws InterruptedException {
        // 短熔断时长，验证 OPEN → HALF_OPEN → CLOSED 恢复路径
        CircuitBreaker breaker = newBreaker(Duration.ofMillis(50));
        for (int i = 0; i < 3; i++) {
            assertThrows(RuntimeException.class,
                    () -> breaker.executeSupplier(() -> {
                        throw new RuntimeException("boom");
                    }));
        }
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());

        Thread.sleep(200); // 远超 waitDurationInOpenState
        // HALF_OPEN 试探成功 → 复位 CLOSED
        assertEquals("ok", breaker.executeSupplier(() -> "ok"));
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    }

    private static CircuitBreaker newBreaker(Duration waitDurationInOpenState) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(3)
                .minimumNumberOfCalls(3)
                .failureRateThreshold(50f)
                .waitDurationInOpenState(waitDurationInOpenState)
                // 半开状态只放行 1 个试探调用：单次成功即判定关闭，便于确定性断言
                .permittedNumberOfCallsInHalfOpenState(1)
                .build();
        return CircuitBreakerRegistry.of(config).circuitBreaker("smoke-" + waitDurationInOpenState.toMillis());
    }
}

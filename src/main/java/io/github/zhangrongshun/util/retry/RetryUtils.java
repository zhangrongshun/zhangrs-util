package io.github.zhangrongshun.util.retry;

import java.util.Objects;
import java.util.function.LongConsumer;
import java.util.function.Supplier;
import java.util.concurrent.TimeUnit;

/**
 * 重试工具：失败后按指数退避（exponential backoff）重试执行。
 *
 * <p>第 n 次失败后的等待时间为 {@code initialDelayMillis * 2^(n-1)}，例如 initialDelay=100 时
 * 重试间隔为 100ms、200ms、400ms…。等待期间线程被中断时恢复中断标记并直接抛出最后一次失败的原因。</p>
 */
public final class RetryUtils {

    private RetryUtils() {
    }

    /**
     * 重试执行动作，失败（抛出 RuntimeException）时按指数退避重试。
     *
     * @param <T>                动作返回值类型
     * @param maxAttempts         最大尝试次数（含首次），必须 ≥ 1
     * @param initialDelayMillis  首次重试前等待的毫秒数，后续逐次翻倍；0 表示不等待
     * @param action              要执行的动作
     * @return 动作成功时的返回值
     * @throws IllegalArgumentException 参数非法时抛出
     * @throws RuntimeException     全部尝试失败时抛出最后一次的异常
     */
    public static <T> T execute(int maxAttempts, long initialDelayMillis, Supplier<T> action) {
        return execute(maxAttempts, initialDelayMillis, action, millis -> {
            try {
                TimeUnit.MILLISECONDS.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Retry interrupted", e);
            }
        });
    }

    /**
     * 可注入等待策略的重试执行（便于测试）。
     *
     * @param sleeper 接收每次退避的毫秒数；抛出异常视为等待失败
     */
    static <T> T execute(int maxAttempts, long initialDelayMillis, Supplier<T> action, LongConsumer sleeper) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1: " + maxAttempts);
        }
        if (initialDelayMillis < 0) {
            throw new IllegalArgumentException("initialDelayMillis must be >= 0: " + initialDelayMillis);
        }
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(sleeper, "sleeper");

        RuntimeException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (RuntimeException e) {
                last = e;
                if (attempt < maxAttempts && initialDelayMillis > 0) {
                    sleeper.accept(initialDelayMillis << (attempt - 1));
                }
            }
        }
        throw last;
    }
}

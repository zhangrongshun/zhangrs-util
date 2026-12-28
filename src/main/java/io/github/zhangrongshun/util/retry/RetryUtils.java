package io.github.zhangrongshun.util.retry;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

/**
 * 重试工具：失败后按指数退避（exponential backoff）重试执行。
 *
 * <p>第 n 次失败后的等待时间为 {@code initialDelayMillis * 2^(n-1)}，例如 initialDelay=100 时
 * 重试间隔为 100ms、200ms、400ms…。</p>
 *
 * <p><b>中断语义</b>：等待期间线程被中断时，恢复中断标记并<b>立即终止重试</b>，抛出
 * {@code IllegalStateException("Retry interrupted", InterruptedException)}，不会当作普通失败继续重试。
 * 同理，动作自身抛出 {@link InterruptedException}（仅 {@link #executeChecked} 路径）也会立即终止。
 * 全部尝试失败时抛出<b>最后一次</b>失败的异常（同一实例）。</p>
 */
public final class RetryUtils {

    private RetryUtils() {
    }

    /**
     * 重试执行动作，失败（抛出 {@link RuntimeException}）时按指数退避重试。
     *
     * @param <T>                动作返回值类型
     * @param maxAttempts         最大尝试次数（含首次），必须 ≥ 1
     * @param initialDelayMillis  首次重试前等待的毫秒数，后续逐次翻倍；0 表示不等待
     * @param action              要执行的动作（不应抛出受检异常）
     * @return 动作成功时的返回值
     * @throws IllegalArgumentException 参数非法时抛出
     * @throws RuntimeException     全部尝试失败时抛出最后一次的异常；等待被中断时抛出中断异常
     */
    public static <T> T execute(int maxAttempts, long initialDelayMillis, Supplier<T> action) {
        try {
            return execute(maxAttempts, initialDelayMillis, action::get, defaultSleeper());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            // Supplier 契约上不抛受检异常，此处不可达
            throw new IllegalStateException("Unexpected checked exception from Supplier", e);
        }
    }

    /**
     * 重试执行可抛出<b>受检异常</b>的动作（{@link #execute(int, long, Supplier)} 的补集：
     * 后者只处理 {@link RuntimeException}）。
     *
     * <p>动作抛出的任何 {@link Exception} 都视为失败并重试（{@link InterruptedException} 除外，
     * 后者立即终止）。</p>
     *
     * @param <T>                动作返回值类型
     * @param maxAttempts        最大尝试次数（含首次），必须 ≥ 1
     * @param initialDelayMillis 首次重试前等待的毫秒数，后续逐次翻倍；0 表示不等待
     * @param action             要执行的动作
     * @return 动作成功时的返回值
     * @throws IllegalArgumentException 参数非法时抛出
     * @throws Exception            全部尝试失败时抛出最后一次的异常；等待被中断时抛出中断异常
     */
    public static <T> T executeChecked(int maxAttempts, long initialDelayMillis, Callable<T> action)
            throws Exception {
        return execute(maxAttempts, initialDelayMillis, action::call, defaultSleeper());
    }

    /**
     * 可注入等待策略的重试执行（便于测试，包级可见）。
     *
     * @param sleeper 接收每次退避的毫秒数；<b>其抛出的异常会立即终止重试并向上抛出</b>
     *                （与默认 sleeper 的中断行为一致）
     */
    static <T> T execute(int maxAttempts, long initialDelayMillis, ThrowingSupplier<T> action,
                         LongConsumer sleeper) throws Exception {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1: " + maxAttempts);
        }
        if (initialDelayMillis < 0) {
            throw new IllegalArgumentException("initialDelayMillis must be >= 0: " + initialDelayMillis);
        }
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(sleeper, "sleeper");

        Exception last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (InterruptedException e) {
                // 动作自身被中断：立即终止，不作为可重试失败
                Thread.currentThread().interrupt();
                throw e;
            } catch (Exception e) {
                last = e;
                if (attempt < maxAttempts && initialDelayMillis > 0) {
                    // sleeper 抛出的异常（如等待被中断）从这里冒泡，立即终止重试
                    sleeper.accept(initialDelayMillis << (attempt - 1));
                }
            }
        }
        throw last;
    }

    private static LongConsumer defaultSleeper() {
        return millis -> {
            try {
                TimeUnit.MILLISECONDS.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Retry interrupted", e);
            }
        };
    }

    /**
     * 可抛出受检异常的动作（包级可见，供测试 seam 使用）。
     */
    @FunctionalInterface
    interface ThrowingSupplier<T> {
        T get() throws Exception;
    }

}

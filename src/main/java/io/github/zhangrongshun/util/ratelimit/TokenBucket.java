package io.github.zhangrongshun.util.ratelimit;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * 简单令牌桶实现：按固定速率补充令牌，桶容量限制突发量。
 *
 * <p>补充速率为 long 个令牌/秒，亚令牌精度以时间累积方式保留：流逝时间不足以补充 1 个令牌时，
 * 该时间不会丢失，会累积到跨过补充边界后一次性补充。</p>
 *
 * <p>线程安全（方法级 synchronized），设计面向低竞争场景（如包装单个流的读写限速）；
 * 高并发高吞吐场景请改用 Guava RateLimiter 等实现。</p>
 *
 * <p>注意：{@link #tryAcquire(long)} 是全有或全无语义，请求量超过桶容量时永远失败；
 * {@link #acquire(long)} 支持任意请求量，超过桶容量时按桶容量分批等待补足。</p>
 */
public class TokenBucket {

    private static final long NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);

    private final long capacity;
    private final long tokensPerSecond;
    private final LongSupplier nanoTime;

    private long availableTokens;
    private long lastRefillNanos;

    /**
     * 构造令牌桶（初始令牌数为满容量）。
     *
     * @param capacity        桶容量（可突发的最大令牌数），必须为正
     * @param tokensPerSecond 补充速率（令牌/秒），必须为正
     */
    public TokenBucket(long capacity, long tokensPerSecond) {
        this(capacity, tokensPerSecond, System::nanoTime);
    }

    TokenBucket(long capacity, long tokensPerSecond, LongSupplier nanoTime) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        if (tokensPerSecond <= 0) {
            throw new IllegalArgumentException("tokensPerSecond must be positive: " + tokensPerSecond);
        }
        Objects.requireNonNull(nanoTime, "nanoTime");
        this.capacity = capacity;
        this.tokensPerSecond = tokensPerSecond;
        this.nanoTime = nanoTime;
        this.availableTokens = capacity;
        this.lastRefillNanos = nanoTime.getAsLong();
    }

    /**
     * 阻塞获取 tokens 个令牌：桶内不足时在调用线程上 sleep 等待补充，直到全部取得。
     *
     * @param tokens 令牌数量
     * @throws InterruptedException 等待被中断时抛出
     * @throws IllegalArgumentException tokens 为负时抛出
     */
    public void acquire(long tokens) throws InterruptedException {
        if (tokens < 0) {
            throw new IllegalArgumentException("tokens must not be negative: " + tokens);
        }
        long remaining = tokens;
        while (remaining > 0) {
            remaining -= takeUpTo(remaining);
            if (remaining <= 0) {
                return;
            }
            // 只等待"当前最缺的一批"（不超过桶容量）的时间，避免对超容量请求重复长等待
            long chunk = Math.min(remaining, capacity);
            TimeUnit.NANOSECONDS.sleep(nanosForTokens(chunk));
        }
    }

    /**
     * 非阻塞获取：桶内足够则取走全部 tokens 并返回 true；不足则不取任何令牌返回 false。
     *
     * @param tokens 令牌数量
     * @return 成功获取返回 true
     * @throws IllegalArgumentException tokens 为负时抛出
     */
    public synchronized boolean tryAcquire(long tokens) {
        if (tokens < 0) {
            throw new IllegalArgumentException("tokens must not be negative: " + tokens);
        }
        if (tokens == 0) {
            return true;
        }
        refill();
        if (tokens <= availableTokens) {
            availableTokens -= tokens;
            return true;
        }
        return false;
    }

    /**
     * 当前可用令牌数（先按流逝时间补充再读取）。
     *
     * @return 可用令牌数
     */
    public synchronized long available() {
        refill();
        return availableTokens;
    }

    /**
     * 桶容量。
     *
     * @return 桶容量
     */
    public long getCapacity() {
        return capacity;
    }

    /**
     * 补充速率（令牌/秒）。
     *
     * @return 补充速率
     */
    public long getTokensPerSecond() {
        return tokensPerSecond;
    }

    /**
     * 持锁：补充后取走至多 max 个令牌，返回实际取走数量。
     */
    private synchronized long takeUpTo(long max) {
        refill();
        long taken = Math.min(max, availableTokens);
        availableTokens -= taken;
        return taken;
    }

    /**
     * 按流逝时间补充令牌。elapsed * tokensPerSecond 可能溢出的场景（超长空闲）直接补满到容量。
     */
    private void refill() {
        long now = nanoTime.getAsLong();
        long elapsed = now - lastRefillNanos;
        if (elapsed <= 0) {
            return;
        }
        long refillAmount = refillAmountFor(elapsed);
        if (refillAmount <= 0) {
            // 不足 1 个令牌：保留流逝时间，等累积跨过补充边界再补
            return;
        }
        lastRefillNanos = now;
        availableTokens = Math.min(capacity, availableTokens + refillAmount);
    }

    private long refillAmountFor(long elapsed) {
        if (tokensPerSecond > Long.MAX_VALUE / elapsed) {
            return capacity;
        }
        return elapsed * tokensPerSecond / NANOS_PER_SECOND;
    }

    /**
     * deficit 个令牌按当前速率需要等待的纳秒数（防溢出饱和）。
     */
    private long nanosForTokens(long deficit) {
        if (deficit > Long.MAX_VALUE / NANOS_PER_SECOND) {
            return Long.MAX_VALUE;
        }
        return deficit * NANOS_PER_SECOND / tokensPerSecond;
    }
}

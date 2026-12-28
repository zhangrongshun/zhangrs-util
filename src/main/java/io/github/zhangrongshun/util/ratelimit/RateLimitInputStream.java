package io.github.zhangrongshun.util.ratelimit;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * 限速 InputStream 包装类：通过控制读取数据的速度限制输入流的传输速率（令牌桶算法）。
 *
 * <p>语义约定：</p>
 * <ul>
 *     <li>令牌桶容量为 1 秒的配额，空闲后允许最多 1 秒配额的突发读取；</li>
 *     <li>每次 read 先为至少 1 个字节支付令牌，再读取「当前可支付」数量的字节，
 *         因此限速粒度与读取缓冲区大小无关；</li>
 *     <li>skip 对实际跳过的字节数事后支付令牌（跳过多少付多少，不为未跳过的部分付费）；</li>
 *     <li>mark/reset 的重读不再计费（{@link FilterInputStream} 默认行为）；</li>
 *     <li>底层流 EOF 时已支付的最后 1 个令牌不退款。</li>
 * </ul>
 *
 * <p>单线程消费设计；多线程读同一实例共享同一个令牌桶（外部同步仍由调用方负责）。</p>
 */
public class RateLimitInputStream extends FilterInputStream {

    private final TokenBucket bucket;
    private long bytesRead;

    /**
     * 构造限速输入流（令牌桶容量为 1 秒配额）。
     *
     * @param in               被包装的输入流
     * @param maxBytesPerSecond 每秒最大字节数，必须为正
     */
    public RateLimitInputStream(InputStream in, long maxBytesPerSecond) {
        super(Objects.requireNonNull(in, "in"));
        if (maxBytesPerSecond <= 0) {
            throw new IllegalArgumentException("Max bytes per second must be positive");
        }
        // 桶容量 = 1 秒配额
        this.bucket = new TokenBucket(maxBytesPerSecond, maxBytesPerSecond);
    }

    @Override
    public int read() throws IOException {
        acquire(1);
        int b = in.read();
        if (b >= 0) {
            bytesRead++;
        }
        return b;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        if (len <= 0) {
            // 0 / 负数 / 越界按 InputStream 契约交由底层流处理
            return in.read(b, off, len);
        }
        acquire(1);
        long budget = 1L + bucket.available();
        int toRead = (int) Math.min(len, budget);
        int n = in.read(b, off, toRead);
        if (n > 0) {
            acquire(n - 1);
            bytesRead += n;
        }
        return n;
    }

    @Override
    public long skip(long n) throws IOException {
        long skipped = in.skip(n);
        if (skipped > 0) {
            acquire(skipped);
            bytesRead += skipped;
        }
        return skipped;
    }

    private void acquire(long tokens) throws IOException {
        try {
            bucket.acquire(tokens);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Rate limit interrupted", e);
        }
    }

    /**
     * 每秒最大字节数限制。
     *
     * @return 每秒最大字节数
     */
    public long getMaxBytesPerSecond() {
        return bucket.getTokensPerSecond();
    }

    /**
     * 已读取的总字节数（含 skip 的字节数）。
     *
     * @return 已读取字节数
     */
    public long getBytesRead() {
        return bytesRead;
    }

}

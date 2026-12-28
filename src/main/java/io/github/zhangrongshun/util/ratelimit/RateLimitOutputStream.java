package io.github.zhangrongshun.util.ratelimit;

import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

/**
 * 限速 OutputStream 包装类：通过控制写入数据的速度限制输出流的传输速率（令牌桶算法）。
 *
 * <p>令牌桶容量为 1 秒的配额：启动与空闲后允许最多 1 秒配额的突发写入，之后按
 * maxBytesPerSecond 的速率持续供令牌；令牌不足时在写入线程上 sleep 等待。</p>
 *
 * <p>非线程安全：多线程写同一实例需外部同步。</p>
 */
public class RateLimitOutputStream extends OutputStream {

    private static final long NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);

    private final OutputStream delegate;
    private final long maxBytesPerSecond;

    /** 桶内当前可用令牌（字节数）。 */
    private long availableBytes;
    private long lastRefillNanos = System.nanoTime();
    /** 累计写入总字节数（统计用，不参与限速计算）。 */
    private long bytesWritten;

    /**
     * @param delegate          被包装的输出流
     * @param maxBytesPerSecond 每秒最大字节数，必须为正
     */
    public RateLimitOutputStream(OutputStream delegate, long maxBytesPerSecond) {
        if (delegate == null) {
            throw new IllegalArgumentException("OutputStream cannot be null");
        }
        if (maxBytesPerSecond <= 0) {
            throw new IllegalArgumentException("Max bytes per second must be positive");
        }
        this.delegate = delegate;
        this.maxBytesPerSecond = maxBytesPerSecond;
        this.availableBytes = maxBytesPerSecond;
    }

    @Override
    public void write(int b) throws IOException {
        acquire(1);
        delegate.write(b);
        bytesWritten++;
    }

    @Override
    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        acquire(len);
        delegate.write(b, off, len);
        bytesWritten += len;
    }

    @Override
    public void flush() throws IOException {
        delegate.flush();
    }

    @Override
    public void close() throws IOException {
        delegate.close();
    }

    /**
     * 获取（等待）指定字节数的令牌。
     *
     * @throws IOException 等待被中断时抛出（同时恢复线程中断标记）
     */
    private void acquire(int bytesToWrite) throws IOException {
        if (bytesToWrite <= 0) {
            return;
        }
        while (true) {
            refill(System.nanoTime());
            if (availableBytes >= bytesToWrite) {
                availableBytes -= bytesToWrite;
                return;
            }
            long deficitBytes = bytesToWrite - availableBytes;
            try {
                TimeUnit.NANOSECONDS.sleep(nanosForBytes(deficitBytes));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Rate limit interrupted", e);
            }
        }
    }

    /**
     * 按流逝时间补充令牌，桶容量上限为 1 秒配额。
     */
    private void refill(long now) {
        long elapsed = now - lastRefillNanos;
        if (elapsed <= 0) {
            return;
        }
        if (elapsed >= NANOS_PER_SECOND || maxBytesPerSecond > Long.MAX_VALUE / elapsed) {
            // 空闲超过 1 秒（或乘法将溢出）：桶直接补满
            availableBytes = maxBytesPerSecond;
        } else {
            long refill = elapsed * maxBytesPerSecond / NANOS_PER_SECOND;
            if (refill > 0) {
                availableBytes = Math.min(maxBytesPerSecond, availableBytes + refill);
            }
        }
        lastRefillNanos = now;
    }

    /**
     * deficit 字节按当前速率需要等待的纳秒数（防溢出饱和）。
     */
    private long nanosForBytes(long deficitBytes) {
        if (deficitBytes > Long.MAX_VALUE / NANOS_PER_SECOND) {
            return Long.MAX_VALUE;
        }
        return deficitBytes * NANOS_PER_SECOND / maxBytesPerSecond;
    }

    /**
     * 每秒最大字节数限制。
     */
    public long getMaxBytesPerSecond() {
        return maxBytesPerSecond;
    }

    /**
     * 已写入的总字节数。
     */
    public long getBytesWritten() {
        return bytesWritten;
    }

}

package io.github.zhangrongshun.util.ratelimit;

import java.io.IOException;
import java.io.OutputStream;

/**
 * 限速 OutputStream 包装类：通过控制写入数据的速度限制输出流的传输速率（令牌桶算法）。
 *
 * <p>令牌桶容量为 1 秒的配额：启动与空闲后允许最多 1 秒配额的突发写入，之后按
 * maxBytesPerSecond 的速率持续供令牌；令牌不足时在写入线程上 sleep 等待。</p>
 *
 * <p>非线程安全：多线程写同一实例需外部同步。</p>
 */
public class RateLimitOutputStream extends OutputStream {

    private final OutputStream delegate;
    private final TokenBucket bucket;
    private long bytesWritten;

    /**
     * 构造限速输出流（令牌桶容量为 1 秒配额）。
     *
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
        // 桶容量 = 1 秒配额
        this.bucket = new TokenBucket(maxBytesPerSecond, maxBytesPerSecond);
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
     * 已写入的总字节数。
     *
     * @return 已写字节数
     */
    public long getBytesWritten() {
        return bytesWritten;
    }

}

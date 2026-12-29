package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * bzip2 压缩/解压工具（基于 commons-compress，内建支持，无额外依赖）。
 *
 * <p>与 {@link GzipUtils} 同构：内存/流/文件三种入口；压缩块大小 1~9（100KB~900KB，默认 9）；
 * 流式不关闭调用方流（压缩后 {@code finish()} 写出尾块）；文件入口 IO 错误包装为
 * {@link UncheckedIOException}。</p>
 */
public final class Bzip2Utils {

    /** 默认压缩块大小（9 = 900KB 块）。 */
    public static final int DEFAULT_BLOCK_SIZE = 9;

    private static final int BUFFER_SIZE = 8192;

    private Bzip2Utils() {
    }

    /**
     * 压缩字节数组（默认块大小）。
     *
     * @param data 原始字节，非空
     * @return bzip2 压缩字节
     * @throws IOException 压缩失败时抛出
     */
    public static byte[] compress(byte[] data) throws IOException {
        return compress(data, DEFAULT_BLOCK_SIZE);
    }

    /**
     * 压缩字节数组，指定块大小。
     *
     * @param data      原始字节，非空
     * @param blockSize 块大小 1~9（100KB~900KB）
     * @return bzip2 压缩字节
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 块大小非法时抛出
     */
    public static byte[] compress(byte[] data, int blockSize) throws IOException {
        Objects.requireNonNull(data, "data");
        requireBlockSize(blockSize);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        compress(new ByteArrayInputStream(data), out, blockSize);
        return out.toByteArray();
    }

    /**
     * 解压 bzip2 字节。
     *
     * @param data bzip2 压缩字节，非空
     * @return 原始字节
     * @throws IOException 解压失败时抛出
     */
    public static byte[] decompress(byte[] data) throws IOException {
        Objects.requireNonNull(data, "data");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        decompress(new ByteArrayInputStream(data), out);
        return out.toByteArray();
    }

    /**
     * 流式压缩（默认块大小），不关闭调用方流。
     *
     * @param in  原始输入流，非空
     * @param out 压缩输出流，非空
     * @throws IOException 压缩失败时抛出
     */
    public static void compress(InputStream in, OutputStream out) throws IOException {
        compress(in, out, DEFAULT_BLOCK_SIZE);
    }

    /**
     * 流式压缩，指定块大小，不关闭调用方流。
     *
     * @param in        原始输入流，非空
     * @param out       压缩输出流，非空
     * @param blockSize 块大小 1~9（100KB~900KB）
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 块大小非法时抛出
     */
    public static void compress(InputStream in, OutputStream out, int blockSize) throws IOException {
        requireBlockSize(blockSize);
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        BZip2CompressorOutputStream bzip = new BZip2CompressorOutputStream(out, blockSize);
        try {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                bzip.write(buffer, 0, read);
            }
        } finally {
            bzip.finish();
        }
    }

    /**
     * 流式解压，不关闭调用方流。
     *
     * @param in  bzip2 输入流，非空
     * @param out 解压输出流，非空
     * @throws IOException 解压失败时抛出
     */
    public static void decompress(InputStream in, OutputStream out) throws IOException {
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        BZip2CompressorInputStream bzip = new BZip2CompressorInputStream(new BufferedInputStream(in));
        byte[] buffer = new byte[BUFFER_SIZE];
        int read;
        while ((read = bzip.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    /**
     * 压缩文件到另一个文件。
     *
     * @param input  源文件，非空
     * @param output 目标 bzip2 文件，非空（已存在则覆盖）
     * @throws UncheckedIOException 压缩过程中发生 IO 错误
     */
    public static void compress(File input, File output) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        try (InputStream in = new BufferedInputStream(new FileInputStream(input));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(output))) {
            compress(in, out, DEFAULT_BLOCK_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("bzip2 compress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 解压 bzip2 文件到另一个文件。
     *
     * @param input  源 bzip2 文件，非空
     * @param output 目标文件，非空（已存在则覆盖）
     * @throws UncheckedIOException 解压过程中发生 IO 错误
     */
    public static void decompress(File input, File output) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        try (InputStream in = new BufferedInputStream(new FileInputStream(input));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(output))) {
            decompress(in, out);
        } catch (IOException e) {
            throw new UncheckedIOException("bzip2 decompress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 读取并解压整个 bzip2 文件为字节数组。
     *
     * @param input 源 bzip2 文件，非空
     * @return 解压后的原始字节
     * @throws UncheckedIOException 解压过程中发生 IO 错误
     */
    public static byte[] decompressToBytes(File input) {
        Objects.requireNonNull(input, "input");
        try (InputStream in = new BufferedInputStream(new FileInputStream(input))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            decompress(in, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("bzip2 decompress failed: " + input, e);
        }
    }

    private static void requireBlockSize(int blockSize) {
        if (blockSize < 1 || blockSize > 9) {
            throw new IllegalArgumentException("bzip2 block size must be 1..9, got " + blockSize);
        }
    }
}

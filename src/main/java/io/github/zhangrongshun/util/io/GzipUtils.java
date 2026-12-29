package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipParameters;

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
 * gzip 压缩/解压工具（基于 commons-compress）。
 *
 * <p>三种入口：</p>
 * <ul>
 *   <li>内存：{@link #compress(byte[])} / {@link #decompress(byte[])}。</li>
 *   <li>流：{@link #compress(InputStream, OutputStream, int)} / {@link #decompress(InputStream, OutputStream)}，
 *       不关闭调用方流（调用方负责）；压缩完成后调用 {@code finish()} 写出 gzip 尾块。</li>
 *   <li>文件：{@link #compress(File, File)} / {@link #decompress(File, File)} / {@link #decompressToBytes(File)}，
 *       IO 错误包装为 {@link UncheckedIOException}（与 {@link TarUtils} 一致）。</li>
 * </ul>
 *
 * <p>解压兼容串联 gzip 成员（{@code gzip -c a b > out.gz} 等多段拼接），解压后原始字节与压缩前一致。</p>
 */
public final class GzipUtils {

    /** 默认压缩级别（gzip 默认）。 */
    public static final int DEFAULT_LEVEL = 6;

    private static final int BUFFER_SIZE = 8192;

    private GzipUtils() {
    }

    /**
     * 压缩字节数组（默认压缩级别）。
     *
     * @param data 原始字节，非空
     * @return gzip 压缩字节
     * @throws IOException 压缩失败时抛出
     */
    public static byte[] compress(byte[] data) throws IOException {
        return compress(data, DEFAULT_LEVEL);
    }

    /**
     * 压缩字节数组，指定压缩级别。
     *
     * @param data  原始字节，非空
     * @param level 压缩级别：-1（默认）~ 9（最大）；0 表示不压缩
     * @return gzip 压缩字节
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 级别非法时抛出
     */
    public static byte[] compress(byte[] data, int level) throws IOException {
        Objects.requireNonNull(data, "data");
        requireLevel(level);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        compress(new ByteArrayInputStream(data), out, level);
        return out.toByteArray();
    }

    /**
     * 压缩字节数组，并在 gzip 头中写入原始文件名（便于解压时恢复）。
     *
     * @param data     原始字节，非空
     * @param fileName 原始文件名，非空
     * @return gzip 压缩字节（含文件名头）
     * @throws IOException 压缩失败时抛出
     */
    public static byte[] compress(byte[] data, String fileName) throws IOException {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(fileName, "fileName");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        GzipParameters parameters = new GzipParameters();
        parameters.setCompressionLevel(DEFAULT_LEVEL);
        parameters.setFileName(fileName);
        compress(new ByteArrayInputStream(data), out, parameters);
        return out.toByteArray();
    }

    /**
     * 解压 gzip 字节。
     *
     * @param data gzip 压缩字节，非空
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
     * 流式压缩（默认压缩级别），不关闭调用方流。
     *
     * @param in  原始输入流，非空
     * @param out 压缩输出流，非空
     * @throws IOException 压缩失败时抛出
     */
    public static void compress(InputStream in, OutputStream out) throws IOException {
        compress(in, out, DEFAULT_LEVEL);
    }

    /**
     * 流式压缩，指定压缩级别，不关闭调用方流。
     *
     * @param in    原始输入流，非空
     * @param out   压缩输出流，非空
     * @param level 压缩级别：-1（默认）~ 9（最大）；0 表示不压缩
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 级别非法时抛出
     */
    public static void compress(InputStream in, OutputStream out, int level) throws IOException {
        requireLevel(level);
        GzipParameters parameters = new GzipParameters();
        parameters.setCompressionLevel(level);
        compress(in, out, parameters);
    }

    /**
     * 流式解压（兼容串联 gzip 成员），不关闭调用方流。
     *
     * @param in  gzip 输入流，非空
     * @param out 解压输出流，非空
     * @throws IOException 解压失败时抛出
     */
    public static void decompress(InputStream in, OutputStream out) throws IOException {
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        GzipCompressorInputStream gzip = new GzipCompressorInputStream(new BufferedInputStream(in), true);
        byte[] buffer = new byte[BUFFER_SIZE];
        int read;
        while ((read = gzip.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    /**
     * 压缩文件到另一个文件。
     *
     * @param input  源文件，非空
     * @param output 目标 gzip 文件，非空（已存在则覆盖）
     * @throws UncheckedIOException 压缩过程中发生 IO 错误
     */
    public static void compress(File input, File output) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        try (InputStream in = new BufferedInputStream(new FileInputStream(input));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(output))) {
            compress(in, out, DEFAULT_LEVEL);
        } catch (IOException e) {
            throw new UncheckedIOException("gzip compress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 解压 gzip 文件到另一个文件。
     *
     * @param input  源 gzip 文件，非空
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
            throw new UncheckedIOException("gzip decompress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 读取并解压整个 gzip 文件为字节数组。
     *
     * @param input 源 gzip 文件，非空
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
            throw new UncheckedIOException("gzip decompress failed: " + input, e);
        }
    }

    private static void compress(InputStream in, OutputStream out, GzipParameters parameters) throws IOException {
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        GzipCompressorOutputStream gzip = new GzipCompressorOutputStream(out, parameters);
        try {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                gzip.write(buffer, 0, read);
            }
        } finally {
            // 写出 gzip 尾块但不关闭调用方 out（调用方负责关闭/刷新）
            gzip.finish();
        }
    }

    private static void requireLevel(int level) {
        if (level < -1 || level > 9) {
            throw new IllegalArgumentException("gzip compression level must be -1..9, got " + level);
        }
    }
}

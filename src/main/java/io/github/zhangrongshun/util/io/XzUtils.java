package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream;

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
 * XZ 压缩/解压工具（基于 commons-compress + {@code org.tukaani:xz}，LZMA2）。
 *
 * <p>与 {@link GzipUtils} 同构：内存/流/文件三种入口；压缩预设 0~9（默认 6）；
 * 流式不关闭调用方流（压缩后 {@code finish()} 写出尾块）；文件入口 IO 错误包装为
 * {@link UncheckedIOException}；解压兼容串联 XZ 流。</p>
 */
public final class XzUtils {

    /** 默认压缩预设（LZMA2 预设 6）。 */
    public static final int DEFAULT_PRESET = 6;

    private static final int BUFFER_SIZE = 8192;

    private XzUtils() {
    }

    /**
     * 压缩字节数组（默认预设）。
     *
     * @param data 原始字节，非空
     * @return XZ 压缩字节
     * @throws IOException 压缩失败时抛出
     */
    public static byte[] compress(byte[] data) throws IOException {
        return compress(data, DEFAULT_PRESET);
    }

    /**
     * 压缩字节数组，指定预设。
     *
     * @param data   原始字节，非空
     * @param preset 压缩预设 0~9（越大压缩率越高，默认 6）
     * @return XZ 压缩字节
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 预设非法时抛出
     */
    public static byte[] compress(byte[] data, int preset) throws IOException {
        Objects.requireNonNull(data, "data");
        requirePreset(preset);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        compress(new ByteArrayInputStream(data), out, preset);
        return out.toByteArray();
    }

    /**
     * 解压 XZ 字节。
     *
     * @param data XZ 压缩字节，非空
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
     * 流式压缩（默认预设），不关闭调用方流。
     *
     * @param in  原始输入流，非空
     * @param out 压缩输出流，非空
     * @throws IOException 压缩失败时抛出
     */
    public static void compress(InputStream in, OutputStream out) throws IOException {
        compress(in, out, DEFAULT_PRESET);
    }

    /**
     * 流式压缩，指定预设，不关闭调用方流。
     *
     * @param in     原始输入流，非空
     * @param out    压缩输出流，非空
     * @param preset 压缩预设 0~9
     * @throws IOException 压缩失败时抛出
     * @throws IllegalArgumentException 预设非法时抛出
     */
    public static void compress(InputStream in, OutputStream out, int preset) throws IOException {
        requirePreset(preset);
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        XZCompressorOutputStream xz = new XZCompressorOutputStream(out, preset);
        try {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                xz.write(buffer, 0, read);
            }
        } finally {
            xz.finish();
        }
    }

    /**
     * 流式解压（兼容串联 XZ 流），不关闭调用方流。
     *
     * @param in  XZ 输入流，非空
     * @param out 解压输出流，非空
     * @throws IOException 解压失败时抛出
     */
    public static void decompress(InputStream in, OutputStream out) throws IOException {
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        XZCompressorInputStream xz = new XZCompressorInputStream(new BufferedInputStream(in), true);
        byte[] buffer = new byte[BUFFER_SIZE];
        int read;
        while ((read = xz.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    /**
     * 压缩文件到另一个文件。
     *
     * @param input  源文件，非空
     * @param output 目标 XZ 文件，非空（已存在则覆盖）
     * @throws UncheckedIOException 压缩过程中发生 IO 错误
     */
    public static void compress(File input, File output) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        try (InputStream in = new BufferedInputStream(new FileInputStream(input));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(output))) {
            compress(in, out, DEFAULT_PRESET);
        } catch (IOException e) {
            throw new UncheckedIOException("xz compress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 解压 XZ 文件到另一个文件。
     *
     * @param input  源 XZ 文件，非空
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
            throw new UncheckedIOException("xz decompress failed: " + input + " -> " + output, e);
        }
    }

    /**
     * 读取并解压整个 XZ 文件为字节数组。
     *
     * @param input 源 XZ 文件，非空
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
            throw new UncheckedIOException("xz decompress failed: " + input, e);
        }
    }

    private static void requirePreset(int preset) {
        if (preset < 0 || preset > 9) {
            throw new IllegalArgumentException("xz compression preset must be 0..9, got " + preset);
        }
    }
}

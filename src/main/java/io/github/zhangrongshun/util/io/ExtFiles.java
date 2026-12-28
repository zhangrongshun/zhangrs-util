package io.github.zhangrongshun.util.io;

import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * {@link Files} 的扩展工具。
 */
public final class ExtFiles {

    private ExtFiles() {
    }

    /**
     * 按自定义行分隔符逐行读取文件，语义与 {@link Files#lines(Path, Charset)} 一致：
     * 顺序流、延迟读取，返回的 Stream 关闭时关闭底层文件流。
     *
     * @param path          文件
     * @param cs            字符集
     * @param lineSeparator 行分隔符
     * @return 逐行 Stream
     * @throws IOException 打开或读取文件失败时抛出
     */
    public static Stream<String> lines(Path path, Charset cs, String lineSeparator) throws IOException {
        CharsetDecoder decoder = cs.newDecoder();
        Reader reader = new InputStreamReader(Files.newInputStream(path), decoder);
        boolean success = false;
        try {
            CustomizedLineIterator iterator = new CustomizedLineIterator(reader, lineSeparator);
            Spliterator<String> spliterator =
                    Spliterators.spliteratorUnknownSize(iterator, Spliterator.ORDERED | Spliterator.NONNULL);
            Stream<String> stream = StreamSupport.stream(spliterator, false);
            success = true;
            return stream.onClose(() -> IOUtils.closeQuietly(reader));
        } finally {
            if (!success) {
                IOUtils.closeQuietly(reader);
            }
        }
    }

    /**
     * 读取整个文件为字符串（Java 11 {@code Files.readString} 的 Java 8 兼容实现）。
     * 文件内容一次性载入内存，适合小文件。
     *
     * @param path 文件
     * @param cs   字符集
     * @return 文件内容
     * @throws IOException 读取失败时抛出
     */
    public static String readString(Path path, Charset cs) throws IOException {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(cs, "cs");
        return new String(Files.readAllBytes(path), cs);
    }

    /**
     * 把字符串写入文件（Java 11 {@code Files.writeString} 的 Java 8 兼容实现）。
     * options 为空时默认 CREATE + TRUNCATE_EXISTING + WRITE。
     *
     * @param path    文件
     * @param content 内容
     * @param cs      字符集
     * @param options 打开选项
     * @return 入参 path
     * @throws IOException 写入失败时抛出
     */
    public static Path writeString(Path path, CharSequence content, Charset cs, OpenOption... options) throws IOException {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(cs, "cs");
        return Files.write(path, content.toString().getBytes(cs), options);
    }

}

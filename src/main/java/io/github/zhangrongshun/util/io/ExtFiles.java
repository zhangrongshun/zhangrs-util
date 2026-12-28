package io.github.zhangrongshun.util.io;

import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * {@link Files} 的扩展工具。
 */
public class ExtFiles {

    /**
     * 按自定义行分隔符逐行读取文件，语义与 {@link Files#lines(Path, Charset)} 一致：
     * 顺序流、延迟读取，返回的 Stream 关闭时关闭底层文件流。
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

}

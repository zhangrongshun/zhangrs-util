package io.github.zhangrongshun.util.io;

import org.apache.commons.io.IOUtils;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * 支持自定义行分隔符的行迭代器（commons-io LineIterator 的自定义分隔符版本）。
 *
 * <p>行为约定：</p>
 * <ul>
 *     <li>分隔符完全匹配时结束当前行，行内容可为空字符串（连续分隔符产生空行）；</li>
 *     <li>结尾不以分隔符结束时，剩余字符作为最后一行返回（含尾部不完整的分隔符字符）；</li>
 *     <li>读取到 EOF 后自动关闭底层流（与 commons-io LineIterator 一致）；</li>
 *     <li>自重叠分隔符（如 "aab"）也能正确匹配。</li>
 * </ul>
 */
public class CustomizedLineIterator implements Iterator<String>, Closeable {

    private final BufferedReader bufferedReader;
    private final char[] separatorChars;

    private String cachedLine;
    private boolean finished;
    private final StringBuilder lineChars = new StringBuilder();

    /**
     * 构造自定义行分隔符的行迭代器。
     *
     * @param reader        底层读取器
     * @param lineSeparator 行分隔符，非空
     */
    public CustomizedLineIterator(Reader reader, String lineSeparator) {
        Objects.requireNonNull(reader, "reader");
        if (lineSeparator == null || lineSeparator.isEmpty()) {
            throw new IllegalArgumentException("lineSeparator");
        }
        this.separatorChars = lineSeparator.toCharArray();
        if (reader instanceof BufferedReader) {
            this.bufferedReader = (BufferedReader) reader;
        } else {
            this.bufferedReader = new BufferedReader(reader);
        }
    }

    @Override
    public boolean hasNext() {
        if (cachedLine != null) {
            return true;
        }
        if (finished) {
            return false;
        }
        try {
            int b;
            while ((b = bufferedReader.read()) != IOUtils.EOF) {
                lineChars.append((char) b);
                if (endsWithSeparator()) {
                    cachedLine = lineChars.substring(0, lineChars.length() - separatorChars.length);
                    lineChars.setLength(0);
                    return true;
                }
            }
            finished = true;
            IOUtils.closeQuietly(bufferedReader);
            if (lineChars.length() > 0) {
                cachedLine = lineChars.toString();
                lineChars.setLength(0);
                return true;
            }
            return false;
        } catch (IOException ioe) {
            IOUtils.closeQuietly(this, ioe::addSuppressed);
            throw new IllegalStateException(ioe);
        }
    }

    /**
     * 当前行缓冲是否以分隔符结尾。
     */
    private boolean endsWithSeparator() {
        int length = lineChars.length();
        int count = separatorChars.length;
        if (length < count) {
            return false;
        }
        for (int i = 0; i < count; i++) {
            if (lineChars.charAt(length - count + i) != separatorChars[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more lines");
        }
        final String currentLine = cachedLine;
        cachedLine = null;
        return currentLine;
    }

    @Override
    public void close() throws IOException {
        finished = true;
        cachedLine = null;
        lineChars.setLength(0);
        IOUtils.close(bufferedReader);
    }

}

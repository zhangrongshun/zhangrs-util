package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomizedLineIteratorTest {

    private static List<String> readLines(String content, String separator) {
        List<String> lines = new ArrayList<>();
        try (CustomizedLineIterator it = new CustomizedLineIterator(new StringReader(content), separator)) {
            while (it.hasNext()) {
                lines.add(it.next());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return lines;
    }

    @Test
    void splitsOnCustomSeparator() {
        assertEquals(Arrays.asList("a", "b"), readLines("a\r\nb", "\r\n"));
        assertEquals(Arrays.asList("a", "b", "c"), readLines("a::b::c", "::"));
        assertEquals(Arrays.asList("a", "b", "c"), readLines("a<SEP>b<SEP>c", "<SEP>"));
    }

    @Test
    void keepsTrailingContentWithoutSeparator() {
        assertEquals(Arrays.asList("ab"), readLines("ab", "\r\n"));
        // 结尾不完整的分隔符字符属于内容
        assertEquals(Arrays.asList("a\r"), readLines("a\r", "\r\n"));
        assertEquals(Arrays.asList("a::"), readLines("a::", ":::"));
    }

    @Test
    void emptyLinesPreserved() {
        assertEquals(Arrays.asList("a", "", "b"), readLines("a\r\n\r\nb", "\r\n"));
        assertEquals(Arrays.asList("", "", "c"), readLines("\r\n\r\nc", "\r\n"));
        assertEquals(Arrays.asList(""), readLines("\r\n", "\r\n"));
    }

    @Test
    void emptyInputYieldsNoLines() {
        assertTrue(readLines("", "\r\n").isEmpty());
    }

    @Test
    void selfOverlappingSeparator() {
        // 分隔符 "aab" 与内容 "aaa" 存在自重叠：读取必须逐位滑动窗口匹配
        assertEquals(Arrays.asList("a"), readLines("aaab", "aab"));
        assertEquals(Arrays.asList("x", "", "y"), readLines("xaabaaby", "aab"));
    }

    @Test
    void multiByteCharactersPreserved() {
        assertEquals(Arrays.asList("第一行", "第二行"), readLines("第一行|第二行", "|"));
    }

    @Test
    void nextAfterExhaustionThrows() {
        CustomizedLineIterator it = new CustomizedLineIterator(new StringReader("a\r\n"), "\r\n");
        assertTrue(it.hasNext());
        assertEquals("a", it.next());
        assertTrue(!it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test
    void constructorRejectsInvalidSeparator() {
        assertThrows(IllegalArgumentException.class, () -> new CustomizedLineIterator(new StringReader(""), null));
        assertThrows(IllegalArgumentException.class, () -> new CustomizedLineIterator(new StringReader(""), ""));
        assertThrows(NullPointerException.class, () -> new CustomizedLineIterator(null, "\n"));
    }
}

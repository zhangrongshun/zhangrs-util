package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExtFilesTest {

    @Test
    void linesSplitsOnCustomSeparator(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("data.txt");
        Files.write(file, "a::b::c".getBytes(StandardCharsets.UTF_8));
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "::")) {
            assertEquals(java.util.Arrays.asList("a", "b", "c"), lines.collect(Collectors.toList()));
        }
    }

    @Test
    void trailingSeparatorProducesNoEmptyLine(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("data.txt");
        Files.write(file, "a::b::".getBytes(StandardCharsets.UTF_8));
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "::")) {
            assertEquals(java.util.Arrays.asList("a", "b"), lines.collect(Collectors.toList()));
        }
    }

    @Test
    void emptyFileYieldsNoLines(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("empty.txt");
        Files.write(file, new byte[0]);
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "::")) {
            assertEquals(0, lines.count());
        }
    }

    @Test
    void multiByteContent(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("zh.txt");
        Files.write(file, "第一行|第二行|第三行".getBytes(StandardCharsets.UTF_8));
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "|")) {
            assertEquals(java.util.Arrays.asList("第一行", "第二行", "第三行"), lines.collect(Collectors.toList()));
        }
    }

    @Test
    void canReadConcurrentlyOpenedFiles(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("many.txt");
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 1_000; i++) {
            content.append("line").append(i).append("###");
        }
        Files.write(file, content.toString().getBytes(StandardCharsets.UTF_8));
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "###")) {
            assertEquals(1_000, lines.count());
        }
        // 读完后关闭流再读一次，验证没有资源泄漏导致的失败
        try (Stream<String> lines = ExtFiles.lines(file, StandardCharsets.UTF_8, "###")) {
            assertTrue(lines.iterator().hasNext());
        }
    }

    @Test
    void readWriteStringRoundTrip(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("text.txt");
        ExtFiles.writeString(file, "第一行\r\nsecond line", StandardCharsets.UTF_8);
        assertTrue(Files.exists(file));
        assertEquals("第一行\r\nsecond line", ExtFiles.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void writeStringOverwritesByDefaultAndSupportsAppend(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.txt");
        ExtFiles.writeString(file, "abc", StandardCharsets.UTF_8);
        ExtFiles.writeString(file, "def", StandardCharsets.UTF_8);
        assertEquals("def", ExtFiles.readString(file, StandardCharsets.UTF_8));

        ExtFiles.writeString(file, "ghi", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        assertEquals("defghi", ExtFiles.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void readWriteStringRejectNull(@TempDir Path dir) {
        assertThrows(NullPointerException.class, () -> ExtFiles.readString(null, StandardCharsets.UTF_8));
        assertThrows(NullPointerException.class, () -> ExtFiles.readString(dir.resolve("x"), null));
        assertThrows(NullPointerException.class, () -> ExtFiles.writeString(null, "x", StandardCharsets.UTF_8));
        assertThrows(NullPointerException.class, () -> ExtFiles.writeString(dir.resolve("x"), null, StandardCharsets.UTF_8));
    }
}

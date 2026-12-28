package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileUtilsTest {

    private static List<String> toList(CustomizedLineIterator iterator) {
        List<String> lines = new ArrayList<>();
        while (iterator.hasNext()) {
            lines.add(iterator.next());
        }
        return lines;
    }

    @Test
    void customizedLineIteratorReadsFile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("1.dat");
        Files.write(file, "a\r\nb\r\n\r\nc".getBytes(StandardCharsets.UTF_8));
        try (CustomizedLineIterator it = FileUtils.customizedLineIterator(
                file.toFile(), StandardCharsets.UTF_8, "\r\n")) {
            assertEquals(Arrays.asList("a", "b", "", "c"), toList(it));
        }
    }

    @Test
    void customizedLineIteratorRejectsInvalidSeparator(@TempDir Path dir) throws IOException {
        File file = Files.write(dir.resolve("empty.dat"), new byte[0]).toFile();
        assertThrows(IOException.class, () -> FileUtils.customizedLineIterator(file, StandardCharsets.UTF_8, ""));
        assertThrows(IOException.class, () -> FileUtils.customizedLineIterator(file, StandardCharsets.UTF_8, null));
    }

    @Test
    void customizedLineIteratorRejectsMissingFile() {
        // 覆盖 catch 路径：打开失败时关闭流并重抛
        File missing = new File("no-such-file-" + System.nanoTime() + ".dat");
        assertThrows(java.nio.file.NoSuchFileException.class,
                () -> FileUtils.customizedLineIterator(missing, StandardCharsets.UTF_8, "\n"));
    }
}

package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TarUtilsTest {

    @Test
    void packsFilesAndDirectories(@TempDir Path dir) throws IOException {
        Path work = dir.resolve("work");
        Files.createDirectories(work.resolve("sub"));
        Files.write(work.resolve("a.txt"), "hello".getBytes(StandardCharsets.UTF_8));
        Files.write(work.resolve("sub/b.txt"), "world".getBytes(StandardCharsets.UTF_8));

        Path dest = dir.resolve("out.tar");
        TarUtils.tar(work, dest, "a.txt", "sub");
        assertTrue(Files.exists(dest));

        List<String> names = new ArrayList<>();
        Map<String, byte[]> contents = new HashMap<>();
        try (TarArchiveInputStream in = new TarArchiveInputStream(Files.newInputStream(dest))) {
            TarArchiveEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                names.add(entry.getName());
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int n;
                while ((n = in.read(chunk, 0, chunk.length)) > 0) {
                    buffer.write(chunk, 0, n);
                }
                contents.put(entry.getName(), buffer.toByteArray());
            }
        }

        assertTrue(names.contains("a.txt"), names.toString());
        assertTrue(names.contains("sub/b.txt"), names.toString());
        // 目录条目存在（以 '/' 结尾）
        assertTrue(names.stream().anyMatch(n -> n.equals("sub") || n.equals("sub/")), names.toString());
        // 条目名必须是 POSIX 风格（不含反斜杠）
        for (String name : names) {
            assertFalse(name.contains("\\"), name);
        }
        assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), contents.get("a.txt"));
        assertArrayEquals("world".getBytes(StandardCharsets.UTF_8), contents.get("sub/b.txt"));
    }

    @Test
    void ignoresMissingPaths(@TempDir Path dir) throws IOException {
        Path work = dir.resolve("work");
        Files.createDirectories(work);
        Files.write(work.resolve("exists.txt"), "x".getBytes(StandardCharsets.UTF_8));
        Path dest = dir.resolve("out.tar");
        TarUtils.tar(work, dest, "exists.txt", "not-exists");
        assertTrue(Files.size(dest) > 0);
    }

    @Test
    void rejectsInvalidArguments(@TempDir Path dir) {
        assertThrows(NullPointerException.class, () -> TarUtils.tar(null, dir.resolve("x.tar"), "a"));
        assertThrows(NullPointerException.class, () -> TarUtils.tar(dir, null, "a"));
        assertThrows(IllegalArgumentException.class, () -> TarUtils.tar(dir, dir.resolve("x.tar")));
        assertThrows(NullPointerException.class, () -> TarUtils.tar(dir, dir.resolve("x.tar"), (String[]) null));
    }
}

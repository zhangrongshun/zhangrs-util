package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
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
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void untarRoundTripsTarOutput(@TempDir Path dir) throws IOException {
        Path work = dir.resolve("work");
        Files.createDirectories(work.resolve("sub/deep"));
        Files.write(work.resolve("a.txt"), "hello".getBytes(StandardCharsets.UTF_8));
        Files.write(work.resolve("sub/b.txt"), "world".getBytes(StandardCharsets.UTF_8));
        Files.write(work.resolve("sub/deep/c.txt"), "中文内容".getBytes(StandardCharsets.UTF_8));

        Path dest = dir.resolve("out.tar");
        TarUtils.tar(work, dest, "a.txt", "sub");

        // 解包到尚不存在的嵌套目录
        Path extracted = dir.resolve("extracted/nested");
        TarUtils.untar(dest, extracted);

        Map<String, byte[]> expected = snapshot(work);
        Map<String, byte[]> actual = snapshot(extracted);
        assertEquals(expected.keySet(), actual.keySet());
        for (String key : expected.keySet()) {
            assertArrayEquals(expected.get(key), actual.get(key), key);
        }
        assertEquals("hello", new String(Files.readAllBytes(extracted.resolve("a.txt")), StandardCharsets.UTF_8));
        assertEquals("world", new String(Files.readAllBytes(extracted.resolve("sub/b.txt")), StandardCharsets.UTF_8));
        assertEquals("中文内容", new String(Files.readAllBytes(extracted.resolve("sub/deep/c.txt")), StandardCharsets.UTF_8));
    }

    @Test
    void untarCreatesEmptyDirectories(@TempDir Path dir) throws IOException {
        Path work = dir.resolve("work");
        Path emptyDir = Files.createDirectories(work.resolve("empty-dir"));
        Path dest = dir.resolve("out.tar");
        TarUtils.tar(work, dest, "empty-dir");

        Path extracted = dir.resolve("extracted");
        TarUtils.untar(dest, extracted);
        assertTrue(Files.isDirectory(extracted.resolve("empty-dir")));
    }

    @Test
    void untarAcceptsDotSlashEntries(@TempDir Path dir) throws IOException {
        Path dest = dir.resolve("crafted.tar");
        writeTarEntry(dest, "./ok.txt", "fine".getBytes(StandardCharsets.UTF_8));
        Path extracted = dir.resolve("extracted");
        TarUtils.untar(dest, extracted);
        assertEquals("fine", new String(Files.readAllBytes(extracted.resolve("ok.txt")), StandardCharsets.UTF_8));
    }

    @Test
    void untarBlocksPathTraversal(@TempDir Path dir) throws IOException {
        Path dest = dir.resolve("evil.tar");
        writeTarEntry(dest, "../evil.txt", "evil!".getBytes(StandardCharsets.UTF_8));

        Path targetDir = dir.resolve("target");
        assertThrows(IllegalArgumentException.class, () -> TarUtils.untar(dest, targetDir));
        // 确认文件没有被写到目标目录之外（targetDir/../evil.txt == dir/evil.txt）
        assertFalse(Files.exists(dir.resolve("evil.txt")));
    }

    @Test
    void untarBlocksNestedTraversal(@TempDir Path dir) throws IOException {
        Path dest = dir.resolve("evil2.tar");
        writeTarEntry(dest, "a/../../evil.txt", "evil!".getBytes(StandardCharsets.UTF_8));

        Path targetDir = dir.resolve("target");
        assertThrows(IllegalArgumentException.class, () -> TarUtils.untar(dest, targetDir));
        assertFalse(Files.exists(dir.resolve("evil.txt")));
    }

    @Test
    void untarRejectsInvalidArguments(@TempDir Path dir) {
        assertThrows(NullPointerException.class, () -> TarUtils.untar(null, dir));
        assertThrows(NullPointerException.class, () -> TarUtils.untar(dir.resolve("x.tar"), null));
    }

    /** 手工构造带指定条目名的 tar（条目名可包含 ../ 等路径）。 */
    private static void writeTarEntry(Path tarFile, String entryName, byte[] content) throws IOException {
        try (TarArchiveOutputStream out = new TarArchiveOutputStream(Files.newOutputStream(tarFile))) {
            TarArchiveEntry entry = new TarArchiveEntry(entryName);
            entry.setSize(content.length);
            out.putArchiveEntry(entry);
            out.write(content);
            out.closeArchiveEntry();
        }
    }

    /** 目录快照：相对路径 → 内容（目录为 null）。 */
    private static Map<String, byte[]> snapshot(Path root) throws IOException {
        Map<String, byte[]> result = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.collect(Collectors.toList())) {
                String relative = root.relativize(p).toString().replace('\\', '/');
                if (relative.isEmpty()) {
                    continue;
                }
                result.put(relative, Files.isDirectory(p) ? null : Files.readAllBytes(p));
            }
        }
        return result;
    }
}

package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SevenZUtilsTest {

    @Test
    void compressAndDecompressRoundTrip(@TempDir Path dir) throws IOException {
        Path workPath = dir.resolve("work");
        Path subDir = workPath.resolve("sub");
        Files.createDirectories(subDir.resolve("deep"));
        byte[] f1 = "顶层文件".getBytes(StandardCharsets.UTF_8);
        byte[] f2 = "嵌套文件内容 abc".getBytes(StandardCharsets.UTF_8);
        byte[] f3 = "更深层文件".getBytes(StandardCharsets.UTF_8);
        Files.write(workPath.resolve("a.txt"), f1);
        Files.write(subDir.resolve("b.txt"), f2);
        Files.write(subDir.resolve("deep").resolve("c.txt"), f3);

        Path dest = dir.resolve("out.7z");
        SevenZUtils.compress(workPath, dest, "a.txt", "sub");

        Path outDir = dir.resolve("out");
        SevenZUtils.decompress(dest, outDir);

        assertArrayEquals(f1, Files.readAllBytes(outDir.resolve("a.txt")));
        assertArrayEquals(f2, Files.readAllBytes(outDir.resolve("sub/b.txt")));
        assertArrayEquals(f3, Files.readAllBytes(outDir.resolve("sub/deep/c.txt")));
        assertTrue(Files.isDirectory(outDir.resolve("sub")));
        assertTrue(Files.isDirectory(outDir.resolve("sub/deep")));
    }

    @Test
    void requiresPathsAndIgnoresNonexistent(@TempDir Path dir) throws IOException {
        Path workPath = dir.resolve("work");
        Files.createDirectories(workPath);
        Files.write(workPath.resolve("keep.txt"), "x".getBytes(StandardCharsets.UTF_8));
        Path dest = dir.resolve("partial.7z");
        SevenZUtils.compress(workPath, dest, "missing.txt", "keep.txt");
        Path outDir = dir.resolve("partial-out");
        SevenZUtils.decompress(dest, outDir);
        assertArrayEquals("x".getBytes(StandardCharsets.UTF_8),
                Files.readAllBytes(outDir.resolve("keep.txt")));
        assertThrows(IllegalArgumentException.class, () -> SevenZUtils.compress(workPath, dest));
    }

    @Test
    void decompressRejectsTraversal(@TempDir Path dir) throws IOException {
        Path sevenZ = dir.resolve("evil.7z");
        writeSevenZEntry(sevenZ, "../evil.txt", "evil");
        assertThrows(IllegalArgumentException.class, () -> SevenZUtils.decompress(sevenZ, dir.resolve("out")));
    }

    @Test
    void compressCurrentDirEntry(@TempDir Path dir) throws IOException {
        Path workPath = dir.resolve("work");
        Files.createDirectories(workPath);
        Files.write(workPath.resolve("f.txt"), "x".getBytes(StandardCharsets.UTF_8));
        Path dest = dir.resolve("cur.7z");
        // "." 打包生成空条目名（基准目录自身）→ 覆盖空名解析分支
        SevenZUtils.compress(workPath, dest, ".");
        Path out = dir.resolve("cur-out");
        SevenZUtils.decompress(dest, out);
        assertArrayEquals("x".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(out.resolve("f.txt")));
    }

    @Test
    void fileIoErrors(@TempDir Path dir) {
        assertThrows(UncheckedIOException.class, () -> SevenZUtils.decompress(dir.resolve("no-such.7z"), dir.resolve("out")));
        // 目标为已存在的目录 → SevenZOutputFile 打开失败
        assertThrows(UncheckedIOException.class, () -> SevenZUtils.compress(dir, dir, "x"));
    }

    @Test
    void rejectsInvalidArguments(@TempDir Path dir) throws IOException {
        assertThrows(NullPointerException.class, () -> SevenZUtils.compress(null, dir.resolve("x.7z"), "a"));
        assertThrows(NullPointerException.class, () -> SevenZUtils.compress(dir, null, "a"));
        assertThrows(NullPointerException.class, () -> SevenZUtils.compress(dir, dir.resolve("x.7z"), (String[]) null));
        assertThrows(NullPointerException.class, () -> SevenZUtils.decompress(null, dir));
        assertThrows(NullPointerException.class, () -> SevenZUtils.decompress(dir.resolve("x.7z"), null));
    }

    /** 用 commons-compress 构造一个含单一条目（name/content）的 7z 文件。 */
    private static void writeSevenZEntry(Path sevenZ, String entryName, String content) throws IOException {
        try (SevenZOutputFile out = new SevenZOutputFile(sevenZ.toFile())) {
            SevenZArchiveEntry entry = out.createArchiveEntry(sevenZ.toFile(), entryName);
            out.putArchiveEntry(entry);
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.closeArchiveEntry();
        }
    }
}

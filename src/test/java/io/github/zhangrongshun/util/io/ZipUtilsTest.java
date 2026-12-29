package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZipUtilsTest {

    @Test
    void zipAndUnzipRoundTrip(@TempDir Path dir) throws IOException {
        // 构造 workPath：一个文件 + 一个子目录（含嵌套文件）
        Path workPath = dir.resolve("work");
        Path subDir = workPath.resolve("sub");
        Files.createDirectories(subDir.resolve("deep"));
        byte[] f1 = "顶层文件".getBytes(StandardCharsets.UTF_8);
        byte[] f2 = "嵌套文件内容 abc".getBytes(StandardCharsets.UTF_8);
        byte[] f3 = "更深层文件".getBytes(StandardCharsets.UTF_8);
        Files.write(workPath.resolve("a.txt"), f1);
        Files.write(subDir.resolve("b.txt"), f2);
        Files.write(subDir.resolve("deep").resolve("c.txt"), f3);

        Path dest = dir.resolve("out.zip");
        ZipUtils.zip(workPath, dest, "a.txt", "sub");

        Path outDir = dir.resolve("out");
        ZipUtils.unzip(dest, outDir);

        assertArrayEquals(f1, Files.readAllBytes(outDir.resolve("a.txt")));
        assertArrayEquals(f2, Files.readAllBytes(outDir.resolve("sub/b.txt")));
        assertArrayEquals(f3, Files.readAllBytes(outDir.resolve("sub/deep/c.txt")));
        assertTrue(Files.isDirectory(outDir.resolve("sub")));
        assertTrue(Files.isDirectory(outDir.resolve("sub/deep")));
    }

    @Test
    void zipIgnoresNonexistentPathAndRequiresPaths(@TempDir Path dir) throws IOException {
        Path workPath = dir.resolve("work");
        Files.createDirectories(workPath);
        Files.write(workPath.resolve("keep.txt"), "x".getBytes(StandardCharsets.UTF_8));

        // 不存在的路径被忽略，其余正常打包
        Path dest = dir.resolve("partial.zip");
        ZipUtils.zip(workPath, dest, "missing.txt", "keep.txt");
        Path outDir = dir.resolve("partial-out");
        ZipUtils.unzip(dest, outDir);
        assertArrayEquals("x".getBytes(StandardCharsets.UTF_8),
                Files.readAllBytes(outDir.resolve("keep.txt")));

        // 空 paths 抛 IAE
        assertThrows(IllegalArgumentException.class, () -> ZipUtils.zip(workPath, dest));
    }

    @Test
    void unzipRejectsZipSlipTraversal(@TempDir Path dir) throws IOException {
        Path zip = dir.resolve("evil.zip");
        writeZipEntries(zip, new String[][]{{"../evil.txt", "evil"}, {"/abs.txt", "abs"}});
        // ../evil.txt 触发越界（相对路径回溯）
        assertThrows(IllegalArgumentException.class, () -> ZipUtils.unzip(zip, dir.resolve("out")));
    }

    @Test
    void rejectsInvalidArguments(@TempDir Path dir) throws IOException {
        assertThrows(NullPointerException.class, () -> ZipUtils.zip(null, dir.resolve("x.zip"), "a"));
        assertThrows(NullPointerException.class, () -> ZipUtils.zip(dir, null, "a"));
        assertThrows(NullPointerException.class, () -> ZipUtils.zip(dir, dir.resolve("x.zip"), (String[]) null));
        assertThrows(NullPointerException.class, () -> ZipUtils.unzip(null, dir));
        assertThrows(NullPointerException.class, () -> ZipUtils.unzip(dir.resolve("x.zip"), null));
    }

    @Test
    void unzipCreatesParentDirectories(@TempDir Path dir) throws IOException {
        // 无显式目录条目，仅文件条目带嵌套路径 → 父目录自动创建
        Path zip = dir.resolve("nested.zip");
        writeZipEntries(zip, new String[][]{{"a/b/c.txt", "deep content"}});
        Path outDir = dir.resolve("out");
        ZipUtils.unzip(zip, outDir);
        assertArrayEquals("deep content".getBytes(StandardCharsets.UTF_8),
                Files.readAllBytes(outDir.resolve("a/b/c.txt")));
    }

    /** 用 commons-compress 构造一个包含指定条目（name/content）的 zip 文件。 */
    private static void writeZipEntries(Path zip, String[][] nameAndContent) throws IOException {
        try (ZipArchiveOutputStream out = new ZipArchiveOutputStream(
                new BufferedOutputStream(Files.newOutputStream(zip)))) {
            for (String[] nc : nameAndContent) {
                out.putArchiveEntry(new ZipArchiveEntry(nc[0]));
                out.write(nc[1].getBytes(StandardCharsets.UTF_8));
                out.closeArchiveEntry();
            }
        }
    }
}

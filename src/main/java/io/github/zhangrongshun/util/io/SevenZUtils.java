package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

/**
 * 7z 归档打包/解包工具（基于 commons-compress + {@code org.tukaani:xz}，LZMA2 默认压缩）。
 *
 * <p>与 {@link ZipUtils} 同构：条目名统一为 POSIX 风格路径（'/' 分隔），目录条目以 '/' 结尾；
 * 解包带 Zip-Slip 越界防护（拒绝 {@code ../} 回溯与绝对路径），权限位不保留。</p>
 */
public final class SevenZUtils {

    private static final int BUFFER_SIZE = 8192;

    private SevenZUtils() {
    }

    /**
     * 把 workPath 下的多个文件/目录打包到 dest。
     *
     * @param workPath 基准路径，paths 中的相对路径基于它解析
     * @param dest     目标 7z 文件
     * @param paths    要打包的相对路径；目录递归打包，不存在的路径被忽略
     * @throws UncheckedIOException 打包过程中发生 IO 错误
     * @throws IllegalArgumentException paths 为空时抛出
     */
    public static void compress(Path workPath, Path dest, String... paths) {
        Objects.requireNonNull(workPath, "workPath");
        Objects.requireNonNull(dest, "dest");
        Objects.requireNonNull(paths, "paths");
        if (paths.length == 0) {
            throw new IllegalArgumentException("paths is empty");
        }
        try (SevenZOutputFile sevenZ = new SevenZOutputFile(dest.toFile())) {
            for (String p : paths) {
                Path path = Paths.get(workPath.toString(), p).normalize();
                if (Files.isRegularFile(path)) {
                    addToArchive(workPath, path, sevenZ);
                } else if (Files.isDirectory(path)) {
                    archiveDirectory(workPath, path, sevenZ);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("7z compress failed: " + dest, e);
        }
    }

    /**
     * 把 7z 归档解包到 destDir。
     *
     * <p>安全策略（Zip-Slip 防护）：条目名按 POSIX 风格解析后必须落在 destDir 内，
     * 包含 {@code ../} 回溯或绝对路径的条目会被拒绝（抛出 IllegalArgumentException）。
     * 文件权限位不保留。</p>
     *
     * @param source  7z 归档文件
     * @param destDir 目标目录（不存在时自动创建，含父目录）
     * @throws UncheckedIOException 解包过程中发生 IO 错误
     * @throws IllegalArgumentException 条目路径越界时抛出
     */
    public static void decompress(Path source, Path destDir) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destDir, "destDir");
        Path base = destDir.toAbsolutePath().normalize();
        try (SevenZFile sevenZ = SevenZFile.builder().setFile(source.toFile()).get()) {
            Files.createDirectories(base);
            SevenZArchiveEntry entry;
            while ((entry = sevenZ.getNextEntry()) != null) {
                Path target = resolveSecure(base, entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Path parent = target.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    try (OutputStream out = Files.newOutputStream(target,
                            StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                        byte[] buffer = new byte[BUFFER_SIZE];
                        int read;
                        while ((read = sevenZ.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("7z decompress failed: " + source, e);
        }
    }

    private static void archiveDirectory(Path workPath, Path dir, SevenZOutputFile sevenZ) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes attrs) throws IOException {
                addToArchive(workPath, d, sevenZ);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                addToArchive(workPath, file, sevenZ);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void addToArchive(Path workPath, Path p, SevenZOutputFile sevenZ) throws IOException {
        String entryName = workPath.relativize(p).normalize().toString().replace('\\', '/');
        SevenZArchiveEntry entry = sevenZ.createArchiveEntry(p.toFile(), entryName);
        if (Files.isDirectory(p)) {
            entry.setDirectory(true);
            sevenZ.putArchiveEntry(entry);
            sevenZ.closeArchiveEntry();
        } else {
            sevenZ.putArchiveEntry(entry);
            try (InputStream in = Files.newInputStream(p)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    sevenZ.write(buffer, 0, read);
                }
            }
            sevenZ.closeArchiveEntry();
        }
    }

    /**
     * 解析条目名为目标目录内的安全路径；越界（../ 回溯、绝对路径等）时抛出 IllegalArgumentException。
     */
    private static Path resolveSecure(Path base, String entryName) {
        if (entryName.isEmpty()) {
            return base;
        }
        Path resolved = base.resolve(entryName).normalize();
        if (!resolved.startsWith(base)) {
            throw new IllegalArgumentException("Blocked 7z entry escaping target directory: " + entryName);
        }
        return resolved;
    }
}

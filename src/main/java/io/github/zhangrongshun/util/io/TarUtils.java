package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

/**
 * tar 打包/解包工具（基于 commons-compress，GNU 长文件名模式）。
 *
 * <p>条目名统一为 POSIX 风格路径（'/' 分隔），避免 Windows 反斜杠进入归档。</p>
 */
public final class TarUtils {

    private TarUtils() {
    }

    /**
     * 把 workPath 下的多个文件/目录打包到 dest。
     *
     * @param workPath 基准路径，paths 中的相对路径基于它解析
     * @param dest     目标 tar 文件
     * @param paths    要打包的相对路径；目录递归打包，不存在的路径被忽略
     * @throws UncheckedIOException 打包过程中发生 IO 错误
     */
    public static void tar(Path workPath, Path dest, String... paths) {
        Objects.requireNonNull(workPath, "workPath");
        Objects.requireNonNull(dest, "dest");
        Objects.requireNonNull(paths, "paths");
        if (paths.length == 0) {
            throw new IllegalArgumentException("paths is empty");
        }
        try (TarArchiveOutputStream tarArchiveOutputStream = new TarArchiveOutputStream(
                new BufferedOutputStream(Files.newOutputStream(dest)))) {
            tarArchiveOutputStream.setLongFileMode(TarArchiveOutputStream.LONGFILE_GNU);
            for (String p : paths) {
                Path path = Paths.get(workPath.toString(), p).normalize();
                if (Files.isRegularFile(path)) {
                    putArchiveEntry(workPath, path, tarArchiveOutputStream);
                } else if (Files.isDirectory(path)) {
                    tarDirectory(workPath, path, tarArchiveOutputStream);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("tar failed: " + dest, e);
        }
    }

    private static void tarDirectory(Path workPath, Path dir, TarArchiveOutputStream tarArchiveOutputStream) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {

            @NonNull
            @Override
            public FileVisitResult preVisitDirectory(@NonNull Path d, @NonNull BasicFileAttributes attrs) throws IOException {
                putArchiveEntry(workPath, d, tarArchiveOutputStream);
                return FileVisitResult.CONTINUE;
            }

            @NonNull
            @Override
            public FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) throws IOException {
                putArchiveEntry(workPath, file, tarArchiveOutputStream);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void putArchiveEntry(Path workPath, Path p, TarArchiveOutputStream tarArchiveOutputStream) throws IOException {
        String entryName = workPath.relativize(p).normalize().toString().replace('\\', '/');
        TarArchiveEntry entry = new TarArchiveEntry(p.toFile(), entryName);
        tarArchiveOutputStream.putArchiveEntry(entry);
        if (Files.isRegularFile(p)) {
            Files.copy(p, tarArchiveOutputStream);
        }
        tarArchiveOutputStream.closeArchiveEntry();
    }

    /**
     * 把 tar 归档解包到 destDir。
     *
     * <p>安全策略（Zip-Slip 防护）：条目名按 POSIX 风格解析后必须落在 destDir 内，
     * 包含 {@code ../} 回溯或绝对路径的条目会被拒绝（抛出 IllegalArgumentException）。
     * 文件权限位不保留。</p>
     *
     * @param source  tar 归档文件
     * @param destDir 目标目录（不存在时自动创建，含父目录）
     * @throws UncheckedIOException 解包过程中发生 IO 错误
     * @throws IllegalArgumentException 条目路径越界时抛出
     */
    public static void untar(Path source, Path destDir) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destDir, "destDir");
        Path base = destDir.toAbsolutePath().normalize();
        try (TarArchiveInputStream in = new TarArchiveInputStream(
                new BufferedInputStream(Files.newInputStream(source)))) {
            Files.createDirectories(base);
            TarArchiveEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                Path target = resolveSecure(base, entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Path parent = target.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("untar failed: " + source, e);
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
            throw new IllegalArgumentException("Blocked tar entry escaping target directory: " + entryName);
        }
        return resolved;
    }

}

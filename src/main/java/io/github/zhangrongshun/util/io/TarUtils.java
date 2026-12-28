package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;

/**
 * tar 打包工具（基于 commons-compress，GNU 长文件名模式）。
 *
 * <p>条目名统一为相对 workPath 的 POSIX 风格路径（'/' 分隔），避免 Windows 反斜杠进入归档。</p>
 */
public class TarUtils {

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

}

package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipFile;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Enumeration;
import java.util.Objects;

/**
 * zip 打包/解包工具（基于 commons-compress）。
 *
 * <p>与 {@link TarUtils} 同构：条目名统一为 POSIX 风格路径（'/' 分隔），目录条目以 '/' 结尾；
 * 解包带 Zip-Slip 越界防护（拒绝 {@code ../} 回溯与绝对路径），权限位不保留。</p>
 */
public final class ZipUtils {

    private ZipUtils() {
    }

    /**
     * 把 workPath 下的多个文件/目录打包到 dest。
     *
     * @param workPath 基准路径，paths 中的相对路径基于它解析
     * @param dest     目标 zip 文件
     * @param paths    要打包的相对路径；目录递归打包，不存在的路径被忽略
     * @throws UncheckedIOException 打包过程中发生 IO 错误
     * @throws IllegalArgumentException paths 为空时抛出
     */
    public static void zip(Path workPath, Path dest, String... paths) {
        Objects.requireNonNull(workPath, "workPath");
        Objects.requireNonNull(dest, "dest");
        Objects.requireNonNull(paths, "paths");
        if (paths.length == 0) {
            throw new IllegalArgumentException("paths is empty");
        }
        try (ZipArchiveOutputStream zip = new ZipArchiveOutputStream(
                new BufferedOutputStream(Files.newOutputStream(dest)))) {
            for (String p : paths) {
                Path path = Paths.get(workPath.toString(), p).normalize();
                if (Files.isRegularFile(path)) {
                    putEntry(workPath, path, zip);
                } else if (Files.isDirectory(path)) {
                    zipDirectory(workPath, path, zip);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("zip failed: " + dest, e);
        }
    }

    /**
     * 把 zip 归档解包到 destDir。
     *
     * <p>安全策略（Zip-Slip 防护）：条目名按 POSIX 风格解析后必须落在 destDir 内，
     * 包含 {@code ../} 回溯或绝对路径的条目会被拒绝（抛出 IllegalArgumentException）。
     * 文件权限位不保留。</p>
     *
     * @param source  zip 归档文件
     * @param destDir 目标目录（不存在时自动创建，含父目录）
     * @throws UncheckedIOException 解包过程中发生 IO 错误
     * @throws IllegalArgumentException 条目路径越界时抛出
     */
    public static void unzip(Path source, Path destDir) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destDir, "destDir");
        Path base = destDir.toAbsolutePath().normalize();
        try (ZipFile zipFile = ZipFile.builder().setPath(source).get()) {
            Files.createDirectories(base);
            Enumeration<ZipArchiveEntry> entries = zipFile.getEntries();
            while (entries.hasMoreElements()) {
                ZipArchiveEntry entry = entries.nextElement();
                Path target = resolveSecure(base, entry.getName());
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Path parent = target.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    try (InputStream entryIn = zipFile.getInputStream(entry)) {
                        Files.copy(entryIn, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("unzip failed: " + source, e);
        }
    }

    private static void zipDirectory(Path workPath, Path dir, ZipArchiveOutputStream zip) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes attrs) throws IOException {
                putEntry(workPath, d, zip);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                putEntry(workPath, file, zip);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void putEntry(Path workPath, Path p, ZipArchiveOutputStream zip) throws IOException {
        String entryName = workPath.relativize(p).normalize().toString().replace('\\', '/');
        if (Files.isDirectory(p)) {
            entryName += "/";
        }
        ZipArchiveEntry entry = new ZipArchiveEntry(entryName);
        entry.setTime(Files.getLastModifiedTime(p).toMillis());
        zip.putArchiveEntry(entry);
        if (Files.isRegularFile(p)) {
            Files.copy(p, zip);
        }
        zip.closeArchiveEntry();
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
            throw new IllegalArgumentException("Blocked zip entry escaping target directory: " + entryName);
        }
        return resolved;
    }
}

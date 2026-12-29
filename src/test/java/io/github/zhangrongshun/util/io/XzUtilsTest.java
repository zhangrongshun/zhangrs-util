package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XzUtilsTest {

    private static final byte[] DATA = "xz 压缩解压测试数据 abcdefghijklmnopqrstuvwxyz 0123456789".getBytes(StandardCharsets.UTF_8);

    @Test
    void byteArrayRoundTrip() throws IOException {
        byte[][] datas = {new byte[0], "hello".getBytes(StandardCharsets.UTF_8), DATA, new byte[2000]};
        for (byte[] data : datas) {
            assertArrayEquals(data, XzUtils.decompress(XzUtils.compress(data)));
        }
    }

    @Test
    void compressWithPresets() throws IOException {
        for (int preset : new int[]{0, 6, 9}) {
            assertArrayEquals(DATA, XzUtils.decompress(XzUtils.compress(DATA, preset)));
        }
        assertThrows(IllegalArgumentException.class, () -> XzUtils.compress(DATA, -1));
        assertThrows(IllegalArgumentException.class, () -> XzUtils.compress(DATA, 10));
    }

    @Test
    void streamRoundTrip() throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        XzUtils.compress(new ByteArrayInputStream(DATA), compressed);
        ByteArrayOutputStream decompressed = new ByteArrayOutputStream();
        XzUtils.decompress(new ByteArrayInputStream(compressed.toByteArray()), decompressed);
        assertArrayEquals(DATA, decompressed.toByteArray());
    }

    @Test
    void decompressConcatenatedStreams() throws IOException {
        byte[] xz1 = XzUtils.compress("hello ".getBytes(StandardCharsets.UTF_8));
        byte[] xz2 = XzUtils.compress("world".getBytes(StandardCharsets.UTF_8));
        byte[] concat = new byte[xz1.length + xz2.length];
        System.arraycopy(xz1, 0, concat, 0, xz1.length);
        System.arraycopy(xz2, 0, concat, xz1.length, xz2.length);
        assertArrayEquals("hello world".getBytes(StandardCharsets.UTF_8), XzUtils.decompress(concat));
    }

    @Test
    void fileRoundTrip(@TempDir Path dir) throws IOException {
        byte[] big = new byte[100_000];
        for (int i = 0; i < big.length; i++) {
            big[i] = (byte) (i % 251);
        }
        File source = dir.resolve("data.bin").toFile();
        File xz = dir.resolve("data.bin.xz").toFile();
        File back = dir.resolve("data.out").toFile();
        Files.write(source.toPath(), big);

        XzUtils.compress(source, xz);
        assertTrue(xz.length() > 0 && xz.length() < source.length());
        XzUtils.decompress(xz, back);
        assertArrayEquals(big, Files.readAllBytes(back.toPath()));
        assertArrayEquals(big, XzUtils.decompressToBytes(xz));
    }

    @Test
    void fileIoErrors() {
        assertThrows(UncheckedIOException.class, () -> XzUtils.compress(new File("no-such.bin"), new File("o.xz")));
        assertThrows(UncheckedIOException.class, () -> XzUtils.decompress(new File("no-such.xz"), new File("o")));
        assertThrows(UncheckedIOException.class, () -> XzUtils.decompressToBytes(new File("no-such.xz")));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> XzUtils.compress((byte[]) null));
        assertThrows(NullPointerException.class, () -> XzUtils.decompress((byte[]) null));
        assertThrows(NullPointerException.class, () -> XzUtils.compress((java.io.InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> XzUtils.decompress((java.io.InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> XzUtils.compress((File) null, new File("x")));
        assertThrows(NullPointerException.class, () -> XzUtils.decompressToBytes((File) null));
    }
}

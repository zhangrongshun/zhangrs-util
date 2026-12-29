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

class Bzip2UtilsTest {

    private static final byte[] DATA = "bzip2 压缩解压测试数据 abcdefghijklmnopqrstuvwxyz 0123456789".getBytes(StandardCharsets.UTF_8);

    @Test
    void byteArrayRoundTrip() throws IOException {
        byte[][] datas = {new byte[0], "hello".getBytes(StandardCharsets.UTF_8), DATA, new byte[2000]};
        for (byte[] data : datas) {
            assertArrayEquals(data, Bzip2Utils.decompress(Bzip2Utils.compress(data)));
        }
    }

    @Test
    void compressWithBlockSizes() throws IOException {
        for (int blockSize : new int[]{1, 5, 9}) {
            assertArrayEquals(DATA, Bzip2Utils.decompress(Bzip2Utils.compress(DATA, blockSize)));
        }
        assertThrows(IllegalArgumentException.class, () -> Bzip2Utils.compress(DATA, 0));
        assertThrows(IllegalArgumentException.class, () -> Bzip2Utils.compress(DATA, 10));
    }

    @Test
    void streamRoundTrip() throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        Bzip2Utils.compress(new ByteArrayInputStream(DATA), compressed);
        ByteArrayOutputStream decompressed = new ByteArrayOutputStream();
        Bzip2Utils.decompress(new ByteArrayInputStream(compressed.toByteArray()), decompressed);
        assertArrayEquals(DATA, decompressed.toByteArray());
    }

    @Test
    void fileRoundTrip(@TempDir Path dir) throws IOException {
        byte[] big = new byte[100_000];
        for (int i = 0; i < big.length; i++) {
            big[i] = (byte) (i % 251);
        }
        File source = dir.resolve("data.bin").toFile();
        File bz = dir.resolve("data.bin.bz2").toFile();
        File back = dir.resolve("data.out").toFile();
        Files.write(source.toPath(), big);

        Bzip2Utils.compress(source, bz);
        assertTrue(bz.length() > 0 && bz.length() < source.length());
        Bzip2Utils.decompress(bz, back);
        assertArrayEquals(big, Files.readAllBytes(back.toPath()));
        assertArrayEquals(big, Bzip2Utils.decompressToBytes(bz));
    }

    @Test
    void fileIoErrors() {
        assertThrows(UncheckedIOException.class, () -> Bzip2Utils.compress(new File("no-such.bin"), new File("o.bz2")));
        assertThrows(UncheckedIOException.class, () -> Bzip2Utils.decompress(new File("no-such.bz2"), new File("o")));
        assertThrows(UncheckedIOException.class, () -> Bzip2Utils.decompressToBytes(new File("no-such.bz2")));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> Bzip2Utils.compress((byte[]) null));
        assertThrows(NullPointerException.class, () -> Bzip2Utils.decompress((byte[]) null));
        assertThrows(NullPointerException.class, () -> Bzip2Utils.compress((java.io.InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> Bzip2Utils.decompress((java.io.InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> Bzip2Utils.compress((File) null, new File("x")));
        assertThrows(NullPointerException.class, () -> Bzip2Utils.decompressToBytes((File) null));
    }
}

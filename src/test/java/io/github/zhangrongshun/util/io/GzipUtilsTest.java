package io.github.zhangrongshun.util.io;

import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GzipUtilsTest {

    private static final byte[] DATA = "gzip 压缩解压测试数据 abcdefghijklmnopqrstuvwxyz 0123456789".getBytes(StandardCharsets.UTF_8);

    @Test
    void byteArrayRoundTrip() throws IOException {
        byte[][] datas = {new byte[0], "hello".getBytes(StandardCharsets.UTF_8), DATA,
                new byte[1000]};
        for (byte[] data : datas) {
            byte[] gz = GzipUtils.compress(data);
            assertTrue(gz.length > 0);
            assertArrayEquals(data, GzipUtils.decompress(gz));
        }
    }

    @Test
    void compressWithLevels() throws IOException {
        for (int level : new int[]{0, 1, 6, 9, -1}) {
            byte[] gz = GzipUtils.compress(DATA, level);
            assertArrayEquals(DATA, GzipUtils.decompress(gz));
        }
        // 级别 0 不压缩但仍是合法 gzip，级别 9 通常更小
        byte[] gz0 = GzipUtils.compress(DATA, 0);
        byte[] gz9 = GzipUtils.compress(DATA, 9);
        assertTrue(gz0.length > gz9.length);
    }

    @Test
    void compressWithFileNameHeader() throws IOException {
        byte[] gz = GzipUtils.compress(DATA, "original.txt");
        assertArrayEquals(DATA, GzipUtils.decompress(gz));
        try (GzipCompressorInputStream in = new GzipCompressorInputStream(new ByteArrayInputStream(gz))) {
            assertEquals("original.txt", in.getMetaData().getFileName());
        }
    }

    @Test
    void streamRoundTripKeepsCallerStreamsOpen() throws IOException {
        // 记录 close 调用的包装流，验证 compress/decompress 不关闭调用方流
        TrackingOutputStream out = new TrackingOutputStream(new ByteArrayOutputStream());
        TrackingInputStream in = new TrackingInputStream(DATA);
        GzipUtils.compress(in, out);
        assertFalse(in.closed, "compress 不应关闭调用方输入流");
        assertFalse(out.closed, "compress 不应关闭调用方输出流");

        byte[] gz = out.baos.toByteArray();
        ByteArrayOutputStream decompressed = new ByteArrayOutputStream();
        TrackingInputStream gzIn = new TrackingInputStream(gz);
        TrackingOutputStream out2 = new TrackingOutputStream(decompressed);
        GzipUtils.decompress(gzIn, out2);
        assertFalse(gzIn.closed, "decompress 不应关闭调用方输入流");
        assertFalse(out2.closed, "decompress 不应关闭调用方输出流");
        assertArrayEquals(DATA, decompressed.toByteArray());
    }

    @Test
    void decompressConcatenatedMembers() throws IOException {
        byte[] gz1 = GzipUtils.compress("hello ".getBytes(StandardCharsets.UTF_8));
        byte[] gz2 = GzipUtils.compress("world".getBytes(StandardCharsets.UTF_8));
        byte[] concat = new byte[gz1.length + gz2.length];
        System.arraycopy(gz1, 0, concat, 0, gz1.length);
        System.arraycopy(gz2, 0, concat, gz1.length, gz2.length);
        assertArrayEquals("hello world".getBytes(StandardCharsets.UTF_8), GzipUtils.decompress(concat));
    }

    @Test
    void fileRoundTrip(@TempDir Path dir) throws IOException {
        // 大而可压缩的载荷，确保 gzip 输出明显小于源文件
        byte[] big = new byte[100_000];
        for (int i = 0; i < big.length; i++) {
            big[i] = (byte) (i % 251);
        }
        File source = dir.resolve("data.bin").toFile();
        File gz = dir.resolve("data.bin.gz").toFile();
        File back = dir.resolve("data.out").toFile();
        Files.write(source.toPath(), big);

        GzipUtils.compress(source, gz);
        assertTrue(gz.length() > 0 && gz.length() < source.length());
        GzipUtils.decompress(gz, back);
        assertArrayEquals(big, Files.readAllBytes(back.toPath()));
        assertArrayEquals(big, GzipUtils.decompressToBytes(gz));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> GzipUtils.compress(DATA, 10));
        assertThrows(IllegalArgumentException.class, () -> GzipUtils.compress(DATA, -2));
        assertThrows(NullPointerException.class, () -> GzipUtils.compress((byte[]) null));
        assertThrows(NullPointerException.class, () -> GzipUtils.decompress((byte[]) null));
        assertThrows(NullPointerException.class, () -> GzipUtils.compress(DATA, (String) null));
        assertThrows(NullPointerException.class, () -> GzipUtils.compress((InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> GzipUtils.compress(new ByteArrayInputStream(DATA), (OutputStream) null));
        assertThrows(NullPointerException.class, () -> GzipUtils.decompress((InputStream) null, new ByteArrayOutputStream()));
        assertThrows(NullPointerException.class, () -> GzipUtils.compress((File) null, new File("x")));
        assertThrows(NullPointerException.class, () -> GzipUtils.decompressToBytes((File) null));
    }

    /** 记录 close() 调用的输出流包装。 */
    private static final class TrackingOutputStream extends OutputStream {
        final ByteArrayOutputStream baos;
        boolean closed;

        TrackingOutputStream(ByteArrayOutputStream baos) {
            this.baos = baos;
        }

        @Override
        public void write(int b) {
            baos.write(b);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }

    /** 记录 close() 调用的输入流包装。 */
    private static final class TrackingInputStream extends InputStream {
        private final ByteArrayInputStream bais;
        boolean closed;

        TrackingInputStream(byte[] data) {
            this.bais = new ByteArrayInputStream(data);
        }

        @Override
        public int read() {
            return bais.read();
        }

        @Override
        public int read(byte[] b, int off, int len) {
            return bais.read(b, off, len);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}

package io.github.zhangrongshun.util.io;

import org.apache.commons.io.IOUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Files;

/**
 * 文件工具。
 */
public final class FileUtils {

    private FileUtils() {
    }

    /**
     * 打开文件并返回自定义行分隔符的行迭代器（迭代到文件末尾时自动关闭底层流）。
     *
     * @param file          文件
     * @param charset       字符集
     * @param lineSeparator 行分隔符，非空
     * @return 行迭代器（Closeable，建议 try-with-resources）
     * @throws IOException 打开文件失败或 lineSeparator 为空时抛出
     */
    public static CustomizedLineIterator customizedLineIterator(final File file, final Charset charset, String lineSeparator) throws IOException {
        if (lineSeparator == null || lineSeparator.isEmpty()) {
            throw new IOException("lineSeparator is Empty");
        }
        InputStream inputStream = null;
        try {
            inputStream = Files.newInputStream(file.toPath());
            return new CustomizedLineIterator(new InputStreamReader(inputStream, charset), lineSeparator);
        } catch (IOException ex) {
            IOUtils.closeQuietly(inputStream, ex::addSuppressed);
            throw ex;
        }
    }

}

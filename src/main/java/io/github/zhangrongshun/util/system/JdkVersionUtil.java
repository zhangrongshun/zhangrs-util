package io.github.zhangrongshun.util.system;

/**
 * JDK 版本工具类，用于判断当前运行的 JDK 版本。
 */
public class JdkVersionUtil {

    private JdkVersionUtil() {
    }

    private static final int MAJOR_VERSION;

    static {
        MAJOR_VERSION = parseMajorVersion(System.getProperty("java.version"));
    }

    /**
     * 解析 Java 版本字符串，获取主版本号。
     *
     * @param version Java 版本字符串，如 "1.8.0_292"、"11.0.12"、"17"
     */
    static int parseMajorVersion(String version) {
        if (version.startsWith("1.")) {
            // JDK 8 或更早版本，格式如 "1.8.0_292"
            return Integer.parseInt(version.substring(2, 3));
        }
        // JDK 9 或更新版本，格式如 "9.0.4"、"11.0.12"、"17"
        int dotIndex = version.indexOf('.');
        if (dotIndex != -1) {
            return Integer.parseInt(version.substring(0, dotIndex));
        }
        return Integer.parseInt(version);
    }

    /**
     * 判断当前 JDK 版本是否为 9 及以上。
     *
     * @return JDK 9 及以上返回 true
     */
    public static boolean isJdk9OrLater() {
        return MAJOR_VERSION >= 9;
    }

    /**
     * 获取当前 JDK 主版本号。
     *
     * @return JDK 主版本号（如 8、11、17、25）
     */
    public static int getMajorVersion() {
        return MAJOR_VERSION;
    }

}

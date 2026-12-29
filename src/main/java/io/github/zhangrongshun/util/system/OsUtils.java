package io.github.zhangrongshun.util.system;

import java.io.File;
import java.util.Locale;
import java.util.Objects;

/**
 * 操作系统检测工具（纯 JDK）。
 *
 * <p>基于 {@code System.getProperty("os.name")} 分类；分类逻辑集中在 {@link #classify(String)}
 * 便于测试，公开方法读取实际系统属性。</p>
 */
public final class OsUtils {

    /** 操作系统类型。 */
    public enum OsType {
        WINDOWS, LINUX, MAC, UNIX, UNKNOWN
    }

    private OsUtils() {
    }

    /** 当前操作系统类型。 */
    public static OsType current() {
        return classify(System.getProperty("os.name", ""));
    }

    /** 是否 Windows。 */
    public static boolean isWindows() {
        return current() == OsType.WINDOWS;
    }

    /** 是否 Linux。 */
    public static boolean isLinux() {
        return current() == OsType.LINUX;
    }

    /** 是否 macOS（含 darwin）。 */
    public static boolean isMac() {
        return current() == OsType.MAC;
    }

    /** 是否类 Unix（Linux/macOS/其他 Unix 衍生，不含 Windows）。 */
    public static boolean isUnix() {
        return isUnix(current());
    }

    /** 给定类型是否属类 Unix（不依赖真实系统，便于测试）。 */
    static boolean isUnix(OsType type) {
        return type == OsType.LINUX || type == OsType.MAC || type == OsType.UNIX;
    }

    /** 当前 OS 名称（{@code os.name}）。 */
    public static String osName() {
        return System.getProperty("os.name", "");
    }

    /** 当前架构（{@code os.arch}）。 */
    public static String osArch() {
        return System.getProperty("os.arch", "");
    }

    /** 平台行分隔符。 */
    public static String lineSeparator() {
        return System.lineSeparator();
    }

    /** 平台路径分隔符字符。 */
    public static char pathSeparatorChar() {
        return File.pathSeparatorChar;
    }

    /** 把 OS 名称字符串分类（不依赖真实系统，便于测试）。 */
    static OsType classify(String osName) {
        Objects.requireNonNull(osName, "osName");
        String lower = osName.toLowerCase(Locale.ROOT);
        if (lower.contains("windows")) {
            return OsType.WINDOWS;
        }
        if (lower.contains("mac") || lower.contains("darwin")) {
            return OsType.MAC;
        }
        if (lower.contains("linux")) {
            return OsType.LINUX;
        }
        if (lower.contains("unix") || lower.contains("aix") || lower.contains("solaris")
                || lower.contains("sunos") || lower.contains("hp-ux")) {
            return OsType.UNIX;
        }
        return OsType.UNKNOWN;
    }
}

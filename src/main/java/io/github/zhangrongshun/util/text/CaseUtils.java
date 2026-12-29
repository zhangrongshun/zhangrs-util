package io.github.zhangrongshun.util.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 命名格式转换工具（纯 JDK）：camelCase / PascalCase / snake_case / kebab-case / UPPER_SNAKE_CASE。
 *
 * <p>按非字母数字字符（下划线/连字符/空格/点等）与大小写边界分词：支持 lower→upper 边界
 * （{@code helloWorld → hello, World}）与缩写词边界（{@code HTTPServer → HTTP, Server}）。</p>
 */
public final class CaseUtils {

    private CaseUtils() {
    }

    /**
     * 转 camelCase：{@code hello_world → helloWorld}，{@code HelloWorld → helloWorld}，
     * {@code HTTPServer → httpServer}。
     */
    public static String toCamelCase(String input) {
        List<String> words = splitWords(input);
        if (words.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        sb.append(lowerFirst(words.get(0)));
        for (int i = 1; i < words.size(); i++) {
            sb.append(upperFirst(words.get(i)));
        }
        return sb.toString();
    }

    /** 转 PascalCase：{@code hello_world → HelloWorld}。 */
    public static String toPascalCase(String input) {
        List<String> words = splitWords(input);
        if (words.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (String word : words) {
            sb.append(upperFirst(word));
        }
        return sb.toString();
    }

    /** 转 snake_case：{@code helloWorld → hello_world}，{@code HTTPServer → http_server}。 */
    public static String toSnakeCase(String input) {
        return joinLower(splitWords(input), '_');
    }

    /** 转 kebab-case：{@code helloWorld → hello-world}。 */
    public static String toKebabCase(String input) {
        return joinLower(splitWords(input), '-');
    }

    /** 转 UPPER_SNAKE_CASE：{@code helloWorld → HELLO_WORLD}。 */
    public static String toUpperSnakeCase(String input) {
        List<String> words = splitWords(input);
        if (words.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) {
                sb.append('_');
            }
            sb.append(words.get(i).toUpperCase());
        }
        return sb.toString();
    }

    private static List<String> splitWords(String input) {
        Objects.requireNonNull(input, "input");
        List<String> words = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (!Character.isLetterOrDigit(c)) {
                flush(words, cur);
                continue;
            }
            if (cur.length() > 0) {
                char prev = cur.charAt(cur.length() - 1);
                boolean lowerToUpper = Character.isLowerCase(prev) && Character.isUpperCase(c);
                boolean acronymBoundary = Character.isUpperCase(prev) && Character.isUpperCase(c)
                        && i + 1 < input.length() && Character.isLowerCase(input.charAt(i + 1));
                if (lowerToUpper || acronymBoundary) {
                    flush(words, cur);
                }
            }
            cur.append(c);
        }
        flush(words, cur);
        return words;
    }

    private static void flush(List<String> words, StringBuilder cur) {
        if (cur.length() > 0) {
            words.add(cur.toString());
            cur.setLength(0);
        }
    }

    private static String joinLower(List<String> words, char delimiter) {
        if (words.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) {
                sb.append(delimiter);
            }
            sb.append(words.get(i).toLowerCase());
        }
        return sb.toString();
    }

    private static String lowerFirst(String s) {
        if (s.isEmpty()) {
            return s;
        }
        return Character.toLowerCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }

    private static String upperFirst(String s) {
        if (s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }
}

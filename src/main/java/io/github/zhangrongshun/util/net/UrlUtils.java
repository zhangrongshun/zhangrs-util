package io.github.zhangrongshun.util.net;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * URL query 参数工具：解析、构建、追加（application/x-www-form-urlencoded 规则，UTF-8）。
 */
public final class UrlUtils {

    private UrlUtils() {
    }

    /**
     * 解析 query 字符串为多值 Map（保持首次出现顺序，同名键聚合为 List）。
     *
     * <p>值按 x-www-form-urlencoded 规则解码（'+' 解码为空格）。无 {@code =} 的段值为空字符串，
     * 如 "a&amp;b=1" 解析为 a=[""], b=["1"]。</p>
     *
     * @param query 不含 '?' 的 query 字符串；null 或空返回空 Map
     * @return 多值参数 Map（LinkedHashMap，保持首次出现顺序）
     */
    public static Map<String, List<String>> parseQuery(String query) {
        if (query == null || query.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? pair.substring(0, eq) : pair;
            String value = eq >= 0 ? pair.substring(eq + 1) : "";
            result.computeIfAbsent(urlDecode(key), k -> new ArrayList<>()).add(urlDecode(value));
        }
        return result;
    }

    /**
     * 构建单值 query 字符串（无开头 '?'）。
     *
     * @param params 键值对；null 值序列化为空串，迭代顺序即输出顺序
     * @return params 为空时返回空字符串
     */
    public static String buildQuery(Map<String, ?> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, ?> entry : params.entrySet()) {
            if (!first) {
                builder.append('&');
            }
            first = false;
            builder.append(urlEncode(entry.getKey()));
            Object value = entry.getValue();
            // null 值序列化为空串（"k="）
            builder.append('=').append(urlEncode(value == null ? "" : String.valueOf(value)));
        }
        return builder.toString();
    }

    /**
     * 把参数追加到 URL：URL 已有 query 用 {@code '&'} 拼接，否则用 {@code '?'} 起始；params 为空时返回原 URL。
     *
     * @param url    URL
     * @param params 追加参数
     * @return 追加后的 URL
     */
    public static String appendQuery(String url, Map<String, ?> params) {
        Objects.requireNonNull(url, "url");
        String query = buildQuery(params);
        if (query.isEmpty()) {
            return url;
        }
        return url + (url.indexOf('?') >= 0 ? '&' : '?') + query;
    }

    /**
     * x-www-form-urlencoded 编码（UTF-8）：空格编码为 '+'；入参为 null 时返回 null。
     *
     * @param s 待编码字符串
     * @return 编码结果
     */
    public static String urlEncode(String s) {
        if (s == null) {
            return null;
        }
        try {
            return URLEncoder.encode(s, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 not supported", e);
        }
    }

    /**
     * x-www-form-urlencoded 解码（UTF-8）：'+' 解码为空格；入参为 null 时返回 null。
     *
     * @param s 待解码字符串
     * @return 解码结果
     */
    public static String urlDecode(String s) {
        if (s == null) {
            return null;
        }
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError("UTF-8 not supported", e);
        }
    }

    /**
     * 提取完整 URL 的 query 部分（不含开头 '?'）。
     *
     * <p>URL 无 query 或入参为 null 时返回空字符串（不会返回 null）。</p>
     *
     * @param url 完整 URL
     * @return query 字符串（不含 '?'）；无 query 时为空字符串
     */
    public static String extractQuery(String url) {
        if (url == null) {
            return "";
        }
        int q = url.indexOf('?');
        return q >= 0 ? url.substring(q + 1) : "";
    }

    /**
     * 去掉完整 URL 的 query 部分（含 '?'）。URL 无 query 或入参为 null 时原样返回。
     *
     * @param url 完整 URL
     * @return 不含 query 的 URL（null 入参返回 null）
     */
    public static String stripQuery(String url) {
        if (url == null) {
            return null;
        }
        int q = url.indexOf('?');
        return q >= 0 ? url.substring(0, q) : url;
    }

    /**
     * 解析完整 URL 的 query 参数（自动定位 '?' 之后的部分）。
     *
     * @param url 完整 URL；null 返回空 Map
     * @return 多值参数 Map（保持首次出现顺序）
     */
    public static Map<String, List<String>> parseUrlQuery(String url) {
        return parseQuery(extractQuery(url));
    }
}

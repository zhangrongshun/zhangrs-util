package io.github.zhangrongshun.util.net;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlUtilsTest {

    @Test
    void parsesSingleValuedQuery() {
        Map<String, java.util.List<String>> parsed = UrlUtils.parseQuery("a=1&b=2");
        assertEquals(2, parsed.size());
        assertEquals(Arrays.asList("1"), parsed.get("a"));
        assertEquals(Arrays.asList("2"), parsed.get("b"));
    }

    @Test
    void aggregatesDuplicateKeysPreservingOrder() {
        Map<String, java.util.List<String>> parsed = UrlUtils.parseQuery("a=1&b=2&a=3");
        assertEquals(2, parsed.size());
        assertEquals(Arrays.asList("a", "b"), new java.util.ArrayList<>(parsed.keySet()));
        assertEquals(Arrays.asList("1", "3"), parsed.get("a"));
        assertEquals(Arrays.asList("2"), parsed.get("b"));
    }

    @Test
    void decodesFormEncoding() {
        // '+' 解码为空格，%XX 解码为 UTF-8 字节
        Map<String, java.util.List<String>> parsed = UrlUtils.parseQuery("q=hello+world&kw=%E4%B8%AD%E6%96%87");
        assertEquals(Arrays.asList("hello world"), parsed.get("q"));
        assertEquals(Arrays.asList("中文"), parsed.get("kw"));
    }

    @Test
    void valuelessSegmentYieldsEmptyString() {
        Map<String, java.util.List<String>> parsed = UrlUtils.parseQuery("a&b=1");
        assertEquals(Arrays.asList(""), parsed.get("a"));
        assertEquals(Arrays.asList("1"), parsed.get("b"));
    }

    @Test
    void nullOrEmptyQueryYieldsEmptyMap() {
        assertTrue(UrlUtils.parseQuery(null).isEmpty());
        assertTrue(UrlUtils.parseQuery("").isEmpty());
    }

    @Test
    void buildsQueryInInsertionOrder() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("b", "2");
        params.put("a", "1");
        assertEquals("b=2&a=1", UrlUtils.buildQuery(params));
        assertEquals("", UrlUtils.buildQuery(null));
        assertTrue(UrlUtils.buildQuery(new LinkedHashMap<>()).isEmpty());
    }

    @Test
    void buildsQueryWithNullAndSpecialValues() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("k", null);
        params.put("q", "hello world");
        params.put("kw", "中文");
        assertEquals("k=&q=hello+world&kw=%E4%B8%AD%E6%96%87", UrlUtils.buildQuery(params));
    }

    @Test
    void buildThenParseRoundTrip() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("q", "hello world");
        params.put("kw", "中文值");
        Map<String, java.util.List<String>> parsed = UrlUtils.parseQuery(UrlUtils.buildQuery(params));
        assertEquals(Arrays.asList("hello world"), parsed.get("q"));
        assertEquals(Arrays.asList("中文值"), parsed.get("kw"));
    }

    @Test
    void appendsQueryToUrl() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("a", "1");
        assertEquals("http://x/y?a=1", UrlUtils.appendQuery("http://x/y", params));
        assertEquals("http://x/y?z=0&a=1", UrlUtils.appendQuery("http://x/y?z=0", params));
        assertEquals("http://x/y", UrlUtils.appendQuery("http://x/y", null));
    }

    @Test
    void encodeDecodeAreSymmetric() {
        assertEquals("hello+world", UrlUtils.urlEncode("hello world"));
        assertEquals("hello world", UrlUtils.urlDecode("hello+world"));
        assertEquals("%E4%B8%AD", UrlUtils.urlEncode("中"));
        assertEquals("中", UrlUtils.urlDecode("%E4%B8%AD"));
        assertNull(UrlUtils.urlDecode(null));
        assertNull(UrlUtils.urlEncode(null));
    }

    @Test
    void extractQueryReturnsPartWithoutQuestionMark() {
        assertEquals("a=1&b=2", UrlUtils.extractQuery("http://x/y?a=1&b=2"));
        assertEquals("", UrlUtils.extractQuery("http://x/y"));
        assertEquals("", UrlUtils.extractQuery("http://x/y?"));
        assertEquals("", UrlUtils.extractQuery(null));
    }

    @Test
    void stripQueryRemovesQueryPart() {
        assertEquals("http://x/y", UrlUtils.stripQuery("http://x/y?a=1&b=2"));
        assertEquals("http://x/y", UrlUtils.stripQuery("http://x/y"));
        assertNull(UrlUtils.stripQuery(null));
        // 与 buildQuery/appendQuery 组合可还原完整 URL
        Map<String, String> params = new LinkedHashMap<>();
        params.put("q", "中文");
        String withQuery = UrlUtils.appendQuery("http://x/y", params);
        assertEquals("http://x/y", UrlUtils.stripQuery(withQuery));
        assertEquals("q=%E4%B8%AD%E6%96%87", UrlUtils.extractQuery(withQuery));
    }

    @Test
    void parseUrlQueryParsesFullUrl() {
        Map<String, java.util.List<String>> parsed = UrlUtils.parseUrlQuery("http://x/y?a=1&b=2&a=3");
        assertEquals(Arrays.asList("1", "3"), parsed.get("a"));
        assertEquals(Arrays.asList("2"), parsed.get("b"));
        assertTrue(UrlUtils.parseUrlQuery("http://x/y").isEmpty());
        assertTrue(UrlUtils.parseUrlQuery(null).isEmpty());
    }
}

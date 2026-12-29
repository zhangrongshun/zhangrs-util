package io.github.zhangrongshun.util.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CaseUtilsTest {

    @Test
    void toCamelCase() {
        assertEquals("helloWorld", CaseUtils.toCamelCase("hello_world"));
        assertEquals("helloWorld", CaseUtils.toCamelCase("hello-world"));
        assertEquals("helloWorld", CaseUtils.toCamelCase("HelloWorld"));
        assertEquals("helloWorld", CaseUtils.toCamelCase("hello world"));
        assertEquals("helloWorld", CaseUtils.toCamelCase("hello.world"));
        assertEquals("helloWorld", CaseUtils.toCamelCase("Hello_World"));
        assertEquals("httpServer", CaseUtils.toCamelCase("HTTPServer"));
        assertEquals("parseUrl", CaseUtils.toCamelCase("parseURL"));
        assertEquals("", CaseUtils.toCamelCase(""));
        assertEquals("", CaseUtils.toCamelCase("___"));
    }

    @Test
    void toPascalCase() {
        assertEquals("HelloWorld", CaseUtils.toPascalCase("hello_world"));
        assertEquals("HelloWorld", CaseUtils.toPascalCase("helloWorld"));
        assertEquals("HelloWorld", CaseUtils.toPascalCase("hello world"));
        assertEquals("HttpServer", CaseUtils.toPascalCase("HTTPServer"));
    }

    @Test
    void toSnakeCase() {
        assertEquals("hello_world", CaseUtils.toSnakeCase("helloWorld"));
        assertEquals("hello_world", CaseUtils.toSnakeCase("HelloWorld"));
        assertEquals("hello_world", CaseUtils.toSnakeCase("hello-world"));
        assertEquals("hello_world", CaseUtils.toSnakeCase("hello world"));
        assertEquals("http_server", CaseUtils.toSnakeCase("HTTPServer"));
        assertEquals("v1_2", CaseUtils.toSnakeCase("v1.2"));
    }

    @Test
    void toKebabCase() {
        assertEquals("hello-world", CaseUtils.toKebabCase("helloWorld"));
        assertEquals("http-server", CaseUtils.toKebabCase("HTTPServer"));
    }

    @Test
    void toUpperSnakeCase() {
        assertEquals("HELLO_WORLD", CaseUtils.toUpperSnakeCase("helloWorld"));
        assertEquals("HTTP_SERVER", CaseUtils.toUpperSnakeCase("HTTPServer"));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> CaseUtils.toCamelCase(null));
        assertThrows(NullPointerException.class, () -> CaseUtils.toPascalCase(null));
        assertThrows(NullPointerException.class, () -> CaseUtils.toSnakeCase(null));
        assertThrows(NullPointerException.class, () -> CaseUtils.toKebabCase(null));
        assertThrows(NullPointerException.class, () -> CaseUtils.toUpperSnakeCase(null));
    }
}

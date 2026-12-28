package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;

class ObjectUtilsTest {

    @Test
    void deepClonesMutableObject() throws IOException {
        ArrayList<String> original = new ArrayList<>(Arrays.asList("a", "b"));
        ArrayList<String> copy = ObjectUtils.clone(original);

        assertEquals(original, copy);
        assertNotSame(original, copy);
        // 深拷贝：修改副本不影响原对象
        copy.add("c");
        assertEquals(2, original.size());
        assertEquals(3, copy.size());
    }

    @Test
    void nullSafe() throws IOException {
        assertNull(ObjectUtils.clone(null));
    }

    @Test
    void uncheckedCastReturnsSameObject() {
        Object value = "x";
        String casted = ObjectUtils.uncheckedCast(value);
        assertEquals("x", casted);
    }
}

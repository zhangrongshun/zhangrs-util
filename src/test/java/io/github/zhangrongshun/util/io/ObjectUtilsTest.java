package io.github.zhangrongshun.util.io;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void serializeDeserializeRoundTrip() throws IOException {
        byte[] bytes = ObjectUtils.serialize("hello, 对象");
        assertEquals("hello, 对象", ObjectUtils.deserialize(bytes));

        ArrayList<String> list = new ArrayList<>(Arrays.asList("a", "b"));
        byte[] listBytes = ObjectUtils.serialize(list);
        assertEquals(list, ObjectUtils.deserialize(listBytes));

        assertNull(ObjectUtils.serialize(null));
        assertNull(ObjectUtils.deserialize(null));
    }

    @Test
    void deserializeRejectsCorruptData() {
        assertThrows(IOException.class, () -> ObjectUtils.deserialize(new byte[]{1, 2, 3}));
    }
}

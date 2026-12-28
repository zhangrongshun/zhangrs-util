package io.github.zhangrongshun.util.io;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

/**
 * 对象工具。
 */
public class ObjectUtils {

    /**
     * 通过 Java 序列化实现对象深拷贝（对象及其引用到的所有对象必须实现 {@link Serializable}）。
     *
     * @throws IOException 序列化/反序列化失败时抛出
     */
    public static <T extends Serializable> T clone(T obj) throws IOException {
        if (obj == null) {
            return null;
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream)) {
            objectOutputStream.writeObject(obj);
        }
        try (ObjectInputStream objectInputStream =
                     new ObjectInputStream(new ByteArrayInputStream(byteArrayOutputStream.toByteArray()))) {
            return uncheckedCast(objectInputStream.readObject());
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    /**
     * 不经检查的类型转换。
     */
    @SuppressWarnings("unchecked")
    public static <T> T uncheckedCast(Object obj) {
        return (T) obj;
    }

}

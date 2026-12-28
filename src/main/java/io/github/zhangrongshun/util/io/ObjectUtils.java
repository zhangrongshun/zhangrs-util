package io.github.zhangrongshun.util.io;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

/**
 * 对象工具：基于 Java 序列化的深拷贝与序列化互转。
 */
public final class ObjectUtils {

    private ObjectUtils() {
    }

    /**
     * 通过 Java 序列化实现对象深拷贝（对象及其引用到的所有对象必须实现 {@link Serializable}）。
     *
     * @param obj 待拷贝对象；null 返回 null
     * @param <T> 对象类型
     * @return 深拷贝副本
     * @throws IOException 序列化/反序列化失败时抛出
     */
    public static <T extends Serializable> T clone(T obj) throws IOException {
        if (obj == null) {
            return null;
        }
        return uncheckedCast(deserialize(serialize(obj)));
    }

    /**
     * 序列化为字节数组。
     *
     * @param obj 对象；null 返回 null
     * @return 序列化字节；obj 为 null 时返回 null
     * @throws IOException 序列化失败（对象不可序列化等）时抛出
     */
    public static byte[] serialize(Serializable obj) throws IOException {
        if (obj == null) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(out)) {
            objectOutputStream.writeObject(obj);
        }
        return out.toByteArray();
    }

    /**
     * 反序列化 {@link #serialize(Serializable)} 生成的字节数组。
     *
     * @param bytes 序列化字节；null 返回 null
     * @param <T>   目标类型
     * @return 反序列化对象；bytes 为 null 时返回 null
     * @throws IOException 反序列化失败（类缺失、数据损坏）时抛出
     */
    public static <T> T deserialize(byte[] bytes) throws IOException {
        if (bytes == null) {
            return null;
        }
        try (ObjectInputStream objectInputStream = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return uncheckedCast(objectInputStream.readObject());
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    /**
     * 不经检查的类型转换。
     *
     * @param obj 待转换对象
     * @param <T> 目标类型
     * @return 强转后的对象
     */
    @SuppressWarnings("unchecked")
    public static <T> T uncheckedCast(Object obj) {
        return (T) obj;
    }

}

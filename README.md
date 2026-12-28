# zhangrs-util

个人 Java 工具库（JDK 8+，Apache License 2.0）。

## 模块总览

| 包 | 类 | 说明 |
|---|---|---|
| `io.github.zhangrongshun.util` | `DigitUtils` | long ↔ 2~62 进制字符串互转（≤36 进制直接复用 JDK，与 `Long.toString`/`Long.parseLong` 兼容） |
| `io.github.zhangrongshun.util` | `LongRadixConverter` | 枚举式进制转换器：16/36/62 进制 × 大小写优先两种字母表，支持定长补零输出 |
| `io.github.zhangrongshun.util` | `PasswordGenerator` | 密码生成：`SecureRandom`，保证大小写/数字/特殊字符各至少一个、首字符为字母、相邻不重复 |
| `io.github.zhangrongshun.util` | `JdkVersionUtil` | 运行时 JDK 版本判断 |
| `io.github.zhangrongshun.util.codec` | `BaseNCoder` | 把字节视为无符号大整数做 16/36 进制数值编码（BigInteger 语义，前导零字节不保留） |
| `io.github.zhangrongshun.util.codec` | `Base32Coder` | Base32 / Base32Hex 编解码（commons-codec） |
| `io.github.zhangrongshun.util.io` | `CustomizedLineIterator` / `FileUtils` / `ExtFiles` | 自定义行分隔符的逐行读取（迭代器 / Stream 两种形式） |
| `io.github.zhangrongshun.util.io` | `TarUtils` | 目录/文件 tar 打包（GNU 长文件名，条目名统一 POSIX 风格） |
| `io.github.zhangrongshun.util.io` | `ObjectUtils` | 基于 Java 序列化的深拷贝 |
| `io.github.zhangrongshun.util.math` | `NumberUtils` | 任意精度进制转换（BigInteger） |
| `io.github.zhangrongshun.util.ratelimit` | `RateLimiterWrapper` | Guava RateLimiter 的 Builder 包装，支持运行期改速率 |
| `io.github.zhangrongshun.util.ratelimit` | `RateLimitOutputStream` | 限速输出流（令牌桶，桶容量为 1 秒配额） |
| `io.github.zhangrongshun.util.sm` | `Sm3Utils` / `Sm4Utils` | 国密 SM3 摘要、HMAC-SM3、SM4 ECB/CBC（BouncyCastle） |

## 快速上手

### 进制转换

```java
// 62 进制（字母表 0-9 a-z A-Z）
String s = DigitUtils.toString(Long.MAX_VALUE, 62);          // "aZl8N0y58M7"
long v = DigitUtils.parseLong(s, 62);

// ≤36 进制与 JDK 完全兼容
DigitUtils.toString(255L, 16);                                // "ff"
DigitUtils.parseLong("ff", 16);                               // 255

// 定长输出（枚举实例）
LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(100L, 8);   // "0000002S"
LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(100L, 4);   // "001C"
```

### 自定义行分隔符读取

```java
// 迭代器
try (CustomizedLineIterator it = FileUtils.customizedLineIterator(
        new File("data.log"), StandardCharsets.UTF_8, "\r\n")) {
    while (it.hasNext()) {
        process(it.next());
    }
}

// Stream（语义同 Files.lines）
try (Stream<String> lines = ExtFiles.lines(path, StandardCharsets.UTF_8, "\r\n")) {
    lines.forEach(this::process);
}
```

### tar 打包

```java
// 把 workPath 下的 2.json、020 目录打包到 D:\out.tar
TarUtils.tar(Paths.get("D:\\data"), Paths.get("D:\\out.tar"), "2.json", "020");
```

### 国密

```java
byte[] digest = Sm3Utils.hash("abc".getBytes(StandardCharsets.UTF_8));
byte[] mac = Sm3Utils.hmac(key, data);

byte[] key = "1234567890abcdef".getBytes(StandardCharsets.UTF_8); // 16 字节
byte[] ct = Sm4Utils.encryptEcbPadding(data, key);
byte[] pt = Sm4Utils.decryptEcbPadding(ct, key);

// CBC（随机 IV 前置在密文中）
byte[] ct2 = Sm4Utils.encryptCbcPadding(data, key);
byte[] pt2 = Sm4Utils.decryptCbcPadding(ct2, key);
```

### 限速

```java
RateLimiterWrapper limiter = RateLimiterWrapper.builder()
        .permitsPerSecond(100)
        .warmupPeriod(Duration.ofSeconds(10))
        .build();
limiter.acquire();
limiter.updateRate(200); // 运行期调整

// 输出流限速：每秒最多 64 KiB
OutputStream out = new RateLimitOutputStream(fileOut, 64 * 1024);
```

## 构建

```bash
mvn test
```

依赖通过 Maven 中央仓库解析（内置阿里云镜像加速，见 `pom.xml` 中 `repositories` 配置）。

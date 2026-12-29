# zhangrs-util

个人 Java 工具库（JDK 8+，Apache License 2.0）。

## 模块总览

| 包 | 类 | 说明 |
|---|---|---|
| `io.github.zhangrongshun.util.math` | `DigitUtils` | long ↔ 2~62 进制字符串互转（≤36 进制直接复用 JDK，与 `Long.toString`/`Long.parseLong` 兼容） |
| `io.github.zhangrongshun.util.math` | `LongRadixConverter` | 枚举式进制转换器：16/36/62 进制 × 大小写优先两种字母表，支持定长补零输出 |
| `io.github.zhangrongshun.util.text` | `PasswordGenerator` | 密码生成：`SecureRandom`，保证大小写/数字/特殊字符各至少一个、首字符为字母、相邻不重复，可排除易混淆字符（i l o I O 0 1） |
| `io.github.zhangrongshun.util.text` | `RandomStringGenerator` | 指定字母表的随机字符串生成（可注入随机源，`nextAlphanumeric` 快捷方法） |
| `io.github.zhangrongshun.util.id` | `UUIDUtils` | UUID 字符串校验/解析、16 字节与无填充 URL Base64 编解码、32 位去横线十六进制 |
| `io.github.zhangrongshun.util.system` | `JdkVersionUtil` | 运行时 JDK 版本判断 |
| `io.github.zhangrongshun.util.system` | `OsUtils` | 操作系统检测：`isWindows`/`isLinux`/`isMac`/`isUnix`、OS 名称/架构、行/路径分隔符 |
| `io.github.zhangrongshun.util.codec` | `BaseNCoder` | 把字节视为无符号大整数做 16/36/62 进制数值编码（BigInteger 语义，前导零字节不保留） |
| `io.github.zhangrongshun.util.codec` | `Base32Coder` | Base32 / Base32Hex 编解码（commons-codec） |
| `io.github.zhangrongshun.util.codec` | `HexUtils` | 十六进制编解码（位对齐语义，保留前导零字节，小写/大写两种字母表） |
| `io.github.zhangrongshun.util.codec` | `Base58Coder` | Base58 编解码（Bitcoin 字母表，保留前导零字节，非法字符/易混淆字符 0 O I l 拒绝） |
| `io.github.zhangrongshun.util.format` | `ByteSizeUtils` | 字节大小格式化/解析（1024 进制，支持 KB/KiB/K 等后缀） |
| `io.github.zhangrongshun.util.io` | `CustomizedLineIterator` / `FileUtils` / `ExtFiles` | 自定义行分隔符的逐行读取（迭代器 / Stream），`readString`/`writeString`（Java 11 API 的 Java 8 兼容版） |
| `io.github.zhangrongshun.util.io` | `TarUtils` | 目录/文件 tar 打包与解包（GNU 长文件名，解包含 Zip-Slip 越界防护） |
| `io.github.zhangrongshun.util.io` | `GzipUtils` | gzip 压缩/解压（commons-compress），内存/流/文件三种入口，支持文件名头与串联成员、级别 -1~9 |
| `io.github.zhangrongshun.util.io` | `ZipUtils` | 目录/文件 zip 打包与解包（Zip-Slip 越界防护，目录条目以 '/' 结尾，用 ZipFile 随机读解压） |
| `io.github.zhangrongshun.util.io` | `Bzip2Utils` | bzip2 压缩/解压（commons-compress 内建），块大小 1~9，内存/流/文件三种入口 |
| `io.github.zhangrongshun.util.io` | `XzUtils` | XZ（LZMA2）压缩/解压（commons-compress + `org.tukaani:xz`），预设 0~9、串联流，内存/流/文件三种入口 |
| `io.github.zhangrongshun.util.io` | `SevenZUtils` | 7z 归档打包/解包（commons-compress + `org.tukaani:xz`，LZMA2 默认），Zip-Slip 防护 |
| `io.github.zhangrongshun.util.io` | `ObjectUtils` | 基于 Java 序列化的深拷贝、`serialize`/`deserialize` |
| `io.github.zhangrongshun.util.math` | `NumberUtils` | 任意精度进制转换（BigInteger） |
| `io.github.zhangrongshun.util.math` | `BitUtils` | 位运算：位域抽取/区间置清/popcount/循环移位/位反转/字节序翻转（位 0 为最低位） |
| `io.github.zhangrongshun.util.net` | `UrlUtils` | URL query 解析/构建/追加与 URL 级助手 `extractQuery`/`stripQuery`/`parseUrlQuery`（x-www-form-urlencoded，UTF-8） |
| `io.github.zhangrongshun.util.net` | `IpUtils` | IPv4/IPv6 解析（无 DNS）、字节互转、CIDR 子网判断；多网段判定 `isInSubnet(ip, Collection)`、最长前缀/最短路径法 `mostSpecificSubnet` 与可复用 `CidrTrie` |
| `io.github.zhangrongshun.util.net` | `PortUtils` | 端口探测：`findFreePort`（系统分配/指定范围扫描）、`isPortAvailable`（ServerSocket 绑定探测） |
| `io.github.zhangrongshun.util.net` | `TcpProbe` | 远程 TCP 端口连通性探测：`isConnectable(host, port[, timeout])`（连接失败/超时/解析失败→false）、`probe(...)`（含连接耗时毫秒） |
| `io.github.zhangrongshun.util.ratelimit` | `RateLimiterWrapper` | Guava RateLimiter 的 Builder 包装，支持运行期改速率 |
| `io.github.zhangrongshun.util.ratelimit` | `RateLimitOutputStream` / `RateLimitInputStream` | 限速输出/输入流（令牌桶，桶容量为 1 秒配额） |
| `io.github.zhangrongshun.util.ratelimit` | `TokenBucket` | 通用令牌桶原语（可注入时钟，亚令牌精度按时间累积） |
| `io.github.zhangrongshun.util.id` | `SnowflakeIdGenerator` | 雪花算法 ID 生成器（41 位时间戳 + 10 位机器 ID + 12 位序列号，时钟可注入，`parts(long)` 解析各组成部分） |
| `io.github.zhangrongshun.util.retry` | `RetryUtils` | 指数退避重试执行（可注入等待策略便于测试） |
| `io.github.zhangrongshun.util.sm` | `Sm2Utils` | SM2 非对称加解密（C1C3C2/C1C2C3）与 SM3 签名（DER/64 字节 `r||s`），密钥 X.509/PKCS#8 编解码 |
| `io.github.zhangrongshun.util.sm` | `Sm3Utils` | 国密 SM3 摘要、HMAC-SM3；字符串/输入流/文件（流式分块）摘要 |
| `io.github.zhangrongshun.util.sm` | `Sm4Utils` | SM4 ECB/CBC（自动或显式 IV）、随机密钥/IV 生成（BouncyCastle） |
| `io.github.zhangrongshun.util.crypto` | `AesUtils` | AES 对称加解密：ECB/CBC/GCM（128 位标签、可选 AAD），显式/自动 IV，随机密钥/IV 生成（JDK JCE） |
| `io.github.zhangrongshun.util.crypto` | `RsaUtils` | RSA 非对称加解密（PKCS#1 v1.5）与 SHA256withRSA 签名，密钥 X.509/PKCS#8 编解码、模数读取（JDK JCE） |
| `io.github.zhangrongshun.util.time` | `TimeUtils` | epoch ↔ ISO-8601 互转、人类可读时长（中文单位） |
| `io.github.zhangrongshun.util.time` | `DateUtils` | `java.util.Date` ↔ `java.time` 互转、`yyyy-MM-dd`/`yyyy-MM-dd HH:mm:ss` 及自定义模式格式化/严格解析 |
| `io.github.zhangrongshun.util.resilience` | （弹性由 Resilience4j 提供） | 通过 `resilience4j-circuitbreaker` 依赖使用 `io.github.resilience4j.circuitbreaker.CircuitBreaker`（失败率/滑动窗口/慢调用/指标，比自研实现完整） |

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
LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(100L, 4);   // "001c"
```

### 十六进制编解码

```java
// 位对齐语义，保留前导零字节（与 BaseNCoder 的数值语义不同）
String hex = HexUtils.encode(new byte[]{0x00, 0x0F});   // "000f"
String hexUpper = HexUtils.encodeUpper(new byte[]{0x0A}); // "0A"
byte[] raw = HexUtils.decode("000F");                    // {0x00, 0x0F}

// 字节大小格式化/解析
String human = ByteSizeUtils.format(1536);   // "1.5 KB"
long bytes = ByteSizeUtils.parse("2G");      // 2147483648
```

### Base58 编解码

```java
// Bitcoin 字母表（去掉易混淆的 0 O I l）；保留前导零字节，每个前导 0x00 输出一个 '1'
String enc = Base58Coder.encode("Hello".getBytes(StandardCharsets.UTF_8));
byte[] raw = Base58Coder.decode(enc);

Base58Coder.encode(new byte[]{0, 0, 1});    // "112"
Base58Coder.decode("1112");                 // {0x00, 0x00, 0x00, 0x01}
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

// 整文件读写（Java 11 Files.readString/writeString 的 Java 8 版）
String text = ExtFiles.readString(path, StandardCharsets.UTF_8);
ExtFiles.writeString(path, "新内容", StandardCharsets.UTF_8);
```

### tar 打包与解包

```java
// 把 workPath 下的 2.json、020 目录打包到 D:\out.tar
TarUtils.tar(Paths.get("D:\\data"), Paths.get("D:\\out.tar"), "2.json", "020");

// 解包（自动创建目标目录，拒绝越界条目路径）
TarUtils.untar(Paths.get("D:\\out.tar"), Paths.get("D:\\extracted"));
```

### 国密

```java
byte[] digest = Sm3Utils.hash("abc".getBytes(StandardCharsets.UTF_8));
byte[] mac = Sm3Utils.hmac(key, data);

byte[] key = Sm4Utils.generateKey();                            // 随机 16 字节密钥
byte[] ct = Sm4Utils.encryptEcbPadding(data, key);
byte[] pt = Sm4Utils.decryptEcbPadding(ct, key);

// CBC（随机 IV 前置在密文中）
byte[] ct2 = Sm4Utils.encryptCbcPadding(data, key);
byte[] pt2 = Sm4Utils.decryptCbcPadding(ct2, key);
```

### SM2 非对称加解密与签名

```java
KeyPair kp = Sm2Utils.generateKeyPair();                     // sm2p256v1 曲线

// 加解密（默认 C1C3C2，GM/T 标准格式）
byte[] ct = Sm2Utils.encrypt(kp.getPublic(), data);
byte[] pt = Sm2Utils.decrypt(kp.getPrivate(), ct);
byte[] ct2 = Sm2Utils.encrypt(kp.getPublic(), data, Sm2Utils.CipherMode.C1C2C3);

// 签名：DER 或 64 字节 r||s 裸签名
byte[] der = Sm2Utils.sign(kp.getPrivate(), data);
boolean ok = Sm2Utils.verify(kp.getPublic(), data, der);
byte[] raw = Sm2Utils.signRaw(kp.getPrivate(), data);        // 64 字节
boolean ok2 = Sm2Utils.verifyRaw(kp.getPublic(), data, raw);

// 密钥存储/传输：X.509 / PKCS#8 编解码
byte[] pubEnc = Sm2Utils.encodePublicKey(kp.getPublic());
byte[] privEnc = Sm2Utils.encodePrivateKey(kp.getPrivate());
PublicKey pub = Sm2Utils.decodePublicKey(pubEnc);
PrivateKey priv = Sm2Utils.decodePrivateKey(privEnc);

// SM3 流式/文件摘要（大文件内存安全）
byte[] digest = Sm3Utils.hashFile(new File("big.bin"));
byte[] mac2 = Sm3Utils.hmac(key, data);
byte[] iv = Sm4Utils.generateIv();                           // 显式 IV
byte[] ct3 = Sm4Utils.encryptCbcPadding(data, key, iv);
```

### 标准加密（AES / RSA）

```java
// AES：ECB/CBC/GCM，与国密 Sm4Utils 对称互补
byte[] aesKey = AesUtils.generateKey(128);                   // 128/192/256 位
byte[] iv = AesUtils.generateIv();                           // 16 字节
byte[] ct = AesUtils.encryptCbc(data, aesKey, iv);           // 纯密文
byte[] pt = AesUtils.decryptCbc(ct, aesKey, iv);
byte[] ctAuto = AesUtils.encryptGcm(data, aesKey);           // IV||密文||标签，认证加密
byte[] ptAuto = AesUtils.decryptGcm(ctAuto, aesKey);

// RSA：加密 + SHA256withRSA 签名
KeyPair rsa = RsaUtils.generateKeyPair(2048);                // 建议 ≥2048 位
byte[] enc = RsaUtils.encrypt(rsa.getPublic(), smallData);   // 明文 ≤ keySize/8-11 字节
byte[] dec = RsaUtils.decrypt(rsa.getPrivate(), enc);
byte[] sig = RsaUtils.sign(rsa.getPrivate(), data);
boolean ok = RsaUtils.verify(rsa.getPublic(), data, sig);
```

### gzip 压缩与解压

```java
byte[] gz = GzipUtils.compress(data);                        // 内存
byte[] data = GzipUtils.decompress(gz);
byte[] gz9 = GzipUtils.compress(data, 9);                    // 级别 -1~9，0 不压缩
byte[] gzNamed = GzipUtils.compress(data, "report.txt");     // gzip 头写原始文件名

// 流式（不关闭调用方流）
GzipUtils.compress(in, out, 6);
GzipUtils.decompress(gzIn, out);

// 文件（IO 错误包装为 UncheckedIOException）
GzipUtils.compress(new File("a.txt"), new File("a.txt.gz"));
GzipUtils.decompress(new File("a.txt.gz"), new File("b.txt"));
byte[] all = GzipUtils.decompressToBytes(new File("a.txt.gz"));
```

### zip 打包与解包

```java
// 把 workPath 下的 a.txt、sub 目录打包到 D:\out.zip
ZipUtils.zip(Paths.get("D:\\data"), Paths.get("D:\\out.zip"), "a.txt", "sub");

// 解包（自动创建目标目录，拒绝越界条目路径）
ZipUtils.unzip(Paths.get("D:\\out.zip"), Paths.get("D:\\extracted"));
```

### bzip2 / xz / 7z

```java
// bzip2（块大小 1~9）与 xz（预设 0~9），与 gzip 同构
byte[] bz = Bzip2Utils.compress(data);
byte[] data2 = Bzip2Utils.decompress(bz);
byte[] xz = XzUtils.compress(data, 9);           // 压缩率最高
byte[] data3 = XzUtils.decompress(xz);
Bzip2Utils.compress(new File("a.txt"), new File("a.txt.bz2"));
XzUtils.decompress(new File("a.txt.xz"), new File("b.txt"));

// 7z：目录打包与解包（与 zip 同构）
SevenZUtils.compress(Paths.get("D:\\data"), Paths.get("D:\\out.7z"), "a.txt", "sub");
SevenZUtils.decompress(Paths.get("D:\\out.7z"), Paths.get("D:\\extracted"));
```

### IP 地址与 UUID

```java
// IP 解析与子网判断
boolean ok = IpUtils.isValid("192.168.1.5");                 // IPv4/IPv6 通用
boolean v6 = IpUtils.isIpv6("2001:db8::1");
long v4 = IpUtils.ipv4ToLong("192.168.1.1");                 // 3232235777
String dotted = IpUtils.longToIpv4(3232235777L);
byte[] addr = IpUtils.toBytes("2001:db8::1");                // 16 字节（IPv4 为 4 字节）
boolean inNet = IpUtils.isInSubnet("192.168.1.5", "192.168.1.0/24");   // true
boolean inNet6 = IpUtils.isInSubnet("2001:db8::5", "2001:db8::/64");   // true

// 多网段判定与最长前缀（路由最短路径法）
boolean inAny = IpUtils.isInSubnet("10.1.2.3",
        Arrays.asList("10.0.0.0/8", "192.168.0.0/16"));                // true
String best = IpUtils.mostSpecificSubnet("10.1.2.3",
        "10.0.0.0/8", "10.1.0.0/16", "10.1.2.0/24");                  // "10.1.2.0/24"
IpUtils.CidrTrie trie = IpUtils.CidrTrie.of("10.0.0.0/8", "2001:db8::/64");
boolean hit = trie.isInSubnet("10.1.2.3");                             // 一次构建多次查询

// UUID
UUID uuid = UUIDUtils.randomUuid();                          // 随机 UUID
String hex32 = UUIDUtils.randomUuidNoDashes();               // 32 位十六进制
UUID parsed = UUIDUtils.fromString("550e8400-e29b-41d4-a716-446655440000");
byte[] uuidBytes = UUIDUtils.toBytes(uuid);                  // 16 字节
String b64 = UUIDUtils.toBase64(uuid);                       // 22 字符 URL Base64
UUID back = UUIDUtils.fromBase64(b64);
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

// 输入流限速
InputStream in = new RateLimitInputStream(fileIn, 64 * 1024);

// 通用令牌桶
TokenBucket bucket = new TokenBucket(100, 10); // 容量 100，速率 10 个/秒
bucket.acquire(3);
bucket.tryAcquire(2);
```

### 重试

```java
// 失败后指数退避重试（间隔 100ms、200ms、400ms...）
String result = RetryUtils.execute(5, 100, () -> callRemoteService());

// 动作可抛受检异常时用 executeChecked
String result2 = RetryUtils.executeChecked(5, 100, () -> callRemoteServiceChecked());

// 等待被中断时立即终止重试并恢复中断标记
```

### ID 生成

```java
// 雪花 ID：不同实例配置不同 machineId（0~1023）
SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1);
long id = generator.nextId();

// 与进制转换配合得到短字符串
String shortId = DigitUtils.toString(id, 62);

// 解析 ID 组成部分（时间戳、机器 ID、序列号）
SnowflakeIdGenerator.SnowflakeParts parts = generator.parts(id);
long timestamp = parts.timestampMillis(); // 生成时的毫秒时间戳
```

### URL 处理

```java
Map<String, List<String>> params = UrlUtils.parseQuery("a=1&b=hello+world&a=2");
// {a=[1, 2], b=[hello world]}

Map<String, String> extra = new LinkedHashMap<>();
extra.put("page", "2");
String url = UrlUtils.appendQuery("https://example.com/list?kw=中文", extra);
// https://example.com/list?kw=%E4%B8%AD%E6%96%87&page=2

// URL 级助手
String query = UrlUtils.extractQuery(url);            // "kw=%E4%B8%AD%E6%96%87&page=2"
String base = UrlUtils.stripQuery(url);               // "https://example.com/list"
Map<String, List<String>> fromUrl = UrlUtils.parseUrlQuery(url); // 等价于 parseQuery(extractQuery(url))
```

### 密码与随机字符串

```java
String pwd = PasswordGenerator.generate(12);        // 含易混淆字符
String safe = PasswordGenerator.generate(12, true); // 排除 i l o I O 0 1

String id = RandomStringGenerator.nextAlphanumeric(8);   // "aZ3kP9xQ"
String hex = RandomStringGenerator.of("0123456789abcdef").next(16);
RandomStringGenerator seeded = new RandomStringGenerator("01", new Random(42)); // 可重现输出
```

### 位运算 / 时长 / 熔断器（Resilience4j）

```java
// 位运算：位 0 为最低位；extract 适合解析雪花 ID 这类位字段布局
long id = (3L << 22) | (2L << 12) | 1L;
long sequence = BitUtils.extract(id, 0, 12);   // 1
long machine  = BitUtils.extract(id, 12, 10);  // 2
long ts       = BitUtils.extract(id, 22, 41);  // 3
long swapped  = BitUtils.endianSwap(0x01020304); // 0x04030201

// 时长：人类可读 + ISO-8601 互转
String human = TimeUtils.humanizeDuration(Duration.ofSeconds(3661)); // "1小时 1分 1秒"
String iso   = TimeUtils.formatMillis(1234567890123L);               // "2009-02-13T23:31:30.123Z"
long back    = TimeUtils.parseInstant(iso);

// 熔断：Resilience4j（依赖 resilience4j-circuitbreaker，失败率/滑动窗口/慢调用/指标齐全）
CircuitBreaker breaker = CircuitBreakerRegistry.ofDefaults()
        .circuitBreaker("external-api");
String result = breaker.executeSupplier(() -> externalCall());
```

## 构建

仓库自带 Maven Wrapper，无需安装 Maven（仅要求 JDK 8+ 在 PATH 上）：

```bash
./mvnw test                # 编译并运行测试（Windows 下用 mvnw.cmd）
./mvnw verify              # 测试 + 覆盖率报告（target/site/jacoco/index.html）
./mvnw -Prelease package   # 附带源码与 javadoc jar
```

## 持续集成

- GitHub Actions（`.github/workflows/ci.yml`）：ubuntu/windows × JDK 8/11/17/21 矩阵运行 `./mvnw verify`
- Dependabot（`.github/dependabot.yml`）：Maven 依赖与 GitHub Actions 版本的月度自动更新

依赖通过 Maven Central 解析（内置阿里云镜像加速，见 `pom.xml` 中 `repositories` 配置）。

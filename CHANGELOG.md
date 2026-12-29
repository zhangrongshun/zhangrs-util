# Changelog

本项目所有显著变更都记录在此文件中。
格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [1.1.0] - 2026-12-28

### Added

- 编解码：`HexUtils`（位对齐十六进制编解码，保留前导零字节，小写/大写两种字母表）
- 重试：`RetryUtils.executeChecked(...)`（重试可抛出受检异常的动作，与 `execute` 的 `RuntimeException` 语义互补）
- 数学：`NumberUtils.toBigInteger(String, int)` / `NumberUtils.toString(BigInteger, int)`，并补充 2~36 进制参数校验
- ID：`SnowflakeIdGenerator.parts(long)` 解析雪花 ID 的组成部分（时间戳 / 机器 ID / 序列号）
- 编解码：`Base58Coder`（Bitcoin 字母表，保留前导零字节，拒绝易混淆字符 0 O I l）
- URL：`UrlUtils.extractQuery` / `stripQuery` / `parseUrlQuery`（URL 级 query 提取/剥离/解析助手）
- 工程化：JaCoCo `check` 覆盖率熔断（BUNDLE 行/分支 ≥ 90%，低于阈值时构建失败，防止覆盖率静默回退）
- 数学：`BitUtils`（位运算：位域抽取、区间置 1/清 0、区间 popcount、循环移位、位反转、字节序翻转；位 0 为最低位）
- 时间：`TimeUtils`（epoch ↔ ISO-8601 互转、人类可读时长 `humanizeDuration`，中文单位且省略零值部分）
- 国密：`Sm2Utils`（SM2 非对称加解密，C1C3C2/C1C2C3 两种密文格式；SM3 数字签名，DER 与 64 字节 `r||s` 裸签名两种格式；密钥对 X.509/PKCS#8 编解码；标准 sm2p256v1 曲线，用户 ID 采用 GM/T 0003.4 默认值）
- 国密：`Sm3Utils.hash(String, Charset)` / `hash(InputStream)`（流式分块，内存安全）/ `hashFile(File)`，方便大文件与字符串摘要
- 国密：`Sm4Utils.generateIv()` 与显式 IV 的 `encryptCbcPadding`/`decryptCbcPadding` 重载（确定性场景，纯密文不前置 IV）
- 加密：`AesUtils`（JDK JCE 标准 AES：ECB/CBC/GCM，128 位认证标签与可选 AAD；显式 IV 纯密文、自动 IV 前置；随机密钥 128/192/256 位与 IV 生成）
- 加密：`RsaUtils`（JDK JCE 标准 RSA：PKCS#1 v1.5 加解密、SHA256withRSA 签名；密钥 X.509/PKCS#8 编解码、模数读取；建议 ≥2048 位）
- IO：`GzipUtils`（基于 commons-compress 的 gzip 压缩/解压：内存/流/文件三种入口；压缩级别 -1~9、gzip 头文件名、串联成员解压；流式不关闭调用方流，文件入口包装 `UncheckedIOException`）
- IO：`ZipUtils`（基于 commons-compress 的 zip 打包/解包：目录递归、目录条目以 '/' 结尾、Zip-Slip 越界防护、`ZipFile` 随机读解压、`UncheckedIOException`）
- IO：`Bzip2Utils`（bzip2 压缩/解压，commons-compress 内建：块大小 1~9，内存/流/文件三种入口）
- IO：`XzUtils`（XZ/LZMA2 压缩/解压：预设 0~9、兼容串联 XZ 流，内存/流/文件三种入口）
- IO：`SevenZUtils`（7z 归档打包/解包，LZMA2 默认压缩、Zip-Slip 越界防护；新依赖 `org.tukaani:xz:1.9`）
- 网络：`IpUtils`（IPv4/IPv6 解析与字节互转、CIDR 子网判断；IPv6 手写解析（无 DNS），支持 `::` 压缩、IPv4 映射尾部，拒绝前导零）
- 网络：`IpUtils` 多网段与最短路径法：`isInSubnet(ip, Collection)`（任一命中）、`mostSpecificSubnet`（最长前缀/最精确网段）、可复用 `CidrTrie`（二进制 Trie，IPv4/IPv6 分族）
- 通用：`UUIDUtils`（UUID 字符串校验/解析、16 字节编解码、无填充 URL Base64 编解码、32 位去横线十六进制）
- 时间：`DateUtils`（`java.util.Date` ↔ `java.time` 互转；`yyyy-MM-dd`/`yyyy-MM-dd HH:mm:ss` 及自定义模式格式化、严格解析）
- 系统：`OsUtils`（OS 检测：`isWindows`/`isLinux`/`isMac`/`isUnix`、OS 名称/架构、行/路径分隔符；分类逻辑可测，`darwin` 不误判为 Windows）
- 网络：`PortUtils`（空闲端口探测：系统分配 `findFreePort()`、指定范围扫描 `findFreePort(from,to)`；占用判断 `isPortAvailable`，基于 ServerSocket 绑定）
- 网络：`TcpProbe`（远程 TCP 端口连通性探测：`isConnectable(host, port[, timeout])` 一次连接成功/失败，默认超时 3s，拒绝/超时/DNS 失败/不可达→false；`probe(...)` 额外返回连接耗时毫秒）

### Changed

- 依赖清理：移除未使用的 jackson-core
- 弹性：熔断改用 Resilience4j——新增 `resilience4j-circuitbreaker` 1.7.1 依赖（传递 `resilience4j-core`、`vavr` 0.10.2、`slf4j-api` 1.7.x），移除初版自研 `CircuitBreaker`；R4j 提供失败率/滑动窗口/慢调用/指标等完整语义，替代自研的窄语义轻量实现
- 版本：1.0.0 → 1.1.0
- 重构：根包 `io.github.zhangrongshun.util` 下 6 个类迁入子包（尽量归位）——`DigitUtils`/`LongRadixConverter` → `math`、`UUIDUtils` → `id`、`PasswordGenerator`/`RandomStringGenerator` → 新包 `text`、`JdkVersionUtil` → 新包 `system`；对应测试类随迁，根包不再留业务类

### Fixed

- `RetryUtils`：修正类 Javadoc 的中断语义描述（等待被中断时应立即终止重试并恢复中断标记，而非抛出"最后一次失败的原因"）；该行为本身正确，仅文档不符
- `NumberUtils.convert`：`radixTo` 未校验，非法目标进制会静默回退为 10 进制（`BigInteger.toString(int)` 的行为）；现对 `radixFrom`/`radixTo` 均做前置校验
- README：修正 `LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(100L, 4)` 示例值（`"001C"` → `"001c"`，36~61 位按枚举语义为小写）

### Tests

- 新增 `HexUtilsTest`、补充 `RetryUtilsTest`（中断路径、受检异常路径）、`NumberUtilsTest`（进制校验、往返）、`SnowflakeIdGeneratorTest`（`parts` 解析）
- `LongRadixConverterTest`：定长补零/截断与边界值回归，并新增**双实现路径等价性**测试——通过包级测试钩子强制切换 `compactStrings`，在单一 JDK 上同时验证 `toString1`（JDK 9+，`byte[]`）与 `toString2`（JDK 8，`char[]`）两条实现
- `FileUtilsTest`：文件不存在时关闭流并重抛的路径
- `RateLimiterWrapperTest`：预热模式（`warmupPeriod`）与 `acquire(int)`/`tryAcquire()`/`tryAcquire(int)` 变体
- `RetryUtilsTest`：默认 sleeper 正常退避路径
- 新增 `Base58CoderTest`（已知向量、前导零保留、随机往返、非法/易混淆字符拒绝）、`UrlUtilsTest` URL 级助手
- 新增 `BitUtilsTest`（位域/区间/popcount/循环移位/字节序翻转/越界校验）、`TimeUtilsTest`（ISO-8601 往返、零值省略、负数、大时长不溢出）
- 新增 `Sm2UtilsTest`（加解密 C1C3C2/C1C2C3 往返、随机化、错钥失败、DER/裸签名验证、密钥编解码、空/非 EC 校验）、补充 `Sm3UtilsTest`（字符串/流/文件摘要一致）、`Sm4UtilsTest`（显式 IV 往返与确定性、错误 IV 失败）
- 新增 `Resilience4jCircuitBreakerTest`（R4j 冒烟：CLOSED→OPEN→熔断拒绝、OPEN→HALF_OPEN→CLOSED 恢复；验证 `resilience4j-circuitbreaker` 依赖在类路径上可用且行为符合预期；移除自研 `CircuitBreakerTest`）
- 新增 `AesUtilsTest`（ECB/CBC/GCM 往返、显式/自动 IV、AAD 认证失败、篡改检测、256 位守卫、参数校验）、`RsaUtilsTest`（加解密/签名往返、错钥失败、密钥编解码、模数、非 RSA 拒绝）
- 新增 `GzipUtilsTest`（字节/流/文件往返、各级别、文件名头、串联成员、调用方流不被关闭、参数校验）
- 新增 `ZipUtilsTest`（文件+嵌套目录往返、忽略不存在路径、空 paths 拒绝、Zip-Slip/绝对路径拒绝、父目录自动创建）
- 新增 `IpUtilsTest`（IPv4/IPv6 校验与字节解析、子网判断、IPv6 往返、非法参数拒绝）、`UUIDUtilsTest`（随机/解析/字节/Base64 往返、非法格式拒绝）
- 新增 `IpUtilsTest` 多网段/最长前缀用例（多网段任一命中、`10.0.0.0/8`+`10.1.0.0/16`+`10.1.2.0/24` 最长前缀、IPv6 最长前缀、`/0` 全命中、地址族隔离、Trie 增查、非法 CIDR 拒绝）
- 新增 `Bzip2UtilsTest`（字节/流/文件往返、块大小边界、非法参数拒绝）、`XzUtilsTest`（字节/流/文件往返、预设边界、串联流、非法参数拒绝）、`SevenZUtilsTest`（7z 打包/解包往返、忽略不存在路径、Zip-Slip 越界拒绝）
- 新增 `DateUtilsTest`（Date↔LocalDate/LocalDateTime/Instant 往返、格式化/解析往返、严格解析拒绝非法、null 拒绝）、`OsUtilsTest`（OS 分类（darwin→MAC）、当前 OS 接线、平台属性、null 拒绝）、`PortUtilsTest`（系统/范围找空闲端口、占用中检测、参数校验）
- 新增 `TcpProbeTest`（本机监听端口可达、端口关闭/主机不可解析→不可达、`probe` 返回耗时与 `toString`、参数校验）
- 覆盖率：行 87.8% → 96.0%，指令 95.6%，分支 88.1% → 93.2%（146 → 309 个测试；注：此前若干轮计数含 target/surefire-reports 中已删除的 `CircuitBreakerTest`（12 个）虚增，本轮已剔除并清理该陈旧报告）

## [1.0.0] - 2026-12-28

首个整理后的正式版本。

### Added

- 进制转换：`DigitUtils`（long ↔ 2~62 进制互转，≤36 与 JDK 兼容）、`LongRadixConverter`（16/36/62 × 大小写字母表、定长补零）、`NumberUtils`（BigInteger 任意精度）
- 编解码：`BaseNCoder`（16/36/62 进制数值编码）、`Base32Coder`（Base32 / Base32Hex）
- 密码与随机：`PasswordGenerator`（策略约束 + 可排除易混淆字符）、`RandomStringGenerator`（字母表随机串，可注入随机源）
- IO：自定义行分隔符读取（`CustomizedLineIterator` / `FileUtils` / `ExtFiles`）、`readString`/`writeString`（Java 11 API 的 Java 8 兼容版）、`TarUtils`（tar 打包/解包，Zip-Slip 防护）、`ObjectUtils`（深拷贝、`serialize`/`deserialize`）
- 国密：`Sm3Utils`（摘要/HMAC）、`Sm4Utils`（ECB/CBC、随机密钥生成）
- 限速：`TokenBucket`（可注入时钟）、`RateLimitInputStream` / `RateLimitOutputStream`、`RateLimiterWrapper`
- 重试：`RetryUtils`（指数退避，可注入等待策略）
- URL：`UrlUtils`（query 解析/构建/追加）
- ID：`SnowflakeIdGenerator`（雪花算法，可注入时钟）
- 工程化：Maven Wrapper、GitHub Actions 矩阵 CI（ubuntu/windows × JDK 8/11/17/21）、Dependabot、JaCoCo 覆盖率报告、`.editorconfig` / `.gitattributes`、release profile（源码 + javadoc jar）

### Fixed

- `LongRadixConverter`：构造顺序错误导致 UPPERCASE_PRIORITY 字母表从未生效；负数定长补零时负号位置错乱（如 `000-5`）
- `Base32Coder`：标准字母表误用 Base32Hex 变体；`encodeHex(byte[])` 重载漏传 `useHex=true`
- `RateLimitOutputStream`：令牌重复计费导致实际限速远低于设定值（重写为令牌桶）
- `BaseNCoder`：`new BigInteger(bytes)` 符号位语义导致高位字节 round-trip 不保真（改为无符号大整数）
- `TarUtils`：Windows 下反斜杠进入 tar 条目名

### Security

- commons-compress 1.25.0 → 1.26.2（CVE-2024-25710 无限循环、CVE-2024-26308 内存耗尽）
- bcprov-jdk18on 1.78 → 1.83

### Changed

- 依赖清理：移除未使用的 spring-core；显式声明 checker-qual；pom 元数据去除 mybatis 模板残留
- 结构整理：删除实验类，按 codec/io/math/net/ratelimit/retry/sm/id 分包
- 测试：0 → 138 个 JUnit 5 测试，CI 矩阵全绿

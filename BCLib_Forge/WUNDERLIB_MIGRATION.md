# WunderLib 合并到 BCLib

## 当前状态

原 WunderLib 功能已归入 BCLib。旧 Java 包和最后的颜色、版本、日志及资源 ID 兼容入口已移除。引用旧类的模组需要更新调用并重新编译。

## 第一批：颜色基础工具

- 颜色基础实现由 `org.betterx.bclib.util.ColorHelper` 持有。
- `org.betterx.bclib.util.ColorUtil` 与颜色解析工具放在同一个包下，十六进制解析和校验复用同一份实现。
- 解析直接扫描输入字符，去除原来的正则拆分、子字符串数组和短格式字符串展开。非法输入不再依赖异常路径。
- 修复旧入口把部分非法输入判为有效的问题；空值也会安全返回无效。
- 保留 3/4/6/8 位格式、`#` / `0x` 前缀和 ARGB 解释。带正负号的内容不作为十六进制颜色接受。
- `parseHex` 保留无效输入返回 `-1` 的约定；纯白色也是 `-1`，判断合法性应使用 `validHexColor`。
- 保留 `ColorHelper` 的 ARGB 数组顺序与 `ColorUtil` 的 RGBA 共享缓冲区行为。

优化针对解析路径的临时对象与重复实现；没有据此宣称整体帧率或世界生成速度提升。

## 第二批：业务颜色入口与版本工具

- 欢迎、更新、进度、模组列表和世界修复错误界面的 5 处颜色 import 已切换到 BCLib；UI 布局与资源引用不变。
- 版本实现由 `org.betterx.bclib.util.Version` 持有。
- 版本正则预编译一次；不可变版本对象首次转成数值时解析，之后复用缓存。首次初始化具有线程安全保护，仅用于显示的版本无需解析。
- 数字构造器使用字符串拼接，避免 `String.format` 的格式化开销。
- 保留原来的宽松匹配、RGB 位打包和比较规则，包括两段版本、前后缀及超出单字节的组件行为。本批不改成完整的 SemVer 比较器。
- 版本解析错误改用 BCLib 日志前缀。

## 第三批：UI、数学、配置和网络

| 旧包（`de.ambertation.wunderlib` 下） | 新包（`org.betterx.bclib` 下） |
| --- | --- |
| `ui.ColorHelper`、`utils.Version` | `util.ColorHelper`、`util.Version` |
| `ui.layout`、`ui.vanilla` | `client.gui.layout`、`client.gui.vanilla` |
| `math`、`math.sdf` | `math`、`math.sdf` |
| `configs` | `config` |
| `network` | `networking` |

直接引用这些旧包的模组需要更新 import 并重新编译。使用了旧数学或布局类型作为参数或返回值的 BCLib 接口也需要重新编译调用方。`ConfigFile` 的版本参数及返回值使用 BCLib 的 `Version`。

配置仍使用原来的路径、JSON 键名和版本字段。网络保留 `wunderlib:network`、协议版本 `1`、两端的包编号及处理流程。SDF 注册表改用 `bclib:sdf`，类型 ID 也改用 `bclib` 命名空间。保存了旧 SDF ID 的存档或数据包需要更新这些 ID。

## 验证

在主工程目录执行，使用本机已有的 Java 17 和 D 盘 Gradle 缓存：

```powershell
$env:JAVA_HOME = 'D:\Java\jdk17'
$env:GRADLE_USER_HOME = 'D:\document\dev\gradle\.gradle'
.\gradlew.bat --no-daemon compileJava :BCLib:verifyColorHelper :BCLib:verifyVersion :BCLib:verifyLegacyFormats
```

验证任务均使用现有依赖，并已接入 BCLib 的 `check`：

- `verifyColorHelper` 覆盖全部 3/4 位短格式、已知 RGB/ARGB 值、前缀、非法输入和数组顺序。
- `verifyVersion` 覆盖版本文本、整数往返、对象及字符串比较、多线程读取、子类方法分派和版本提供者。
- `verifyLegacyFormats` 用旧 JSON 验证配置读取、保存及未知键保留，用旧包体字节验证双向编解码，并检查布局计算。

游戏内渲染和客户端与服务器之间的真实连接需要在 Forge 游戏进程中验证。


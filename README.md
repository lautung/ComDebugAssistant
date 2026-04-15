# 串口调试助手

串口调试助手是一个面向 Windows 10/11 的桌面端串口调试工具，基于 Kotlin Multiplatform 与 Compose Multiplatform Desktop 构建。项目目标是提供可安装的 MSI 交付物，覆盖串口扫描、参数配置、文本/HEX 收发、编码选择、通信日志和异常提示等常见调试场景。

## 项目信息

| 项目 | 值 |
| --- | --- |
| 正式产品名 | 串口调试助手 |
| Gradle 工程名 | `ComDebugAssistant` |
| MSI 包名 | `COM-Debug-Assistant` |
| 当前版本 | `1.0.0` |
| MSI 文件名 | `COM-Debug-Assistant-1.0.0.msi` |
| packageName / identifier | `com.lautung.comdebugassistant` |
| 源码包名 | `org.example.project`，当前暂不迁移 |

## 功能概览

- 扫描本机串口并选择 Windows `COMx` 端口。
- 配置波特率、数据位、停止位、校验位和流控。
- 连接、断开串口，并在异常断开、端口占用、权限不足等场景记录错误。
- 支持文本发送、HEX 发送、文本接收显示和 HEX 接收显示。
- 文本收发支持 UTF-8、GBK、ASCII、ISO-8859-1 和 JVM 支持的自定义编码。
- HEX 输入支持空格、逗号、分号、连续 HEX 字符和 `0x` 前缀，并可格式化为大写两位字节。
- 通信日志展示 RX、TX、SYS、ERR，最多保留最近 500 条。
- 日志支持拖选复制、复制单行和复制全部；复制格式为 `时间 方向 内容`。
- 日志内容会将 `\r`、`\n`、`\t` 等控制字符可视化，避免设备返回换行时破坏单行日志。
- Windows 剪贴板被占用时，复制操作会短暂重试，按钮复制失败会记录可理解的 ERR 日志。

## 技术栈

- Kotlin Multiplatform
- Compose Multiplatform Desktop
- Gradle Kotlin DSL
- jSerialComm
- Kotlin Test

## 目录结构

```text
.
├─ composeApp/
│  ├─ build.gradle.kts
│  └─ src/
│     ├─ jvmMain/kotlin/org/example/project/
│     └─ jvmTest/kotlin/org/example/project/
├─ docs/
│  ├─ README.md
│  ├─ PRD.md
│  ├─ requirements.md
│  ├─ acceptance.md
│  ├─ test-spec.md
│  └─ github-upload-checklist.md
├─ gradle/
├─ README.md
└─ settings.gradle.kts
```

## 本地运行

在 Windows PowerShell 中执行：

```powershell
.\gradlew.bat :composeApp:run
```

如果需要指定入口类：

```powershell
.\gradlew.bat :composeApp:jvmRun -DmainClass=org.example.project.MainKt
```

## 测试与编译

```powershell
.\gradlew.bat :composeApp:jvmTest
.\gradlew.bat :composeApp:compileKotlinJvm
```

## 打包 MSI

```powershell
.\gradlew.bat :composeApp:packageMsi
```

MSI 输出路径：

```text
composeApp/build/compose/binaries/main/msi/COM-Debug-Assistant-1.0.0.msi
```

打包 MSI 需要带 `jpackage.exe` 的完整 JDK。若当前 IDE 自带 JBR 缺少 `jpackage.exe`，请临时切换到完整 JDK 21 后再执行打包命令。

## HEX 输入示例

支持空格、逗号、分号或连续 HEX 字符：

```text
01 03 00 00 00 02 C4 0B
01,03,00,00,00,02,C4,0B
01;03;00;00;00;02;C4;0B
010300000002C40B
```

也支持 `0x` 前缀：

```text
0x01 0x03 0x00 0x00 0x00 0x02 0xC4 0x0B
```

## 文档

- [文档索引](docs/README.md)
- [产品需求文档](docs/PRD.md)
- [需求说明](docs/requirements.md)
- [验收文档](docs/acceptance.md)
- [测试规格](docs/test-spec.md)
- [GitHub 上传清单](docs/github-upload-checklist.md)

## 发布前待确认

- 厂商/公司名。
- 默认安装目录。
- 应用图标 `.ico`。
- 代码签名证书主体名称。
- 应用内关于/版本信息入口。
- HEX 校验和/CRC 辅助的算法清单、计算范围、字节序和追加方式。

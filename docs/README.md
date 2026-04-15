# 文档索引

本文档目录用于保存串口调试助手的产品、需求、验收、测试和发布准备资料。上传 GitHub 前建议先从本页快速检查文档是否齐全。

## 文档清单

| 文档 | 用途 |
| --- | --- |
| [PRD.md](PRD.md) | 产品背景、目标用户、核心场景、功能范围、发布信息和风险。 |
| [requirements.md](requirements.md) | 功能需求、非功能需求和待确认问题。 |
| [acceptance.md](acceptance.md) | 构建、安装、启动、串口、收发、编码和日志验收标准。 |
| [test-spec.md](test-spec.md) | 单元测试、MSI 测试、串口功能测试和回归测试清单。 |
| [github-upload-checklist.md](github-upload-checklist.md) | 上传 GitHub 前的检查步骤和推荐命令。 |

## 当前发布信息

| 项目 | 值 |
| --- | --- |
| 正式产品名 | 串口调试助手 |
| Gradle 工程名 | `ComDebugAssistant` |
| MSI 包名 | `COM-Debug-Assistant` |
| 初始版本号 | `1.0.0` |
| MSI 文件名 | `COM-Debug-Assistant-1.0.0.msi` |
| packageName / identifier | `com.lautung.comdebugassistant` |
| 厂商/公司名 | 待定 |

## 维护约定

- 需求、界面、安装包元数据或验收口径变化时，同步更新本目录文档。
- 文档使用 UTF-8 编码。
- 代码实现变化后，优先更新 `requirements.md`、`acceptance.md` 和 `test-spec.md`。
- 发布准备变化后，优先更新 `PRD.md` 和 `github-upload-checklist.md`。

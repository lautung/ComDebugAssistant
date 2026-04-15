# GitHub 上传清单

本清单用于在首次上传或发布前快速确认仓库状态，避免把本地缓存、构建产物或未验证代码推到 GitHub。

## 1. 基础信息

- 仓库建议名称：`ComDebugAssistant`
- 项目中文名：串口调试助手
- 默认分支建议：`main`
- 当前版本：`1.0.0`
- MSI 文件名：`COM-Debug-Assistant-1.0.0.msi`
- packageName / identifier：`com.lautung.comdebugassistant`

## 2. 上传前检查

```powershell
git status --short
.\gradlew.bat :composeApp:jvmTest
.\gradlew.bat :composeApp:compileKotlinJvm
```

确认以下目录或文件不进入提交：

- `.gradle/`
- `.gradle-user/`
- `.idea/`
- `.kotlin/`
- `composeApp/build/`
- 其他 `build/` 目录
- `local.properties`

## 3. 可选 MSI 验证

打包 MSI 需要完整 JDK，且该 JDK 需要包含 `jpackage.exe`。

```powershell
.\gradlew.bat :composeApp:packageMsi
```

预期输出：

```text
composeApp/build/compose/binaries/main/msi/COM-Debug-Assistant-1.0.0.msi
```

## 4. 推荐首次提交内容

首次提交建议包含：

- Gradle 配置和 Wrapper。
- `composeApp/src` 源码与测试。
- `README.md`。
- `docs/` 下的产品、需求、验收、测试和上传清单。
- `.gitignore`。

首次提交不建议包含：

- MSI、EXE、ZIP 等构建产物。
- IDE 私有配置。
- Gradle 本地缓存。
- 临时日志、截图和本地测试数据。

## 5. 推荐命令

如果远程 GitHub 仓库已经创建，可以按下面流程推送：

```powershell
git add .
git status --short
git commit -m "docs: prepare project for github"
git branch -M main
git remote add origin <你的 GitHub 仓库地址>
git push -u origin main
```

如果已经存在 `origin`，不要重复执行 `git remote add origin`，改用：

```powershell
git remote -v
git remote set-url origin <你的 GitHub 仓库地址>
git push -u origin main
```

## 6. 发布前仍需确认

- 厂商/公司名。
- 默认安装目录。
- 应用图标 `.ico`。
- 代码签名证书主体名称。
- 是否需要应用内“关于/版本信息”入口。
- HEX 校验和/CRC 辅助的算法清单、计算范围、字节序和追加方式。

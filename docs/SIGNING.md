# 构建与正式签名

本项目包含两套 GitHub Actions：

| 工作流 | 触发 | 产物 |
| --- | --- | --- |
| `Android CI`（`.github/workflows/android.yml`） | push 到 main、PR、手动 | debug APK（Actions Artifact） |
| `Release`（`.github/workflows/release.yml`） | push `v*` 标签 | 正式签名的 release APK + GitHub Release |

签名材料只通过本地 `keystore.properties` 或 GitHub Secrets 注入，**不会进入仓库**（`.gitignore` 已忽略 `keystore.properties`、`*.jks`、`*.keystore`）。

## 1. 生成本地签名密钥

```bash
keytool -genkeypair -v \
  -keystore release.keystore \
  -alias antihabit \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

请把 `release.keystore` 保存在仓库目录之外或确认已被 git 忽略。

> **重要**：请备份 keystore 和密码。丢失后无法再对已发布的应用做增量更新。

## 2. 本地正式构建

```bash
cp keystore.properties.example keystore.properties
# 编辑 keystore.properties：
#   storeFile=release.keystore
#   storePassword=你的密码
#   keyAlias=antihabit
#   keyPassword=你的密码

./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

验证签名：

```bash
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --verbose \
  app/build/outputs/apk/release/app-release.apk
```

没有 `keystore.properties` 时，`assembleRelease` 只会产出未签名 APK，CI 的 Release 工作流会显式要求 Secrets。

## 3. 配置 GitHub Secrets

进入仓库 **Settings → Secrets and variables → Actions → New repository secret**，添加以下 4 个 Secret：

| Secret | 内容 |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | keystore 文件转成的 Base64 字符串 |
| `RELEASE_KEYSTORE_PASSWORD` | keystore 密码 |
| `RELEASE_KEY_ALIAS` | key alias（示例为 `antihabit`） |
| `RELEASE_KEY_PASSWORD` | key 密码 |

生成 Base64：

```bash
# Git Bash / Linux / macOS
base64 -w0 release.keystore > keystore.b64
# macOS 若 base64 不支持 -w，可使用：
# base64 -i release.keystore | tr -d '\n' > keystore.b64
```

```powershell
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")) > keystore.b64
```

然后将 `keystore.b64` 的完整内容粘贴到 `RELEASE_KEYSTORE_BASE64`。

> 密码建议使用不含特殊字符的强随机字符串，避免 properties 文件转义问题；不要在任何提交、Issue 或日志中粘贴密码。

## 4. 发布新版本

1. 修改 `app/build.gradle.kts` 中的 `versionCode` 与 `versionName`；
2. 提交并推送：
   ```bash
   git add app/build.gradle.kts
   git commit -m "Bump version to X.Y"
   git push
   ```
3. 打标签并推送：
   ```bash
   git tag vX.Y
   git push origin vX.Y
   ```
4. `Release` 工作流会自动：
   - 解码 Secrets 中的 keystore；
   - 构建并校验签名的 `app-release.apk`；
   - 以 `PRODUCT.md` 作为发布说明，创建同名 GitHub Release；
   - 上传 `AntiHabit-vX.Y.apk`。

## 5. 日常 CI

每次 push 到 `main` 或提交 PR，`Android CI` 会运行：

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

并在 Actions 运行的 Artifacts 中提供 `AntiHabit-debug`。

## 安全提醒

- 永远不要提交 `keystore.properties`、`.jks`、`.keystore`；
- 不要把密码写进 workflow 文件或 README；
- 开启仓库的 Secret scanning / Dependabot（可选）；
- 如果怀疑密钥泄露，立即更换新 keystore，并接受旧版本无法直接升级的代价。

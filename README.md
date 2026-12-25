# Tiaoy

> 多乐器调音器与节拍器：石灰白纸面、液态玻璃与细线刻痕。

![Tiaoy banner](docs/banner.png)

[![License](https://img.shields.io/badge/license-CC%20BY--NC--SA%204.0-111111)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/tourisain/Tiaoy?color=111111)](https://github.com/tourisain/Tiaoy/releases/latest)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![Language](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)

[下载 APK](https://github.com/tourisain/Tiaoy/releases/latest) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/tourisain/Tiaoy/issues) · [参与贡献](CONTRIBUTING.md)

## 简介

Tiaoy 是 Android 端的多乐器调音器与节拍器，采用 iOS 18 式的留白与层级：石灰白 `#F3F2EB`、墨黑 `#0F0F0D`、Bodoni Moda / Cormorant Garamond / Inter 字体，以及来自 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 的液态玻璃控件。全程离线，只使用本机麦克风与扬声器。

- 应用名：**Tiaoy**
- 包名：`com.tourisain.tiaoy`
- 当前版本：**1.0.3**（versionCode 4）
- 最低系统：Android 8.0（API 26） · 目标系统：Android 17（API 37）
- 技术栈：Kotlin + Jetpack Compose

## 特性

### 调音器

- 麦克风实时音高检测（YIN 类算法 + 中值平滑），使用设备实际采样率与自动增益，显示目标音、八度与音分偏差。
- 7 种乐器：Guitar、Bass、Ukulele、Violin、Viola、Cello、Chromatic；各带常用调弦（如 Guitar 标准 / Drop D / Open G / DADGAD）。
- 自动匹配最近琴弦；点击弦位可锁定单弦，再点一次解除。
- 精确音分尺与弹簧指针；`±4 cents` 内显示 `IN TUNE`，否则显示具体音分值。
- 设置中可进入乐器 / 调弦、校准 A4 基准音（430–450 Hz）与查看「关于」。
- 仅在本页监听；切换页面、退到后台自动停止并释放麦克风。

### 节拍器

- 30–300 BPM，滑杆与 `TAP` 测速。
- 2/4、3/4、4/4、6/8 拍号，单个按钮循环切换；首拍重音。
- 采样级调度的 `AudioTrack` 合成节拍声，速度变化不累积漂移；请求音频焦点、自动选择原生采样率，并在媒体音量为零或输出失败时提示。
- 节拍圆点脉冲与当前拍同步；切页或退到后台自动停止。

## 下载安装

最新版 APK 通过 [GitHub Releases](https://github.com/tourisain/Tiaoy/releases/latest) 发布：

- `Tiaoy-1.0.3.apk`（[下载](https://github.com/tourisain/Tiaoy/releases/download/v1.0.3/Tiaoy-1.0.3.apk)）
- SHA-256：

```text
6339a8cf64b74480c6196fd8b563e36f19fdb77ba156a5070158dc4b041083e4  Tiaoy-1.0.3.apk
```

```bash
adb install -r Tiaoy-1.0.3.apk
```

发行包使用 APK Signature Scheme v2 + v3，Android 8.0 及以上可安装。首次启动请在调音页点击 `Listen` 授予麦克风权限。

## 构建

环境要求：JDK 21、Android SDK Platform 37.2、Build-Tools 37.0.0、Gradle 9.9.3（项目自带 wrapper）。

1. 创建 `local.properties`（不提交）：

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

2. 构建调试包：

   ```bash
   ./gradlew :app:assembleDebug
   ```

3. 发行构建需要自己的签名密钥，放在 `signing/tiaoy-release.jks` 与 `signing/keystore.properties`（均被 `.gitignore` 忽略）：

   ```bash
   bash scripts/release.sh none    # 保持当前版本构建
   bash scripts/release.sh         # 递增 patch 与 versionCode
   bash scripts/release.sh minor   # 递增 minor
   bash scripts/release.sh major   # 递增 major
   ```

发行脚本会校验证书指纹、v2 / v3 签名、签名者数量、包名与版本元数据，并生成 SHA-256 与验证报告。**仓库不含发布签名密钥。**

## 项目结构

```text
app/src/main/java/com/tourisain/tiaoy/
  MainActivity.kt           边到边窗口
  TiaoyApp.kt               页面、权限、生命周期与状态
  audio/
    TunerEngine.kt          麦克风采集与音高识别
    MetronomeEngine.kt      采样级节拍合成
  model/
    Music.kt                乐器、调弦、音名与音分
    SettingsStore.kt        本地设置
  ui/                       主题、液态玻璃、调音器、节拍器与面板
app/src/main/res/font/      Bodoni Moda / Cormorant Garamond / Inter
assets/icon/                图标生成脚本
docs/                       横幅与图标
scripts/                    版本递增与发行脚本
version.properties          当前发行版本
```

## 技术栈

- Kotlin + Jetpack Compose（foundation / animation，无 Material 组件）
- `io.github.kyant0:backdrop:2.0.2`、`io.github.kyant0:shapes:1.2.1`
- 音频：`AudioRecord` 实时采集、YIN 音高检测、`AudioTrack` 合成节拍
- 无网络依赖

## 权限与隐私

| 权限 | 用途 |
| --- | --- |
| `RECORD_AUDIO` | 调音器实时采集麦克风音频 |

- 仅在本机处理音频，**不录音、不上传、不保存音频文件**。
- 无网络权限、无广告、无统计、无账号；`allowBackup=false`。
- 麦克风仅在调音页监听时使用，切页或退到后台即释放。

## 第三方与致谢

- [AndroidLiquidGlass / Backdrop](https://github.com/Kyant0/AndroidLiquidGlass)，Apache License 2.0。
- Bodoni Moda、Cormorant Garamond、Inter，SIL Open Font License 1.1。
- 纸纹与 `Ti` 启动图标为本项目生成的设计素材。

完整声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

本项目**源代码**采用 [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International（CC BY-NC-SA 4.0）](LICENSE)：

- **署名**：再分发或修改时须保留作者署名（tourisain）与许可链接，并说明是否做过修改；
- **非商业**：不得将本项目用于商业目的；商业使用必须事先取得作者的书面许可；
- **相同方式共享**：基于本项目创作的派生作品须以相同的 CC BY-NC-SA 4.0 许可发布。

该许可证不是 OSI 认可的软件开源许可证。

商业授权请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物；APK 仅通过 Releases 提供。第三方组件、字体与素材仍遵循各自原有的许可证。
## 参与贡献

欢迎通过 [Issues](https://github.com/tourisain/Tiaoy/issues) 反馈问题或提出建议，也欢迎提交 Pull Request。请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 与 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)；安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

## 联系

- 作者：tourisain
- 邮箱：tourisain@163.com

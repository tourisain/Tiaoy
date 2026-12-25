# Tiaoy

Android 端的 iOS 18 风格多乐器调音器与节拍器。

- 软件名：**Tiaoy**
- 包名：`com.tourisain.tiaoy`
- 当前版本：`1.0.3`（versionCode `4`）
- 最低系统：Android 8.0（API 26）
- 目标系统：Android 17（API 37）
- 技术栈：Kotlin + Jetpack Compose
- 液态玻璃：`io.github.kyant0:backdrop:2.0.2` + `io.github.kyant0:shapes:1.2.1`（[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)）
- 设计：石灰白 `#F3F2EB` + 墨黑 `#0F0F0D`；Bodoni Moda / Cormorant Garamond / Inter
- 权限：仅麦克风（调音时请求）；无网络权限，`allowBackup=false`

## 界面与设计

- 顶栏只有最左侧的 `Tiaoy` 字标与最右侧的液态玻璃设置按钮；无软件图标、无中文标题，二者在同一水平中线上对齐。
- 删除非必要卡片、说明与按钮，只保留调音 / 节拍器切换、调音表、速度与拍号。
- 调音页顶部不再显示 `GUITAR · STANDARD`；乐器与调弦入口移入设置面板。
- 主要按钮均为纯液态玻璃：无描边、无高光线条，仅保留折射、模糊与柔和投影。
- 1.0.1 精简：删掉调音状态提示、音分尺刻度文字、下拉箭头、波形图标、琴弦圆点、节拍器 `TEMPO` 标题与 ± 按钮、三个拍号按钮（改为单按钮循环）、面板标题线、调弦音序、选中圆点、`A4 · EQUAL TEMPERAMENT` 说明和版本页脚；背景大字 `T` 一并删除。
- 1.0.2：调音显示动画重做——音名切换使用淡入 + 缩放过渡，音分数值、指针与 `IN TUNE` 状态共用一条弹簧曲线，选中琴弦颜色渐变，指针在准音时平滑转黑；顶部文本行删除；设置中加入乐器入口与 About（Tiaoy / 版本 / tourisain@163.com）。
- 1.0.3：音频可靠性修复——麦克风改用兼容性更好的 `MIC` 源并自动增益（解决安静输入被当成静音）；使用设备实际采样率计算音高；YIN 频率范围按实际采样率调整；麦克风不可用/被占用时给出提示并复位按钮。节拍器加入音频焦点、原生采样率回退、音量检查与输出错误提示，并加长加响点击声。
- 背景为纯石灰白渐变与极轻纸纹，无装饰大字、无分隔线；玻璃按钮只折射背景本身。
- 启动图标为重绘的 Bodoni 艺术字母 `Ti`：石灰白底、黑字；含自适应、圆形与 Android 13 单色版本。

## 功能

### 调音器

- 麦克风实时音高检测（YIN 类算法 + 中值平滑），使用设备实际采样率与自动增益，显示目标音、八度与音分偏差。
- 7 种乐器：Guitar、Bass、Ukulele、Violin、Viola、Cello、Chromatic。
- 每个乐器含常用调弦：Guitar 标准 / Drop D / Open G / DADGAD；Bass 标准 / Drop D；Ukulele 标准 / Low G / Baritone；弦乐标准调弦。
- 自动匹配最近琴弦；点击弦位可锁定单弦，再点一次解除，只用文字颜色区分状态。
- 精确音分尺与弹簧指针；`±4 cents` 内显示 `IN TUNE`，否则只显示 `+12¢` 这样的数值。音名、音分数字、指针与准音状态均使用连续的弹簧动画，指针在准音时平滑变黑。
- 设置中可进入乐器/调弦、校准 A4 基准音（430–450 Hz），并查看 About：软件名、版本与开发者邮箱 `tourisain@163.com`。
- 仅在本页监听；切换页面、退到后台自动停止并释放麦克风。

### 节拍器

- 30–300 BPM，滑杆与 `TAP` 测速。
- 2/4、3/4、4/4、6/8 拍号，单个 `4/4` 按钮循环切换；首拍重音。
- 采样级调度的 AudioTrack 合成节拍声，速度变化不累积漂移；请求音频焦点，自动选择原生采样率，并在媒体音量为零或输出失败时提示。
- 节拍圆点脉冲与当前拍同步。
- 切页或退到后台自动停止。

## 构建

环境：JDK 21、Android SDK Platform 37.2、Build-Tools 37.0.0、Gradle 9.9.3。

```bash
cd Tiaoy
bash scripts/release.sh none   # 保持当前版本构建
```

产物：

```
app/build/outputs/apk/release/app-release.apk
dist/Tiaoy-1.0.3-4.apk
dist/Tiaoy-1.0.3-4.apk.sha256
dist/verification-1.0.3-4.txt
```

本次发行包 SHA-256：

```
6339a8cf64b74480c6196fd8b563e36f19fdb77ba156a5070158dc4b041083e4
```

发行脚本会自动完成：Gradle release 构建 → 复制 → `apksigner verify` → 校验证书指纹 → 校验 v2/v3 签名、签名者数量、包名与版本元数据 → 生成 SHA-256 → 复制到 `/sdcard/Download/007` 与 `/sdcard/Download/DSH-Go`。

## 自动版本与签名

```bash
bash scripts/release.sh          # 默认 patch：1.0.3 -> 1.0.4，versionCode +1
bash scripts/release.sh minor    # 1.1.0
bash scripts/release.sh major    # 2.0.0
bash scripts/release.sh none     # 不升版本，构建当前版本
```

- `versionCode` 每次发布严格 +1，`versionName` 按语义化版本递增，符合 Android 覆盖安装规范。
- 签名证书固定在 `signing/tiaoy-release.jks`，脚本会用 `signing/cert.sha256` 校验，证书不一致时拒绝发布。
- **务必备份整个 `signing/` 目录**；丢失密钥后，新版本无法覆盖安装旧版本。
- 当前证书 SHA-256：`3B:50:87:14:8B:F8:96:44:51:FF:0F:EF:BE:B4:89:78:00:82:43:65:C0:50:83:7A:FE:EA:B7:D3:D0:D1:AB:94`
- 本项目位于 `/sdcard`（FUSE）时不会保留可执行位，因此脚本用 `bash scripts/...` 调用；在普通 ext4 工程目录也可以直接执行。

## 项目结构

```
app/src/main/java/com/tourisain/tiaoy/
  MainActivity.kt          边到边窗口
  TiaoyApp.kt              页面、权限、生命周期与状态
  audio/TunerEngine.kt     麦克风采集与音高识别
  audio/MetronomeEngine.kt 采样级节拍合成
  model/Music.kt           乐器、调弦、音名与音分
  model/SettingsStore.kt   本地设置
  ui/                      主题、液态玻璃、调音器、节拍器、面板
assets/icon/              图标生成脚本
scripts/                  版本递增与发行脚本
signing/                  发行密钥、证书指纹
```

## 说明

- 本项目只使用本机麦克风与扬声器，不联网、不上传音频。
- 发行包使用 APK Signature Scheme v2 + v3；Android 8.0 及以上可安装。
- 首次启动请在调音页点击 `Listen` 授予麦克风权限。

## 开源许可

本项目**源代码**采用 [PolyForm Noncommercial License 1.0.0](LICENSE)（该许可属于「源码可用」许可，并非 OSI 定义的开源许可）：

- 可以自由学习、研究、修改、二次开发和再分发；
- **仅限非商业用途**；任何商业使用都必须事先取得作者的书面许可；
- 再分发或发布修改版本时，须保留本许可证及原有的版权与署名声明。

如需商业授权，请联系作者：tourisain <tourisain@163.com>。

Copyright © 2026 tourisain

注意：

- 本仓库不包含发布签名密钥（`*.jks`、`keystore.properties`、`local.properties`）与构建产物，自行构建请使用自己的签名配置。
- 第三方组件、字体、素材仍遵循其原有许可证，详见正文中的第三方声明 / 许可与署名或仓库内的许可文件。
- 特别注意：`third_party/p7zip/` 以及由它构建的 `app/src/main/jniLibs/libp7zip.so` 等属于第三方代码，遵循 GNU LGPL 2.1 / GPL 2.0 及 unRAR 许可限制，**不受本项目的非商业许可覆盖**；再分发时须同时遵守其原有许可并提供对应源码。


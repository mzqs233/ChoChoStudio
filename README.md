# ChoCho 气泡工坊 (ChoChoStudio v2.3.0)

基于 **Kotlin + Jetpack Compose + Material 3 + 真实 AGSL 液态玻璃 (`backdrop`)** 构建的离线语音气泡贴纸与短视频创作 Android 应用。

## 核心特性
- **真实液态玻璃 UI**：使用 `io.github.kyant0:backdrop` 实现折射、色散、内阴影与镜面高光，支持 iOS 26 风格可滑动液态玻璃底部导航栏。
- **离线动森风语音合成**：内置 6762 字 μ-law 拼音离线语音库，提供 8 种声线预设，零网络依赖。
- **丰富的创作能力**：25 款气泡样式、4 种画布比例、6 种滤镜与渐变底色、5 种入场动效，支持 PNG 图片、WAV 音频及 H.264+AAC MP4 视频导出。
- **个性化设置**：7 套主题强调色、昼夜切换流光动效与跟随系统开关、内置目录选择器与系统 SAF 文件夹选择器双模式导出路径。

## 技术栈
- Kotlin `2.3.10` / AGP `8.6.1` / Gradle `8.7` / JDK `17`
- Jetpack Compose `1.10.3` / Material 3 `1.3.2`
- `io.github.kyant0:backdrop:1.0.6` & `io.github.kyant0:shapes:1.2.0`
- `compileSdk = 36` / `targetSdk = 36` / `minSdk = 26`

## 编译运行
1. 使用 Android Studio（配置 JDK 17 与 Android SDK 36）打开本项目根目录。
2. 等待 Gradle Sync 完成，或执行：
   ```bash
   gradle assembleDebug
   ```

## 作者
- **mzqs233**
- *渡川枕晚霁，双影赴千里。*

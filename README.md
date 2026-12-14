# ChoCho 气泡工坊 (ChoChoStudio v2.4.0)

基于 **Kotlin + Jetpack Compose + Material 3 + 真实 AGSL 液态玻璃 (`backdrop`)** 构建的离线语音气泡贴纸与短视频创作 Android 应用。

## 核心特性
- **真实液态玻璃 UI**：使用 `io.github.kyant0:backdrop` 实现折射、色散、内阴影与镜面高光，支持 iOS 26 风格可滑动液态玻璃底部导航栏。
- **离线动森风语音合成**：内置 6762 字 μ-law 拼音离线语音库，提供 8 种声线预设，零网络依赖。
- **丰富的创作能力**：25 款气泡样式、4 种画布比例、6 种滤镜与渐变底色、5 种入场动效，支持 PNG 图片、WAV 音频及 H.264+AAC MP4 视频导出。
- **个性化设置与更新检测**：7 套主题强调色、昼夜切换流光动效与跟随系统开关、双模式导出路径选择器，以及直接对接 GitHub Releases 的应用内检查更新功能。

## 技术栈
- Kotlin `2.3.10` / AGP `8.6.1` / Gradle `8.7` / JDK `17`
- Jetpack Compose `1.10.3` / Material 3 `1.3.2`
- `io.github.kyant0:backdrop:1.0.6` & `io.github.kyant0:shapes:1.2.0`
- `compileSdk = 36` / `targetSdk = 36` / `minSdk = 26`

## 特别鸣谢
感谢以下优秀开源项目与社区库的支持与启发：
- **[Zhang-le-zun/cat-gif-studio](https://github.com/Zhang-le-zun/cat-gif-studio)**：创意灵感与项目参考。
- **[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)** (`io.github.kyant0:backdrop`)：提供基于 AGSL 的真实液态玻璃折射、模糊、色散与高光渲染能力。
- **[Kyant0/Capsule](https://github.com/Kyant0/Capsule)** (`io.github.kyant0:shapes`)：提供连续曲率圆角（G2 连续圆角）形状支持。
- **[AndroidX / Jetpack Compose & Material 3](https://github.com/androidx/androidx)**：提供现代 Android 声明式 UI、Material 3 组件与生命周期基础库。
- **[Kotlin/kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)**：提供高效的异步协程支持。

## 作者
- **[mzqs233](https://github.com/mzqs233/)**

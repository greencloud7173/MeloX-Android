# MeloX Android 旧前端移除报告

日期：2026-11-28

## 结果

旧 iOS-like 前端已从源码、资源和构建依赖中移除，本轮没有创建任何替代界面。
Android 应用目前没有 Launcher Activity，等待下一阶段使用 Compose Material 3 重建。

## 清理清单

- 删除 `android/app/src/main/kotlin/com/lladlam/melox/ui` 下 215 个生产代码文件。
- 删除 `android/app/src/test/kotlin/com/lladlam/melox/ui` 下 24 个旧 UI 单元测试。
- 删除 `MainActivity`，以及 Compose 根界面、导航、播放器、歌词、设置、搜索、资料库、
  账号、分享、Sonify、玻璃、液体控件和页面转场代码。
- 删除 11 个旧 UI Activity、分享入口、插件歌曲深链、快捷方式、启动入口和旧窗口主题。
- 删除 SF Pro 字体、SF Symbol 派生的麦克风图标、品牌/加号/首页图标、页面背景色和
  `Theme.MeloX.Page`、`Theme.MeloX.TransparentActivity`。
- 删除 `SF-Pro-NOTICE.md` 和 `tools/subset_sf.py` 对应的字体工具。
- 删除 `baselineprofile` 模块、UI 宏基准旅程、手写 UI Baseline Profile 和 `debugPerf`
  UI 动画变体。
- 删除 Compose UI 编译插件，以及 Material 3、Foundation、UI Tooling、Navigation Compose、
  Activity Compose、Liquid Glass/Backdrop、Shapes、Capsule、Material Color Utilities、
  Coil Compose、ZXing 和 Profile Installer 等旧 UI 依赖。
- 保留 `androidx.compose.runtime`，因为多个后端状态容器仍使用 snapshot state。
- 将本地化字符串从 6,949 项压缩到 5 个文件共 49 项，只保留播放通知、悬浮歌词和
  应用名等系统可见文本。
- 静态扫描结果：旧 `com.lladlam.melox.ui`、`MainActivity`、`MeloXIOS*`、玻璃组件、
  Sonify 前端和旧主题在源码与构建配置中均为 0 引用。

## 后端边界调整

本轮没有重写播放、音乐源、网络、缓存、下载、AutoSync、LAN/DLNA、USB、MiPlay、
MediaSession 或插件协议算法。为解除 UI 编译依赖，只做了以下边界迁移：

- 将设置持久化迁到 `core/settings`，保留后端实际使用的 SharedPreferences 键名和默认值。
- 将歌词加载器迁到 `core/lyrics`，删除仅旧播放器使用的 UI state 重载和队列预加载入口。
- Lyricon 改为直接从 MediaController 构建轻量播放快照，不再依赖旧播放 UI 状态类。
- 原先由 `MainActivity` 触发的设置初始化、Lyricon、远程配置、HyperOS 桥接和前台会话
  监听迁到 Application 生命周期。
- Activity/Intent、通知、悬浮歌词、MediaSession 命令、文件 Provider、OAuth 回调、
  Shizuku/HyperOS/ColorOS/vivo 桥接等后端契约继续保留。
- 指向已删除界面的通知点击、深链和 MediaSession activity intent 被移除；相关业务通知
  和媒体控制 action 保留。
- 已删除界面承载的悬浮歌词 PiP 入口返回不可用，不影响的 MediaSession 播放与通知能力。
- 插件 OAuth 回调继续使用真实 Activity，但不再继承 Compose `ComponentActivity`。

## 编译与测试

使用 JDK 17、Gradle 9.5.1、Android API 37、Build Tools 36/37、NDK 29 和 CMake 3.22.1。

| 验证 | 结果 |
| --- | --- |
| `:app:compileDebugKotlin` | 通过 |
| `:app:assembleDebug` | 通过，Kotlin/Java、资源、Manifest、CMake 与两种 ABI 均完成 |
| `:app:compileDebugAndroidTestKotlin` | 通过 |
| `:app:testDebugUnitTest` | 624 项，620 通过，3 跳过，4 失败 |
| IDE `execute_tool(command="build_project")` | 通过，已接入 IntelliJ IDEA 构建控制 |

额外检查：

- 打包后的 `arm64-v8a` APK 中旧 `com/lladlam/melox/ui` 与 `MainActivity` dex 引用为 0。
- APK 中 `res/font/*` 资源为 0。
- APK 没有 `launchable-activity`，符合“前端清空、暂不重建”的当前阶段状态。
- 仓库自带 `gradle-wrapper.jar` 缺少 `Main-Class`，直接运行 `gradlew.bat` 会在进入构建前失败；
  本报告使用本机已缓存的 Gradle 9.5.1 分发包完成验证，未修改该 Wrapper。

单元测试的 4 个失败为：

- `AutoSyncModelIndexTest.pinnedIndexHashMatchesThePublishedBetaFourFile`
- `MeloXRemoteConfigVerifierTest.verifiesPublishedVersionOneEnvelopeWithPinnedProductionKey`
- `CrossProviderPlaybackFallbackResolverTest.bilibiliMatchesContainedTitleAndUploader`
- `CrossProviderPlaybackFallbackResolverTest.bilibiliMatchesContainedTitleAndDurationWhenUploaderDiffers`

失败分别对应模型索引哈希、远程配置签名样本 Provider 顺序和 Bilibili 跨源匹配。
这些测试、样本和判定算法不在本轮 UI 移除改动范围内，连续两次运行结果一致。

Debug APK：

- `android/app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`
- `android/app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk`


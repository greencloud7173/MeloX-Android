# Compose MD3 设置页

日期：2026-11-28

## 页面结构

- 顶部音乐源卡片展示当前音源及内置/插件类型，点击可切换可用音源。
- 主页恢复原版“应用 / 扩展 / 历史 / 关于”四级分组及 20 个原始菜单标题。
- 菜单支持按标题和说明搜索；私信、一起听只在网易云音源显示，签到领会员只在酷狗概念版显示。
- `通用` 与 `外观` 提供跟随系统、浅色、深色主题，以及 Android 12+ 的 Material You 动态取色。
- `播放` 提供播放音质、网络自适应音质、Wi-Fi/移动数据音质、默认随机、自动播放、
  AutoMix、智能队列和“上一首在 5 秒后重播”。
- `歌词` 提供自动匹配、翻译、音译和系统歌词集成开关。
- `音乐源插件` 提供第三方授权、本地 LX Music JavaScript 多文件导入、URL 导入、已安装来源
  列表和删除。
- `关于 MeloX` 展示版本号、版本代码和当前 Compose MD3 技术栈。
- 其余原版分组进入独立详情页并明确标注控件仍在迁移，不伪造业务状态。
- 所有选择器使用原生 MD3 `AlertDialog`、`RadioButton`；设置行使用 `ListItem`、
  `Switch` 和 Material 语义色。
- 设置主菜单和详情由内部 NavHost 管理，详情入栈时主菜单仍保留在同一返回栈中。

## 状态与边界

- `SettingsViewModel` 只负责读取和映射现有偏好存储，不包含播放、音源或歌词业务逻辑。
- 主题属于 presentation 设置，由 `ui/theme/MeloXAppearance.kt` 持久化，并在
  `MainActivity` 根节点驱动 `MeloXTheme`。
- 音乐源切换调用 `MusicProviderSelectionStore.setSelectedSourceId`；首页监听其既有
  `changes` flow 后刷新。
- 音质、网络自适应和播放模式分别调用现有 `MusicQualityPreferences`、
  `MeloXNetworkQualityPolicy` 与 `MeloXPlaybackModePreferences`。
- 歌词与“上一首”行为调用现有 `MeloXSettingsPreferences` / `MeloXSettingsRuntime`。
- LX Music 导入只通过 `ThirdPartyMusicSourceConsentStore` 和 `LxUserSourceStore` 完成；
  导入后继续由现有 `LxUserPlaybackResolver` 使用。UI 不复制脚本执行、网络解析或播放逻辑。
- 本阶段未修改后端模块或业务契约。
- 主菜单 `LazyListState` 由设置父层持有；进入任意详情并返回后，列表滚动位置不重置。
- 详情通过内部 NavHost 的滑动转场响应系统预测性返回，不与外层主导航争用 BackHandler。

## 验证

- IntelliJ IDEA `build_project`：通过。
- OnePlus PJA110：设置页安装、冷启动、滚动与所有可见分组正常。
- 已验证音乐源弹窗、主题弹窗、深色主题即时切换、动态取色开关、音质列表，
  以及网络自适应开启后的 Wi-Fi/移动数据音质行。
- 已验证原版菜单分区/标题顺序、菜单搜索、详情页返回和音源条件显示。
- 已验证 LX Music 第三方授权弹窗、本地文件系统选择器、URL 导入表单、禁用状态和空来源列表。
- 已验证进入“歌词”详情后，通过返回键或左侧预测性返回手势回到主菜单时，
  “歌词”条目位置与进入前一致。
- 测试结束后已将主题恢复为“跟随系统”、音质恢复为标准、第三方音乐源恢复为关闭，
  未保留测试偏好或测试音源。

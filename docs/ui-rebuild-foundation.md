# Compose MD3 前端基础、首页与设置

日期：2026-11-28

## 已完成

- 新增 Compose `MainActivity` 和启动入口。
- 新增 Material You 主题，支持 Android 12+ 动态取色，并提供明暗主题回退。
- 使用系统原生字体、Material 3 typography 和统一的 MD3 shape token。
- 新增首页、搜索、音乐库、设置四个一级导航目的地。
- 手机宽度使用 Material 3 Expressive `ShortNavigationBar` 的浮动形态；窗口宽度达到
  600dp 后切换为 `NavigationRail`。
- 主窗口启用沉浸式状态栏：系统状态栏内容保持可见，背景透明覆盖在应用页面上。
  图标明暗根据当前 Material 背景亮度动态切换；全屏播放器让渐变背景延伸到状态栏后方，
  不再留下空白占位。
- 状态栏 inset 不参与 NavHost 路由切换：Scaffold 固定零 content insets，页面标题和播放器
  顶栏在自身组件层处理安全间距，因此播放器返回主页时不会出现先错位、动画结束后再跳正的
  布局变化。
- 使用 `Scaffold`、`LargeTopAppBar`、`NavigationBarItem`、`NavigationRailItem`、
  `ElevatedCard`、`ListItem`、`Icon` 和 `Text` 等原生 MD3 控件。
- 手机顶部已移除“弥乐”眉题和固定顶栏。当前一级页面名称改为左上角、内容自适应宽度的
  40dp MD3 短吐司，作为页面列表首项随内容一起滚出屏幕，不再吸顶。
- 首页已完成第一轮真实数据与播放状态接入，设计按 PixelPlayer 的层级、留白、横向内容
  轨道和当前播放焦点组织，但使用 MeloX 自己的信息架构与 MD3 组件。
- 设置页已恢复原版主页分级与标题：顶部保留音乐源卡片和搜索，正文按
  “应用 / 扩展 / 历史 / 关于”分组，20 个原始菜单条目按原顺序展示并进入独立 MD3 详情页。
- 设置主页与详情由设置内部 NavHost 管理；返回后主菜单保持进入前的精确滚动位置，详情页
  使用系统预测性返回和 MD3 滑动转场。
- 设置详情使用分组 `ListItem`、`Switch`、`AlertDialog`、`RadioButton`、语义色卡片和
  MD3 形状；外观、播放、歌词和关于已有真实控件，其余分组保留明确的迁移说明。
- “音乐源插件”详情已恢复 LX Music 音源导入：第三方授权、本地多文件、URL、来源列表和
  删除操作，继续复用原有 `LxUserSourceStore` 与受限运行时。
- 手机底部导航与全局播放提示使用两个独立的大圆角 MD3 色块，中间以 8dp 留白分隔；不使用
  描边。两块共享同一个 MD3 shape token；播放提示固定在导航栏上方，使用紧凑高度显示封面、
  标题、歌手、进度、播放/暂停和下一首；无播放时只保留导航色块。
- 底部吐司通过根布局 overlay 浮在内容之上，不再占用 `Scaffold.bottomBar` 的矩形区域；
  可滚动内容通过本地 dock clearance 仍能完整滚动到吐司上方。
- 首页已移除重复的当前播放卡片、“音乐已就绪”欢迎卡、当前音源卡片和固定刷新按钮；
  只保留下方推荐/最近播放/新发行/歌单内容和曲目播放高亮。刷新改为 Material 3
  `PullToRefreshBox` 的下拉悬浮指示。
- 点击悬浮播放吐司会打开完整播放器；播放器隐藏底部导航，使用从底部上推的进入/退出转场，
  提供封面与歌词双模式。
- 主题支持跟随系统、浅色、深色和 Android 12+ Material You 动态取色，并由
  `MeloXAppearance` 驱动根 Compose 主题即时重组。

## 当前边界

- 首页数据来自既有音乐源能力：优先读取当前音源的 `HomeFeedCapability`；网易云额外复用
  `NeteaseLibraryClient.homeContent` 获取公开推荐/新歌/歌单，登录后再并行读取每日推荐和
  最近播放；本地推荐使用 `LocalRecommendationStore` 与 `MeloXHomeRecommendationPool`。
- 首页播放状态通过 `MediaController` 连接 `MeloXPlaybackService`，只调用现有播放器 API；
  单曲、队列和歌单播放继续走 `ProviderPlaybackCommands`。
- 网易云歌单读取复用现有 `NeteaseLibraryClient`；其他音源继续使用 `PlaylistCapability`。
  没有在 UI 中复制音源解析、网络请求、认证、缓存或队列实现。
- 设置页直接复用 `MusicProviderSelectionStore`、`MusicQualityPreferences`、
  `MeloXNetworkQualityPolicy`、`MeloXPlaybackModePreferences`、
  `MeloXSettingsPreferences` 与 `MeloXSettingsRuntime`。音乐源切换会通过原有 selection
  flow 通知首页刷新。
- 首页继续维护现有本地播放历史用于“最近播放”和推荐反馈，写入发生在 presentation 的
  ViewModel 中并切到 IO 线程，后端进程和服务契约未改。
- 搜索、音乐库仍为基础能力占位页。下载、AutoSync、局域网或设备服务的可见页面尚未迁移，
  但相关后端能力保持不变。

## 验证

- IntelliJ IDEA `build_project`：通过。
- 共享 Android App 运行配置 `MeloX App`：已通过真机安装与冷启动验证，可同时使用
  IDE 的 Run 和 Debug 按钮。
- OnePlus PJA110 真机验证：首页成功显示真实推荐曲目、最近播放、新发行和推荐歌单；
  欢迎卡、音源卡和固定刷新按钮均不显示。下拉页面时出现 MD3 悬浮刷新按钮并触发刷新。
- 真机交互验证：推荐曲目点击播放、暂停/恢复、下一首、推荐歌单加载并播放队列均成功；
  播放后“最近播放”立即更新，进程保持存活且日志未发现崩溃。
- 设置页真机验证：音乐源列表、主题选择、Material You 动态取色、播放音质列表、网络自适应
  音质的 Wi-Fi/移动数据联动均正常；深色主题切换即时生效，测试后已恢复“跟随系统”和标准音质。
- 原版设置菜单真机验证：四级分区及全部可见标题、搜索过滤、详情返回和条件菜单均正常。
  LX Music 第三方授权弹窗、本地文件选择器、URL 导入表单、空列表状态与禁用/启用切换均已验证。
- 设置滚动记忆真机验证：进入“歌词”详情再通过返回键或左侧预测性返回手势退出后，
  主菜单条目边界与进入前完全一致。
- 悬浮导航真机验证：四项 MD3E 导航完整显示，跨首页/搜索/设置保持选中状态；播放与导航
  色块之间留白清晰，页面内容可见地延伸到吐司后方，播放/暂停、下一首和进度更新正常。
- 完整播放器真机验证：点击播放吐司可展开；封面模式显示大封面、进度与传输控制，
  歌词模式成功加载双语时间轴、按当前行高亮并自动滚动。
- 动画统一为 Expressive 非线性曲线；菜单切换、设置详情、播放器展开及封面/歌词切换
  仅使用位移与透明度变换，避免触发动画期间布局重算。
- 顶栏真机验证：“弥乐”字样已移除；首页标题短吐司固定 40dp、位于左上角，上滑后随正文
  一起离开屏幕，页面顶部不保留标题占位。
- 备用 Gradle 任务 `:app:installAndLaunchDebug` 会安装默认 `.dev` Debug 包并启动
  `com.lladlam.melox.android.dev/com.lladlam.melox.MainActivity`。
- Debug 运行时显式补充 `:innertube` 的 runtime classes JAR，规避当前
  AGP/Gradle 组合未将其合入 app dex 的问题。
- 首页实现只新增 `ui/home` presentation 状态与界面，并更新 `MeloXApp` 和资源字符串；
  本阶段未修改后端逻辑或对外契约。

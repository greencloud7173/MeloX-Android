# MeloX Android 仓库记忆

## 当前目标（2026-11-28 已确认）

本仓库的下一阶段目标是只替换前端：

1. 保留 MeloX 现有后端与业务逻辑，不改变其行为和对外契约。
2. 完整移除现有的 iOS-like 前端，不保留新旧 UI 并存的混合方案、兼容层或回退入口。
3. 在确认旧前端已清理完成、项目边界和可编译性已核对后，再开始重建 UI。
4. 新前端使用 Kotlin、Jetpack Compose 和 Android 原生 Material Design 3 控件。
5. 视觉、布局和交互设计参考
   `C:\Users\green\IdeaProjects\PixelPlayer`。该目录是设计参考源，不是要整体复制进
   MeloX 的代码库；只迁移适合 MeloX 的信息架构、视觉语言和交互方式。

本目标优先于仓库中 README、CHANGELOG 和旧发布说明关于
“Apple Music 外观”“Classic 外观”“iOS 风格”等历史设计描述。那些文档只记录历史，
不得作为继续实现 iOS-like 前端的依据。

## 不可破坏的后端边界

前端重做期间，默认保持以下能力及其行为、数据格式和对外契约不变：

- `core`、`playback`、`dlna`、`lan`、`miplay`、`platform`、`usb`、`hidden-api`、
  `innertube` 等业务与平台能力。
- 播放引擎、Media3/MediaSession、通知、后台播放、队列、音质选择、歌词时间线、
  AutoMix、均衡器和设备切换。
- 音乐源、插件系统、网络请求、认证、缓存、下载、离线媒体、数据库、同步和导入导出。
- Activity/Intent、深链、权限、`ContentProvider`、系统组件及其他外部集成契约。

允许新增或修改 presentation/state adapter、ViewModel 和 UI 与业务层之间的映射，
但不得借 UI 重做重写、复制或迁移后端逻辑。若现有接口确实不足，只做最小边界适配，
并说明原因、补充相应验证；不能顺手改变业务语义。

## 旧前端移除阶段

- 旧界面入口主要在 `android/app/src/main/kotlin/com/lladlam/melox/ui`。
  重点识别并删除 `ui/glass`、`ui/animation`、iOS/Apple Music 命名的组件、
  页面转场、液态玻璃、iOS 手势和专属视觉资源。
- 删除前先盘点调用方、资源、主题、依赖和系统入口，区分 UI 专属代码与后端代码。
- 只删除已确认属于旧前端的代码、资源、字体、依赖和测试；后端模块不得因目录相近而被误删。
- 清除范围包括仍在使用的 iOS-like 组件以及只为它们存在的死代码，不能仅隐藏入口或更换样式。
- 移除完成后，必须通过引用扫描确认旧组件和旧设计依赖不再被业务代码引用，
  并完成编译/测试验证。该验证通过后，才进入新前端实现。

## 新前端实现规则

- 使用 `androidx.compose.material3` 的原生 MD3 组件与语义色、排版和形状 token。
- 渲染顺序必须遵循“本地优先”：一切不依赖网络、账号、媒体扫描或其他外部输入的 UI
  控件必须先在首帧显示，包括页面标题、导航、搜索框、主题控件、静态菜单、返回按钮和已知
  的本地设置值。网络或外部数据只能渐进填充内容区，不得阻塞这些控件的组合或让整页退回
  全屏加载占位。
- 优先使用 MD3 的 `Scaffold`、`TopAppBar`、`NavigationBar`/`NavigationRail`、
  `ListItem`、`Card`、`Button`、`IconButton`、`FloatingActionButton`、`Dialog`、
  `ModalBottomSheet`、`Slider`、`Snackbar` 等标准控件，并保持 Material 交互语义。
- 支持 Material You 动态取色、明暗主题和必要的自适应布局。
- 设计可以借鉴 PixelPlayer 的界面组织、层级、留白和动效节奏；不得复刻其业务代码，
  也不得用自绘控件重新制造 iOS 视觉或交互。
- 新界面必须继续接入既有后端能力，功能不能因换皮而丢失。

## 阶段验收

- 旧前端代码、iOS-like 组件、入口、UI 专属资源和依赖已彻底移除，且无残留引用。
- Android 项目可编译，相关测试通过。
- 新界面的全部可见流程使用 Compose MD3 控件和 Material 语义。
- 现有后端能力与外部契约保持不变，核心功能经回归验证。

## IDE 构建控制

- 当前工作区已接入 IntelliJ IDEA 构建控制。需要验证项目编译时，优先通过
  `execute_tool(command="build_project")` 使用 IDE 自身的构建系统。
- IDE 当前没有预配置的运行配置；运行测试或应用前先通过
  `execute_tool(command="get_run_configurations")` 检查，不要假设配置名称。
- 项目自带的 `android/gradle/wrapper/gradle-wrapper.jar` 缺少 `Main-Class`，直接运行
  `gradlew.bat` 可能在构建开始前失败。IDE 构建可作为当前主要验证入口；若必须使用命令行，
  应使用本机匹配的 Gradle 分发包，并在形成正式修复前明确记录该独立问题。

## 当前前端进度

- 2026-11-28：旧前端已清空，Compose MD3 重建第一阶段已完成。
- 已建立 `MainActivity` 应用入口、Material You 明暗主题、MD3 排版与形状。
- 已建立首页、搜索、音乐库、设置四个一级目的地，以及手机悬浮
  `ShortNavigationBar`、宽屏 `NavigationRail` 的自适应主导航。
- 手机顶部不再显示“弥乐”眉题，也不再保留固定 Scaffold 顶栏。当前一级页面标题使用左上角
  40dp 高的单独文字，不使用背景色块、容器、圆角、阴影或描边，并作为页面滚动列表首项；
  页面上滑时标题随内容一起划出屏幕，不保持吸顶。
- 页面标题不得被加载态、错误态或空态分支跳过。进入页面第一帧必须立即显示当前页名，
  网络内容随后填充；不得等 `isLoading` 结束后才组合标题。
- 左上角页名属于各一级页面自身内容，必须作为对应 Lazy 列表的 40dp 首项渲染并跟随该页面
  滚动离屏；不得抽成 Activity 级独立标题层。一级页面切换时，标题与页面其他内容一起参与
  `AnimatedContent` 交叉淡化。
- `MainActivity` 使用透明沉浸式状态栏：`decorFitsSystemWindows=false`，状态栏内容保持
  可见并覆盖在应用背景上方，不再通过隐藏状态栏换取沉浸。状态栏图标颜色必须根据当前
  `MaterialTheme.colorScheme.background` 亮度动态选择黑色/白色。
- 冷启动窗口必须在 `super.onCreate()` 前读取 `MeloXAppearance.themeMode` 并选择应用的
  明色/暗色窗口主题，不能继承系统暗色作为启动背景；同时禁用系统猜测的预览窗口，
  避免“应用亮色主题、系统暗色”时先闪一帧 MD3 暗色。
- 动态取色关闭时，MeloX 必须使用完整的静态 `MeloXLightColorScheme` /
  `MeloXDarkColorScheme`，所有 MD3 surface container、inverse、outline、error 和 highlight
  角色都必须显式定义；Activity 的 `colorAccent`、`colorControlActivated` 与 ripple highlight
  也必须使用同一 MeloX 静态主色，不能回落到系统 wallpaper accent。
- 静态配色必须保持同一紫色色系：primary、secondary、tertiary 只通过明度、饱和度和容器层级
  区分，不得再混用粉色、橙色或其他跨色相强调色。
- 全屏播放器等沉浸路由必须让页面背景延伸到状态栏区域；不得在 status bar 后保留空白背景。
- 状态栏处理必须高于页面转场并保持稳定：外层 Scaffold 固定使用零
  `contentWindowInsets`，不得随路由切换 inset；状态栏安全间距由页面顶部组件各自负责。
  播放器返回主页的动画期间不得触发布局重排或结束后位置跳变。
- 首页已完成第一轮真实数据接入：当前音源的 `HomeFeedCapability`、网易云公开首页内容
  与登录后的每日推荐/最近播放、本地推荐池和本地播放历史，统一映射为
  `ui/home/HomeUiState`。
- 网易云首页推荐必须保留官方区块语义，不能把多个接口结果合并成单一“为你推荐”列表：
  推荐歌单、每日推荐、专属定制、私人漫游、地区推荐、正在流行、根据喜欢歌曲推荐、新歌、
  雷达歌单、排行榜和专属歌单分别映射为独立的 `HomeUiState` 区块。
- 首页优先使用 `NeteaseLibraryClient.homeContent` + `dailyRecommendedSongs` 返回的官方
  区块；本地推荐池只作为独立补充，不得覆盖或打乱官方推荐区块。
- 网易云首页必须恢复上游冷启动缓存机制：缓存键由当前 Cookie、音乐地区和播客开关组成，
  启动/上下文变化时先用 `NeteaseLibraryCache.loadHomeContent()` 展示缓存，再通过
  `beginHomeColdStartRefresh()` 的 30 分钟闸门决定是否后台刷新。每次成功拉取
  `homeContent` 后写回缓存；下拉刷新仍使用 `refresh=true` 强制请求服务端。账号登录、
  音源切换和首页相关偏好变化都必须重新走该缓存/刷新流程。
- 首页还必须通过 `HomeCacheStore` 持久化完整 `HomeContentSnapshot`，包含官方区块、
  本地推荐、最近播放、新发行以及所有歌单集合。冷启动先恢复完整缓存并将
  `isLoading` 置为 false，再按原有闸门后台刷新；网易云官方首页请求失败时不得用部分
  结果覆盖已有完整快照。该缓存属于 presentation 层，不得改变 Provider 或播放契约。
- `MeloXApplication` 在进程启动、Activity 创建前必须调用 `HomeColdStartCache.prewarm()`；
  `HomeViewModel` 的首个 `HomeUiState` 直接使用预热完成的内存快照，不能等 ViewModel
  自己再发一次磁盘读取后才离开加载态。真机验收标准是 `am start -W` 返回后的第一帧已显示
  上次的推荐歌单、每日推荐和最近播放，而不是先显示加载卡。
- 首页通过 `MediaController` 绑定 `MeloXPlaybackService`，展示当前曲目、封面、进度、
  时长和下一首可用状态，并提供播放/暂停、下一首、单曲与队列播放。
- 首页歌单点击复用既有 `PlaylistCapability`；网易云歌单通过现有
  `NeteaseLibraryClient` 读取。播放行为继续通过 `ProviderPlaybackCommands`，不得在 UI
  内实现音源解析或播放队列逻辑。
- 本地最近播放与推荐行为仍写入现有 `LocalRecommendationStore`；该写入放在
  presentation 状态适配层并切到 IO 线程，不改变播放服务契约。
- 设置页已还原原版主页信息架构：按“应用 / 扩展 / 历史 / 关于”四组展示
  `通用、外观、内容、播放、歌词、存储管理、音乐源插件、功能模块、听歌识曲、私信与站内分享、
  一起听、签到领会员、页面与标签栏、背屏控制、历史日推、远程兼容性配置、关于 MeloX、
  隐私政策与免责声明、开发者选项、测试功能尝鲜`。菜单支持搜索，并按当前音源保留原版的
  私信/一起听/酷狗会员条件显示。
- 设置主页与详情必须使用设置页内部 NavHost；主菜单 `LazyListState` 由父层持有，进入详情
  再返回时滚动位置必须精确保留。详情返回使用内部 NavHost 的滑动转场与系统预测性返回，
  不得依赖与外层主导航竞争的自定义 BackHandler。
- 设置详情继续使用 Compose MD3；主题/动态取色、播放音质、网络自适应音质、随机播放、
  自动播放、AutoMix、智能队列、上一首行为和歌词显示均已真实接入。
- `SettingsFeaturePanel` 内可能连续输出多个 `FeatureSection`，公共面板必须使用统一的
  `Column(verticalArrangement = Arrangement.spacedBy(20.dp))`；歌词、消息、一起听、标签栏、
  历史日推等多分组页面不得出现第二、第三张标题卡片贴连的问题。
- “音乐源插件”分组已恢复 LX Music 音源导入：第三方授权门、本地 JavaScript 多文件导入、
  URL 导入、9 MB 限制、已安装来源列表与删除操作。实现继续复用
  `ThirdPartyMusicSourceConsentStore`、`LxUserSourceStore` 和现有 `LxUserPlaybackResolver`，
  不得在 UI 中复制脚本执行或播放解析逻辑。
- 插件页还必须恢复 MeloX Plugin API v1 管理：通过 SAF 导入 `.melox-plugin`，
  复用 `MeloXPlugins`/`PluginManager` 的校验、安装、更新、启用、禁用、卸载与运行状态，
  默认禁用；不得在 UI 中自行解 ZIP、执行脚本或伪造启用成功。
- 音乐源在设置页切换后通过 `MusicProviderSelectionStore.changes` 通知首页刷新；不得绕开
  该存储直接修改音源。
- 设置主页的音源卡片先读取当前音源登录状态并显示账户名。已登录网易云账号点击卡片进入
  用户主页，未登录时进入登录路由；右侧“切换”仍只打开音乐服务弹窗。用户主页底部提供
  退出登录。设置内部登录路由激活时继续隐藏全局悬浮播放栏与导航。
- 设置页“音乐源插件”详情只管理 MeloX Plugin API v1 插件，不再包含 LX Music 入口。
  LX Music 的授权、文件/URL 导入、已安装列表和删除必须完整放在设置首页音乐服务卡片
  打开的音乐服务弹窗内；该弹窗同时列出内置源和已启用动态插件，并提供“优先官方源”和
  “多平台聚合搜索”开关。界面文案不得再写“原生插件”。聚合搜索开启后继续展示参与平台白名单；
  搜索歌曲路由通过 `UnifiedMusicService` 按白名单聚合，不得把结果合并成其他音源身份。
- 音源登录统一使用 Compose MD3 路由，并复用现有认证客户端与会话存储。网易云保留手机号、
  扫码和网页三条登录路径；QQ、酷狗、汽水使用各自二维码协议，酷我使用手机号，Bilibili 与
  YouTube 使用 WebView，Spotify 使用 loopback OAuth，Apple Music 使用 MusicKit 凭据，
  Jellyfin 使用服务器凭据。不得在 UI 内伪造登录成功或复制播放解析逻辑。
- 首页页标题右侧显示当前网易云用户头像；未登录或头像缺失时显示 MD3 Person 占位。点击已登录
  头像进入账户主页，未登录时进入网易云登录。账户主页还原原版的用户资料、关注/粉丝/歌单数、
  周榜/总榜听歌排行、用户歌单列表与歌单详情子路由，并继续通过 `ProviderPlaybackCommands`
  播放排行和歌单。
- 账户主页的等级与累计听歌信息必须作为可点击的 MD3 入口，点击后在账户内部 NavHost 的
  内置 WebView 页面打开网易云官方等级说明页 `https://music.163.com/#/user/level`；
  不得调用外部浏览器。加载前必须把 `NeteaseSessionStore` 中当前 `MUSIC_U` 会话写入
  WebView CookieManager，WebView 需支持 JavaScript、Cookie、加载进度、网页历史返回和重试。
- 设置页所有 `SettingsRoute` 必须保留真实内容页，不得再出现“迁移中”占位卡。通用页已接入
  默认启动页、屏幕常亮；外观页接入封面动效、减弱动态；内容页接入网易云地区、歌单播放量
  和下载歌词；歌词页接入时间偏移、语言及系统歌词通知。
- 内容模块开关直接写入 `feature_podcasts`、`feature_history`、`feature_downloads`、
  `feature_cloud`，并通过 `MeloXPreferenceSignals` 通知首页和音乐库重新读取偏好。
- 标签栏设置通过 `MeloXNavigationPreferences` 控制一级导航显示和默认页；修改后主导航
  立即重组，冷启动继续使用同一持久化值。
- 存储页提供缓存/下载统计、清缓存和清下载；听歌识曲复用 `SongRecognitionClient`；
  私信联系人复用 `NeteaseMusicOperationsClient`；一起听复用现有房间 API；酷狗签到复用
  `KugouLiteDailyCheckIn`；历史日推复用 `DailyHistoryStore`。
- 远程配置页复用 `MeloXRemoteConfigRuntime`/Consent；法律页读取现有 legal assets；
  实验页接入逐字 AutoSync 与歌词强绑定；开发者页提供可分享的诊断快照。
- 搜索页已恢复原版结果分类路由：`Songs`、`Albums`、`Artists`、`Playlists`、`Podcasts`、
  `Users`，对应 `search/page/{分类名}`。网易云使用歌曲 `SearchCapability` 与现有
  `NeteaseUniversalSearchClient`；其他音源使用 `SearchCapability`，并在实现
  `CatalogSearchCapability` 时开放歌单、专辑和艺术家分类。
- 搜索历史使用 `id + query + timestamp` 结构持久化，最近优先、按查询词去重、最多 15 条，
  支持点击复搜、单条删除和全部清空。不要在 UI 中直接复制音源解析或目录映射逻辑。
- 搜索页、设置菜单搜索框和音乐库页内搜索框统一使用原生 MD3 filled `TextField` 的语义色块，
  不得使用描边输入框或自绘背景；容器色取 `surfaceContainerHigh`，底部指示线隐藏，圆角沿用
  主题 `extraLarge`。设置页其他非搜索用途输入框不套用该规则。
- 搜索曲目点击通过 `ProviderPlaybackCommands` 播放；歌单、专辑、艺术家搜索结果复用现有
  `PlaylistCapability`、`AlbumCapability`、`ArtistCapability` 拉取完整曲目后播放。
- 搜索歌曲的“正在播放”高亮必须比较 `MusicResourceId`；完整 `currentTrack` 缺失时从 Media3
  `mediaId` 解码。不得用标题或歌手文本判断，否则同名歌曲或同歌手歌曲会被错误地一起高亮。
- 搜索与音乐库的分类导航统一使用可横滑的 MD3 语义色块：未选中为
  `surfaceContainerHigh / onSurfaceVariant`，选中为强调最高的
  `primary / onPrimary`，无下划线 indicator 和分隔线。分类支持在内容区横向滑动切换
  相邻子标题，并同步原有子路由；分类切换不得同时组合整页新旧 Lazy 列表，也不得添加
  `graphicsLayer.alpha` 淡入。
- 音乐库已移除 `Songs` 一级界面，`Playlists` 是音乐库的默认首屏。当前一级路由为
  `Playlists`、`Albums`、`Artists`、`Podcasts`、`Cloud`、`History`、`Downloads`，
  对应 `library/page/{原版枚举名}`。歌单、专辑、艺人详情分别使用
  `library/detail/{playlist|album|artist}/{source}/{id}`，详情位于音乐库内部 NavHost，
  由系统返回和预测性返回手势处理，不与外层主导航竞争。
- 音乐库一级页面使用上述 MD3 色块分类导航，页面标题仍是列表首项。
  Playlists、Albums、Artists、History 支持页内搜索；曲目列表页使用
  `PullToRefreshBox` 刷新。歌单、专辑、艺人详情提供封面/元数据、播放全部、随机播放和
  完整曲目列表。
- 音乐库数据适配继续保持只读边界：当前音源的 `UserLibraryCapability`、
  `LibraryCollectionCapability`、`PlaylistCapability`、`AlbumCapability`、
  `ArtistCapability`，网易云既有 `NeteaseLibraryClient`/公开首页/云盘/最近播放，以及
  现有下载存储统一映射为 `LibraryUiState`。播放只调用 `ProviderPlaybackCommands`，
  不在 UI 内解析音源。
- 网易云歌单列表与详情不得走通用 `PlaylistCapability`：网易云 Provider 不提供该能力。
  列表必须继续使用 `NeteaseLibraryClient`，并在完整 snapshot 失败时通过独立的用户歌单
  接口或 `NeteaseLibraryCache` 保留歌单；详情必须使用
  `NeteaseLibraryClient.playlistDetail()`、`NeteaseLibraryCache` 缓存与离线回退，恢复上游
  `MeloXUnifiedPlaylistDetailScreen` 的数据路径。
- 音乐库每次进入或重新点击“云盘”页面时，都必须自动调用
  `NeteaseUniversalSearchClient.cloudSongs()` 刷新云盘歌曲；刷新只更新云盘列表并保留现有
  本地状态，不能为了刷新云盘而重新拉取整个音乐库。
- 云盘页的歌曲单击、播放全部和随机播放必须按原版走
  `PlaybackCommands.playQueue/playAll` 的 Netease 队列路径，不能先进入 Provider
  下载流程；未下载的云盘歌曲应在单击后直接准备并播放。
- 音乐库每次进入或重新点击“播客”页面时，必须独立刷新播客内容，并保留切换其他页面时的
  已有列表。历史、下载和集合页依赖已加载快照或本地响应式存储，不额外触发整库网络刷新。
- 手机主导航已切换为 Material 3 Expressive 的 `ShortNavigationBar`。全局播放提示和导航栏
  是两个独立的大圆角 MD3 色块，中间只用留白分隔，不使用描边；有播放时上方显示曲目、封面、
  进度、播放/暂停和下一首，无播放时只显示导航色块。两块必须引用同一个 MD3 shape token；
  播放块保持紧凑高度，不能因封面或按钮撑成与导航同高。
- 手机底部吐司必须作为内容上方的 overlay，不得放进 `Scaffold.bottomBar` 形成独立矩形区域。
  页面滚动内容要延伸到色块下方，并通过 `LocalMeloXFloatingDockClearance` 留出可滚动到底部的
  余量，形成悬浮于内容之上的效果。
- 从首页打开的歌单详情路由必须继续显示全局悬浮播放提示和主导航；播放器、账户、
  登录及其他沉浸路由仍隐藏它们。歌单详情继续通过 `LocalMeloXFloatingDockClearance`
  在底部为悬浮 dock 留出滚动空间。
- 悬浮播放状态由 Activity 级 `PlaybackDockViewModel` 绑定 `MeloXPlaybackService`，跨首页、
  搜索和设置保持同一播放状态；不得把播放器连接或队列控制复制进各页面。宽屏仍使用
  `NavigationRail`。
- 首页不得再渲染与全局吐司重复的当前播放卡片；“音乐已就绪”欢迎卡和显示当前音源的卡片
  也已移除。首页保留下方推荐、最近播放、新发行、歌单和曲目播放高亮，当前曲目控制只由
  悬浮吐司承担。
- 首页推荐、最近播放和新发行的单曲统一使用 MD3 Expressive 风格纵向列表行：
  原生 `ListItem` + 大圆角语义色块、封面、标题、艺术家和播放状态；不得退回横向单曲卡。
  “推荐歌单”等歌单区域继续保持现有横向卡片样式。
- 首页不显示问候语，标题和右侧头像保持现有样式。内容顺序按原版固定为：
  推荐单曲（非空时，保持纵向列表）→ 推荐歌单卡片 → 每日推荐 → 新发行 → 正在流行 →
  专属定制 → 排行榜 → 雷达歌单 → 专属歌单 → 地区推荐 → 私人漫游 → 相似歌曲；
  最近播放作为保留内容放在原版区块之后，错误提示最后显示。歌单、排行榜、雷达和专属歌单
  继续使用现有横向卡片，不在本轮改造成其他样式。
- 首页推荐歌单卡片点击不得直接播放全部歌曲，必须进入独立歌单歌曲列表路由；列表页提供
  明确的播放全部和随机播放动作。网易云首页区块只返回 `playCount`、不返回 `trackCount`，
  因此首页推荐歌单必须按 playlist id 从详情摘要回填真实歌曲数，卡片不得显示伪造的 0。
- 首页歌单详情和音乐库歌单详情都必须提供歌单内歌曲搜索，使用原生 MD3 filled
  `TextField` 色块；搜索在已加载曲目上按标题、艺术家和专辑实时本地过滤。搜索只影响可见
  列表，点击歌曲时播放队列仍使用完整歌单；“播放全部 / 随机播放”也继续作用于完整歌单。
- 首页不得保留右上角刷新按钮；刷新使用 Material 3 `PullToRefreshBox`，下拉时在内容上方
  显示 MD3 色彩化悬浮刷新按钮/指示器，并继续调用既有 `HomeViewModel.refresh()`。
- 首页、搜索、音乐库、设置四个一级路由之间使用原版参数：进入 320ms、退出 240ms，
  两者均使用 `FastOutSlowInEasing` 交叉淡化；页名作为页面内容的一部分同步参与转场。
  搜索/音乐库标签切换继续直接替换内容。
  用户主动进入设置详情、音乐库详情或完整播放器时使用更长交叉淡化：子界面淡入时上一级
  同步淡出，返回时上一级淡入、子界面同步淡出，避免单边切换造成闪烁。
- 一级页面交叉淡化必须由显式 `AnimatedContent(targetState = 当前一级目的地)` 执行，
  不能让四个页面各自依赖 NavHost 默认转场。NavHost 继续维护一级路由栈和播放器覆盖层，
  但其一级目的地内容为空；实际页面由 AnimatedContent 渲染并用 SaveableStateProvider
  保留各页状态，播放器打开时整层一级内容同步淡出。
- 完整播放器进入仍保留自下而上的大范围空间转场，并与上一级交叉淡化同时进行；返回时同步
  淡出并向下退出。
- 全局禁止使用“横向轻移”转场。页面内部用户主动触发的动画（滚动、歌词、封面、吐司状态）
  不属于路由动效，可保留。
- 点击悬浮播放色块的媒体区域会以自下而上的转场打开完整播放器路由；播放器内导航栏隐藏。
  完整播放器必须提供“封面 / 歌词”双模式：封面模式展示大封面、曲目信息、可拖动进度和
  上一首/播放暂停/下一首；歌词模式复用 `MeloXProviderLyricsLoader`，按播放时间轴高亮、
  自动滚动，并允许点击时间同步歌词跳转。
- 歌词动画复用 `LyricLine.syllables` 时间轴逐字染色；选中行通过绘制层完成非线性缩放、
  透明度和翻译/罗马音过渡，行切换由平滑播放时钟驱动，不得只在 500ms 播放轮询时跳变。
  “减弱动态效果”开启时退化为即时滚动和最短过渡。
- 完整播放器只复用现有 `PlaybackDockViewModel`、MediaController 和歌词加载器，不得复制
  播放解析、歌词下载、缓存或业务规则。
- 完整播放器顶栏提供播放顺序按钮，按原版三态循环：随机播放、列表循环、单曲循环。
  状态必须读写现有 `MeloXPlaybackModePreferences.shuffle` 与 `repeat_mode`；播放服务冷启动
  继续恢复 `Player.repeatMode`，`PlaybackDockViewModel` 初始状态也必须直接读取同一偏好，
  不得建立第二套播放顺序存储。
- 完整播放器三点菜单使用 MD3 `ModalBottomSheet`，已恢复歌曲信息、下一首播放、
  加入队列、加入写入型歌单、下载/删除下载、睡眠定时、查看评论和系统分享。动作继续复用
  `FavoriteCapability`/`FavoriteStateCapability`、`PlaylistWriteCapability`、现有下载存储、
  播放队列命令和 `playback_sleep_timer_end_epoch_ms`，不得在播放器 UI 内复制解析逻辑。
- 三点菜单不得再提供喜欢功能。完整播放器顶栏直接显示实心/空心喜欢状态按钮，点击复用
  `PlayerActionsViewModel.toggleFavorite` 与现有收藏能力；进入播放器或切歌时必须立即刷新
  当前曲目的喜欢状态，不能等三点菜单打开后才读取。
- 网易云 Provider 必须实现 `FavoriteStateCapability`，`setFavorite()` 通过现有
  `NeteaseMusicOperationsClient.setSongLiked()` 写入 `/api/song/like`，确保收藏同步到
  网易云「我喜欢的音乐」歌单；`isFavorite()` 必须读取云端 `song/like/get` 的喜欢 ID
  集合并短时缓存，不能只读 `MeloXUnifiedFavorites`。`PlayerActionsViewModel` 随后继续
  同步 `MeloXUnifiedFavorites`，但云端状态优先，避免把云端已喜欢、本地未喜欢的歌曲显示
  为未喜欢。
- 当前曲目开始播放时必须由 Activity 级 `PlayerActionsViewModel` 立即预取云端喜欢状态，
  完整播放器复用同一个 ViewModel，不得在进入详情时重新发起第二条喜欢查询。喜欢结果未知时
  顶部按钮显示小型进度指示，不得先渲染空心心形再跳成实心心形；云端结果返回后立即显示真实
  状态。切歌必须取消旧请求并阻止旧结果覆盖新曲目，同一曲目已解析或正在解析时重复 `refresh`
  直接复用当前任务。
- 查看评论使用现有 `NeteaseSocialExtrasClient.songComments` 与
  `songCommentReplies`，区分精彩评论、最新评论和回复分页。私信、动态、听歌排行等入口
  尚未接入时不得伪造；后续继续使用现有网易云客户端。
- 每次重新进入同一曲目的评论页都必须重新请求第一页，不能因 ViewModel 中已有旧评论就
  跳过刷新；切歌或重新打开评论会取消上一代请求，旧响应不得覆盖新结果。
- 网易云联系人与私信参与者的名称解析必须跳过 JSON `null` 和字面量字符串 `"null"`，
  并按 `remarkName`、`nickname`、`nickName`、`userName` 及嵌套 `user` 资料依次回退，
  不得把 `"null"` 直接显示给用户。
- 进入“私信与站内分享”的 Lazy 列表内容后必须自动调用 `loadContacts()`；手动入口仅作为
  刷新联系人使用，不能让用户先点按钮才看到联系人。
- 三点菜单的当前曲目必须先从 Media3 extras 恢复完整 `MusicTrack`；当 artist/album extras
  缺失时，必须回退到 `MediaMetadata.artist`、`albumTitle`、artwork 和播放器 duration，
  不得仅因 extras 为空就显示“未知歌手”或空专辑。
- 页面菜单、设置详情、播放器展开/关闭、封面/歌词切换和播放吐司展开统一使用
  `MeloXMotion` 的非线性 Expressive 曲线：进入减速、退出加速，alpha 使用更短的效果曲线。
  动画只改变位移、缩放或透明度，不在转场帧中触发布局重算。
- 下一阶段继续按页面接入既有后端服务与状态适配层；后端契约和业务行为继续保持不变。
- IDE 共享运行配置为 `.run/MeloX App.run.xml`，类型是 Android App，模块为
  `MeloX-Android.app`。工具栏选择 `MeloX App` 后，Run 和 Debug 都会安装并启动
  `MainActivity`。
- Gradle 任务 `:app:installAndLaunchDebug` 保留为命令行备用入口，执行安装并通过
  `adb -d` 启动连接的 USB 手机。
- 首次安装时手机必须解锁并在系统安装器确认；运行任务本身不保存或输入用户锁屏凭据。


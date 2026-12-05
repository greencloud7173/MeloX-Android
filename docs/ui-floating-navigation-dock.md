# 悬浮 MD3E 导航与播放吐司

日期：2026-11-28

## 结构

- 手机底部使用 Material 3 `ShortNavigationBar` 与 `ShortNavigationBarItem`。
- 播放提示使用 `secondaryContainer` 大圆角色块，导航使用 `surfaceContainerHigh` 大圆角色块。
- 两个色块读取同一个 `MaterialTheme.shapes.extraLarge` 实例，确保可见圆角一致。
- 两块之间使用 8dp 留白分隔，不使用分割线或描边。
- 播放块使用 36dp 封面、34dp 主控制按钮、40dp 下一首按钮、4dp/2dp 上下内边距和
  2dp 进度条，保持紧凑高度。
- 有当前媒体时，吐司顶部展开播放信息、封面、进度、播放/暂停与下一首；无媒体时自动收起，
  只显示导航栏。
- 吐司使用 `navigationBarsPadding()`，并作为内容上方的根布局 overlay，不占用
  `Scaffold.bottomBar` 的独立矩形区域。
- `LocalMeloXFloatingDockClearance` 为页面翻滚内容提供动态底部余量，使列表可以滚动到
  吐司上方，同时背景内容在吐司周围保持可见。
- 首页不渲染第二份当前播放卡片，播放信息只在全局吐司出现。

## 状态

- `PlaybackDockViewModel` 是 Activity 级状态，通过 `MediaController` 连接现有
  `MeloXPlaybackService`。
- 导航切换不会重建播放控制器；首页、搜索、设置的播放提示保持同步。
- 播放控制只调用 MediaController 的现有 play/pause/next API，没有修改播放服务、队列、
  音源解析或通知契约。
- 宽屏仍使用 `NavigationRail`；本阶段没有把播放吐司合并进侧边导航。

## 顶部标题吐司

- 手机顶部不再显示“弥乐”，只显示当前一级目的地：首页、搜索、音乐库或设置。
- 标题使用 `surfaceContainerHigh` 的 MD3 色块，固定高度 40dp，宽度由标题内容决定，
  位于页面内容左上角。
- 标题吐司是滚动列表的首项，不放在 Scaffold topBar，也不吸顶；页面上滑时随正文一起
  划出屏幕，并完全释放顶部占位。

## 验证

- IntelliJ IDEA `build_project`：通过。
- OnePlus PJA110：四项导航全部可见，首页、搜索、设置之间切换正常。
- 设置页播放吐司继续显示当前媒体，播放/暂停与下一首成功更新全局状态。
- 播放提示与导航已拆为共享圆角的两块 MD3 色块，留白分隔明确；内容可在色块周围和间隙中
  透出，不再出现包裹两者的方形控件底。
- 播放进度持续刷新，应用进程稳定，日志未发现崩溃。

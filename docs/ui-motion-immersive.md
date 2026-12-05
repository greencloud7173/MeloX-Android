# 沉浸式状态栏与 Expressive 动效

日期：2026-11-28

## 沉浸式状态栏

- `MainActivity` 在 `enableEdgeToEdge` 后关闭 decor fits system windows。
- 状态栏内容保持可见；状态栏本身透明，应用背景通过 edge-to-edge 延伸到其后方。
- 状态栏图标明暗根据 `MaterialTheme.colorScheme.background.luminance()` 动态设置：
  浅色界面使用黑色图标，深色界面使用白色图标。
- 完整播放器把 `Scaffold.contentWindowInsets` 设为零并让渐变背景覆盖状态栏区域，
  避免状态栏 inset 产生独立空白带。
- 根 Scaffold 对所有路由都固定使用零 content window insets；状态栏安全间距由页面标题
  短吐司和播放器顶栏等顶层组件处理。因此状态栏逻辑不依赖路由切换，转场期间不会重排。
- 底部系统导航栏仍保留手势区域，播放/导航吐司使用 `navigationBarsPadding()` 避让。

## Expressive 非线性动效

- `MeloXMotion` 提供统一的空间/效果动画规格。
- 进入动画使用 Emphasized Decelerate，退出动画使用 Emphasized Accelerate；
  alpha 使用更短的标准减速/加速曲线。
- 主导航切换、设置主菜单/详情、完整播放器入场/退场、封面/歌词切换和播放吐司展开
  全部使用统一规格。
- 转场只改变 `translation`、`scale` 或 `alpha`，不改变待转场页面的布局尺寸，
  减少动画期间的重组和 remeasure，提升高刷新率设备上的帧稳定性。

## 验证

- IntelliJ IDEA `build_project`：通过。
- OnePlus PJA110：状态栏时间与系统图标正常显示，播放器背景延伸到状态栏后方，
  浅色界面自动使用深色图标。
- 菜单、设置详情和播放器转场均使用非线性加/减速曲线，未发现布局跳动或崩溃。

# Compose MD3 完整播放器

日期：2026-11-28

## 进入方式

- 点击底部悬浮播放色块的媒体区域打开完整播放器。
- 播放器使用独立 `player` 路由，自下而上进入，退出时向下滑出。
- 播放器打开期间隐藏底部导航与播放吐司；返回后恢复来源页面及其状态。

## 封面模式

- 大尺寸封面、曲目名、歌手和专辑信息。
- 可拖动进度 Slider，并显示当前位置和总时长。
- 上一首、播放/暂停、下一首均调用现有 `PlaybackDockViewModel` 的 MediaController API。
- 上一首遵循 PixelPlayer 同类逻辑：当前播放超过 3 秒时先回到开头，否则切到上一曲。

## 歌词模式

- 使用现有 `MeloXProviderLyricsLoader` 加载歌词，自动选择、缓存、翻译和音译规则保持不变。
- 根据 `LyricsDocument.highlightedIndex` 与实时播放位置高亮当前行。
- 当前行变化时自动滚动到可视区域；用户点击时间同步歌词可跳转播放位置。
- 显示翻译/音译前继续读取 `MeloXSettingsRuntime` 的现有设置。
- 加载中、无歌词和失败状态均有 MD3 反馈。

## 边界

- 播放器只新增 presentation 状态与路由，不修改播放服务、队列、音源解析、歌词下载或缓存。
- `PlayerLyricsViewModel` 只调用既有 `MeloXProviderLyricsLoader` 并管理 UI 加载状态。

## 验证

- IntelliJ IDEA `build_project`：通过。
- OnePlus PJA110：播放吐司可打开完整播放器，封面模式布局、进度与控制正常。
- 歌词模式成功显示时间同步双语歌词，当前行高亮并自动滚动。

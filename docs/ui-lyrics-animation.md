# Lyrics animation

The player lyrics view derives two clocks from the playback snapshot:

- a smooth display clock for the focused line;
- an active-line clock that updates state only when the highlighted line changes.

Only the selected lyric row reads the high-frequency position. Rows use `graphicsLayer` for scale
and alpha, so focus transitions do not trigger layout.

Authored word timing uses `LyricLine.syllables` to color passed and upcoming syllables
independently. Line-synchronized lyrics fall back to proportional progress across the line.
Translation and romanization follow the same focus animation.

When `MeloXDisplayPreferences.reduceMotion` is enabled, focus transitions become effectively
instant and automatic lyric scrolling switches to immediate positioning. Word coloring still
follows playback timing.

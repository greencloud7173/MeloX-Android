# Home recommendations

The NetEase home path keeps official recommendation blocks separate:

- recommended playlists;
- daily recommendations;
- tailored songs;
- private roaming;
- regional recommendations;
- trending now;
- recommendations based on liked songs;
- new songs;
- radar playlists;
- charts;
- personalized playlists.

`HomeViewModel.loadNeteaseHomeData()` maps each `NeteaseHomeContent` field into its own
`HomeUiState` list. The local recommendation pool remains an independent fallback/supplement and
does not flatten the official routes.

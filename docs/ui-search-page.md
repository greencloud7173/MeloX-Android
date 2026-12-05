# Search UI

## Routes

The search presentation mirrors the original result categories:

| Category | Route |
| --- | --- |
| Songs | `search/page/Songs` |
| Albums | `search/page/Albums` |
| Artists | `search/page/Artists` |
| Playlists | `search/page/Playlists` |
| Podcasts | `search/page/Podcasts` |
| Users | `search/page/Users` |

The six routes live in a search-local `NavHost`. The category selector is the native Material 3
`SecondaryScrollableTabRow` with its standard indicator and divider. Category changes replace the
route immediately and animate only a draw-phase `graphicsLayer` alpha entrance, so two full result
lists are never composed concurrently during the transition.
Available categories are capability-gated:

- NetEase: all six categories.
- Other providers: songs plus playlists, albums, and artists when the provider implements
  `CatalogSearchCapability`.

## Search history

`SearchHistoryItem` mirrors the reference data shape:

```kotlin
data class SearchHistoryItem(
    val id: Long?,
    val query: String,
    val timestamp: Long,
)
```

`SearchHistoryStore` persists the list in app preferences. History is newest first, deduplicated
case-insensitively by query, capped at 15 entries, and supports:

- tapping an item to run that search again;
- deleting one item;
- clearing the complete history.

Searching is debounced for typed queries. Submitting from the keyboard or selecting a history item
adds the query to history.

## Provider boundary

`SearchViewModel` is a presentation adapter:

- songs use `SearchCapability.searchSongs`;
- non-NetEase catalogs use `CatalogSearchCapability`;
- NetEase albums, artists, playlists, podcasts, and users use the existing
  `NeteaseUniversalSearchClient`;
- collection results reuse `PlaylistCapability`, `AlbumCapability`, and `ArtistCapability` to load
  all tracks;
- playback always goes through `ProviderPlaybackCommands`.

No provider parsing, playback resolution, or catalog protocol was moved into the UI.

## Verification

- IntelliJ IDEA `build_project` succeeds.
- `SearchRoutesTest` verifies all six original route paths plus history merge, deduplication, and
  size limiting.

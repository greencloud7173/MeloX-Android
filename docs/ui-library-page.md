# Music Library UI

## Route contract

The music library keeps the original page taxonomy and exposes every page through the
library's nested `NavHost`:

| Original page | Route |
| --- | --- |
| Songs | `library/page/Songs` |
| Playlists | `library/page/Playlists` |
| Albums | `library/page/Albums` |
| Artists | `library/page/Artists` |
| Podcasts | `library/page/Podcasts` |
| Cloud | `library/page/Cloud` |
| History | `library/page/History` |
| Downloads | `library/page/Downloads` |

Detail routes keep source-qualified identity:

- `library/detail/playlist/{source}/{id}`
- `library/detail/album/{source}/{id}`
- `library/detail/artist/{source}/{id}`

`LibraryRoutes` owns route construction and percent-encodes each identity segment. The detail
routes live inside the library `NavHost`, so system Back and predictive Back operate on the
library stack without a custom competing `BackHandler`.

## Presentation

- `LibraryScreen` renders a content-width 40dp page title as the first scrolling list item.
- Available pages use the native Material 3 `SecondaryScrollableTabRow` with its standard
  indicator and divider. They are not wrapped in a custom rounded navigation surface.
- Songs, Playlists, Albums, Artists, and History support page-local search.
- Track pages support pull-to-refresh and expose Play all / Shuffle through the existing
  playback command boundary.
- Playlist, album, and artist details show source artwork and metadata, Play all, Shuffle, and
  the complete track list.
- All content reserves `LocalMeloXFloatingDockClearance` so the floating playback and navigation
  surfaces remain overlays rather than fixed layout blocks.

Category route changes use an instant route replacement followed by a draw-phase-only
`graphicsLayer` alpha entrance. They do not compose and transition two complete library pages at
the same time, avoiding repeated composition/layout work during tab changes.

## Data boundary

`LibraryViewModel` is a presentation adapter. It reads through existing MeloX capabilities and
clients:

- `UserLibraryCapability`
- `LibraryCollectionCapability`
- `PlaylistCapability`
- `AlbumCapability`
- `ArtistCapability`
- `MeloXUnifiedFavorites`
- existing NetEase library, cloud, podcast, search, and session clients
- existing legacy and provider download stores

No source resolution, script execution, queue construction, or playback parsing was moved into
the UI. Playback actions call `ProviderPlaybackCommands`.

## Verification

- IntelliJ IDEA `build_project` succeeds with no reported problems.
- `LibraryRoutesTest` verifies all eight original page routes and source-qualified detail routes.
- A full debug unit-test run compiles the library implementation; four unrelated pre-existing
  tests currently fail (AutoSync model index, remote-config fixture, and two Bilibili fallback
  matching cases).

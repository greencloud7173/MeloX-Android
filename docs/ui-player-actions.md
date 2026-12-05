# Player Actions and Playback Order

## Playback order

The full player top bar exposes one playback-order button with the original three-state cycle:

| State | Persisted representation |
| --- | --- |
| Shuffle | `shuffle=true`, repeat mode `ALL` |
| Repeat all | `shuffle=false`, repeat mode `ALL` |
| Repeat one | `shuffle=false`, repeat mode `ONE` |

The button uses the existing `MeloXPlaybackModePreferences` storage. The playback service already
restores `Player.repeatMode` on cold start, and `PlaybackDockViewModel` now seeds its initial UI
state from the same persisted values. No second order store exists.

## More actions

The player's three-dot button opens a Material 3 `ModalBottomSheet` with:

- song information;
- favorite/unfavorite;
- play next;
- add to queue;
- add to the current provider's writable playlists;
- download or delete a download;
- sleep timer;
- view comments, including top comments, latest comments, pagination, and replies;
- system share.

The sheet uses existing service boundaries:

- `FavoriteCapability` / `FavoriteStateCapability`, with `MeloXUnifiedFavorites` as the app-owned
  fallback state;
- `PlaylistWriteCapability`;
- existing legacy and provider download stores;
- queue insertion through the active MediaController;
- `MeloXPlaybackService.SLEEP_TIMER_END_KEY` for the service-owned sleep timer;
- `NeteaseSocialExtrasClient.songComments` and `songCommentReplies` for comments.

Unsupported or unavailable provider operations surface the provider error instead of faking
success. Private-message, social timeline, and listening-rank pages are intentionally not shown
until their existing clients are wired end-to-end.

Current-track presentation decodes the standard track JSON when available and otherwise
reconstructs the menu model from provider extras plus Media3 `MediaMetadata` title, artist, album,
artwork, and player duration. This keeps the three-dot sheet consistent with the full player.

## Verification

- IntelliJ IDEA `build_project` succeeds.
- `PlaybackOrderModeTest` verifies persisted-state mapping and the three-state cycle.
- `PlaybackTrackMappingTest` verifies artist/album/duration fallback from Media3 metadata.

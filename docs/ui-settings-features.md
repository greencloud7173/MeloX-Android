# Settings feature restoration

## Route coverage

Every `SettingsRoute` now resolves to a functional page. No category placeholder remains.

## Preferences and immediate effects

- General: default start destination and keep-screen-on.
- Player appearance: cover motion and reduced motion.
- Content: NetEase music region, playlist play-count visibility, and lyric downloads.
- Lyrics: timing offset, lyric language, and system lyric notification options.
- Content features: podcasts, listening history, downloads, and cloud library modules.
- Tab layout: visible top-level destinations and the default tab.

`MeloXPreferenceSignals` notifies Home and Library adapters when relevant preferences change.
Navigation visibility and the default destination are observed through
`MeloXNavigationPreferences`. Keep-screen-on and motion options are observed through
`MeloXDisplayPreferences`.

## Existing service integrations

| Page | Existing backend |
| --- | --- |
| Storage | legacy/provider download stores, app cache directories |
| Recognition | `SongRecognitionClient` |
| Messages | `NeteaseMusicOperationsClient.messageContacts` |
| Listen Together | existing create/status/join/end room APIs |
| Kugou Lite VIP | `KugouLiteDailyCheckIn` and `KugouLiteCheckInStore` |
| Daily recommendation history | `DailyHistoryStore` |
| Remote config | `MeloXRemoteConfigRuntime` and `MeloXRemoteConfigConsent` |
| Legal | existing `assets/legal` Markdown documents |
| Experimental | AutoSync and strong lyric binding settings |
| Developer | version, device, remote source, shareable diagnostics |

No duplicate provider parsing, download implementation, recognition protocol, or remote-config
verification was added to Compose.

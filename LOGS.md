# ZoupiTV — Work Log

Chronological record of customisation work done on this fork.
See [FORK.md](FORK.md) for the current state of all changes.

---

## 2026-10-22 / 2026-10-23 — Initial Zoupi branding and UI overhaul

### Launcher icon and app name
- Renamed app from **Pickwick Home** → **Zoupi** in `app/src/main/res/values/strings.xml`.
- Changed launcher background color from teal `#00695C` → dark red `#B3121F` in `colors.xml`.
- Rewrote `drawable/ic_launcher_foreground.xml`: adaptive icon foreground is a red circle
  (`#FF3B3B`) + white Z stroke, no background rect (background color layer handles that).
- Rewrote `drawable/ic_launcher.xml`: legacy full icon adds a dark red rounded-rect background
  behind the same circle+Z motif so pre-API-26 devices get the correct shape.
- After install, TV launcher cached the old icon; cleared by rebooting the TV
  (also works: `pm clear com.google.android.tvlauncher && pm clear com.hisense.tv.customerlauncher`).

### In-app header (HomeScreens.kt)
- Replaced the teal `Box` + Canvas play-triangle `HomeHeader` with a Canvas-drawn Zoupi logo
  (dark red rounded rect, red circle, white Z stroke) followed by bold **"Zoupi"** text.
- Exact logo dimensions match the launcher icon viewport (220×220) scaled to 30 dp.

### Video tile layout — rounded corners + YouTube TV style (VideoGrid.kt)
- Added `RoundedCornerShape(8.dp)` to video thumbnails.
- Removed `Card`/`Surface` wrappers from `VideoTile` and `KeepWatchingRow`; replaced with plain
  `Box` to eliminate Material3 state-layer overlays that tinted the background on focus.
- Title and channel name now float directly on the app background below the image — no card
  surface behind them.

### Focus ring scoped to thumbnail image only
- Removed `tvFocusHighlight` from the outer tile composable.
- Track focus manually via `onFocusChanged` on the outer `Box`.
- Draw the two-layer focus ring (5 dp white outer + 2 dp primary inner) plus `clip(tileShape)`
  only on the inner thumbnail `Box`, leaving the title area unstyled.
- `FocusHighlight.kt`: added `shape: Shape = RectangleShape` parameter to `tvFocusHighlight`
  so any caller can pass a rounded shape that matches its card corners.

### Fixed light overlay on focused title area
- Root cause: `combinedClickable` / `clickable` default `LocalIndication` was drawing a ripple /
  focus highlight behind the title even after `Card` was removed.
- Fix: pass `interactionSource = remember { MutableInteractionSource() }` and `indication = null`
  to both `combinedClickable` and `clickable` on the tile.
- Title text dims to `#B0B0B0` when unfocused, brightens to `Color.White` when focused.
  Channel name uses `#666666` → `#999999` for the same transition.

### KeepWatchingRow (HomeScreens.kt)
- Same Card → Box treatment as VideoTile: `indication = null`, focus ring on thumbnail only,
  off-white text when unfocused.

---

## Analysis sessions (no code changes)

### Ads
NewPipeExtractor fetches video streams directly from YouTube's internal APIs without going
through the ad delivery layer. No pre-roll, mid-roll or overlay ads are served. SponsorBlock
handles baked-in sponsor segments within the video itself.

### Explore feed vs Surprise Me
- **Explore** (`exploreMix`): round-robin across shuffled channel pools from disk cache, up to
  24 videos, stable (preserves previously-shown videos), skips fully-watched content.
- **Surprise Me**: flat shuffle of ALL cached videos across all channels (channels only, not
  playlists), displayed as a full grid. Falls back to live fetch if cache is cold.
- The 🎲 Shuffle button calls `shuffleExplore()` → `publishExplore(shuffle = true)`, passing an
  empty previous list to re-randomise the Explore grid.

### Video cache depth
- `VideoCache` (home/Explore feed): per-channel `.tsv` file, capped at **500 videos**. Depth
  grows as users browse and scroll deeper into a channel. No publish-date cutoff.
- `ChannelIndex` (AI screener / search): background `IndexCrawlWorker` runs every 15 min,
  60 pages per run at 4 s spacing, crawls to channel exhaustion. Master device only; kid
  devices receive the index pushed over LAN.
- `quickFeed`: RSS fast-path for cold channels — fetches latest 15 videos in one small request
  for instant first paint; replaced by the full extractor page when it lands.

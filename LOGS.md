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


## 2026-11-28 — ZoupiTV setup instructions

- Replaced upstream Pickwick installation links and Downloader code in
  `docs/SETUP.md` with ZoupiTV APK instructions for phones, Google/Android TV
  and compatible Fire OS TVs. Documented the Android minimum, Vega OS exclusion
  and lack of Fire TV device testing.
- Explained that the current APK address and update feed are home-LAN only;
  recipients at another house need a reachable APK link. No public download or
  ZoupiTV Downloader code has been created.
- Corrected README installation links and its outdated claim that self-update
  is disabled. Added instructions to preserve data during upgrades and stop on
  signature conflicts.
- Verification: checked build configuration, updater, manifest and pairing UI;
  checked Markdown relative links and `git diff --check`. Documentation only;
  no builds, device commands, releases or version changes.


## 2026-11-28 — Prepare manual GitHub releases

- Added a manual-only `Publish release` workflow on `main`, with pinned Actions,
  the existing non-network CI test selection and real release signing. Configured
  the four signing secrets in GitHub Actions without exposing their values.
- GitHub release APKs use a public GitHub manifest URL via the existing build
  override. Local build defaults and the LAN publish hook are unchanged; no
  version was bumped and no release was published.
- Certificate verification, increasing version codes and unique tags guard
  publication. APK, manifest, checksum and matching tracked source are staged
  together in a draft before publishing the release as latest. The manifest's
  APK URL is tied to that release tag; repo-root `version.json` is untouched.
- Added maintainer release instructions and the permanent Downloader link to
  setup documentation. GitHub reported the repository private during setup;
  the owner plans to make it public, which the workflow requires.
- Verification: actionlint passed; manifest fixtures cover first release,
  upgrade, unchanged version, downgrade and invalid version name. Signed release
  build and the eight CI non-network unit test classes passed; verified the APK's
  signing certificate and generated public feed URL. No device commands ran.


## 2026-11-28 — Keep household operations out of public source

- Moved machine paths, signing/backup locations, the LAN deployment and device
  inventory from public agent/fork documentation into ignored local operations
  notes. Kept development rules and hardware compatibility constraints public.
- Removed the household download address from setup docs. Public builds default
  to the GitHub update manifest; this checkout retains its original LAN override
  in ignored `local.properties`.
- LAN publisher and post-commit hook now read ignored `.publish.local.env`, with
  explicit environment overrides preserved. Publishing requires configured host,
  directory and base URL; an unconfigured hook skips without network access.
- Verification: shell syntax and isolated configuration tests, signed release
  build and the existing non-network CI tests. Checked ignored files, public
  household-reference removal and unchanged app version. No history rewrite,
  push, release or device commands.


## 2026-11-28 — Authorize public repository setup push

- Verified `Blemming/ZoupiTV` is public through the GitHub API. The owner
  authorized committing and pushing the prepared setup, release workflow and
  private operations cleanup to `main`.
- Version remains 0.10.0-home.5 (38). GitHub releases remain manually triggered;
  no tag trigger, release run or TV migration is included in this push.
- Skip the local LAN publish hook with `ZOUPITV_NO_PUBLISH=1` for this setup
  commit. Prior build/test checks passed; check the final staged diff and secret
  scan before committing. Private operations files remain ignored.


## 2026-11-28 — Register the ZoupiTV Downloader code

- Registered AFTVnews Downloader code **6109250** (`https://aftv.news/6109250`)
  for the permanent `Blemming/ZoupiTV/releases/latest/download/zoupitv.apk` URL.
  The code stays the same for subsequent releases with that asset filename.
- Added the code to README, phone/TV setup and release instructions. GitHub has
  no published release yet: AFTVnews warned the destination was unreachable, and
  its Shorten Anyway option reserved the code for use after the first release.
- Verified the assigned code and destination on AFTVnews's independent code-info
  page, checked documentation links and `git diff --check`. No app build, version
  change, release publication or device operation was needed.


## 2026-11-28 — Harden release certificate output parsing

- Investigated the failed GitHub release certificate check. The local signed
  APK matches the expected release fingerprint, but the workflow selected the
  runner's newest apksigner and only parsed the exact `Signer #1` label.
- Shared signature verification between GitHub and LAN publishers. Accept
  numbered/SDK-range signer labels, normalize hex case/line endings and
  deduplicate the same certificate across schemes; reject missing, different
  or additional unexpected certificates and any apksigner verification failure.
- Print public certificate fingerprints so an actual identity mismatch is
  distinguishable from missing parser output. Keep the same trusted certificate.
- Verification: six regression tests cover supported output formats and unsafe
  cases; the real local release APK passes. Publishing configuration tests,
  shell syntax, actionlint and diff checks pass. The failed GitHub build's
  certificate was not retained, so the original parser failure remains an
  inference until verification on the runner. Version stays unchanged.


### Confirmed cause: build-tools 37 signer labels

- Reproduced locally with the official build-tools 37 apksigner: it prints
  `V2 Signer: certificate SHA-256 digest: ...`, while build-tools 34 prints
  `Signer #1 certificate SHA-256 digest: ...`. Both report the same trusted
  release fingerprint. The failure was certificate-output parsing, not a
  different release signing key.
- Added scheme-prefixed labels (including V3/V3.1) to the shared verifier and
  regression tests, retaining rejection of any unexpected certificate. Verified
  the real APK with both tool versions before retrying the public release.


### First public release published successfully

- GitHub run `46189384237` passed the script tests, Android unit tests, signed
  build and corrected certificate check, then published `v0.10.0-home.5` from
  commit `d1090ce` with APK, manifest, checksum and matching source archive.
- Verified the stable public manifest reports code 38 and a tag-specific APK URL;
  the stable APK download returns HTTP 200. Downloader code **6109250** now has a
  live target. Removed first-release-pending warnings from current setup docs.
- Version remains 0.10.0-home.5 (38). No LAN feed, installed device, pairing or
  curation was changed; existing LAN-only installs still need a transition build
  or an in-place installation of the GitHub APK to switch update feeds.


## 2026-12-12 — Play made-for-kids YouTube videos again

- Symptom: some videos never loaded on the kids' TV. Live logcat showed
  `woVEjNnAYDI` (Curious George) failing every attempt with NewPipe's
  `StreamExtractException: Could not get any stream`, while ordinary videos
  played. YouTube's web player still served it; the video is marked made for
  kids, and YouTube now refuses those to NewPipe's VISIONOS client
  (TeamNewPipe/NewPipe#14015). v0.27.1 doesn't fix it; the upstream fix
  (NewPipeExtractor#1597) is unmerged and sits on a dev branch that needs a
  newer Kotlin toolchain and doesn't publish all its modules on JitPack.
- Added `IosProducerClient`: on that failure, `resolvePlayback` asks the
  IOS_PRODUCER client (yt-dlp's values) for the player response and picks streams
  with the same height cap rules. It returns plain-URL H.264 ≤1080p + AAC, no
  captions; any User-Agent can fetch the URLs, so the player pipeline is
  unchanged. Non-OK playability (private, members-only, age-gated) stays a
  permanent `ContentNotAvailableException`. `StreamExtractException` no longer
  retries, since the fallback is the recovery.
- Verification: new `IosProducerClientTest` (stream selection, ciphered formats,
  status handling; added to CI) and a `RetryPolicyTest` case; live
  `ExtractorSmokeTest.resolvesMadeForKidsStream` resolves the failing video and
  `resolvesStream` still passes; full `testReleaseUnitTest` and `assembleRelease`
  pass. Installed with `adb install -r` on the Hisense TV; three made-for-kids
  videos (including `woVEjNnAYDI`) resolved through the fallback and played.
  Released as 0.10.0-home.6 (39) on the LAN feed.


## 2026-12-15 — Keep a log of playback failures

- Before this, a failed video left no trace: resolve failures weren't logged
  at all, ExoPlayer errors kept only their message, and a failed playlist
  video was skipped silently. Logcat is small and cleared on reboot.
- Added `ErrorLog`: the video resolve, ExoPlayer and podcast failure paths
  append one JSON line each to `playback-errors.jsonl` in the external files
  dir (also mirrored to logcat). Built to be pulled with adb and read by an
  LLM, with no in-app UI. Capped at 256 KB; writes happen off the main thread.
- Verification: new `ErrorLogTest` (entry shape, cause chain, trimming); full
  `testReleaseUnitTest` (265 tests) and `assembleRelease` pass. Not yet
  installed on a device. No version change.

## 2026-12-16 — Stop random 403s on YouTube audio

- Symptom: the new playback error log on the Hisense TV recorded
  `ORmmZ0rzlsE` failing twice with `ERROR_CODE_IO_BAD_HTTP_STATUS` / HTTP 403 on
  the audio stream, seconds after start. Playing another video and coming back
  made it play.
- Reproduced off-device with the same video: on some resolves (random; one of
  three) googlevideo refused any `range=` request spanning more than ~66 s of
  media. The 2 MiB player chunk is ~128 s of itag-251 audio, so the audio got
  403 while video chunks (a few seconds each) passed. 30 s requests succeeded
  on every URL tried, over IPv4 and IPv6. Stream URLs are never cached; every
  play, including Continue watching, resolves fresh.
- `StreamChunker.chunkBytesFor` caps each request at 30 s of media (min 64 KiB)
  for both the player and `DownloadService`. As a backstop, `PlayerActivity`
  re-resolves a video once on a stream 403 and resumes from the saved position.
- Verification: new `StreamChunkerTest` cases; full `testReleaseUnitTest`
  (268, 2 network tests skipped) and `assembleRelease` pass. Not yet installed
  on a device. No version change.

## 2026-12-17 — Retry the IOS_PRODUCER bot check; log the YouTube client

- The error log on the Hisense TV recorded `3omfcszHLXE` (Wild Kratts) failing
  to resolve: NewPipe had no streams (made-for-kids) and the IOS_PRODUCER
  fallback answered "Sign in to confirm you're not a bot". The same video
  resolved through IOS_PRODUCER from the same home connection about an hour
  later, so the check is transient, but it was treated as a permanent
  `ContentNotAvailableException` and the video failed at once.
- `IosProducerClient` now raises `BotCheckException` (still a
  `ContentNotAvailableException` subtype) for that reason, and
  `resolveWithIosProducer` parses the response inside the retry so the retry
  policy gives it two pauses (~3 s, ~8 s) before giving up.
- Error log entries now carry `client` (the stream URL's `c=`, e.g. VISIONOS or
  IOS_PRODUCER, for player failures; `NewPipe` or `IOS_PRODUCER (fallback)`
  for resolve failures) and the suppressed first-client failure in `error`,
  so a block of the fallback client is visible at a glance.
- Upstream status checked the same day: NewPipeExtractor#1597 was closed
  unmerged (contribution policy); #1600 takes the same IOS_PRODUCER approach
  and is open; the stream API refactor #1568 (with SABR extraction) is a draft.
  No release fixes made-for-kids videos yet; staying on v0.26.4 plus this
  fallback.
- Verification: new `IosProducerClientTest`, `RetryPolicyTest`,
  `ErrorLogTest` and `StreamChunkerTest` cases; full `testReleaseUnitTest`
  (272, 2 network tests skipped) and `assembleRelease` pass.
- Released as 0.10.0-home.7 (40) on the LAN feed and GitHub, carrying the
  error log, the 30 s stream request cap and this retry.

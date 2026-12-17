# ZoupiTV

Personal TV fork of https://github.com/itcon-pty-au/pickwick, based on
`cb0a25b421568a850179973455eff828c57691bc` (Pickwick 0.10.0).
Upstream GPL-3.0 license and attribution are retained.

The app is renamed **ZoupiTV** and installs as its own app, side by side
with upstream Pickwick. All upstream pairing, sync,
content filtering and screen-time enforcement are preserved.

Work log: [LOGS.md](LOGS.md)

## Changes from upstream

### Identity
- App ID and Kotlin package `io.zoupitv.app`, launcher label **ZoupiTV**
  (earlier fork builds were `io.pickwick.home` / **Zoupi**). It is a separate
  app from both, so it starts with empty data; bring channels over by
  exporting a whitelist from Pickwick and importing it. Official `io.pickwick.app` and the old
  `io.pickwick.home` install can stay alongside it.
- Pairing QR deep link is `zoupitv://pair`, so scanning a ZoupiTV TV opens the
  ZoupiTV phone app, not upstream Pickwick. Pair a ZoupiTV TV with a ZoupiTV
  phone.
- Kept on upstream names on purpose: the synthetic `pickwick://smb|local|podcast`
  video ids (persisted data, kept so imported upstream configs resolve), and
  the community directory, suggestion worker and donate links (upstream
  services).
- Launcher icon: dark-red rounded rect background (`#B3121F`) + red circle
  (`#FF3B3B`) + white Z stroke. Adaptive icon (API 26+) and legacy full icon
  both updated.
- In-app header replaces the teal play-triangle with the same ZoupiTV canvas
  logo and bold **"ZoupiTV"** wordmark.

### Setup documentation
- `docs/SETUP.md` describes ZoupiTV APK installation and pairing, with Google TV,
  Android phone and Fire OS instructions. It distinguishes the home-LAN download
  and update feed from sharing outside the home; upstream download links and
  Downloader codes are not used for ZoupiTV. ZoupiTV's own AFTVnews code is
  **6109250**, targeting its stable GitHub latest-release APK URL. Fire TV support
  remains untested.

### Platform compatibility
- Core-library desugaring with `desugar_jdk_libs_nio:2.1.5` fixes channel
  artwork and playlist parsing on Android 10. The on-device regression test
  exercises both Java APIs that failed in the official APK.

### YouTube extraction
- Made-for-kids videos: YouTube now answers them as unplayable to the
  VISIONOS client NewPipeExtractor uses, ending in "Could not get any stream"
  (TeamNewPipe/NewPipe#14015). `IosProducerClient` re-asks YouTube with the
  IOS_PRODUCER client (as yt-dlp does) and plays its plain-URL H.264/AAC streams,
  without captions. `resolvePlayback` uses it only when NewPipe returns no
  streams. A "confirm you're not a bot" answer from that client is retried
  twice (after ~3 s and ~8 s), since it reflects recent traffic rather than
  the video. Remove the client once a NewPipeExtractor release includes an
  equivalent fix (#1597 was closed unmerged; #1600 takes the same approach).

### Update feed
- Official Pickwick feed (repo-root `version.json`, GitHub Releases) is not
  used. The fork defaults to its own GitHub release manifest and supports a
  configurable LAN manifest through `ZOUPITV_UPDATE_MANIFEST_URL`. The LAN feed
  is published by `tools/publish-lan.sh`; deployment addresses are kept in ignored
  local configuration. See AGENTS.md → Releasing.
- The manually triggered `Publish release` GitHub workflow uses the public
  GitHub update feed and the same signing certificate as LAN releases. It publishes
  `zoupitv.apk`, `version.json`, a checksum and matching source archive together;
  the repository must be public. It never runs on ordinary pushes or bumps the
  version. Both publishers share certificate verification that accepts numbered,
  SDK-range and scheme-prefixed signer labels, deduplicates the same certificate
  across schemes, and rejects unexpected signer certificates. See
  [GitHub release instructions](docs/RELEASING.md).

### Networking
- Pairing listener starts at port 8766, leaving the official app's 8765
  available; both stay within the official phone's discovery range.
- Pairing name ends in `ZoupiTV` so the phone can distinguish the two installs.

### Home screen layout
- Version `0.10.0-home.2`: TV Explore grid — up to 24 cached videos from
  allowed channels and playlists, mixed across sources with deduplication and
  a Shuffle action. Order stays stable during browsing and playback return.
  Existing shortcuts live in Library. Phone layout and pairing are unchanged.
- Version `0.10.0-home.3`: permitted network-series tiles above Explore,
  Channels at the bottom, second Shuffle button at the end of the feed.
  Series tiles open directly into the existing network browser.
- Version `0.10.0-home.4`: prefers same-folder MP4 companion over AVI when
  both share a filename stem, including cached network listings.

### Video tile UI
- Thumbnails have 8 dp rounded corners (YouTube TV style).
- Tile title and channel name float on the app background — no card surface.
- Focus ring (5 dp white outer + 2 dp primary inner) is scoped to the
  thumbnail image only; unfocused title text is off-white (`#B0B0B0`),
  focused title is white.
- `combinedClickable` / `clickable` use `indication = null` with an explicit
  `MutableInteractionSource` to suppress the default Compose focus overlay
  behind the title.

### Playback error log
- Video resolve failures, ExoPlayer errors and podcast playback errors are
  appended (`data/ErrorLog.kt`) to `playback-errors.jsonl` in the app's external
  files dir, one JSON object per line: time, stage, url, title, ExoPlayer error
  code, YouTube client (`client`: the stream URL's `c=`, or `NewPipe` /
  `IOS_PRODUCER (fallback)` for resolve failures), cause chain with the first
  client's suppressed failure, trimmed stack, app version, device. Capped at 256 KB
  (keeps the newest half). Device-local, never synced. Release builds can read
  it without `run-as`:
  `adb shell cat /sdcard/Android/data/io.zoupitv.app/files/playback-errors.jsonl`.

### YouTube stream request size
- Streams are fetched in `range=` chunks of at most 2 MiB **and at most 30 s
  of media** (from the URL's `clen`/`dur`); downloads use the same 30 s cap on
  their 8 MiB chunks. Some stream URLs, assigned at random per resolve, answer
  403 to any request covering more than about a minute, which mostly hit audio
  (2 MiB ≈ 2 min of itag 251).
- If a YouTube stream still answers 403, the player re-resolves that video once
  and resumes from the saved position before skipping or showing an error.

### Private operations configuration
- Device inventory, deployment addresses and signing/backup locations are kept
  in ignored `OPERATIONS.local.md`, with executable LAN settings in ignored
  `.publish.local.env`. Public scripts require explicit deployment configuration;
  the local checkout preserves its existing feed through `local.properties`.

## Build and update

Release signing material lives outside the repository. The ignored
`local.properties` contains SDK and signing configuration (`ZOUPITV_KEYSTORE`,
`ZOUPITV_KEYSTORE_PASSWORD`, `ZOUPITV_KEY_ALIAS`, `ZOUPITV_KEY_PASSWORD`).
Future updates require the same key; keep an off-machine backup. Machine-specific
signing and backup locations belong in ignored `OPERATIONS.local.md`.

```sh
ANDROID_HOME=$HOME/Android/Sdk ./gradlew :app:assembleRelease :app:assembleReleaseAndroidTest
```

Output: `app/build/outputs/apk/release/zoupitv.apk`.
For subsequent releases, increment versionCode/versionName and run
`tools/publish-lan.sh` (builds, verifies the certificate, publishes to the LAN
feed). `adb install -r` remains the fallback for an in-place update.

## TV verification

Use an Android 10 device to exercise the desugaring regression. Select the
intended target from `adb devices -l`; household device addresses and installed
versions belong in ignored `OPERATIONS.local.md`.

After the owner's approval, install the signed main APK and its release
Android-test APK, then run (replace `<serial>` with that device's serial):

```sh
adb -s <serial> shell am instrument -w \
  -e class io.zoupitv.app.JavaLibraryCompatibilityTest \
  io.zoupitv.app.test/androidx.test.runner.AndroidJUnitRunner
```

Open ZoupiTV's pairing screen and scan its QR with the ZoupiTV phone app.
Let the phone push its configuration. Verify actual images, playback, profile
selection and settings sync on the TV. Keep the original installation until
migration is verified; its data and pairing identity are separate.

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

### Platform compatibility
- Core-library desugaring with `desugar_jdk_libs_nio:2.1.5` fixes channel
  artwork and playlist parsing on Android 10. The on-device regression test
  exercises both Java APIs that failed in the official APK.

### Update feed
- Official Pickwick feed (repo-root `version.json`, GitHub Releases) is not
  used. The fork self-updates from a home-LAN manifest,
  `http://192.168.0.51:88/zoupitv/version.json` (`UPDATE_MANIFEST_URL`,
  overridable with `ZOUPITV_UPDATE_MANIFEST_URL`), published by
  `tools/publish-lan.sh`. See CLAUDE.md → Releasing.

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

## Build and update

Release signing material lives outside the repository at
`/home/blemming/.local/share/tiramisu-maintenance/pickwick-signing/`.
The ignored, mode-0600 `local.properties` contains the SDK path and signing
configuration (`ZOUPITV_KEYSTORE`, `ZOUPITV_KEYSTORE_PASSWORD`,
`ZOUPITV_KEY_ALIAS`, `ZOUPITV_KEY_PASSWORD`). Keep the keystore and its private signing properties together;
future updates require the same key. A private root-only backup is stored on
`tiramisu` under `/var/backups/pickwick-home-signing/`; its exact archive path
is recorded in the local signing directory. Never commit either file.

```sh
ANDROID_HOME=/home/blemming/Android/Sdk ./gradlew :app:assembleRelease :app:assembleReleaseAndroidTest
```

Output: `app/build/outputs/apk/release/zoupitv.apk`.
For subsequent releases, increment versionCode/versionName and run
`tools/publish-lan.sh` (builds, verifies the certificate, publishes to the LAN
feed). `adb install -r` remains the fallback for an in-place update.

## TV verification

Target: `192.168.0.236:5555` (SmartTV 4K FFM / Android 10).

Install the signed main APK and its release Android-test APK, then run:

```sh
adb -s 192.168.0.236:5555 shell am instrument -w \
  -e class io.zoupitv.app.JavaLibraryCompatibilityTest \
  io.zoupitv.app.test/androidx.test.runner.AndroidJUnitRunner
```

Open ZoupiTV's pairing screen and scan its QR with the ZoupiTV phone app.
Let the phone push its configuration. Verify actual images, playback, profile
selection and settings sync on the TV. Keep the original installation until
migration is verified; its data and pairing identity are separate.

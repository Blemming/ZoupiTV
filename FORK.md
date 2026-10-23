# Pickwick Home

Personal TV fork of https://github.com/itcon-pty-au/pickwick, based on
`cb0a25b421568a850179973455eff828c57691bc` (Pickwick 0.10.0).
Upstream GPL-3.0 license and attribution are retained.

## Changes

- Separate app ID `io.pickwick.home` and launcher label `Pickwick Home`; the
  official `io.pickwick.app` installation can remain alongside it.
- Core-library desugaring with `desugar_jdk_libs_nio:2.1.5` fixes channel artwork
  and playlist parsing on Android 10. The on-device regression test exercises
  both Java APIs that failed in the official APK.
- Official APK update feed disabled. The settings screen explains that this
  fork receives locally installed updates.
- Pairing, sync, content filters and screen-time enforcement remain upstream.
  The fork's listener starts at port 8766, leaving the official app's usual
  8765 available; both stay within the official phone's discovery range.
  The pairing name ends in `Pickwick Home` so the phone can distinguish them.
- Version `0.10.0-home.2` adds a TV Explore grid: up to 24 cached videos from
  allowed channels and playlists, mixed across sources with deduplication and
  a Shuffle action. Its order stays stable during browsing and playback return.
  Existing shortcuts live in Library. Phone layout and pairing are unchanged.

- Version `0.10.0-home.3` puts permitted network series tiles above Explore,
  Channels at the bottom, and a second Shuffle button at the end of the feed.
  Series tiles open directly into the existing network browser.

- Version `0.10.0-home.4` prefers a same-folder MP4 companion over an AVI
  when both have the same filename stem, including cached network listings.
  This keeps preserved AVI originals out of the child-facing episode list
  after compatible copies are added.

## Build and update

Release signing material lives outside the repository at
`/home/blemming/.local/share/tiramisu-maintenance/pickwick-signing/`.
The ignored, mode-0600 `local.properties` contains the SDK path and signing
configuration. Keep the keystore and its private signing properties together;
future updates require the same key. A private root-only backup is stored on
`tiramisu` under `/var/backups/pickwick-home-signing/`; its exact archive path
is recorded in the local signing directory. Never commit either file.

```sh
ANDROID_HOME=/home/blemming/Android/Sdk ./gradlew :app:assembleRelease :app:assembleReleaseAndroidTest
```

Output: `app/build/outputs/apk/release/pickwick.apk`.
For subsequent releases, increment versionCode/versionName, build with the
same key, verify the certificate and use `adb install -r` for an in-place
update. No hosted update feed is configured.

## TV verification

Target: `192.168.0.236:5555` (SmartTV 4K FFM / Android 10).

Install the signed main APK and its release Android-test APK, then run:

```sh
adb -s 192.168.0.236:5555 shell am instrument -w \
  -e class io.pickwick.app.JavaLibraryCompatibilityTest \
  io.pickwick.home.test/androidx.test.runner.AndroidJUnitRunner
```

Open Pickwick Home's pairing screen and scan its QR with the official mobile
app. Let the phone push its configuration. Verify actual images, playback,
profile selection and settings sync on the TV. Keep the original installation
until migration is verified; its data and pairing identity are separate.

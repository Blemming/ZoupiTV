# ZoupiTV — instructions for AI agents

Read by every coding agent (Claude Code via `CLAUDE.md` → `@AGENTS.md`, Codex,
opencode, …). Keep this file the single source of truth; don't fork the rules
into tool-specific files.

**ZoupiTV** is a parent-curated, whitelist-only YouTube / podcast / home-network
video player for Google TV and phones. Kotlin + Jetpack Compose,
Media3/ExoPlayer for playback, NewPipeExtractor for extraction. No accounts, no
cloud: a phone administers a TV over the LAN with a token-gated HTTP server
(`data/Pairing.kt`). Sideloaded only — never shipped to a store. It is a
GPL-3.0 family fork of [Pickwick](https://github.com/itcon-pty-au/pickwick);
see [FORK.md](FORK.md) for every change from upstream and [LOGS.md](LOGS.md)
for the work log.

It runs on real kids' devices in a real home. Treat every install, release and
device command as production.

## Hard rules

1. **Never bump `versionCode` unless the user asked for a release.** A commit
   on `main` that raises it auto-publishes to the family TV (see
   [Releasing](#releasing-self-update)). Ordinary changes keep the version.
2. **Never uninstall the app or `pm clear` it on a device**, and never "fix" a
   signature mismatch by uninstalling. Curation, pairing and profiles live only
   on the device; an uninstall wipes them with no backup. Stop and ask.
3. **Only release builds on real devices** (`assembleRelease`, real key). If a
   debug build was needed, reinstall the release build before finishing.
4. **Never send `POST /pair-request`** to a device (see
   [Pairing](#verifying-pairing-without-breaking-it)).
5. **Ask before installing onto, or launching apps on, the kids' TV.** Read-only
   inspection (`dumpsys`, `logcat`, `pm list`) is fine.
6. **Secrets never enter the repo, logs or chat**: `local.properties`
   (signing config), keystores (`*.jks`, `*.keystore`), `.env` files, the AI API
   key, SMB credentials. Read them only to pass them along, never echo them.
7. **Don't edit the live LAN update feed by hand.** Only `tools/publish-lan.sh`
   writes it; deployment locations belong in ignored local configuration.
8. **Leave the repo-root `version.json` alone** — it's upstream's feed, unused
   here, and editing it makes upstream merges conflict.
9. Don't push, merge or rewrite history unless asked. Never force-push `main`.

## Repo map

| Path | What |
| --- | --- |
| `app/src/main/java/io/zoupitv/app/data/` | Logic: `ConfigStore` (config persistence/sync hash), `Whitelist` (model + `TitleFilter`), `YouTubeRepository`/`IndexCrawler`/`ChannelIndex` (extraction, index), `Pairing` + LAN server, `Smb*` (network shares), `Updater` (self-update), `Http` (OkHttp + DoH DNS), `SecretStore`, `Digest`, `Screening`/`AiScreener` |
| `app/src/main/java/io/zoupitv/app/ui/` | Compose UI: `MainActivity`, `HomeScreens` (shared TV/phone `HomeRows`), `Settings*`, `PlayerActivity`, `Theme.kt` (all colors) |
| `app/src/test/` | JVM unit tests (`gradlew test`) |
| `app/src/androidTest/` | On-device tests (`JavaLibraryCompatibilityTest` = Android 10 desugaring regression) |
| `tools/publish-lan.sh` | Build + verify + publish to the LAN update feed |
| `tools/git-hooks/` | `post-commit` auto-publish hook; `install.sh` links it into `.git/hooks` |
| `worker/`, `site/`, `whitelists/` | Upstream's suggestion Cloudflare Worker, pickwick.tv site and community lists — kept under upstream names on purpose |
| `docs/` | User docs (`SETUP.md`, `PODCASTS.md`, `NETWORK_CATALOGS.md`, …) and `docs/plans/` |
| `FORK.md` / `LOGS.md` | Fork changelog (current state) / chronological work log |

Remotes: `origin` = `git@github.com:Blemming/ZoupiTV.git`,
`upstream` = `itcon-pty-au/pickwick`. Work lands on `main`.

## Local operations and environment

Read `OPERATIONS.local.md` when present before device or LAN deployment work.
It is Git-ignored and records the local SDK setup, device inventory, deployment
addresses and signing/backup locations. Keep those facts out of tracked files;
AGENTS.md remains the single source of development and safety rules.

- JDK 17 (`jvmTarget = "17"`). compileSdk/targetSdk 34, minSdk 26.
- Configure the Android SDK with `sdk.dir` in ignored `local.properties`, or
  `ANDROID_HOME`. The examples below use `$HOME/Android/Sdk`; adjust as needed.
- Use `$ANDROID_HOME/platform-tools/adb` if `adb` is not on PATH. Use the
  `android` CLI for SDK packages when needed.

## Build and test

```sh
ANDROID_HOME=$HOME/Android/Sdk ./gradlew assembleRelease      # device builds
ANDROID_HOME=$HOME/Android/Sdk ./gradlew testReleaseUnitTest  # all JVM tests
```

- `ExtractorSmokeTest` hits live YouTube and can fail on throttling; CI
  (`.github/workflows/build.yml`) runs only the non-network list. A smoke
  failure alone isn't a regression — check NewPipeExtractor first (README:
  "When YouTube extraction breaks").
- Run the unit tests before committing code changes; add a test next to the
  existing ones for new parsing, sync or filtering logic.
- On-device check of the Android 10 desugaring fix:
  `./gradlew :app:assembleReleaseAndroidTest`, install both APKs, then
  `adb shell am instrument -w -e class io.zoupitv.app.JavaLibraryCompatibilityTest io.zoupitv.app.test/androidx.test.runner.AndroidJUnitRunner`

## Building and installing — read this before any install

**Always build and install `assembleRelease` on real devices.** This is a
performance requirement, not a preference.

APK lands at `app/build/outputs/apk/release/zoupitv.apk` (renamed in Gradle;
keep the name constant for GitHub and LAN download links). Release builds are
signed with the **real release keystore** —
`ZOUPITV_KEYSTORE` (plus `_PASSWORD`, `ZOUPITV_KEY_ALIAS`,
`ZOUPITV_KEY_PASSWORD`) in `local.properties` or the environment. There is
deliberately no debug-key fallback: release packaging fails if the key is
absent, because that key is the sole trust anchor for self-update and Android
refuses in-place upgrades across a signature change.

Keep the keystore outside the repository and its path/passwords in ignored
`local.properties` or the environment. Record local signing and backup locations
only in `OPERATIONS.local.md`. Keep an off-machine backup too: losing the key
prevents in-place upgrades and puts device-only curation at risk. The expected
release certificate fingerprint in the publishing scripts is public metadata.

A debug build is *debuggable*, which enables `-Xcheck:jni` and skips
ahead-of-time compilation, leaving the Compose runtime interpreted on first
launch. Measured cold start to first frame on a Chromecast with Google TV:

| Build | Cold start |
| --- | --- |
| `assembleDebug` | 10.2 s |
| `assembleRelease` | ~1.9 s |
| `assembleRelease` + forced AOT | ~1.5 s |

Reach for `assembleDebug` only when something genuinely needs a debuggable
process — `run-as` to read `/data/data/...`, breakpoints, a debugger. Never
leave a debug build installed on a device someone actually uses; reinstall the
release build afterwards.

After installing, optionally AOT-compile to recover the last ~0.4 s. It is a
device-local setting that does **not** survive a reinstall, so re-run it every
time:

```
adb shell cmd package compile -m speed -f io.zoupitv.app
```

If a change is supposed to make startup faster or slower, measure it rather than
asserting it. `-S` forces a genuine cold start; without it you will silently
measure a warm launch and get `TotalTime: 0`:

```
adb shell am start -S -W -n io.zoupitv.app/.ui.MainActivity
```

Take three samples and read `TotalTime` (milliseconds to first frame). Watch
logcat for `Choreographer: Skipped N frames` and `Displayed ... +Xs` too. A
sleeping TV also reports `TotalTime: 0` — check `dumpsys power` for
`mWakefulness=Awake` first.

## Releasing (self-update)

Only when the user asks for a release. Fresh checkouts default to the public
GitHub release manifest. A private LAN deployment overrides
`ZOUPITV_UPDATE_MANIFEST_URL` in ignored `local.properties` or the environment
(empty = disabled). The selected URL is baked into `BuildConfig.UPDATE_MANIFEST_URL`.

For LAN publishing, set `ZOUPITV_PUBLISH_HOST` (SSH alias),
`ZOUPITV_PUBLISH_DIR` (remote directory) and `ZOUPITV_UPDATE_BASE_URL` (served URL)
in the environment or ignored `.publish.local.env`. That file is sourced as
trusted shell configuration; use `: "${VARIABLE:=value}"` to preserve environment
overrides. Keep hostnames and actual deployment paths in local files only.
`tools/publish-lan.sh` builds against that LAN feed, and the post-commit hook
skips publishing when no LAN base URL is configured.

1. Bump **both** `versionCode` and `versionName` in `app/build.gradle.kts`. A
   device only offers an update when `versionCode` is strictly higher than the
   installed one — forgetting this silently ships nothing.
2. Commit on `main` with a clean working tree. The post-commit hook
   (`tools/git-hooks/post-commit`; install once per clone with
   `tools/git-hooks/install.sh`) sees the committed versionCode beat the live
   feed and runs `tools/publish-lan.sh` (~1.5 min, in the foreground).
   Ordinary commits skip it instantly. It also skips — saying why — when off
   the LAN or when the working tree has uncommitted changes (the build uses the
   working tree, not the commit). Opt out per commit with
   `ZOUPITV_NO_PUBLISH=1`; publish from another branch with
   `git config zoupitv.publishBranch <branch>`; or run `tools/publish-lan.sh`
   by hand. The script refuses a non-release signing cert or a non-increasing
   versionCode, uploads `zoupitv-<code>.apk`, verifies it downloads from the
   advertised URL, and only then atomically replaces `version.json`. It keeps
   the last 3 APKs.
3. Report the hook's output to the user. On the TV, the parent opens Settings
   (the gear shows a dot) and presses OK; Android shows its install
   confirmation. Installs aren't silent.

Never test the publish path against the live feed with overridden URLs — use
`--no-build` with a scratch `ZOUPITV_PUBLISH_DIR` *and* a matching
`ZOUPITV_UPDATE_BASE_URL`, or don't test it at all.

Only a build that already has the URL baked in can self-update; an older
install (empty URL) needs one `adb install -r` of a current build first.
Always publish the release APK — self-updating a family's TV onto a debug build
would hand them the 10-second cold start.

### Public GitHub downloads

The manual `.github/workflows/release.yml` workflow is a separate publishing
path; see [docs/RELEASING.md](docs/RELEASING.md). It requires a public repository,
uses the real signing key from Actions secrets, and overrides the manifest URL
for its build. Local LAN overrides and the existing LAN hook are configured
separately as described above. Preparing this workflow is not authorization to
bump versions, push, or publish a release. Never print or commit signing secrets.

## Devices and adb

Use the private inventory in `OPERATIONS.local.md` for device addresses and
installed versions. Inspect `adb devices -l` before choosing a target; use
`adb connect <host>:<port>` only with the intended device's local address.

- Transport ids from `adb devices -l` change between sessions. Re-read them; do
  not hardcode. Always pass `-s <serial>` when more than one device is attached.
- The developer-debugging toggle on TVs often resets after a reboot or system
  update.
- `install -r` preserves app data, so pairing and curation survive an upgrade.
  A signature mismatch means the installed build was signed with a different
  key; resolving it needs an uninstall, which **wipes the family's config** —
  stop and ask (hard rule 2).
- **The Hisense TV is the performance floor.** Android 10 lacks Java APIs that
  NewPipeExtractor needs (core-library desugaring with
  `desugar_jdk_libs_nio` covers them — don't remove it). Its lowmemorykiller
  has killed both the launcher and this app (~180 MiB PSS); avoid full-size
  hardware bitmap decodes and unbounded caches. Its MediaTek decoder can't
  play MPEG-4 ASP/Xvid; prefer H.264/AAC (the app picks a same-stem MP4 over
  an AVI).
- **Doze:** while the TV sleeps, Android cuts the app's network
  (`dumpsys netpolicy` shows `REJECT_ALL`), so update checks, crawls and
  fetches silently fail. Don't diagnose "network bugs" on a sleeping TV.

## Verifying pairing without breaking it

The TV's LAN server binds the first free port in 8765..8775. Check it is alive
with an unauthenticated read, and check an approved token with `/status`:

```
GET /pair-status?me=<32 hex>     -> {"status":"unknown"}
GET /status   (header X-Token: <approved token>)  -> {"hash":...,"updatedAt":...}
```

**Never send `POST /pair-request` while testing.** When the TV has no approved
phones yet and its pairing QR is on screen, the first requester is auto-approved
as the admin — a stray test request would seize that slot and force the real
phone into `pending`, where only an approved phone could rescue it.

That bootstrap is gated on `PairingWindow`, which the QR screen holds open and
which lapses ~15 s after that screen goes away; off-window requests get
`{"status":"closed"}`. `/pair-request` also refuses anything carrying an
`Origin` header or a non-JSON content type, so a page in a browser on the LAN
can't take the slot with a no-preflight cross-site POST.

## Code conventions

- Comments explain constraints and *why*, not what the line does. Match the
  density already in the file; several non-obvious decisions are documented
  in-place and are worth preserving.
- Colors live in `ui/Theme.kt`. Watched/played progress is
  `WatchedProgressRed` (YouTube convention) — deliberately not the brand color.
- `LaunchedEffect` and composable bodies run on the **main thread**. Disk I/O,
  SharedPreferences and JSON parsing must go through
  `withContext(Dispatchers.IO)`; `ConfigStore`/`PairingStore` calls are all
  synchronous. Long operations need visible progress, not a frozen dialog.
- TV and phone share `HomeRows`; gate TV-only focus behavior on `isTv` rather
  than forking the layout.
- **Persisted formats are forward- and backward-compatible.** New config/cache
  fields are optional with defaults, written only when set, and parsed
  leniently (`opt*`), so older builds and imported upstream configs still load.
  Anything that should re-sync to paired devices must be included in
  `ConfigStore`'s canonical hash.
- The AI API key is **not** in `config.json`. It lives in `SecretStore`
  (Keystore-encrypted, unlisted in the backup rules so it never reaches cloud
  backup) and is overlaid onto `AiConfig` by `ConfigStore.load()`. It still
  travels to paired devices in the pushed payload — they need it to screen —
  and `saveRaw` strips it before the copy hits disk. Keep it out of the backup
  include lists, and keep `stripSecrets` surgical so unknown fields from newer
  builds survive the round trip.
- The `LanServer` faces the whole LAN before any token is checked, so every
  read there is bounded (line, header count, body, worker threads). Anything
  new that allocates from request data needs the same treatment.
- Keep upstream's names where FORK.md says so (`pickwick://smb|local|podcast`
  ids, community directory, worker, donate links): they're persisted data or
  upstream services.

## Git, docs and upstream

- Commit messages: one imperative, sentence-case summary line without a type
  prefix (e.g. "Prefer MP4 compatibility copies over matching network AVI
  files"), then a body explaining *why* for anything non-trivial. One logical
  change per commit.
- When a change alters fork behavior, update **FORK.md** (current state) and
  add a dated entry to **LOGS.md** (what changed, why, how it was verified).
  User-visible features also belong in README.md / `docs/`.
- Upstream merges: `git fetch upstream && git merge upstream/main` on a branch.
  Expect conflicts from the `io.pickwick.app` → `io.zoupitv.app` package
  rename; keep the fork's identity, desugaring, update feed and LAN port
  choices. Don't take upstream's `versionCode` — ours is independent.
- After meaningful work, the owner's private project knowledge base may be stale;
  mention it so it can be refreshed. Its location belongs in `OPERATIONS.local.md`.

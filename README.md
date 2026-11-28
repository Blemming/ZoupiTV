<p align="center">
  <img src="docs/logo.svg" alt="" width="64">
  <h1 align="center">ZoupiTV</h1>
</p>

A kid-safe, whitelist-only video player for Android phones, tablets and Google TV —
**parents choose the YouTube channels, playlists, podcasts and home-network video folders kids can access.**
No ads, no Shorts, no comments, no recommendations, no rabbit holes, no accounts, no cloud.

ZoupiTV is a personal family fork of [Pickwick](https://github.com/itcon-pty-au/pickwick)
by itcon-pty-au, and keeps its GPL-3.0 license. It installs as its own app
(`io.zoupitv.app`), so it runs side by side with an official Pickwick install.
The fork adds a TV home screen with network-series tiles and a shuffled Explore
grid, Android 10 compatibility fixes, and its own branding. See
[FORK.md](FORK.md) for every change from upstream.

Open source (GPL-3.0), sideloaded — not distributed via app stores.

> **Curation lives only on the device.** An uninstall wipes it, and there is
> no cloud backup to restore from. ZoupiTV and Pickwick keep separate data:
> installing ZoupiTV starts fresh. Bring channels over by exporting a whitelist
> from Pickwick and importing it into ZoupiTV.

## Why

YouTube Kids' filters are algorithmic and leaky; commercial whitelist apps are paid,
closed source, and still show ads. ZoupiTV (like Pickwick before it) flips the
model: an explicit allow-list, curated from a parent's phone, enforced on the kid's
device, with streams played without ads.

## What the kid sees

- **"Who's watching?"** — in a multi-kid family, each kid picks their own
  profile (a color + a friendly avatar, readable before they can read), and
  everything below is *theirs*: channels, resume points, saved list, screen
  time. A profile can carry a **secret lock code** — four presses on the
  remote's D-pad/OK buttons, entered blind with only dots on screen — so a
  younger sibling can't borrow an older kid's channels or clock.
- On TV, the home screen opens on **network series** tiles, then an **Explore**
  grid — up to 24 videos mixed across the allowed channels and playlists, with
  a **Shuffle** button at the top and the end — and the channel row at the bottom
- A grid of **parent-approved channels and playlists**, ordered by their own favourites
- **Network shares** appears when a parent adds a collection: browse shows,
  season folders and episodes from a router USB drive, computer or NAS.
  Listings and thumbnails are cached locally; playback needs access to the home share,
  but not the internet. Network episodes also work with Favorites, Watch later and Up next.
- **🎙️ Podcasts** — each podcast a parent adds gets its own tile and opens onto
  its episodes like a channel. Audio-only, so it doesn't use screen time, and on
  phones it keeps playing with the screen off. Episodes resume where they were
  left and work with Favorites, Watch later and Up next, which can mix podcast
  episodes and videos in one queue.
- **🎲 Surprise me** — a random mix drawn from allowed channels
- **❤️ Favorites** and **🕒 Watch later** — two lists they fill by holding a
  tile (long-press / hold OK on the remote): one for the videos they love,
  one for the ones they mean to get to
- **Unwatched first** — a channel opens on what they haven't seen; everything
  already watched moves behind a **Watched** tile at the end, so a favourite
  is still one tap away without cluttering the row
- **Keep watching** — resume where they left off, on any of the family's devices
- **🔎 Search** — find videos by name, but only *inside* the allowed channels: it
  searches an on-device index of the whitelist, so a search can never surface
  anything a parent didn't approve
- **📚 Up next** — hold any poster (long-press / hold OK) for one menu: add to
  the queue, save to Favorites or Watch later, mark it watched, or request an
  offline copy; queued videos play in order and clear themselves only when
  truly finished
- **🎧 Listen mode** *(only if a parent enables it)* — press the power button and
  the audio keeps playing with the screen off, for audiobooks and music at
  bedtime; minutes drain at a rate the parent chooses
- **📥 Downloads** — a row of videos saved for offline; the kid can *ask* for a
  video from its poster ("Waiting for approval…") and a parent approves on their
  phone, so car trips and dead Wi-Fi still work
- A fullscreen player with no ads and nothing to escape into; playlists
  auto-play in order, and in-video sponsor segments are skipped automatically
  (via SponsorBlock's community data)
- **NEW badges** when an allowed channel has fresh uploads
- **Source icons** on tiles — YouTube, network share or podcast — so a mixed
  home screen stays easy to read
- **Time price tags** on tiles (0.5x … FREE, or 1.5x for "junk food" channels) —
  cheaper channels drain the clock slower, so kids can spend their time knowingly
- **Subtitles, audio language and quality** on demand — CC button on phones,
  ▼ on the TV remote opens the track controls; choices stick
- Gentle **"5 minutes left" / "1 minute left"** warnings before time runs out
- Friendly screens when time is up: "Time for a break! ⏰", "It's bedtime! 🌙"

Fully D-pad navigable on TV (colored focus glow, remote shortcuts: OK = pause,
◀ ▶ = seek ±10s, ▼ = subtitles, any key shows elapsed/remaining time).

## What the parent controls (all from their phone)

Open settings (fingerprint-gated, with a 4-digit parent PIN as fallback) on the
phone. It opens on a short list of six pages — Kids, Content Sources,
Content screening, Devices, Playback, Backup & app — each with its own screen.
Inline changes save automatically; connection, catalog and content-group dialogs
have their own Save action. Saved changes reach the kids' devices on their own,
catching up later with any device that was asleep.

- **Kids** — a page per child: name, age, color, avatar, optional lock code,
  their own rules and their own bonus-time and pause controls, all in one
  place. Every family starts with one child called *Kid*, ready to rename;
  a family upgrading from an older build finds their existing rules already
  on it. One kid changes nothing visibly; a second brings the who's-watching
  screen. Each device can be **dedicated to one kid** (their phone) or stay
  shared (the TV) — shared devices re-ask per sitting, never between episodes.
  Watch history, saved lists, NEW badges and stats are all per kid.
- **Content Sources > YouTube** — search YouTube by name and tap Add; or paste any
  channel/playlist link. Pick from the built-in **suggested channels directory**
  (community-curated, multilingual), import a whitelist from a file, and
  **export/share** your own list back out (save to file or share sheet) — or
  **submit it to the directory** so other families can find it. With multiple kids, one shared list carries
  **per-kid switches** on every channel — adding one asks "who is this for?",
  and the default is everyone. **Discover with AI** describes what you want in
  plain words ("fun science experiments for kids") and proposes channels, each
  verified against YouTube before it can be added.
  Each source has a **screen-time multiplier chip** — tap to cycle
  1x → 1.25x → 1.5x → 0.75x → 0.5x → 0.25x → FREE (long-press resets) — so
  educational channels can cost less (or nothing) and junk can cost extra.
- **Content Sources > Network shares** — save an SMB2/3 connection once, then
  add catalog folders beneath it without entering credentials again. Assign each
  catalog to everyone or selected children, with its own time multiplier.
  [Network setup and compatibility](docs/NETWORK_CATALOGS.md).
- **Content Sources > Podcasts** — paste a podcast's RSS feed address and tap
  **Check feed**; ZoupiTV fills in the show's name and episode count. Assign each
  podcast to everyone or selected children. Podcasts sit outside screen time
  entirely — no budget, breaks, bedtime or content groups — so hide a podcast from
  a child to keep it away from them. [Podcast setup and rules](docs/PODCASTS.md).
- **Content Sources > Content groups** — group YouTube channels/playlists and
  network catalogs under one per-child, per-session allowance. For example,
  allow 10 minutes of a favourite show within a 30-minute session. Group limits
  count actual playing time, even for FREE sources; reaching one leaves other
  content available if the child's overall rules allow it. Usage is local to each
  device. [Content-group setup and rules](docs/CONTENT_GROUPS.md).
- **Rules, on each kid's page** — session length, sessions per
  weekday/weekend, break length, and a **minimum video length**: set it and
  anything shorter vanishes from that kid's channels, Surprise, search and
  saved lists (Shorts never appear at all, so this is aimed at the
  clip-length uploads that sit alongside a channel's real episodes).
  **Copy rules from** a sibling saves retyping. The daily budget is
  `session × sessions`; only actual watching counts, and stopping early never
  forfeits time. Nothing is set unless you set it — there is no invented
  bedtime for a parent who never chose one.
- **Blocked times, on the same page** — any number of named no-watching spans
  (bedtime, school hours, dinner), listed one line each and opened by tapping.
  Each has its own days of the week, an **Allow listening** box (the window
  blocks watching but a bedtime story plays on, sound only, with the screen
  off), and a one-time **Skip** pass for special occasions.
- **Bonus time and pause, per kid** — extra minutes today, or a **pause**
  that stops that child until midnight while their brothers and sisters carry
  on. Both apply to every device instantly.
- **Pause everyone** — on the main settings screen, one tap stops all
  watching on every device until midnight.
- **Listening** — an optional **listening rate** turns on kid-side listen mode
  (screen-off audio) at that drain multiplier — leave it unset and the feature
  doesn't exist on kid devices.
- **AI content screening** *(optional, off by default)* — screen new videos against
  your own house rules ("no horror, no unboxing, no fake challenges") using any
  OpenAI-compatible endpoint: Anthropic, OpenRouter, or a local server. Two
  passes: a cheap **title pass** decides what appears in the feeds, and a
  **deep check** — description, tags and the English transcript — runs once on
  the first press of a video ("Checking this one…", a few seconds) before it
  plays. Verdicts are allow / block / **review** — unsure ones queue under
  *Waiting for your OK*, hard blocks collect in a collapsed *Blocked videos*
  list where **Allow overrules the AI everywhere**; a blocked video shows the
  kid a gentle, reason-free message (the AI's actual reason is for your phone).
  With kid profiles, **one call returns a verdict per kid by age** ("fine for
  the 12-year-old, held for the 4-year-old"); in the queue, tap rules for
  everyone and hold picks kids. Watch history is never sent, and each video is
  screened once per rules version, so the catalog isn't re-screened (or
  re-billed) on every launch. A connection test is built in.
- **Per-channel AI instructions** — the 📝 button on any channel opens a note
  the AI applies to that channel alone, on top of the family rules and winning
  where they clash: *"only the engineering builds — no prank or stunt videos"*,
  *"mild cartoon slapstick is fine here"*. Editing a note re-checks just that
  channel's videos; anything already blocked stays blocked.
- **Offline downloads** — approve (or decline) the kid's requests, pick download
  quality, watch progress, cancel or delete. With screening on, each request is
  deep-checked first and reaches your approval list only if it passes. Files
  live in the app's private storage and survive reboots.
- **Kid devices** — sync status per device (settings are content-fingerprinted:
  matching `#hash` = provably in sync), push settings, per-device **stats**:
  what's playing right now — with a **pause/resume** button for "come to dinner"
  moments — minutes today, daily history, most-watched channels,
  recently watched. Stats snapshots stay on the phone, so reviewing the day —
  and ruling on AI-flagged videos — works even while the TV is off; decisions
  sync to it automatically the next time it's reachable.
- **📅 Weekly digest** — a once-a-week summary per kid: minutes watched each
  day, channels added or removed during the week, screening decisions still
  waiting on you, and an optional AI-written note.
- **Admin phones** — approve/deny new phones that ask to pair; revoke old ones.
- **App updates** — the self-update feed is off in this fork; new builds are
  installed locally (see *Updating* below).

## Pairing (one minute, once)

1. Install the ZoupiTV APK on the TV **and** on the parent's phone. The same APK
   serves both: a TV becomes the kid device, a phone becomes the parent's.
2. TV: settings → a QR code appears. (A kid's phone or tablet pairs the same
   way — every kid device shows a pairing QR in its settings.)
3. Phone: scan it with the camera → ZoupiTV opens → confirm. (The QR uses a
   `zoupitv://` link, so the official Pickwick phone app can't pair with a
   ZoupiTV TV, and vice versa.)
4. The **first** phone becomes the admin automatically, but only while the TV is
   actually showing that QR — so nothing else on the network can quietly claim
   the slot. Any later phone needs approval on an existing admin phone (the QR
   itself grants nothing).

From then on the phone manages the TV over the home network: settings pushes,
grants, stats, and watch-state sync (resume positions + saved list follow the kid
across devices). Everything stays inside the house — there is no server.

Reinstalls don't cost your curation: uninstalling offers **Keep app data**,
Android backup covers the config where the platform supports it, and a freshly
reinstalled phone that re-pairs automatically copies the family's settings
(channels, blocked videos, safe-list, screen time) back from the TV — or pull
them manually per device (settings → Kid devices → **Pull**).

## Screen-time model

```
budget/day  = session × sessions (weekday or weekend)
sitting cap = session          — after that: a break of «break» minutes
blocked     = named no-watching windows (bedtime, school…), per days of week,
              may cross midnight; each grants one parent-issued Skip pass,
              and may allow listening through (sound only, phones)
grants      = parent adds minutes today; clears breaks; waives bedtime briefly
min length  = hide videos shorter than N minutes (per kid; unset = no filter)
multiplier  = per-channel drain rate (FREE, 0.25x–1.5x): scales budget & sitting
              use only — bedtime and breaks always apply, even on FREE channels
              (a bedtime with "Allow listening" still stops the picture)
```

Only actual playback consumes time. An idle gap of a break-length starts a fresh
sitting with nothing lost. Everything resets at midnight. No rules set → no limits.

Podcasts are the exception: they're audio-only and exempt from every rule above,
including blocked times and **Pause everyone**. In a mixed Up next queue, each video
still follows the rules and each podcast episode doesn't.

## Network Video Collections

Parents can add SMB2/3 folders under **Settings > Content Sources > Network shares**. Children
browse shows, seasons and episodes from **Network shares** on the home screen.
Videos stream directly from the home share and use the existing screen-time
rules, per-catalog time rates and per-child access. See
[network catalog setup and compatibility](docs/NETWORK_CATALOGS.md).

Save a connection once and add separate catalogs for each collection. Folder-only
views use the homepage channel-card size; episode views use larger video cards and
focus the first video on TV. Embedded audio and subtitle tracks are selectable.
Thumbnail generation resumes after leaving a folder, skips near-black frames and
pauses during playback. SMB read-ahead reduces small network requests. When a
folder holds both an `.avi` and an `.mp4` with the same name, ZoupiTV plays the
MP4 copy, which plays more reliably on TV hardware.

## Podcasts

Parents add RSS podcasts under **Settings > Content Sources > Podcasts**. Each one
appears on the home screen with a podcast icon (a **Podcasts** row on TV) and opens
onto an episode grid laid out like a YouTube channel. Episodes stream from the
podcast's host with resume, ±15/30-second skips and lock-screen controls on phones.
Feeds are cached on the device, so episode lists open offline; playback needs
internet. Adding a podcast approves every episode, current and future: podcasts
aren't AI-screened, and ads that hosts insert into the audio can't be screened or
skipped. See [podcast setup and rules](docs/PODCASTS.md).

## Quality

For YouTube, thumbnail resolution and playback quality adapt to the device and connection:
up to 1080p on a TV with fast Wi-Fi (video+audio streams merged in ExoPlayer),
degrading gracefully to lighter streams on weak links. Streams are fetched in
ranged chunks the way official clients do — defeating server-side throttling —
with a five-minute read-ahead buffer, so a Wi-Fi dip drains the buffer instead
of stalling playback.

Network videos play the original file without transcoding or automatic quality
changes. Supported formats depend on the playback device's codecs, and sustained
playback depends on the share and local network. Content-group time remaining is
shown with the player controls, not permanently over the video.

## Installing

The GitHub release workflow publishes the same signed `zoupitv.apk` for phones
and TVs. After the first public release, download it at:

**[Download ZoupiTV](https://github.com/Blemming/ZoupiTV/releases/latest/download/zoupitv.apk)**

In **Downloader by AFTVnews**, enter code **6109250**, or use
**[aftv.news/6109250](https://aftv.news/6109250)**. The code points to the latest
release APK, so it stays the same for future releases.

Until the first release has been published,
obtain the APK from the maintainer or build it yourself
(see *Building* below), then:

- **Phone/tablet** — copy `zoupitv.apk` over, open it and allow the install.
- **Google TV** — `adb install -r zoupitv.apk` over wireless debugging, or put the
  APK somewhere a file manager or Downloader can reach.

Follow the [ZoupiTV step-by-step setup guide](docs/SETUP.md) for Android phones,
Google TV / Android TV and compatible Fire OS TVs, including downloads, pairing
and first-time setup.

## Privacy & good-citizen notes

- No accounts, no analytics, no cloud: history, stats and settings live on your
  devices; phone↔TV traffic never leaves the LAN (token-authenticated).
- The one opt-in exception is **AI screening**, which is off unless you turn it
  on and supply your own endpoint/key. The title pass sends video titles,
  channel names and durations; the pre-play deep check additionally sends that
  video's public description, tags and captions. **Watch history is never
  sent**, and pointing it at a local server keeps everything in the house.
- **Podcasts** are fetched straight from each show's host, which sees the
  device's IP address; many hosts count listens through analytics redirects.
  Nothing about the kid or their history is sent.
- **Sponsor skipping** queries SponsorBlock's public database using only a
  4-character hash prefix of the video ID, so the service can't tell which
  video is actually being watched.
- Plays streams directly rather than through YouTube's ad-supported player, which
  is against YouTube's Terms of Service — the same trade NewPipe users accept.
  For personal/family use; that's why it isn't in any app store.
- Occasionally YouTube changes internals and extraction breaks until the
  NewPipeExtractor dependency is updated — expect rare short outages.

## Credits and upstream

ZoupiTV is a private fork for one family. Almost all of the work here is
[Pickwick's](https://github.com/itcon-pty-au/pickwick). Pickwick also runs the
**suggested channels directory** that ZoupiTV still shows in settings (browsable at
[pickwick.tv/directory.html](https://pickwick.tv/directory.html)). The themed lists in
[`whitelists/`](whitelists/) import as `.txt` files. Bug reports about the shared
core, and channel suggestions, belong upstream. See [CONTRIBUTING.md](CONTRIBUTING.md).

If ZoupiTV is useful to you, please
**[support Pickwick ❤️](https://pickwick.tv/donate.html)**. Keeping YouTube
playback working takes ongoing maintenance, and that work happens upstream.

---

# For developers

*Everything below is about building, updating and maintaining ZoupiTV —
parents can stop reading here.*

## Building

Open in Android Studio, or:

```
gradlew assembleRelease
```

The APK lands at `app/build/outputs/apk/release/zoupitv.apk` — sideload as
above. Release builds require a signing key: point `ZOUPITV_KEYSTORE` (plus
`ZOUPITV_KEYSTORE_PASSWORD`, `ZOUPITV_KEY_ALIAS`, `ZOUPITV_KEY_PASSWORD`) in
`local.properties` or the environment at your keystore. Keep that key: every
later build must be signed with it to install over the previous one, and
Android only allows a signature change through an uninstall, which wipes the
family's curation.

**Always install the release build on real devices.** A debug build is
*debuggable*, which enables `-Xcheck:jni` and skips ahead-of-time compilation,
so the whole Compose runtime is interpreted on first launch. Measured cold start
to first frame on a Chromecast with Google TV:

| Build | Cold start |
| --- | --- |
| `assembleDebug` | 10.2 s |
| `assembleRelease` | ~1.9 s |
| `assembleRelease` + forced AOT (below) | ~1.5 s |

Use `assembleDebug` only when you need `run-as`, breakpoints or a debugger —
never for someone's TV.

Optionally squeeze out the last ~0.4 s by AOT-compiling the installed app. This
is a device-local setting that does **not** survive a reinstall, so re-run it
after each install:

```
adb shell cmd package compile -m speed -f io.zoupitv.app
```

minSdk 26 · Kotlin + Jetpack Compose · Media3/ExoPlayer · NewPipeExtractor · GPL-3.0
· profile avatars from [Fluent Emoji](https://github.com/microsoft/fluentui-emoji)
(MIT — see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md))

## Updating

Builds default to the public GitHub release feed. Private LAN deployments can
override it in ignored local configuration. Open **Settings → Backup & app → Check for updates**
and confirm the Android installation prompt. See the
[setup guide](docs/SETUP.md#everyday-things).

To move an older LAN-only install to public updates, download the GitHub release
APK and install it over the existing app. Both use the same release signing key.
For ADB installs, use
`adb install -r app/build/outputs/apk/release/zoupitv.apk`; `-r` keeps pairing and
curation. Do not uninstall or clear app data to resolve an installation error.

Maintainers: use the [manual GitHub release workflow](docs/RELEASING.md) for
public downloads, or [AGENTS.md's release instructions](AGENTS.md#releasing-self-update)
for the home-LAN feed. Ordinary builds do not need a version bump.

Always install the *release* APK. A debug build brings back the 10-second cold
start described above.

## When YouTube extraction breaks

Symptom: videos stop resolving app-wide (spinners, "Could not play video") while
YouTube itself works. Cause is almost always a server-side change that
NewPipeExtractor hasn't caught up with yet.

A scheduled CI canary ([extractor-smoke](.github/workflows/extractor-smoke.yml))
runs the smoke tests against live YouTube twice a day and automatically opens an
`extractor-breakage` issue when they fail (and closes it on recovery). Upstream
runs the same canary, so also check
[Pickwick's open issues](https://github.com/itcon-pty-au/pickwick/issues) before
diagnosing locally — the fix often lands there first and can be merged from
`upstream/main`.

1. Check [NewPipeExtractor issues](https://github.com/TeamNewPipe/NewPipeExtractor/issues)
   — a global breakage will have a fresh, very active issue, usually with a fix
   merged within days.
2. Bump `newpipeextractor` in `gradle/libs.versions.toml` to the newest
   [release tag](https://github.com/TeamNewPipe/NewPipeExtractor/releases) — or, if
   the fix is merged but unreleased, to the fix's **commit SHA** (JitPack builds any
   commit, e.g. `newpipeextractor = "e1853be2b"`).
3. Verify extraction against live YouTube:
   `gradlew :app:testDebugUnitTest --tests "io.zoupitv.app.ExtractorSmokeTest"`
   — `resolvesStream` is the playback path kids feel first.
4. `gradlew assembleRelease`, then `adb install -r` to each device (see
   *Updating* above).

Transient failures (throttling, flaky Wi-Fi, bot checks) are already retried with
escalating backoff inside `YouTubeRepository` — a real breakage is one that
persists across retries and app restarts.

## Staying in sync with Pickwick

The upstream project is the `upstream` git remote:

```
git fetch upstream
git merge upstream/main
```

Expect conflicts in files the fork renamed (the `io.zoupitv.app` package, app
name and signing properties). Check [FORK.md](FORK.md) to see what the fork
changed on purpose.

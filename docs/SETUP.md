# Setting up ZoupiTV, step by step

This guide assumes **no technical background**. Allow about 20 minutes once you
have the ZoupiTV installation file: install it on the TV and phone, pair them,
then choose the channels and rules for your family.

> **Keep your existing installation.** Channels, pairing and settings live on
> the devices. Install updates over the existing app; do not uninstall ZoupiTV
> or clear its data to fix an installation problem.

ZoupiTV is installed from a file called **`zoupitv.apk`**, rather than an app
store. The **same APK** works on supported Android phones, tablets and TVs.
Official Pickwick is a separate app: its APK and Downloader code do not install
ZoupiTV, and its phone app cannot pair with ZoupiTV.

**What you need:**

- A Google TV / Android TV device and the parent's Android phone, both running
  Android 8.0 or newer.
- Alternatively, an Android-based **Fire TV running Fire OS 7 or newer**.
  Fire OS 5 and 6 are too old. **Vega OS Fire TVs cannot run this APK.** Fire TV
  compatibility has not yet been tested on a real device; check the exact model
  before relying on it. See [Amazon's Fire OS versions](https://developer.amazon.com/docs/fire-tv/fire-os-overview).
- Both devices on the same home network. The TV can use Ethernet while the
  phone uses Wi-Fi; avoid guest networks that isolate devices from each other.
- The ZoupiTV release APK or a download address from the person sharing it.

## Get the ZoupiTV APK

In **Downloader by AFTVnews**, enter this code:

```text
6109250
```

Or open **[aftv.news/6109250](https://aftv.news/6109250)** in a browser.
The code points to the permanent latest-release APK address:

```text
https://github.com/Blemming/ZoupiTV/releases/latest/download/zoupitv.apk
```

The address stays the same for future releases. Until that first public release,
ask the person sharing ZoupiTV for `zoupitv.apk` or a reachable download link.
The code is registered, but it will not download an APK until that first release
is published. Both the code and full address stay the same for future releases.
See [publishing a release](RELEASING.md) for maintainer instructions.

For a private LAN deployment, ask its maintainer for the local APK address;
it works only on that network. For people building the APK, see
[Building in the README](../README.md#building); share the signed release build,
not a debug build.

---

## Part 1 — Install ZoupiTV on the TV

Use **[Downloader by AFTVnews](https://www.aftvnews.com/downloader/)** to download
the APK with the TV remote. You need a download address the TV can reach.

### Google TV / Android TV

1. Open the **Play Store**, search for **Downloader by AFTVnews**, and install it.
2. Open Downloader, enter **6109250** in its URL/search field, and select **Go**.
   For a private deployment, use the local APK address supplied by your maintainer.
3. When Android asks to allow installation from this source, open **Settings**
   and enable **Install unknown apps** for **Downloader**. Menu names vary;
   some TVs put it under **Apps → Security & Restrictions → Unknown sources**.
4. Return to Downloader and press **Install**, then **Open**.

### Amazon Fire TV (Fire OS only)

1. Open the **Amazon Appstore**, search for **Downloader**, and check that its
   developer is **AFTVnews** before installing it.
2. In **Settings → My Fire TV → Developer Options**, allow Downloader under
   **Install unknown apps** (older menus may say **Apps from Unknown Sources**).
   If Developer Options is hidden, open **My Fire TV → About** and press the
   device name seven times, then go back. Menu names can vary by model.
3. Open Downloader, enter **6109250** in its URL/search field, and select **Go**
   to download the APK. For a private deployment, use your maintainer's local URL.
4. Press **Install**, then **Open**. If it does not appear in the main app row,
   check **Your Apps & Channels**.

If Android reports a signature conflict, stop and ask the person who supplied
it for an APK signed with the same key as your installed copy. **Do not
uninstall to get past the error.**

---

## Part 2 — Install ZoupiTV on the parent's phone

1. Open the ZoupiTV APK link in the phone's browser, or save the supplied
   `zoupitv.apk` file to the phone.
2. If the browser warns about downloading an APK, confirm only if this is the
   file from the person sharing ZoupiTV.
3. Open the downloaded file from the download notification or **Files → Downloads**.
4. If Android asks, allow the browser or Files app to **install unknown apps**,
   return to the installer, and press **Install**.
5. Open **ZoupiTV**. A fresh installation is empty until you add content or pair it.

A child's Android phone or tablet uses the same APK. iPhones and iPads cannot
install it. To make an Android phone a child device, use **Settings → Devices →
This device is my kid's…** while it has no kid devices paired, then follow its pairing instructions.

---

## Part 3 — Pair the phone with the TV

1. On the **TV**: open ZoupiTV and press the **⚙ settings** icon (top
   right). A **QR code** appears.
2. On the **phone**: open the normal camera app and point it at the QR
   code. Tap the link that pops up — ZoupiTV opens and asks
   *"Pair with …?"* — confirm.
3. That's it. The **first phone to pair becomes the admin** automatically.
   (Any phone that scans later needs your approval on the first phone, so a
   visitor photographing your TV gains nothing.)

Everything from here is done on the phone, in **ZoupiTV → ⚙ →** (it asks
for your fingerprint, or a parent PIN you set on first use).

Settings opens on a short list of six pages — *Kids*, *Content Sources*,
*Content screening*, *Devices*, *Playback*, *Backup & app*. Tap one to open it,
**‹ Back** to return. Inline changes save automatically and are sent to the TV.
Connection, catalog and content-group dialogs have their own Save action.

---

## Part 4 — First-time setup on the phone

Do these in order. After saving any open dialog, there is no separate final
Save button for the settings page.

1. **Add channels** — **Content Sources > YouTube**: search a channel your kid
   loves and tap **Add**. Repeat. (Or browse the in-app **Suggested
   channels** directory for ready-vetted picks, or import an exported
   `whitelist.txt` file — see the [whitelists folder](../whitelists/) for
   themed lists in that format.) For your own collection, use **Content Sources >
   Network shares**: save the SMB2/3 connection once, then add catalog folders.
   A show folder can contain season folders with episodes inside. Choose everyone
   or selected children for each source. Follow the [network setup guide](NETWORK_CATALOGS.md)
   for router USB drives, computers and NAS devices. No internet is needed for
   network playback, but the child device must be able to reach the share.
   For podcasts, use **Content Sources > Podcasts**: paste the show's RSS feed
   address, tap **Check feed**, then **Save**. Podcasts don't use screen time —
   bedtime and breaks don't stop them either — so give each one only to the kids
   it suits. See the [podcast guide](PODCASTS.md) for finding a feed address.
2. **Name your kid** — **Kids** already lists one child called *Kid*. Tap
   it to open their page and give it their real name, age, a color and an
   avatar. The age matters if you use AI screening later. Use **Add a kid**
   for each brother or sister. With **one** kid the TV goes straight to
   their channels; a **second** brings the "Who's watching?" screen.
3. **Their rules** — on the same page, under *Rules*: session length,
   sessions per weekday and weekend, break length, and optionally
   **hide videos shorter than** a few minutes (handy for cutting out
   clip-length uploads). Under *Blocked times*, add a **Bedtime** or
   **School hours** and adjust it. Nothing is set until you set it, so a
   kid with no rules can watch freely. **Copy rules from** a sibling saves
   typing. To reserve only part of a session for a show, open **Content Sources >
   Content groups**. Combine its YouTube sources and network catalogs and set a
   per-child minutes-per-session cap. Group usage is counted separately on each
   device. See [content-group rules and examples](CONTENT_GROUPS.md).
4. **Optional — lock a profile**: the kid's page → *Profile lock* →
   **Set code**. The code is four presses of the remote's arrows/OK button,
   entered blind (only dots show on the TV) — so a younger sibling can't
   pick an older kid's profile.
5. **Optional — AI screening**: under **Content screening**, pick a
   provider, paste an API key, write your house rules in plain words. New
   videos are checked per kid's age before kids can see them, and the first
   time a video is pressed it gets a **deep check** of its description, tags
   and transcript before it plays. Anything the AI is unsure about waits for
   your OK under *Waiting for your OK*; anything it blocks is listed under
   *Blocked videos*, where Allow overrules it.

   **When the pre-play check is incomplete** defaults to **Allow playback**:
   the AI uses whatever information is available, and failures allow that attempt.
   Choose **Block playback and ask for parent review** to hold videos in
   *Waiting for your OK* when the description or English subtitles are missing,
   or the check fails or times out.

   Need different rules for one channel? Tap 📝 next to it under *Content Sources >
   YouTube* and write them there ("only the engineering builds — no prank
   videos"). They apply to that channel only, on top of the family rules.

   Don't have a key yet? Pick one provider and get a key from it — you only
   need one:

   - **OpenRouter** (recommended — one key, works with lots of models,
     usually cheapest to start): go to
     [openrouter.ai/settings/keys](https://openrouter.ai/settings/keys),
     sign up, click **Create Key**, add a few dollars of credit, copy the
     key (starts with `sk-or-`).
   - **OpenAI**: go to
     [platform.openai.com/api-keys](https://platform.openai.com/api-keys),
     sign up, click **Create new secret key**, copy it (starts with `sk-`).
     You'll need billing set up under *Settings → Billing*.
   - **Anthropic**: go to
     [console.anthropic.com/settings/keys](https://console.anthropic.com/settings/keys),
     sign up, click **Create Key**, copy it (starts with `sk-ant-`). Add
     credit under *Plans & Billing*.
   - **Gemini**: go to
     [aistudio.google.com/apikey](https://aistudio.google.com/apikey), sign
     in with a Google account, click **Create API key**, copy it. Gemini has
     a free tier, so this is the only option that may cost nothing.

   Whichever you pick, paste the key into the **API key** field in ZoupiTV
   right after tapping that provider's button — the key never leaves your
   phone and TV except to talk directly to that provider.
6. Press **Done** when you've finished. Everything is already saved; this
   just closes settings.

**Check it worked:** both screens show the same settings fingerprint
(`Settings #a1b2c3d4`) — TV: ⚙ screen; phone: **Devices** → *Kid devices*.
Matching numbers = provably in sync. If the TV was asleep or off, it catches
up by itself the next time it's reachable.

---

## Everyday things

- **Give bonus time:** ⚙ → **Kids** → the kid → *Today* → **Grant**.
- **Stop one kid today:** ⚙ → **Kids** → the kid → *Today* →
  **Pause for today** (Resume undoes it). Their brothers and sisters are
  unaffected.
- **Stop everyone today:** ⚙ → **Pause everyone**, at the bottom of the
  first settings screen.
- **See what's playing / today's minutes:** ⚙ → **Devices** → *Kid devices*
  → **Stats** — works even while the TV is off (it shows the last report).
- **Approve a download** the kid requested: ⚙ → **Devices** →
  *Offline downloads*.
- **Updates:** ⚙ → **Backup & app** → **Check for updates**. A
  standard build checks GitHub for updates; private LAN builds use their
  configured local feed. Android asks you to confirm
  installation and may ask you to allow ZoupiTV to install unknown apps.
  If your old installation still checks the LAN feed, install the GitHub APK
  over it once to switch to public updates. Both builds use the same signing key;
  pairing and settings are preserved.

## If something doesn't work

- **TV shows "offline" on the phone** — open ZoupiTV on the TV (the
  pairing service runs while the app is open) and check both devices are on
  the same Wi-Fi, then try again.
- **Channels look thin right after changing AI rules or kids' ages** — the
  catalog is being re-checked against the new rules; tiles reappear as the
  AI clears them (minutes, not hours).
- **A kid's videos stopped resolving app-wide** — usually a YouTube-side
  change; check the
  [upstream Pickwick issues](https://github.com/itcon-pty-au/pickwick/issues)
  for similar reports, then tell the person maintaining your ZoupiTV build.
  A Pickwick release does not update ZoupiTV; you need a ZoupiTV update.

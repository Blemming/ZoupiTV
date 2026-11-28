# Publishing ZoupiTV on GitHub

The **Publish release** workflow creates a signed APK for Android phones,
Google/Android TV and compatible Fire OS TVs. It runs only when manually started
on `main`; ordinary commits do not publish GitHub releases.

## One-time setup

1. Make `Blemming/ZoupiTV` public before offering downloads. The workflow refuses
   a private repository because Downloader and the app cannot authenticate.
2. Configure these repository **Actions secrets** under **Settings → Secrets and
   variables → Actions**, using the existing release signing key:

   | Secret | Value |
   | --- | --- |
   | `ZOUPITV_KEYSTORE_BASE64` | Base64-encoded contents of the release keystore |
   | `ZOUPITV_KEYSTORE_PASSWORD` | Keystore password |
   | `ZOUPITV_KEY_ALIAS` | Existing signing key alias |
   | `ZOUPITV_KEY_PASSWORD` | Signing key password |

   Keep these values out of commits, logs and chat. Base64 is only an encoding;
   the encoded keystore belongs in a secret, never in a tracked file. The
   workflow verifies the APK against the existing release certificate.
3. Commit and push the workflow to `main` when ready. The manual workflow button
   becomes available once the workflow is on the default branch.

## Publish a release

Only do this when a release has been requested:

1. Set both `versionCode` and `versionName` in `app/build.gradle.kts` for the
   intended release. Codes must increase and version names must be unique.
   The first GitHub release can use the current version if it has never been
   published there; same-code installations will not offer it as a newer update.
2. Commit and push the reviewed changes to `main`. Remember that a version bump
   committed on `main` also triggers this checkout's existing LAN publish hook;
   see [AGENTS.md](../AGENTS.md#releasing-self-update).
3. On GitHub, open **Actions → Publish release → Run workflow**, select `main`,
   and run it.
4. The workflow runs the existing CI non-network unit tests, builds the release
   APK with the public update URL, checks its signing certificate and version,
   then publishes tag `v<versionName>` at the exact commit it built.

Assets are `zoupitv.apk`, `version.json`, `SHA256SUMS` and
`zoupitv-source.tar.gz`. The manifest names the APK at its specific release tag,
so it cannot accidentally point to a later build. The workflow leaves the
repo-root upstream `version.json` untouched and never writes the live LAN feed.

Uploads are staged in a draft release before publication. Existing tags and
releases are never overwritten. If uploading or publishing fails, inspect the
run and any draft/tag it left behind; resolve that incomplete release explicitly
before retrying. If a previous published release lacks its manifest, the next
run fails rather than guessing whether its version is newer.

## Share the download

Use this permanent link in Downloader or an Android browser:

```text
https://github.com/Blemming/ZoupiTV/releases/latest/download/zoupitv.apk
```

**Downloader code: `6109250`** · **[aftv.news/6109250](https://aftv.news/6109250)**

The code was registered with AFTVnews for the permanent APK URL above. Keep the
asset named `zoupitv.apk` so the same code continues to work across releases;
there is no need to register a new code for each version. The
[code information page](https://aftv.news/6109250+) shows its destination.
The download becomes available after the first public release is published.
See [SETUP.md](SETUP.md) for installation steps.

The APK built by this workflow checks:

```text
https://github.com/Blemming/ZoupiTV/releases/latest/download/version.json
```

Fresh checkouts default to the public feed. For a private LAN deployment, set
`ZOUPITV_UPDATE_MANIFEST_URL` in ignored `local.properties` and configure
`ZOUPITV_PUBLISH_HOST`, `ZOUPITV_PUBLISH_DIR` and `ZOUPITV_UPDATE_BASE_URL` in the
environment or ignored `.publish.local.env`. The LAN publisher builds with the
selected base URL; explicit `local.properties` manifest overrides take precedence.
For example, create `.publish.local.env` with your own deployment values:

```sh
: "${ZOUPITV_PUBLISH_HOST:=your-ssh-alias}"
: "${ZOUPITV_PUBLISH_DIR:=/srv/zoupitv}"
: "${ZOUPITV_UPDATE_BASE_URL:=https://updates.example.invalid/zoupitv}"
```

These are placeholders. Record household details in ignored `OPERATIONS.local.md`;
keep signing passwords and key contents in their existing secret storage.

Existing LAN installations keep their original feed until a GitHub APK is
installed over them once. The shared signing key preserves pairing and curation; never
uninstall to switch feeds. Android still asks the parent to confirm installation.

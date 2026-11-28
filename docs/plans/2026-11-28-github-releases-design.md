# Manual GitHub releases

Approved in the conversation: use a manually triggered GitHub Actions workflow
on `main` to test, build with the existing release key, and publish one stable
`zoupitv.apk` asset for Downloader and Android browsers. A tag-triggered workflow
would also work, but the explicit Run workflow button is the agreed approach.

Store signing material in Actions secrets. Verify the release certificate before
publication. Build GitHub APKs with the public manifest URL via the existing
environment override. Default fresh checkouts to the public feed; preserve this
checkout's LAN behavior through ignored local.properties and .publish.local.env.
Keep household inventory and deployment locations in ignored OPERATIONS.local.md.

Publish the APK, a manifest with a tag-specific APK URL, its SHA-256 checksum and
matching source archive as one draft, then publish only after uploads succeed.
Reject duplicate tags and non-increasing version codes. Do not bump a version,
push, run a release or change repository visibility as part of preparation.

The repository was private during initial preparation and was verified public
before the authorized commit/push on 2026-11-28. The workflow still refuses a
private repository. The first release and any Downloader short code remain
separate publication steps.

Validate workflow syntax, exercise manifest generation with valid and stale
version fixtures, and run a signed release build plus the CI non-network tests.

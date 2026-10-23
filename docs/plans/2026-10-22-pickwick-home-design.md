# Pickwick Home

Approved by the user after the proposal to install a patched fork alongside the official app, preserve phone pairing compatibility, and test on the real TV before removing anything.

Use upstream Pickwick as-is except for Android API compatibility, a distinct installation identity (`io.pickwick.home`, label `Pickwick Home`, version `0.10.0-home.1`), and disabling the official APK update feed. Keep namespace/classes and LAN protocol unchanged. Build a non-debuggable release with a dedicated private signing key stored outside the checkout. Install alongside `io.pickwick.app`; do not uninstall or clear its data.

Pair the new TV app through the official phone app using its normal QR flow. Receive configuration through the existing authenticated sync. Verify channel and playlist images, video thumbnails, playback and settings synchronization on the actual TV. Preserve the original installation as rollback. Retain source, signed APK, checksums and key location for later updates.

Larger artwork and other optional UI changes are deferred until the working fork is verified and the user chooses specific improvements. No new pairing protocol, backend, updater service or broad refactor is needed.

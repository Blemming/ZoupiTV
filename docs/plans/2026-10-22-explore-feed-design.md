# Explore video grid

The user approved option 2: several rows of video thumbnails below Channels,
replacing the TV's current Explore shortcut row.

Use a three-column grid of up to 24 cached YouTube videos from the active
child's allowed channels and playlists. Round-robin shuffled source pools for
variety, deduplicate by video ID, and apply the existing block, duration and
screening filters. Prefer unfinished videos for new selections. Preserve the
current selection and relative order until Shuffle or a fresh app session;
completed selections stay in place with updated progress. Removed or blocked
content disappears immediately when the configuration is refreshed.

Reuse VideoTile and the current playback path, carrying the selected source
for playlist-specific time multipliers and content-group membership. Playlist
browsing keeps its ordered queue; Explore plays the selected video. Keep
Favorites, Network shares, Watch later and Up next in a Library row below the
feed. Phone UI and pairing remain unchanged.

Build and unit-test mixing, deduplication and stable ordering. Run the Android
compatibility regression, install an in-place signed update, and verify the
real TV grid, remote navigation, shuffle, playback return and existing pairing.
Do not reset app data or import new configuration. Full-catalog indexing and
infinite scrolling remain outside this version.

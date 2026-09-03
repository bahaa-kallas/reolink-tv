# Reolink TV

A personal Android DVR viewer for Reolink cameras on the local network. Runs on Android TV
(D-pad navigation) and phones/tablets (touch).

Open the app → cached cameras appear immediately → background LAN discovery reconciles
state → cameras connect automatically → a camera wall shows live video with D-pad / touch
navigation and single-camera audio.

This is a **home app**, not a general-purpose Reolink SDK or camera-management product.
It is optimized for the Reolink **RLC-520A** on a home network.

## Features

- Automatic LAN discovery (Reolink UDP broadcast — no IP / RTSP URL / UID entry required).
- Configurable discovery protocol: **Reolink** (native UDP broadcast) or **ONVIF**
  (WS-Discovery, unauthenticated — e.g. a go2rtc server), chosen in Settings.
- Per-camera stream quality: sub/main for Reolink, lowest-profile-first for ONVIF,
  with a tile button to switch (defaults to the lowest each session).
- Camera wall with adaptive layout (1 / 2 / 3 / 4+ cameras).
- D-pad navigation (TV) and touch (phone) with a clear focus indicator.
- Only the focused camera has audio; OK/Select (or tap) toggles mute.
- Streams the Reolink **sub stream** (`h264Preview_01_sub`) for maximum device compatibility.
- Global credential list — each camera remembers which pair worked last time and only
  re-tests others if that pair stops working.
- Persistence: cameras are never deleted when discovery finds nothing (wrong Wi-Fi just
  marks them OFFLINE).
- English (LTR) and Arabic (RTL) localization.
- Settings screen (credentials, cameras, language) and an in-app log viewer with
  14-day session log files.
- Check for updates: queries the latest published GitHub release, downloads and
  verifies the APK, and hands it to the system installer (latest release only,
  versionCode-based comparison).

## Architecture

Ports & Adapters (hexagonal). Manual DI only — no Hilt/Dagger/Koin.

```
:app                          Android composition root + Compose UI
:core                         PURE Kotlin — no Android, no IO, no coroutines-for-IO
:adapters:discovery-reolink   UDP broadcast discovery (ports 2000/3000) — plain JVM
:adapters:discovery-onvif     ONVIF WS-Discovery + SOAP client — plain JVM
:adapters:persistence-android DataStore + serialization + Keystore (cameras, credentials, settings)
:adapters:video-android       Media3/ExoPlayer RTSP
:adapters:updates-github      GitHub releases API + APK download — plain JVM
```

- `core` knows **what** needs to happen (reconciliation, credential selection, use cases,
  ports). It has zero runtime dependencies and can be unit-tested on the JVM.
- Adapters know **how** (UDP sockets, DataStore, Keystore, Media3).

`core` is the interesting part. Its key pure rules:

- `CameraReconciler` — merges discovery results into persisted state keyed by **UID** (never
  IP). A new UID is added, an IP change updates the existing record, a missing UID is marked
  OFFLINE and kept.
- `CredentialOrdering` — the previously-successful credential is tried first; the rest follow
  in original order.
- `ConnectCameraUseCase` — walks that order, persists the winning credential, and returns a
  typed outcome (`Connected` / `AuthenticationFailed` / `ConnectionFailed` / `NoCredentials`).
- `CameraAuth` — a camera declares whether it needs credentials (`Open` vs
  `CredentialsRequired`); the credential walk only runs for the latter. Auth is a property of
  the camera, not the discovery protocol.
- Streams — a camera carries its own ordered (lowest-first) playable stream list, produced by
  the discovery adapter. URLs are credential-free; the video adapter injects credentials at
  play time. `core` has no knowledge of the concrete discovery protocols.

## Discovery protocol (owned by the discovery adapters)

The active protocol is chosen in Settings and routed by `DiscoveryRouter`.

**Reolink**

- Send `AA AA 00 00` to `<broadcast>:2000`.
- The camera replies with a 388-byte datagram on UDP port 3000.
- Reply fields (empirical, confirmed on the RLC-520A and cross-checked with reolink-cli):

  | Offset | Size | Field |
  | ------ | ---- | ----- |
  | 104    | 4    | ping replay (must be `AA AA 00 00`) |
  | 108    | 20   | IP (ASCII) |
  | 132    | 32   | name |
  | 164    | 32   | MAC (`cMac`) |
  | 196    | 32   | model (`cMouduleType`) |
  | 228    | 32   | UID |

**ONVIF**

- WS-Discovery `Probe` multicast to `239.255.255.250:3702`; devices reply with a
  `ProbeMatch` carrying `XAddrs` (device service URL) and a device UUID.
- `OnvifApiClient` (unauthenticated SOAP) resolves each device: `GetDeviceInformation`,
  `GetCapabilities`, `GetProfiles`, `GetVideoEncoderConfigurations`, `GetStreamUri`.
- Profiles are grouped by video source — each video source is one camera, its
  profiles become the ordered (lowest-first) stream list. A go2rtc server presents
  itself as one device with one video source per stream.
- Camera identity = device UUID + video-source token. ONVIF servers that require
  WS-Security authentication are not supported.

## Build

Requirements: JDK 17+, Android SDK (compileSdk 36).

```bash
./gradlew :app:assembleDebug      # produces app/build/outputs/apk/debug/app-debug.apk
./gradlew :core:test              # run core unit tests (JVM, no device needed)
./gradlew build                   # build everything + lint + all tests
```

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Testing

- `core` unit tests cover reconciliation (IP change, offline handling, duplicate discovery,
  new camera, disappeared camera, startup cache normalization) and credential selection
  (known-good first, fallback on failure, none work, no credentials).
- The discovery adapter has a parser test using real RLC-520A field values.

## Debugging

The app writes a session log file and mirrors it to an in-app viewer.

- **Viewer**: Settings → Diagnostics → View logs (newest first, color-coded by level).
- **File location**: `/storage/emulated/0/Android/data/com.reolinktv.app/files/logs/session-<timestamp>.log`
- **Retention**: log files older than 14 days are deleted on startup.
- **Pull logs off-device**:

  ```bash
  adb pull /sdcard/Android/data/com.reolinktv.app/files/logs/ .
  ```

  Logs never contain passwords — only usernames and credential ids.

## Key flows

- **First run**: no cache → discover → reconcile → resolve credentials → connect → live grid.
- **Second run**: cached cameras render immediately → discovery runs in background →
  reconcile → reconnect (known-good credential first).
- **IP change**: same UID, new IP → record updated, no duplicate.
- **Wrong Wi-Fi**: discovery empty → cameras OFFLINE, records kept.
- **Return home**: discovery finds them → ONLINE, credential associations retained.

## Known limitations (intentional, v1 scope)

- Credential verification is done via an RTSP connection attempt; a 401-type error is
  classified as `AuthenticationFailed` using a message heuristic (Media3 does not expose a
  clean RTSP auth-error code).
- Playback uses the low-resolution `h264Preview_01_sub` stream only — chosen so the same
  stream decodes everywhere (the 2560x1920 main stream exceeds many phone decoders).
- Discovery runs on a foreground timer (~5 min) while the app is open; no background service.
- Password fields are masked in UI; passwords are never logged (only usernames/credential ids).
- `access_key` from the discovery reply is not read (the adapter parses only the identifying
  fields listed above).

Not implemented (out of scope): cloud/P2P, recordings, PTZ, motion detection, two-way audio,
camera configuration, ONVIF management, remote access.

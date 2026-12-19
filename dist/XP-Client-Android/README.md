# XP Client — Android build artifacts

**XP CLIENT — XP KING BD.** Built 2026-12-19 from `XPClient-Source/`.

| | |
|---|---|
| File | `XP-Client-arm64-debug.apk` |
| Size | 59,882,507 bytes (57.1 MiB) |
| SHA-256 | `9a8ed8c029b08c5df2b70d4f719476db3560576807bfa4c8bb718495ad618ff3` |
| Package | `com.xpclient.launcher.debug` |
| Version | `1.0.3-20261219-[d23d1a8]-main`, version code `172007` |
| ABI | `arm64-v8a` only (22 native libraries) |
| Min / target SDK | 23 / 36 |
| Signing | **Android debug key** — `a7251fd3…25217c`. Not a production release. |

## Install

```
adb install -r XP-Client-arm64-debug.apk
```

Or copy the APK to the device and open it; Android will ask for permission to install from this
source. Verify the download first:

```powershell
(Get-FileHash .\XP-Client-arm64-debug.apk -Algorithm SHA256).Hash.ToLower()
```

This is an ARM64 build. It will not install on a 32-bit-only device.

## Updates

The in-app updater is built in but **does nothing in this artifact**: no update endpoint was
configured at build time, and the launcher says so instead of pretending to check. To enable it,
rebuild with `XP_UPDATE_MANIFEST_URL` pointing at a manifest like `release-manifest.json` here,
served over HTTPS. Fill in `apkUrl` first — it is deliberately empty.

Updates only work between builds signed with the **same** certificate. A debug-signed build
cannot be upgraded to a release-signed one; Android refuses it, and so does XP Client's own check.

## Before you distribute this publicly

- It is **debug-signed**. Sign a real release with the production key (see
  `../../documentation/XP_RELEASE_CONFIG.md`) and do not change the application id.
- It has **not been tested on an Android device**. Nothing here has been exercised on hardware.
- The engine includes LGPL-3.0, GPL-3.0 and AGPL-3.0 components. Ship the corresponding source
  (`XPClient-Source/`) and keep `THIRD_PARTY_LICENSES/` with the build.

Minecraft is a Mojang/Microsoft product. XP Client is not affiliated with or endorsed by them.

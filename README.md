# XP Client

**XP CLIENT — XP KING BD.** An Android launcher for Minecraft: Java Edition, ARM64.

XP Client's name, logo, interface and the `git.artdeell.mojo.xp` code are original to XP KING BD.
The launcher engine underneath — Minecraft version handling, instances, accounts, Java runtime,
native graphics and input — is the open-source Copper / Mojo launcher (a PojavLauncher derivative)
and stays under its own licenses. See [`THIRD_PARTY_LICENSES/`](THIRD_PARTY_LICENSES/).

## Download

**[XP-Client-arm64-debug.apk](https://github.com/PapiaGamerz/XPClient/releases/download/v0.2.0-alpha.4/XP-Client-arm64-debug.apk)** — 59,882,507 bytes, from the
[v0.2.0-alpha.4 release](https://github.com/PapiaGamerz/XPClient/releases/tag/v0.2.0-alpha.4).

SHA-256 `9a8ed8c029b08c5df2b70d4f719476db3560576807bfa4c8bb718495ad618ff3`.
ARM64 only, Android 6.0 (API 23) and up, package `com.xpclient.launcher.debug`.
Debug-signed alpha preview, untested on a device — read the limitations below.

## What this build has

- **XP home screen** — navigation rail (Home, Mods, Settings, Controls, GFX, Discord, About), XP
  hero banner, a Latest Release card fed by Mojang's version manifest, eight boxed quick-feature
  controls, a game version card and a large Launch Game button. Rectangular gaming controls
  throughout, no round tile board.
- **Minecraft launching** — instances, versions, Fabric/Forge/Quilt/NeoForge installers, mod and
  modpack browsing, worlds, screenshots, Java runtime management. All from the launcher engine.
- **Microsoft authentication** — the engine's official OAuth flow. XP Client adds no login form of
  its own and stores no passwords.
- **XP GFX engine** — device profile plus Power Saver / Balanced / Performance / Custom presets
  that write real launcher settings and real `options.txt` game settings.
- **Automatic APK updates** — HTTPS manifest check, resumable download, SHA-256 and signing
  certificate verification, then Android's own installer with its own confirmation.
- **Discord** — configurable official invite, Rich Presence privacy switches, honest status.
- **About XP Client** — version, build, package, channel, signing SHA-256, device details and the
  endpoints this build is actually configured with.

## What it does not have

- **Rich Presence does not connect.** Android exposes no local Discord RPC socket and Discord's
  Social SDK is not bundled here. The settings and the session state are real; nothing is sent to
  Discord, and the launcher says so rather than showing a connected state.
- No FPS readout — the launcher cannot measure the game's frame rate from outside it.
- Google Play In-App Updates is not integrated; the updater is for direct APK distribution.
- Debug-signed. There is no production release key in this environment.
- **Not tested on an Android device.** No hardware was attached for this build, so installation,
  sign-in, downloads, gameplay, controls and the update install flow are unverified.

## Build

Windows: Java 21, Gradle wrapper 8.14.5, Android SDK 36 / build tools 35, NDK 29. Use a temporary
directory without `\u` in its path, for the AIDL generator.

```powershell
$env:ANDROID_HOME = 'D:\Android\Sdk'
$env:ANDROID_SDK_ROOT = 'D:\Android\Sdk'
$env:GRADLE_USER_HOME = 'D:\XP Client\.gradle-home'
$env:TEMP = 'D:\xpclient\tmp'; $env:TMP = 'D:\xpclient\tmp'
$env:JAVA_TOOL_OPTIONS = '-Djava.io.tmpdir=D:\xpclient\tmp'
cd 'D:\XP Client\XPClient-Source'
.\gradlew.bat --no-daemon --console=plain :app_mojo:assembleFullDebug `
  -PXP_VERSION_CODE=172007 -PXP_RELEASE_CHANNEL=alpha
```

Configuration values (update endpoint, Discord invite, release channel, version code) are
build-time inputs, all optional. See [`.env.example`](.env.example) and
[`documentation/XP_RELEASE_CONFIG.md`](documentation/XP_RELEASE_CONFIG.md).

## Source and licensing

The complete modified source is in [`XPClient-Source/`](XPClient-Source/). It includes LGPL-3.0,
GPL-3.0 and AGPL-3.0 components, so the corresponding source and all notices must stay available
to anyone you give a build to. Read
[`documentation/SOURCE_INTEGRATION_REPORT.md`](documentation/SOURCE_INTEGRATION_REPORT.md) and
[`THIRD_PARTY_LICENSES/README.md`](THIRD_PARTY_LICENSES/README.md) before redistributing.

Minecraft is a Mojang/Microsoft product. XP Client is not affiliated with or endorsed by Mojang or
Microsoft, and downloads no game files from unofficial sources.

# XP Client

ARM64 Android Minecraft: Java Edition launcher preview. This build uses the supplied Copper 1.0.3 launcher source as its engine base and applies XP Client branding and logo.

## Download

**[Download XP-Client-debug.apk](https://github.com/PapiaGamerz/XPClient/releases/download/v0.1.0-alpha.3/XP-Client-debug.apk)** from the [GitHub Release](https://github.com/PapiaGamerz/XPClient/releases/tag/v0.1.0-alpha.3).

APK size: 58,191,451 bytes (about 55.5 MiB). Package: `com.xpclient.launcher.debug`. Target: ARM64 Android, minimum SDK 23. It includes 22 native ARM64 libraries and Java runtime component archives.

## Source and build

The full integrated source is in [`XPClient-Source`](XPClient-Source/), including the pinned launcher components and their license notices. The checked-in source is provided alongside the APK; GitHub also generates a source ZIP from this repository.

Windows build requirements: Java 21, Gradle wrapper 8.14.5, Android SDK 36/build tools 35, and NDK 29. Use a temporary directory without `\\u` in its path for the AIDL generator:

```powershell
$env:ANDROID_HOME = 'D:\Android\Sdk'
$env:ANDROID_SDK_ROOT = 'D:\Android\Sdk'
$env:GRADLE_USER_HOME = 'D:\xpclient\.gradle-home'
$env:TEMP = 'D:\xpclient\tmp'
$env:TMP = 'D:\xpclient\tmp'
$env:JAVA_TOOL_OPTIONS = '-Djava.io.tmpdir=D:\xpclient\tmp'
cd 'D:\XP Client\XPClient-Source'
.\gradlew.bat --no-daemon --console=plain :app_mojo:assembleFullDebug
```

## Preview status

This is an alpha debug build, not a final release. The launcher uses the Copper engine with a Zalith-inspired XP home layout and XP blue-violet styling; gameplay touch controls are blue and cyan. Discord Rich Presence is not implemented. No Android device was attached during build, so installation, account login, Minecraft download, and gameplay have not been device-tested. See [`CHANGELOG.md`](CHANGELOG.md) and [`documentation/SOURCE_INTEGRATION_REPORT.md`](documentation/SOURCE_INTEGRATION_REPORT.md) for the full changes and known limitations.

The source includes components under several upstream licenses, including GPL and AGPL. Keep the included license files and corresponding source available when redistributing; review the source integration report before using this build publicly.

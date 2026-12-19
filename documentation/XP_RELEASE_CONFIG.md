# XP Client — release and update configuration

XP KING BD owns every endpoint named here. None of them is hard-coded into the app: each is a
build-time value that is empty unless supplied, and the launcher says "not configured" rather
than guessing. See [`.env.example`](../.env.example) for the full list.

## 1. Build-time values

| Name | Used for | Empty means |
|---|---|---|
| `XP_UPDATE_MANIFEST_URL` | HTTPS URL of the release manifest | The launcher never checks for updates and the Check Update button explains why |
| `XP_BACKEND_URL` | Base URL of the XP backend | Nothing; it is informational |
| `XP_DISCORD_INVITE_URL` | Official XP Client Discord invite | The Discord button explains that the invite is not set and opens nothing |
| `XP_DISCORD_APPLICATION_ID` | Discord application id for Rich Presence | Rich Presence reports "no application id" |
| `XP_RELEASE_CHANNEL` | `alpha`, `beta` or `stable` | Defaults to `alpha` |
| `XP_VERSION_CODE` | Android version code of this build | Falls back to the build script's default |

Pass them as environment variables or as Gradle properties:

```powershell
.\gradlew.bat :app_mojo:assembleFullDebug `
  -PXP_VERSION_CODE=172007 `
  -PXP_RELEASE_CHANNEL=alpha `
  -PXP_UPDATE_MANIFEST_URL=https://example.invalid/xp/releases.json `
  -PXP_DISCORD_INVITE_URL=https://discord.gg/XXXXXXXX
```

## 2. The update manifest

A single JSON document served over HTTPS. It is either one release object or a `releases` array.
Only HTTPS is accepted; a plain HTTP URL is refused before any request is made.

```json
{
  "releases": [
    {
      "versionName": "0.2.0-alpha.4",
      "versionCode": 172007,
      "releaseTitle": "XP Client 0.2.0 alpha 4",
      "releaseNotes": "New XP home screen, GFX presets, automatic updates.",
      "minSdkVersion": 23,
      "supportedABIs": ["arm64-v8a"],
      "apkUrl": "https://example.invalid/xp/XP-Client-arm64.apk",
      "apkSize": 58191443,
      "sha256": "0000000000000000000000000000000000000000000000000000000000000000",
      "signingCertificateFingerprint": "0000000000000000000000000000000000000000000000000000000000000000",
      "releaseChannel": "alpha",
      "mandatoryUpdate": false,
      "publishedAt": "2026-12-19T00:00:00Z"
    }
  ]
}
```

A release is only offered to a device when **all** of these hold:

- `versionCode` is higher than the installed one;
- `sha256` is present and is 64 hex characters — a release without it is never installed;
- `apkUrl` is HTTPS;
- `minSdkVersion` is at most the device's API level;
- `supportedABIs` is empty or contains one of the device's ABIs;
- `releaseChannel` is empty or equals this build's `XP_RELEASE_CHANNEL`.

`signingCertificateFingerprint` is the lowercase hex SHA-256 of the signing certificate. It is
optional in the manifest, but when present the download must match it.

Get the two hashes from the built APK:

```powershell
# SHA-256 of the APK file
(Get-FileHash .\XP-Client-arm64.apk -Algorithm SHA256).Hash.ToLower()

# SHA-256 of the signing certificate (the launcher's About screen shows the same value)
& "$env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat" verify --print-certs .\XP-Client-arm64.apk
```

## 3. What the launcher does with it

1. Fetches the manifest over HTTPS (startup, with a configurable interval, or on demand).
2. Picks the newest entry that passes every rule above.
3. Downloads the APK, resuming a partial file with a `Range` request.
4. Verifies the SHA-256. A mismatch deletes the file and reports the failure.
5. Verifies the package name, the version code and the signing certificate against the running
   app. A different certificate is refused — it would break the upgrade.
6. Hands the verified APK to Android's `PackageInstaller`. **Android** shows the install
   confirmation; XP Client has no silent-install path and does not ask for one.
7. On success the staged file is deleted. Game data, worlds and launcher settings are untouched
   by the update: an Android package upgrade keeps the app's data directory.

The user can always refuse. "Later" suppresses that one version until a newer one appears.
A release marked `mandatoryUpdate` cannot be dismissed, only exited.

## 4. Signing

The application id is `com.xpclient.launcher` (`.debug` suffix on debug builds). **Do not change
it**: a different id is a different app to Android and existing installs would not upgrade.

Release signing uses the keystores referenced in `app_mojo/build.gradle` with passwords supplied
through `UPLOAD_KEYSTORE_PASSWORD` / `MOJOPUB_KEYSTORE_PASSWORD`. Keys and passwords belong in CI
secrets, never in the repository.

**If the production signing key is lost, stop.** Signing a release with a new key means existing
installs cannot upgrade — Android refuses an update signed by a different certificate. Nothing in
this project generates a replacement key automatically.

## 5. Google Play

For a Play release, Play handles the update itself and the in-app updater should stay off: build
with `XP_UPDATE_MANIFEST_URL` empty, and the launcher will not check. The in-app updater in this
build is for direct APK distribution. Play's own In-App Updates API is not integrated.

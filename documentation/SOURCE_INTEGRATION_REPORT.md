# XP Client source integration report

Audit date: 2026-12-17. The supplied ZIP archives remain unchanged. Each was safely extracted under `source-inspection` for audit. The Copper tag `1.0.3` was checked out separately with its four pinned submodules; the archive itself omits those submodule contents.

## Archive findings

| Archive | Contents | License and implication | Decision |
|---|---|---|---|
| `Copper-Android-1.0.3.zip` | 1,107 files: 428 Java, 23 Kotlin, native C/C++ and `.so` files, Android app `app_mojo`, Forge installer and JNI modules. It has Mojang metadata/install logic, instance/profile management, account flows, touch/gamepad input, renderers, native launch hooks and runtime handling. The ZIP lacks its four Git submodules; the exact `1.0.3` tag commit `33036e9803e4518a0b859f0a03a143ef350726b7` supplies the pinned modules. Wrapper requests Gradle 8.14.5; app requests AGP 8.11.1, compile SDK 36 and NDK 29. | Root project is LGPL-3.0; README identifies Pojav/Mojo LGPL, PGW GPL-3.0, Authlib-Injector AGPL-3.0, MobileGlues LGPL-2.1, SFPEW LGPL-3.0, GLFW/SDL zlib, MojoExec MIT, plus BSD, Apache and other components. Required notices are partly in `app_mojo/src/main/assets/licenses`. Shipping the selected GPL/AGPL components requires honoring those stronger copyleft/source obligations. Exclude the upstream privacy policy and publisher signing keystores from XP delivery. | Selected as the initial engine/build candidate because it has the closest source architecture and pinned submodules can be recovered. XP must use a GPL-compatible source distribution unless GPL/AGPL components are removed after a code/dependency trace. Original XP UI/branding work remains separate. |
| `ZalithLauncher-140302.zip` | Complete Android launcher source with its own UI, Pojav-derived engine, LWJGL helper, packaged JREs, renderers, controls, auth and loader code. | Root license is GPL-3.0. README describes Pojav-derived source and lists HMCL GPL-3.0 plus components with unknown/ambiguous licenses (including LWJGLX and Boardwalk). The supplied LICENSE is the standard GPL-3.0 text; distribution needs complete corresponding source and notices. | Its landscape home/navigation pattern is adapted in the XP app. Its independent engine and Android module are not bundled; combining both engines would duplicate the launcher backend and their APIs are not interchangeable. Copper remains the single runtime engine. |

The supplied archives identify themselves as different full Android launchers with different namespaces, app structures, dependency graphs, bundled binaries and licenses. The XP app combines Copper's Minecraft engine and profile/actions with a Zalith-inspired home structure and large landscape controls; it does not package two competing engines. The XP logo is the user-provided artwork used for the app identity.

## Current implementation

The integrated project is `XPClient-Source` (kept separate from the untouched archive extractions). It builds from the exact Copper 1.0.3 tag with its four pinned submodules. The app uses Copper's profile selection, auth, content manager, controls, and launch pipeline in a Zalith-inspired landscape layout: wide action cards at home, a separate profile/launch pane, and a wider detail pane for configuration screens. The build uses application ID `com.xpclient.launcher`, debug suffix `.debug`, ARM64-only native packaging, the supplied XP logo, and XP blue-violet theme defaults. It also applies local compatibility handling for optional frame-counter symbols missing from the pinned MojoExec submodule.

A complete `:app_mojo:assembleFullDebug` for alpha.3 succeeded on 2026-12-18. The resulting `XP-Client-debug.apk` is 58,191,443 bytes, contains 22 `arm64-v8a` native libraries plus bundled Java runtime components, and is signed with the standard debug key. The prior alpha.1 catalog scaffold was not a Minecraft launcher.

## Not implemented / not verified

Discord Rich Presence for application ID `1583121521432461458` is not integrated. No physical Android device was attached (`adb devices` returned no devices), so install, Microsoft authentication, Minecraft version download, game launch, touch/gamepad behavior, and gameplay remain unverified. Copper and selected components include GPL/AGPL licenses, so provide complete corresponding source/notices with public builds. The XP APK is debug-signed and is not a production artifact.

## Build environment

Java 21, Android SDK 36/build tools 35, and NDK 29 are installed under `D:\Java` and `D:\Android\Sdk`; Gradle caches are kept on D:. The Copper build initially exposed a Windows AIDL temporary-path issue, a missing copied SDL git pointer, and MojoExec/frame-counter API mismatches. The final native build and APK packaging succeeded after test-copy compatibility fixes. Gradle reported existing translated-string format warnings and deprecation warnings; these did not fail the build.

## XP original work (alpha.4, 2026-12-19)

Everything below was written for XP Client and is original to XP KING BD. It sits on top of the
Copper engine; none of it replaces or forks engine code.

| Area | Files |
|---|---|
| Build-time configuration | `app_mojo/src/main/java/git/artdeell/mojo/xp/XPConfig.java`, config block in `app_mojo/build.gradle` |
| Update system | `xp/update/UpdateManifest.java`, `xp/update/XPUpdater.java`, `xp/update/XPUpdateDialog.java`, `xp/update/UpdateInstallReceiver.java`, `res/layout/dialog_xp_update.xml` |
| Discord | `xp/discord/XPDiscord.java`, `xp/discord/XPRichPresence.java` |
| GFX engine | `xp/gfx/DeviceProfile.java`, `xp/gfx/GfxPreset.java`, `fragments/XPGfxFragment.java`, `res/layout/fragment_xp_gfx.xml` |
| Home and navigation | `res/layout-land/fragment_launcher.xml`, `res/layout/fragment_right_pane_home.xml`, `fragments/RightPaneHomeFragment.java`, navigation and status code in `fragments/MainMenuFragment.java` |
| About and settings | `fragments/XPAboutFragment.java`, `prefs/screens/LauncherPreferenceXPFragment.java`, `res/xml/pref_xp.xml`, `res/layout/fragment_xp_about.xml` |
| Design system | `res/drawable/xp_*.xml`, `res/values/styles_xp.xml`, `res/values/strings_xp.xml`, `res/drawable-nodpi/xp_brand_logo.png` |

Engine changes outside `xp/` are minimal and deliberate:

- `prefs/LauncherPreferences.findBestRAMAllocation` was made public so the GFX presets can cap the
  heap against the launcher's own safe default instead of inventing one.
- `LauncherActivity` gained the startup update check and the Rich Presence session hook.
- `MainMenuFragment` lost the tile-board wiring and gained the XP navigation rail and status strip.
  `HomeTilesController` and `HomeTileBoard` are left in the tree, unused, rather than deleted.
- `AndroidManifest.xml` gained `REQUEST_INSTALL_PACKAGES` and the install-status receiver.

### Honesty constraints applied

- **Rich Presence is not connected.** Android has no public local Discord RPC socket and Discord's
  Social SDK is not bundled. The code tracks real session state and reports `NO_TRANSPORT`; it
  never shows a connected state or publishes a fabricated activity.
- **No FPS is displayed.** The launcher cannot measure in-game frame rate from outside the game.
- **The Latest Release card reads Mojang's version manifest** that the launcher already fetches.
  When the manifest has not loaded, the card says so instead of showing a headline.
- **The status strip** only says "ready to play" when an account is signed in and an instance is
  selected; otherwise it names what is missing.
- **Every configured endpoint is build-time and empty by default.** No URL or application id is
  invented, and a feature without its value reports itself as not configured.
- **The updater refuses** a download whose SHA-256, package name, version code or signing
  certificate does not match, deletes it, and always hands installation to Android's own installer.

### Still unverified

No Android device was attached (`adb devices` empty). Installation, Microsoft sign-in, version
download, gameplay, touch and gamepad input, the GFX presets' effect in-game, and the update
download/install flow have **not** been exercised on hardware. The build is debug-signed; no
production release key exists in this environment.

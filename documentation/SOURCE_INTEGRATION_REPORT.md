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

A complete `:app_mojo:assembleFullDebug` for alpha.3 succeeded on 2026-12-18. The resulting `XP-Client-debug.apk` is 58,191,451 bytes, contains 22 `arm64-v8a` native libraries plus bundled Java runtime components, and is signed with the standard debug key. The prior alpha.1 catalog scaffold was not a Minecraft launcher.

## Not implemented / not verified

Discord Rich Presence for application ID `1583121521432461458` is not integrated. No physical Android device was attached (`adb devices` returned no devices), so install, Microsoft authentication, Minecraft version download, game launch, touch/gamepad behavior, and gameplay remain unverified. Copper and selected components include GPL/AGPL licenses, so provide complete corresponding source/notices with public builds. The XP APK is debug-signed and is not a production artifact.

## Build environment

Java 21, Android SDK 36/build tools 35, and NDK 29 are installed under `D:\Java` and `D:\Android\Sdk`; Gradle caches are kept on D:. The Copper build initially exposed a Windows AIDL temporary-path issue, a missing copied SDL git pointer, and MojoExec/frame-counter API mismatches. The final native build and APK packaging succeeded after test-copy compatibility fixes. Gradle reported existing translated-string format warnings and deprecation warnings; these did not fail the build.

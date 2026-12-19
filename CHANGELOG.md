# Changelog

All notable XP Client preview changes are listed here.

## [0.2.0-alpha.4] - 2026-12-19

### Added

- **Original XP Client home screen.** The landscape main menu is rebuilt as an XP navigation rail (Home, Mods, Settings, Controls, GFX, Discord, About), a content pane holding the XP home screen, and a launch column with the game version card and a large Launch Game button, over a status strip. All controls are rectangular boxed gaming controls with large labels; the round tile board was removed.
- **XP home content.** An XP hero banner with the supplied logo, a Latest Release card fed by Mojang's version manifest as the launcher fetches it, and eight boxed quick-feature controls (control layouts, video settings, mods, check update, manage content, game folder, install JAR, share logs).
- **Automatic APK update system.** Manifest check on startup at a configurable interval and on demand, resumable HTTPS download with live progress and speed, SHA-256 verification, package-name, version-code and signing-certificate checks, then staging through Android's `PackageInstaller`. A download that fails any check is deleted and reported. There is no silent-install path.
- **XP GFX engine.** Device profile (model, Android, ABI, cores, RAM, GPU, OpenGL ES, Vulkan, display, storage) and four presets. Power Saver / Balanced / Performance write real launcher settings (resolution scale, JVM heap capped against device RAM, vsync, sustained performance, core affinity) and real game settings into the selected instance's `options.txt` (render and simulation distance, fps limit, graphics mode, smooth lighting, clouds, entity shadows, mipmap, particles). Custom writes nothing.
- **Discord integration.** A configurable official invite that opens in the Discord app when installed, Rich Presence privacy switches, and a live status row. Real session state (version, start time) is tracked at launch.
- **XP Client settings screen** for update and Discord preferences, and an **About XP Client** screen showing the version, build, package, channel, signing SHA-256, device details and the configured endpoints.
- `.env.example` and `documentation/XP_RELEASE_CONFIG.md` covering every build-time value and the update manifest format; `THIRD_PARTY_LICENSES/` with the upstream notices and obligations.

### Changed

- `XP_BACKEND_URL`, `XP_UPDATE_MANIFEST_URL`, `XP_DISCORD_INVITE_URL`, `XP_DISCORD_APPLICATION_ID`, `XP_RELEASE_CHANNEL` and `XP_VERSION_CODE` are build-time values instead of constants. Each is empty by default and the launcher reports the feature as not configured rather than using a stand-in.
- Added the `REQUEST_INSTALL_PACKAGES` permission and the install-status receiver.

### Known limitations

- **Discord Rich Presence does not connect.** Android has no public local Discord RPC socket, and Discord's Social SDK is not bundled in this build. The session state, the privacy switches and the activity preview are real; nothing is published to Discord, and the launcher says so instead of showing a connected state.
- The launcher cannot read the game's frame rate from outside the game, so no FPS figure is shown or promised.
- Singleplayer/multiplayer is not detected and is reported as singleplayer until the game says otherwise.
- Google Play's In-App Updates API is not integrated; the in-app updater is for direct APK distribution.
- Still debug-signed. No production release key is available in this environment.
- **No Android device was attached for this build.** Installation, Microsoft sign-in, version download, gameplay, touch and gamepad input, the update install flow and the GFX presets have not been exercised on hardware.

## [0.1.0-alpha.3] - 2026-12-18

### Changed

- Merged a Zalith-style landscape home layout into the Copper-based XP launcher: a wide action list on the left and a selected-profile card, version selector, profile editor, and large Play button on the right.
- Home actions now include About XP Client, control layouts, content browsing and management, game folder, JAR installer, and log sharing. These actions continue to use Copper's launcher engine and profile system.
- Detail and configuration screens expand automatically to use most of the screen width.
- Added XP branding in the launcher header and profile card, enlarged home action labels, and set the default interface palette to XP blue-violet.
- Kept the round blue-cyan gameplay controls from alpha.2 and the supplied XP app icon.

### Notes

- Zalith's launcher engine was not substituted for Copper's. The app keeps one Minecraft launcher backend and uses its current features with a Zalith-inspired home/navigation layout.
- Discord Rich Presence is not integrated. Physical Android gameplay has not been tested.

## [0.1.0-alpha.2] - 2026-12-18

### Changed

- Replaced the Copper capsule launcher menu buttons with XP blue rounded rectangles and slightly larger labels.
- Restyled default gameplay touch controls in blue and cyan, with larger targets, circular action buttons, pill-shaped utility buttons, and more readable labels.
- Restyled the circular virtual joystick in blue and cyan. Existing personalized touch layouts keep their custom button styling; untouched stock controls are migrated on load.
- Kept the supplied XP Client logo as the app icon.

### Notes

- This is still an alpha debug build; gameplay and controls have not been tested on a physical Android device.
- Discord Rich Presence is not integrated in this build.

## [0.1.0-alpha.1] - 2026-12-17

### Added

- First installable XP Client Android debug APK, built from the supplied Copper Launcher 1.0.3 source and its pinned native modules.
- New XP Client name, application ID (`com.xpclient.launcher`), and supplied XP logo for launcher icon assets.
- ARM64-only native packaging for the Android target.
- Full source tree in `XPClient-Source`, including launcher code, JNI/native source, bundled components, and upstream license notices.
- Source integration report covering Copper and Zalith archive contents, dependency selection, licenses, and build decisions.
- Windows build setup notes, including the temporary-path workaround for AIDL.

### Native/build compatibility

- Added optional runtime lookup for frame-counter APIs absent from the pinned MojoExec submodule so the launcher native libraries link successfully.
- Rebuilt the actual Android launcher APK with Gradle 8.14.5, Android SDK 36, and NDK 29.
- APK is 61,334,680 bytes and contains 22 ARM64 native libraries plus Java runtime component archives.

### Known limitations

- The interface remains Copper-derived with XP branding. The original XP home dashboard and custom touch-control design are not implemented.
- Discord Rich Presence for application `1583121521432461458` is not integrated.
- No Android device was connected during this build. Installation, Microsoft authentication, game-version download, and gameplay are unverified.
- This is debug-signed and intended as an alpha preview; there is no release signing key or production build.
- The launcher and bundled components have multiple upstream licenses, including GPL and AGPL. The corresponding source and notices are included; review `documentation/SOURCE_INTEGRATION_REPORT.md` before redistribution.

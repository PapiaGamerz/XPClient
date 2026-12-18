# Changelog

All notable XP Client preview changes are listed here.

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

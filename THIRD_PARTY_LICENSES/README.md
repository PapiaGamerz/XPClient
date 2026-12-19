# Third-party licenses — XP Client

XP Client (XP KING BD) is an Android Minecraft: Java Edition launcher built on open-source
launcher technology. The XP Client name, logo, interface design and the `git.artdeell.mojo.xp`
code are original to XP KING BD. **The launcher engine, Java runtime handling, native graphics
layer and input stack are not** — they come from the upstream projects listed below and remain
under their own licenses.

This directory holds the license texts that must travel with any redistribution of XP Client.
The full audit is in [`../documentation/SOURCE_INTEGRATION_REPORT.md`](../documentation/SOURCE_INTEGRATION_REPORT.md).

## Components

| Component | Role in XP Client | License |
|---|---|---|
| Copper / Mojo Launcher (PojavLauncher derivative) | The launcher engine: Minecraft version handling, instances, accounts, Java runtime, launch pipeline, controls, settings | LGPL-3.0 — `LICENSE-copper-mojo-launcher-LGPL-3.0` |
| MojoExec | Native execution helper | MIT — `LICENSE-mojoexec`, `LICENSE-mojoexec-module` |
| GLFW | Windowing/input bindings | zlib — `LICENSE-glfw` |
| SDL | Platform abstraction | zlib — `LICENSE-sdl` |
| GL4ES | OpenGL over OpenGL ES | `LICENSE-gl4es` |
| Mesa (incl. c11threads) | Graphics drivers / Zink path | MIT-style — `LICENSE-mesa`, `LICENSE-mesa-c11threads` |
| ByteHook | Native hooking | `LICENSE-bytehook` |
| PFFFT | Audio FFT | `LICENSE-pffft` |

Further components are pulled in at build time (AndroidX, Google Material, Gson, Apache Commons
Codec, htmlcleaner, androidsvg, xz, OpenAL Soft, MobileGlues, ANGLE, shaderc, SPIRV-Cross and
others). Their licenses ship inside the artifacts Gradle resolves; the dependency list is in
`XPClient-Source/app_mojo/build.gradle`.

## Obligations

- Keep every notice in this directory with any redistributed build.
- LGPL-3.0 and GPL/AGPL components require the **complete corresponding source** to be available
  to recipients. The full modified source tree is in `XPClient-Source/`.
- Do not remove or alter upstream copyright notices.
- Do not present upstream code as written by XP KING BD.
- Minecraft is a Mojang/Microsoft product. XP Client is not affiliated with or endorsed by Mojang
  or Microsoft, downloads no game files from unofficial sources, and uses the official Microsoft
  authentication flow.

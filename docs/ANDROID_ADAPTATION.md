# Android adaptation architecture

## Source roles

| Area | Source | Android implementation |
|---|---|---|
| JVM startup and JNI | MojoLauncher | Reuse the existing Android launch pipeline |
| OpenGL/Vulkan, SDL/GLFW | MojoLauncher | Keep the native Android graphics stack |
| Touch, keyboard and gamepad input | MojoLauncher | Keep Android input handling and expose Prism settings |
| Instances and profile metadata | Prism Launcher | Parse Prism-compatible instance folders and component metadata |
| Version and component resolution | Prism Launcher | Resolve Prism components into Mojang-compatible launch metadata |
| Mod/resource providers | Prism Launcher + MojoLauncher | Preserve provider behavior and extend missing providers |
| Android UI | New Prism Android layer | Native Android Views/Fragments; no desktop Qt UI port |

## Critical compatibility boundary

Prism instances use an on-disk structure centered on:

- `instance.cfg` for instance settings;
- `mmc-pack.json` for the ordered component list;
- `patches/<component-uid>.json` for version/component metadata;
- an instance-local `minecraft/` or `.minecraft/` game directory.

MojoLauncher uses `mojo_instance.json` for its own instance metadata and maintains shared version, library and asset caches. The Android adapter must preserve Prism's instance folder and game directory while resolving its ordered components into launch metadata that Mojo's downloader and GameRunner can consume.

A screen-only rebrand is insufficient. The adapter must correctly handle inheritance, disabled components, library rules, native classifiers, JVM/game arguments, Java major-version requirements and per-instance paths.

## Implemented

The first reader in `android-adapter` currently:

- reads Prism's sectioned and legacy INI settings, including escaped hash comments;
- validates component format version 1 in `mmc-pack.json`;
- preserves component order and disabled/dependency-only flags;
- reads component patch JSON when present;
- rejects duplicate IDs, malformed fields and path traversal;
- follows Prism's game-directory selection rule for `minecraft/` and `.minecraft/`.

It does not yet resolve component inheritance or launch Minecraft.

## Implementation sequence

1. Pin the Android donor and verify the Android build in GitHub Actions.
2. Parse Prism instance metadata. **Initial parser implemented and self-tested.**
3. Resolve Prism component inheritance and merge the result into the Mojang metadata expected by Mojo's downloader.
4. Connect the resolved classpath and per-instance game directory to the Android game launch path.
5. Add Prism instance management and settings UI.
6. Extend mod/resource management to cover Prism providers and workflows.
7. Test vanilla, Fabric, Forge/NeoForge, Quilt, imported packs and isolated instance data on Ramus.

## Security and release constraints

- Do not copy the donor's release keystores into this repository.
- Do not commit the separately supplied Prism signing key; use encrypted GitHub Actions secrets for release signing.
- Remove authorization-code and token logging from the Android authentication path before shipping.
- Do not embed private CurseForge/API credentials in the APK.
- Keep all third-party license notices and include the corresponding source/license information in distributions.

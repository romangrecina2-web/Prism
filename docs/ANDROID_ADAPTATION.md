# Android adaptation architecture

## Roles of the source projects

| Layer | Source | Responsibility |
|---|---|---|
| Android runtime and app bootstrap | MojoLauncher | JVM startup, JNI, Java runtimes, native graphics, SDL/GLFW, input, game activity and game runner |
| Android platform core | Prism Android | Prism application bootstrap, device capability detection and storage layout |
| Instance metadata | Prism Launcher | Parse `instance.cfg`, `mmc-pack.json` and component patch data |
| Instance management | Prism Android | Scan, validate and create Prism instance metadata in Android app storage |
| Android UI shell | Prism Android | Launcher shell, account selector, bottom navigation and native section pages |
| Android home screen | Prism Android | Native instance list, status cards and vanilla profile creation |
| Account provider picker | Prism Android | Provider selection UI; delegates secure sign-in to Mojo's auth implementation |
| Prism launch integration | Prism Android (next stage) | Resolve Prism components and translate them into the launch metadata expected by Mojo |

## Runtime bootstrap

`PrismApplication` subclasses Mojo's `MojoApplication`. It calls the donor's `onCreate()` first, preserving the donor initialization of launcher preferences, storage paths, runtime assets and process configuration. Only then does it initialize `PrismCore`.

`PrismCore` is process-local and idempotent. It reads the storage roots already initialized by Mojo instead of inventing a second root. This matters because the Android runtime's game runner, downloader, Java runtime manager and instance manager all consume those existing paths.

## Storage layout

The core validates and exposes these directories:

- `instances/` and `shared_dir/` under the donor's initialized game root;
- `.minecraft/versions/`, `.minecraft/libraries/`, `.minecraft/assets/` and `.minecraft/crash-reports/`;
- `logs/` and `tmp/` under the game root;
- `runtimes/` under the donor's private application data directory;
- Android's app cache directory.

Directory creation fails with an explicit `IOException` if a path is blocked by a file or is not writable. Child-path resolution canonicalizes paths and rejects traversal outside the intended parent.

Mojo itself selects app-scoped external storage on Android 10+ and the legacy `games/PrismLauncher` root on Android 9. Prism deliberately consumes that resolved root so all existing donor components remain consistent.

## Device capabilities

`PrismRuntimeCapabilities` records the Android API level, supported ABIs, current process bitness, maximum Java heap, total physical memory and Android memory class. This is device information only; native library and JVM selection will be implemented in the launch integration stage.

## Current implementation

- MojoLauncher is pinned as a Git submodule and retained as the technical runtime donor.
- Prism has its own application ID (`org.prism.launcher`) and build-time app name. The debug APK is signed with the donor's debug build configuration; no release signing key is used.
- `PrismApplication`, `PrismCore`, `PrismStorageLayout` and `PrismRuntimeCapabilities` establish the Android core.
- `PrismInstanceReader` reads Prism instance metadata and component patches.
- `PrismInstanceRepository` scans instances, returns validation warnings for broken folders, and creates vanilla instance metadata using safe directory names and atomic file writes.
- Prism owns the full launcher shell and uses independent `PrismUiFragment` screens for Instances, Mods, Accounts, Settings and provider selection. These screens do not inherit the donor's home-menu fragment.
- `PrismNavigation` replaces the main content without accumulating tab back-stack entries. Account sign-in still delegates to Mojo's established Microsoft, local and Ely.by authentication implementation.
- The donor `LauncherActivity` remains the lifecycle host for task tracking, notifications, storage and game-runtime services; its root layout and navigation routing are patched to Prism at build time.
- The CI preparation copies Prism's Android resources, switches the launcher activity to Prism's portrait/landscape shell and patches the donor's navigation callbacks only in the temporary Mojo build workspace.
- GitHub Actions runs JVM-only tests, prepares the pinned donor in the temporary build workspace, and builds a debug APK.

Newly created instances currently contain metadata only. Minecraft libraries/assets are not downloaded yet, and these profiles cannot be launched until component resolution and the Mojo launch adapter are implemented. The account selector remains backed by Mojo's account persistence and authentication code, but is now presented inside Prism's own header. The Mods page and settings page currently show their supported status and device/storage information; full mod management, editable launcher settings and game launch integration remain future work.

## Not implemented yet

- Prism component inheritance and patch merging;
- conversion of a Prism instance to a complete Mojang version document;
- passing the resolved classpath, arguments, Java requirements and exact per-instance game directory to Mojo's game runner;
- instance import, copy, rename and delete workflows;
- Prism-specific account, mod/provider and settings screens.

## Licensing and release safety

Prism Launcher is GPL-3.0-only, MojoLauncher is LGPLv3, and third-party dependencies retain their own licenses. Preserve notices and provide the corresponding source as required. The current CI job is debug-only and removes donor release keystores and optional API-key files from its temporary workspace. Never commit signing keys, passwords or private API credentials.

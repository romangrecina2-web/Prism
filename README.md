# Prism Android

**Status: Android core in development.** This repository contains the Android adaptation of Prism Launcher. It is not yet a feature-complete launcher or release APK.

## Foundation

- MojoLauncher is pinned as the Android runtime donor. Its existing Android application bootstrap, JVM startup, JNI, native graphics stack, SDL/GLFW, input handling, Java runtime support and game runner are retained as the technical foundation.
- Prism's Android layer initializes after the donor's `MojoApplication`, so the runtime has already initialized its storage and platform constants.
- The Android package identity and launcher labels are changed to Prism at build time. The donor submodule itself remains pinned and unmodified in Git.
- Prism core provides a validated storage layout and device capability detection: Android API level, supported ABIs, process bitness and memory limits.
- The existing Prism metadata reader remains separate from the Android runtime. It is not connected to game launching yet.

## Current scope

The current debug build is a foundation build: it uses Mojo's existing runtime and launch infrastructure under Prism's application identity. Donor UI and launch flows are intentionally retained temporarily so the runtime can be integrated before Prism-specific screens and features are developed.

Not yet implemented: Prism component inheritance and patch resolution, conversion to Mojang launch metadata, connection of Prism instances to the game runner, Prism-specific instance management, authentication UI, mod/provider management and launcher screens.

## Build and security

GitHub Actions builds only a debug APK. It does not use the supplied Prism release keystore or donor release keystores. Never commit signing keystores, passwords, OAuth tokens or private API credentials. The build preparation removes donor release keystores and the optional CurseForge key file from the temporary CI workspace.

## Licensing

Prism Launcher source is GPL-3.0-only. MojoLauncher is LGPLv3. Third-party components retain their own licenses and notices. Distributions must include applicable license texts, notices and corresponding source availability.

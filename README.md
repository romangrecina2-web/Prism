# Prism Android

**Status: Android adaptation in active development.** This repository contains the Android adaptation of Prism Launcher. It is not yet a feature-complete launcher or release APK.

## Foundation

- MojoLauncher is pinned as the Android runtime donor. Its Android application bootstrap, JVM startup, JNI, native graphics stack, SDL/GLFW, input handling, Java runtime support and game runner remain the technical foundation.
- Prism initializes after Mojo's application bootstrap and uses the storage paths already selected by the donor.
- The Android package identity and launcher labels are changed to Prism at build time. The donor submodule itself remains pinned and unmodified in Git.
- Prism core provides a validated storage layout and device capability detection.
- Prism owns the Android launcher shell, account selector, bottom navigation, instance, mod, account, settings and provider-selection screens. Mojo remains the technical provider for account authentication, Android system services, Java runtimes and game execution.

## Current functionality

- Scan the Prism `instances/` directory and show valid profiles.
- Report malformed instance folders instead of silently hiding them.
- Create vanilla instance metadata with validated names and Minecraft version identifiers.
- Store profile metadata using safe directory names and atomic file writes.
- Display the Prism shell and primary screens in English, Russian and Ukrainian.
- Navigate between Instances, Mods, Accounts and Settings without returning to the donor launcher menu.
- Use a Prism-styled authentication-provider picker while retaining the runtime's established sign-in flows.

New profiles currently contain metadata only. Minecraft libraries and assets are not downloaded, and these profiles cannot be launched yet.

## Next implementation stages

- Prism component inheritance and patch resolution;
- conversion of resolved components into complete Mojang launch metadata;
- connection of Prism instances to Mojo's game runner;
- instance import, copy, rename and delete workflows;
- Instance-aware mod installation and management.
- Editable Prism-specific settings and deeper runtime configuration.
- Complete Prism instance resolution and launch integration.

## Build and security

GitHub Actions builds only a debug APK and runs JVM self-tests. It does not use the supplied Prism release keystore or donor release keystores. Never commit signing keystores, passwords, OAuth tokens or private API credentials. Build preparation removes donor release keystores and the optional CurseForge key file from the temporary CI workspace.

## Licensing

Prism Launcher source is GPL-3.0-only. MojoLauncher is LGPLv3. Third-party components retain their own licenses and notices. Distributions must include applicable license texts, notices and corresponding source availability.

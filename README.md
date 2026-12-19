# Prism Android

**Status: work in progress.** This repository is the Android adaptation project for Prism Launcher. It is not a finished APK or a release.

## Architecture

- Prism Launcher is the source of launcher features and instance/profile behavior.
- MojoLauncher is included as a pinned Android runtime donor for JVM startup, native graphics, renderers, input and Android-specific storage.
- The Android implementation translates Prism instance metadata into the launch data required by the Android runtime.

The MojoLauncher source is pinned as a Git submodule under `vendor/MojoLauncher`. It is kept separate from this repository's own changes; no changes are pushed to MojoLauncher upstream.

## Current implementation

- The donor baseline build is configured in GitHub Actions.
- A first Prism metadata reader now parses `instance.cfg`, `mmc-pack.json` and component patch JSON.
- The reader validates component identifiers, rejects duplicates and path traversal, preserves component order and exposes the Prism game directory.
- The parser is not connected to the game launch pipeline yet. The APK must not be treated as a Prism release.

## Security

- Never commit signing keystores, passwords, OAuth tokens or API secrets.
- Release signing must use GitHub Actions secrets.
- Authentication logs must never contain access tokens, refresh tokens or authorization codes.
- API credentials embedded in an APK are extractable; privileged API access must use a server-side proxy or a deliberately public client credential.

## Licensing

Prism Launcher source is GPL-3.0-only. MojoLauncher is LGPLv3. Third-party components retain their own licenses and notices. The final distribution must include the applicable license texts and attribution.

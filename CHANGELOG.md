# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-11

The first release.

### Added

- Skins and capes of all generations of the old clients (classic, beta, release) are served from a configurable service.
- Modern 64x64 and slim skins are converted to the 64x32 format.
- Online mode: the legacy `joinserver` and `checkserver` requests of clients and servers are passed on to a working session service.
- Presets `services=mojang` (default) and `services=elyby`.
- Options to override presets URLs to any custom Minecraft services.
- Three ways to look up textures: `uuids` + `profiles` (Mojang API), `textures` (a textures object by username) and `skins` + `capes` (direct image URLs).
- Options `minecraftVersion`, sent as the `minecraft_version` query parameter, and `launcher`, added to the User-Agent.
- Non-Latin usernames in the join request of the versions before 1.3, which don't encode it.
- The ISRG root certificates (Let's Encrypt) for the agent's own requests on old Java 8 builds.

[1.0.0]: https://github.com/olivierlacan/keep-a-changelog/releases/tag/0.1.0

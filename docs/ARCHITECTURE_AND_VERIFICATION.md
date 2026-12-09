# OmniWarfront - Architecture, Provenance, and Verification

## Development Provenance

Consolidates four open-world PvP and objective systems designed for our OmniSMP server since April-July 2026 (`OmniAura` April 15, `OmniWard`, `OmniEcho`, `OmniBossContribution`) into one Paper/Folia plugin.

## Module Architecture

Independent toggleable modules under `com.salyvn.omniwarfront.*`: `ward` (capturable territorial control wards), `echo` (timed corpse recovery crystals with rival grace periods), `aura` (PvP rank particle tiers), `boss` (damage contribution leaderboards), and `store`.

## Concurrency, Folia Safety, and Persistence

Folia-supported (`folia-supported: true`), bounded capture progress clamping `[0.0, 1.0]`, chunk-safe entity cleanup preventing orphaned markers, and locked asynchronous persistence.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with JUnit 5 domain suites (`OmniWarfrontTest`, `WarfrontDomainEdgeTest`), `./gradlew test shadowJar`, strict bytecode audit (0 Folia/I/O errors), and full 06:06 live Paper 1.21.4 multiplayer walkthrough.

- Public Source Repository: https://github.com/Omnisamp/OmniWarfront
- 3D Blender Icon Asset: https://github.com/Omnisamp/OmniWarfront/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/omniwarfront_showcase.mp4?v=4

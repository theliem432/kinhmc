# KingBuilder v0.4 — Clean-room Smart AutoBuild

Minecraft 1.21.11 client-side Fabric project. This tree is the single source-of-truth build tree.

## Current implementation
- Reads the selected Litematica placement.
- Reads per-region rotation/mirror transforms and applies the matching block-state transform.
- Plans build order from lower Y to higher Y.
- Bounded 3-D A* with collision and support/void checks.
- Vanilla-key movement driver (forward/back/left/right/jump/sprint) with no raw movement packets.
- Target block hotbar selection from the player's inventory.
- Rotation/aim before interaction.
- Wrong-block breaking, placement and verification retry loop.
- Temporary-block tracking and cleanup only for blocks recorded by this builder.
- Leaf obstacles can be cleared when they block a build target or stand position.
- No water/lava-specific logic.
- Right Shift opens/closes the KingBuilder GUI.
- GUI exposes Start/Pause, Stop + cleanup and live state counters.

## Clean-room constraints
No Discord/webhook, telemetry, HTTP server, raw sockets, Runtime.exec, ProcessBuilder, session/access-token reading, string-decryption routine, or third-party network service code is present in the KingBuilder source.

## Important
The build tree has been improved, but this environment currently has Java 21 and no Gradle executable or Gradle cache. Therefore a production `.jar` cannot honestly be claimed as built here. The source must be built in an environment with Gradle/Loom and then tested in the actual Minecraft 1.21.11 client.

## Build
    ./gradlew clean build

The resulting production jar is expected under `build/libs/`.

## v0.4 additions
- Safer bounded A* with step-up/step-down support and wider search bounds.
- Automatic temporary support blocks below unsupported targets, with exact builder-owned tracking and cleanup.
- Leaf clearing around blocked build targets.
- Deterministic bottom-up build order.
- Inventory scanning across the full 36-slot player inventory without directly mutating inventory contents.
- Better placement aiming and retry handling.
- No water/lava logic, no Discord/webhooks, no HTTP server, no telemetry, no raw sockets, no session/token access.

## Limitation
Items found only in the main inventory are detected but are not silently moved into the hotbar by client-side inventory mutation. This avoids inventory desync/duplication-prone behavior. Put required blocks in the hotbar before starting.

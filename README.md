# Sable Replay Compat

Compatibility for the **Sable** physics engine with **ReplayMod** (`reforgedplaymod`) on NeoForge 1.21.1.
Makes moving Sable SubLevel contraptions correctly **recordable** and **replayable** in replays.

## What it fixes

- **Movement recording.** Sable broadcasts SubLevel pose snapshots bypassing the regular Minecraft
  connection (in singleplayer via a direct call into the client, in multiplayer over a separate UDP
  channel), so ReplayMod does not record them and contraptions "freeze" in the replay at the position
  they held when recording started. While recording is active, the mod routes the snapshots over the
  regular channel — they end up in the replay, and on playback the contraptions move again.
- **Quick Mode.** ReplayMod's quick mode rebuilds the world without NeoForge's modded network
  handshake, which leaves the client stuck forever on the "Reconfiguring" screen. During a replay the
  mod waves the connection through the NeoForge network checks as a vanilla connection, and the world
  loads.

Useful for Sable-based mods — for example **Create: Aeronautics** (flying contraptions) — to record
cinematic replays with moving ships and machines.

> ⚠️ **Only new replays work.** The movement fix happens at *recording* time — moving SubLevel
> snapshots are captured into the `.mcpr` only while this mod is installed and active. Replays
> recorded **without** the mod contain no movement data and **cannot be fixed retroactively**;
> their contraptions stay frozen on playback. To see the fix, record a fresh replay with the mod
> installed.

## How it works

| Class | Role |
|---|---|
| `SableReplayCompat` | `@Mod` entry point (mod id + logger only). |
| `ReplayModCompat` | Uses reflection to detect whether ReplayMod is currently recording / replaying. |
| `mixin/SableUDPSnapshotRecordingMixin` | During recording, forces `SableUDPServer.isConnectedTo()` → `false` so snapshots go over the recordable channel. |
| `mixin/NetworkRegistryReplayFixMixin` | During a replay, waves the connection through the `NetworkRegistry.initializeOtherConnection` checks (negotiation / feature-flags / extensible-enums). |

ReplayMod (`reforgedplaymod`) is used **only via reflection** — there is no compile-time dependency on it,
and when it is absent the mod simply stays idle.

## Dependencies

- **NeoForge** 21.1.x (1.21.1) — required.
- **Sable** — required (mixin target + the core purpose of the mod).
- **ReplayMod** (`reforgedplaymod`) — optional (features are inactive without it).

## Building

```bash
./gradlew build
```

The JAR is produced in `build/libs/`. Sable is taken from `./libs/` for compilation (see `libs/README.txt`);
at runtime Sable is provided by the modpack and is not bundled into the jar.

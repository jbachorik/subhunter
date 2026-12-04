---
id: find-world-geometry
title: World geometry, spawn and environment
kind: finding
tags: [world, terrain, spawn, currents]
applies_to: [src/main/java/**]
source: winning-strategy/find-world-geometry
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# World geometry, spawn and environment

Proven from source (`MatchConfig.withDefaults`, `WorldGenerator`, `VehicleConfig`).

- Battle area: circular, radius 7000 m (14 km diameter); terrain extends 1500 m beyond it.
- Sea floor: bilinear heightmap, −30 m (shallow) to −1000 m (deep), 10 m cells. Islands possible
  (floor ≥ 0 blocks movement AND blocks sonar at +30 dB/cell).
- Rated depth −400 m (stress damage ramps below), crush −700 m (instant death). Useful operating
  band is roughly −100..−400 m.
- Thermal layers: 0–2 per seed; a main layer roughly −60..−110 m (typical) or two layers
  (shallow seasonal + permanent). Crossing costs 5–12 dB loss.
- Currents: 3–5 depth bands, each with a random direction/speed current (CurrentField). Ground
  velocity vs water velocity differ; drift exists and is band-dependent (deeper bands differ).
- Spawns: two subs, floor ≥ 150 m clearance, floor ≤ −200 m, depth ≤ −200 m, safe heading check;
  even games swap slots. Initial visibility of each other: unknown (not yet proven) — spawn
  separation not yet measured (open q-world-spawn-distance).
- Self knowledge is exact: SubmarineState = pose, velocity, hp, torpedoesRemaining. Environment
  snapshot = full terrain map + thermal layers + current field. **Perfect world knowledge,
  perfect self-knowledge; only the adversary is uncertain** (via sonar contacts).

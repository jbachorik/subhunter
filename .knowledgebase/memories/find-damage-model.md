---
id: find-damage-model
title: Damage, HP and proximity-fuse model
kind: finding
tags: [damage, torpedo, fuse, hp]
applies_to: [src/main/java/**]
source: winning-strategy/find-damage-model
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Damage, HP and proximity-fuse model

Proven from source (`SimulationLoop.handleDetonation` + `checkProximityFuse`, `MatchConfig.withDefaults`).

- HP starts at 1000. No regeneration. hp≤0 → wreck (WreckDynamics) and passive silence (active
  echo persists).
- Explosion damage: `damage = max(1, 1200 · (1 − hullDist/blastRadius)²)` with `blastRadius = 50`
  m, hullDist measured from the hull ELLIPSOID surface to the blast point at the torpedo bow.
  Quadratic falloff ⇒
  - ≤ ~4.3 m from hull surface: ≥1000 damage → one-shot kill;
  - ~11–17 m: ~250–500 → 2–4 hits needed;
  - beyond ~35 m: ≤20 damage.
  **Direct hits are lethal; near-misses are nearly free.** (verified arithmetically against the
  falloff formula)
- Proximity fuse: detonates when hullDist < fuseRadius (launch-chosen, clamped 5–30 m) — after a
  2 s arming delay (100 ticks). Controller may also `detonate()` manually.
- Impulse: modest shove scaled by mass (2500 t ⇒ ~mm/s); no knock-out effect.
- Sub-vs-sub collision (ramming) exists with `collisionDamageFactor 5` — a separate damage source.
- Pressure hull: rated −400 m (stress damage begins, HullPressureModel 1%/s at stress), crush
  −700 m (instant death). `enforceCrushDepth` per tick.

Consequences (inferred): kill power = terminal guidance accuracy × fuse choice. A fuse of 30 m
fires blasts at ≥30 m ⇒ ≤ ~0.2·1200 damage — weak. A tight fuse (5 m) plus accurate homing ⇒
one-shot. Torpedo homing quality is the kill factor; evasion (turn + accel) plausibly defeats
most shots given 2 s arming + fuse distance.

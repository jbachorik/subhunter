---
id: find-torpedo-lifecycle
title: Torpedo lifecycle: global launch-request IDs, wall-clock fuel, armed fuel-dead hulks, 5-s time-based launcher clearance
kind: finding
tags: [torpedo, lifecycle, fuel, fuse, ids, attribution, drifting-mine, engine]
applies_to: [src/main/java/**]
source: winning-strategy/find-torpedo-lifecycle
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Torpedo lifecycle: global launch-request IDs, wall-clock fuel, armed fuel-dead hulks, 5-s time-based launcher clearance

Four engine facts, all source-verified (SimulationLoop.java, TorpedoEntity.java), all of
which caused or shaped a mis-diagnosis before being measured:
1. Torpedo IDs are GLOBAL and assigned at LAUNCH-REQUEST time (SimulationLoop L341-374:
   nextTorpedoId++ per pending launch, IDs start at 1000 to avoid sub-id collision) —
   attribution trap: "torp 1001 fused on sub 0" is usually the OPPONENT'S torpedo when we
   launched first. This trap cost three wasted filter generations (hemisphere, cone,
   locking pins) before a single-game trace exposed it.
2. Fuel burns at WALL-CLOCK seconds regardless of throttle (TorpedoEntity L274:
   consumeFuel(seconds) — pure time) — a loitering sentry lives NO longer than a sprinting
   one; loiter only stretches positional persistence, not life.
3. A fuel-dead torpedo stays ALIVE with its fuse ARMED (TorpedoEntity: cmdThrottle is
   forced 0 at fuel-out but alive stays true until kill()/detonate(); checkProximityFuse
   runs for every alive torp) — a fuel-out hulk is an ARMED DRIFTING MINE carried by the
   5+ m/s current into our own operating area. Counter-doctrine: EVERY own torpedo must
   command-detonate BEFORE fuel-out (EOL check, and it must be the FIRST statement of
   onTick — an early-return branch (e.g. the loiter) silently swallows any later check).
4. The engine's launcher launch-clearance is TIME-BASED, not distance (SimulationLoop
   checkProximityFuse L841-843: sub.id()==torp.ownerId() && tick - launchTick < 250 ->
   skip; 250 ticks = 5 s) — after 5 s the OWNER hull is a valid fuse target AT ANY RANGE.
   No controller-side filter can prevent an engine fuse on the owner; only separation
   (never sharing a corridor with own torps) and EOL detonation can.
[proven:source] SimulationLoop.java L341-374, L835-860; TorpedoEntity.java L69, L274,
L534, kill()/detonate().

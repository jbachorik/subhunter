---
id: find-tube-launch-clearance-race
title: Tube launch is a self-hit race: the fuse arms 1.4 s after muzzle-clear
kind: finding
tags: [torpedo, tube, fuse, arming, self-hit, engine, launch]
applies_to: [src/main/java/**]
source: winning-strategy/find-tube-launch-clearance-race
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Tube launch is a self-hit race: the fuse arms 1.4 s after muzzle-clear

Proven from source (TorpedoTubes + TorpedoEntity + SimulationLoop.checkProximityFuse):
1. The tube ride: DOOR_SECONDS=1.0 hold, then slide at EJECTION_SPEED=3.0 m/s relative until
   the tail clears (slide distance ~2*half+NOSE_GAP+CLEARANCE ~= 7.8 m) -> muzzle-clear
   ~3.6 s after the LAUNCH COMMAND. launchTick is stamped at the command.
2. The mechanical proximity fuse: in-tube torps are skipped; armed 250 ticks (5 s) after
   launchTick; the owner hull is skipped only for the SAME 250 ticks ("Preserve launch
   clearance while the torpedo moves away from its owner").
3. The race: at the first armed check (~5 s) the pin is ~4-8 m past OUR BOW TIP (the
   warhead-bow-to-hull-surface distance) — inside any fuse radius 5-30. Whether it
   self-detonates is decided by the RELATIVE separation rate: ejection (3) + the pin's
   acceleration + OUR post-launch DECELERATION (we slow; the pin does not).
4. Counter (mandatory for every launch, kill or pin): CUT THROTTLE to zero for the first
   ~10 s after launch — our deceleration adds ~5-10 m of separation by the armed check.
   Maintaining or increasing throttle (an ambush sprint!) loses the race — the wave-10
   "sentry-pin returns to detonate on the launcher" mystery is exactly this: the sprint
   kept the relative separation inside the fuse radius. Turning during the tube-ride is
   also forbidden (the exit vector follows the CURRENT bow — find-launch-hull-alignment).
[proven:source] TorpedoTubes constants (DOOR/EJECTION/CLEARANCE), TorpedoEntity armingTicks=100+
launchTick, checkProximityFuse owner-skip; [proven:experiment] the 8-25 s self-hit series
(v28-v35 logs) with the fix pending.

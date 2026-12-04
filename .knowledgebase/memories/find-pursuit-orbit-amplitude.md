---
id: find-pursuit-orbit-amplitude
title: Torpedo pure-pursuit at 20 m/s orbits its target at ~300-450 m amplitude
kind: finding
tags: [torpedo, pursuit, orbit, turn-radius, loiter, self-hit, terminal]
applies_to: [src/main/java/**]
source: winning-strategy/find-pursuit-orbit-amplitude
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Torpedo pure-pursuit at 20 m/s orbits its target at ~300-450 m amplitude

Proven by direct telemetry ([W8T] lines, single-game instrumented run, v46-gemini-diag.log):
a torpedo guided by pure pursuit of a FIXED point with saturated proportional rudder
(error/30 deg) and no terminal damping overshoots and oscillates around the point — the
turn radius at ~20 m/s (~160-350 m, drag-limited) sets the orbit amplitude; the point is
never reached, the loiter never engages, and the orbit BAND sweeps anything within
~300-450 m of the aim point — including our own hull when it drifts near the launch-rear
sentry point (the final "sentry returns to launcher" signature; the pin circled our launch
position from the very start).
Consequences:
1. SENTRY placement: the point must be >= 2 km from our hull's operating area (the EVADE
   lock is map-wide — distance is irrelevant); 2500 m rear placement adopted (v47).
2. LOITER trigger must engage BEFORE the overshoot (at <800 m, not <300 — the orbit never
   settles below 300-450 without it).
3. KILL torpedoes inherit the same terminal orbit: their sweep band around the TARGET is
   ~300-450 m — our hull must stay OUTSIDE the target-orbit band.
   [The orbit mechanism stands; an earlier boundary-consequence claim derived from
   it was withdrawn after torpedo-ID attribution was corrected — engine torpedo IDs
   are global at launch-request time, so "torp 1001" is usually the OPPONENT'S when
   we launched first.]
4. Terminal damping (proportional-navigation rate damping like the built-ins' CTC/GTC, or
   lead pursuit) is required for accurate kills — pure pursuit with saturated rudder is
   the spike's simplification, and it is what makes the terminal a wide orbit rather than
   a point strike.
[proven:experiment] direct torpedo telemetry; [proven:source] TorpedoPhysics drag model (speed-limited
turn radius) + the built-ins' own PN-damped guidance by contrast.

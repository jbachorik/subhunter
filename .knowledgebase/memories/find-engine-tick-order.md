---
id: find-engine-tick-order
title: Engine tick order: sonar computes before controllers; a ping request fires next tick
kind: finding
tags: [engine, tick-order, ping, fire-control, api]
applies_to: [src/main/java/**]
source: winning-strategy/find-engine-tick-order
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Engine tick order: sonar computes before controllers; a ping request fires next tick

Proven from source (SimulationLoop L215-243; SubmarineEntity L289/L1306; SonarModel.isPinging
L311) and confirmed by experiment (v3 spike: ping requested at tick T shows cooldown=1 at
T+250 after firing at ~T+249):
1. Per tick: (a) sonar computeContacts runs FIRST (pre-controller positions);
   (b) then submarine + torpedo controllers run; (c) then physics.
2. activeSonarPing() only sets pingRequested when cooldown <= 0; isPinging(listener) =
   pingRequested && cooldown <= 0 — so a ping requested during tick T FIRES in tick T+1's
   sonar pass, and the resulting activeSonarReturns()/passive flares are visible to the
   controller from tick T+1 onward, existing ONLY on that tick.
3. Same for torpedo pings ("model on the next tick's computeContacts()").
Consequences for controller design:
- Active returns are a 1-tick-per-ping event: fire control must REMEMBER the fix
  (bearing+range; the tracker's pingFixFactor keeps it meaningful ~60 s; measured kill used
  memory up to 36 s old) — gating on the live return alone never catches a firing band.
- A ping's own flare also reaches enemy listeners on T+1; counter-doctrines (Gemini
  counterPunch) trigger from that tick.
- Torpedo controllers get their own 1-s ping cycle the same way (50-tick cooldown).
[proven:source] SimulationLoop tick structure; [proven:experiment] cooldown=1 signature in
.evidence/spikes/wave8/diag-default-1g.log; the memory-gated kill in ev-wave8-default-kill.

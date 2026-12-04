---
id: find-gemini-evade-pulse
title: Gemini's EVADE is a ~30 s threat-range-gated pulse; each pulse crashes its TMA
kind: finding
tags: [gemini, evade, tma, pulse, threat-range, flare-silence, opponent]
applies_to: [src/main/java/**]
source: winning-strategy/find-gemini-evade-pulse
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Gemini's EVADE is a ~30 s threat-range-gated pulse; each pulse crashes its TMA

Proven by full per-second opponent-state tracing (status strings via a
SimulationListener harness):
1. A pin (any pinging own torpedo) triggers EVADE within 3-4 s of its launch at ANY
   placement — but EVADE lasts only ~30 s (the threat list decays; NOT map-wide
   persistence). A "perpetual EVADE pin" reading of this behavior is a misread of a pulse.
2. EVERY EVADE sprint crashes Gemini's TMA quality (Q92->Q50s) — the find-tma-denial
   wipe operating through ITS OWN maneuvers. The periodic pin IS a TMA-denial weapon:
   pulse 30 s, recovery ~60 s, required cadence <=90 s for near-continuous
   suppression; magazine 10 torps ~ 15 min of burst vs a 90-min match.
3. Gemini goes PASSIVE-SILENT during its TMA approach — its flares stop — so any
   doctrine that re-arms on its flares (re-pin gates, SE>70 filters) starves in the
   silence; the flare BEARING (any SE) is the only live anchor (SE-range is refuted:
   17-flare empirical fit exponent 0.003, per-pair sensor noise + occlusion swamp
   the 10*log10 spreading term).
4. Even with all fixes (clock-gated re-pins, any-SE bearings, 1500-m loiters), the
   pair still launches mid-burst: suppression REDUCES but never ZEROES the fire
   opportunities — the vs-Gemini posture is the DRAW-PLAY (ev-wave10-gemini-
   roundtrip2 #3n-#3o: the exchange is unbeaten three ways; the layer-cross dodge
   dies by arithmetic: 6-24 dB penalty vs ~136-160 dB terminal active SE at knife
   range).
[proven:experiment] state-trace series + matrices.

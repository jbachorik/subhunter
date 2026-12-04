---
id: find-sonar-model
title: Sonar detection model (passive/active) and its constants
kind: finding
tags: [sonar, detection, tma, thermocline, baffles]
applies_to: [src/main/java/**]
source: winning-strategy/find-sonar-model
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Sonar detection model (passive/active) and its constants

Proven from source (searobots-engine 0.1.4, `SonarModel`).

- Passive detection: `SE = SL − TL − NL`, detect iff `SE > 5 dB` (DETECTION_THRESHOLD_DB).
  `TL = 10·log10(d) + terrainOcclusion + thermocline`. `NL = max(55 dB ambient, ownSL − 35 selfNoiseOffset)`.
- Terrain occlusion: ridges +15 dB/cell (scaled by height excess), islands +30 dB/cell sampled
  along the path at half-cell steps → terrain blocks sonar like a wall.
- Thermocline: crossing a layer costs +5..12 dB (gradient-dependent); same-side gains a −2 dB
  waveguide bonus. Layers are 0–2 depending on seed (75% one layer, etc.).
- Baffles: bearings beyond 130° from bow (aft ~100° cone) cost +20 dB NL → **your stern is a
  blind cone**; sources behind you are much harder to hear.
- Bearing measurement error: 1σ = clamp(30/SE, 0.3..10) **degrees**, correlated over ~30 s
  (averaging bearings over seconds does NOT converge the error).
- Engine pre-fuses contacts per listener/source (`ContactTracker`): passive range is a **bearing-only
  TMA estimate whose bias decays ONLY through own cross-track maneuvering and leg changes**
  (`solutionQuality` 0.05..0.95). A ping gives an instant range fix with 2% noise.
- Active ping: SL 220 dB, target strength 20 dB, 2·TL round trip, 5 s cooldown (sub), 1 s (torp).
  **Everyone hears a ping as a 220 dB passive contact** — a ping is a broadcast flare.
- Passive track extras: blade-rate analysis yields target speed (±5%..50% by SE) and estimated
  heading at quality>0.5; classification (sub/surface/small/etc.) from signature.
- Torpedoes are sonar listeners too: torpedo pings every 1 s, torpedo hydrophone isolation 62 dB.

Consequences (inferred):
1. A quiet sub can approach an unaware loud sub within ~100 m undetected; a loud sub is detectable
   at km range. Speed dominates the detection race.
2. Single-ping triangulation by the opponent on your 220 dB flare is unavoidable if they track it;
   ping only when committing, or ping-decoy deliberately.
3. Own TMA needs deliberate S-legs (cross-track maneuvering); the API exposes solutionQuality,
   rangeUncertainty, estimatedHeading, estimatedDepth per contact — exploit them.

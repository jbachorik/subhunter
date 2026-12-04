---
id: find-thermocline-acoustics
title: Thermocline acoustics: layer-side discipline decides who hears whom
kind: finding
tags: [acoustics, thermocline, waveguide, depth]
applies_to: []
source: winning-strategy/find-thermocline-acoustics
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Thermocline acoustics: layer-side discipline decides who hears whom

SonarModel.transmissionLossDb = 10log10(d) + terrainOcclusion + thermoclineDb.
thermoclineDb (source: SonarModel.thermoclineDb, verified by experiment):
- Same clear side of a layer (both above top or both below bottom): **−2 dB waveguide bonus**.
- One clearly above, one clearly below (full crossing): **+clamp(3+0.5*gradient, 5..12) dB penalty**.
- One inside the band: penalty × crossed fraction.
- activeDetect uses 2·TL (round trip) → crossing costs 2× on active paths.
Layers are generated at "realistic ocean depths" independent of seafloor (WorldGenerator).
Terrain: Perlin shelves/trenches, floor −30..−1000 m, islands/beaches shaped (IslandBeachShaper);
battle area = circle radius 7000 m, terrain margin 1500, cell 10 m; ratedDepth −400, crush −700.

## Detection radii (derived, NL=max(55, SL_self−35))
- Listener coasting ~3 m/s (SL≈96, NL≈61), target patrolling at 8 m/s (SL≈106), same side:
  SE=106−TL−61>5 → TL<40 → **d < 10 km** (map-wide on r=7000 circle).
- Across one full layer (−12): TL budget 28 → **d < 630 m**.
- Enemy hearing US (their patrol NL 66-71 vs our SL 96): < 316 m..1 km even same-side;
  our dead-stop drift (SL 75) → < 40 m.
- Whoever MOVES louder is heard; layer-side discipline multiplies this.

## What this changes
- Station depth = below deepest layer bottom (same side as Claude −400, Gemini −240/−388).
- Listening from the shallow shelf across the layer is nearly deaf; shelves also beach a slow
  sub (observed: hull grounded at z≈0 for an hour).
- Active sonar (220 dB) is effectively unblockable except by terrain: 220−2TL+20−NL > 5 holds
  map-wide (TL < 87.5 dB ≈ 10^8.7 m) with or without layers.
[proven:source] for all constants; radii derived.

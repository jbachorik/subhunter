---
id: find-noise-model
title: Radiated noise (source level) composition
kind: finding
tags: [acoustics, stealth, noise, clutch, cavitation]
applies_to: [src/main/java/**]
source: winning-strategy/find-noise-model
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Radiated noise (source level) composition

Proven from source (`SubmarinePhysics` noise section, `VehicleConfig.submarine()`).

`SL = baseSlDb(90)`
`+ 2 dB per m/s` speed noise
`+ cavitation`: onset speed = 5 + 0.02·(−depth) m/s (at −50 m: 6 m/s; −200 m: 9; −500 m: 15),
penalty up to +15 dB when over
`+ flow noise` up to +8 dB at flank speed with full rudder/planes deflection (scales v²·deflection²)
`+ reverse thrust` up to +12 dB
`+ scraping` +20 dB, `+ surface proximity` (shallower than −50 m) up to +10 dB,
`+ ballast slew` up to +5 dB, `+ hull damage noise`
`launch transient: SL = max(SL, 120 dB)` for ~1 s around a torpedo launch
`− 15 dB clutchDisengagedSlReduction` **iff clutch disengaged AND throttle = 0**

Key derived quiet modes (inferred from the equation, verified arithmetically):
- Stopped + clutch out: SL ≈ 75 dB → passively visible only within ~30 m (SE>5 vs 55 dB ambient).
  Nearly invisible.
- Slow cruise ≤5 m/s, no cavitation, gentle helm: SL ≈ 100 ± few → detection range ~100–300 m.
- Flank 15 m/s shallow: SL ≈ 135 → detectable at ~3+ km. ~2 orders of magnitude worse.

Also torpedo SL ≈ 101 + 23 (speed) ≈ 124 dB → an inbound torpedo is a loud passive contact heard
from long range; its 1 s pings (220 dB) reveal its bearing/range actively.

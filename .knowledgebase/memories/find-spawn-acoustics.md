---
id: find-spawn-acoustics
title: Spawn geometry and opening-phase acoustics
kind: finding
tags: [spawn, opening, acoustics]
applies_to: []
source: winning-strategy/find-spawn-acoustics
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Spawn geometry and opening-phase acoustics

Proven from source (`WorldGenerator.generateSpawnPoints`): subs spawn 2000–5000 m apart, depth
−80..−200 m, ≥150 m over the floor, with a validated safe heading.

Derived from find-sonar-model arithmetic (inferred, verified analytically): at 2–5 km the TL is
33–40 dB; NL=55 dB ambient → anything with SL ≥ ~94–99 dB is passively DETECTED before the first
move. That threshold sits at ~2–4.5 m/s of quiet cruise. Only a stopped sub (clutch out, SL 75)
or <2 m/s creep stays hidden at spawn range.

Opening-phase consequence (inferred): there is no blind search phase for a moving opponent —
both sides effectively start with a bearing track on anything that cruises. Opening play is: sit
quiet → get the bearing fix on the opponent's opening noise → TMA legs (quiet) → intercept
geometry without ever going loud until the shoot.

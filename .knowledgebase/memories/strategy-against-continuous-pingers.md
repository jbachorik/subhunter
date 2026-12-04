---
id: strategy-against-continuous-pingers
title: SeaRobots doctrine verdict: quiet ambush loses to continuous pingers; loud exchange loses too
kind: finding
tags: [searobots, strategy, sonar, doctrine, refuted]
applies_to: [src/main/java/**]
source: winning-strategy/hyp-stealth-first
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# SeaRobots doctrine verdict: quiet ambush loses to continuous pingers; loud exchange loses too

Measured over 33x4 gauntlets (seed 202612) and 12-game A/B matrices on 20+ controller builds:

1. Quiet ambush: against any built-in that pings continuously (all four do), our silence buys
   zero fix asymmetry — the enemy holds a ~0.95 active fix on us for the whole match, while our
   own quiet bearings-only TMA collapses (solution quality 97% <0.1, uncertainty ellipse >4 km on
   738 measured samples) and the commit ping almost never opens. The fight never starts
   (observed: 1 torpedo fired in 24 games vs Codex+Gemini).
2. Loud exchange: our ping reveals us at the same instant we gain a fix; their point-blank
   doctrine (fire from 550-800 m, fuse 20, self-homing active weapons) wins the exchange every
   time (0-9 and worse vs Claude on the same seeds).
3. Engine-level reasons: ping asymmetry (only the pinger gets range + a 2%-q0.95 fix, 60 s
   memory); wrecks echo active pings and classify as SUBMARINE (fix poisoning, no discrimination
   at the engine API); no decoys exist; torpedoes can self-ping and detonate; small 12-game
   A/B samples are dominated by 1-2 game swings — only 33-game gauntlets discriminate.
4. What beat the baseline occasionally: Claude's own pickForwardContact has no owner filter, so
   a silent target makes Claude's salvos home onto itself — an exploit against ONE opponent,
   destroyed by any motion or noise we add.

Durable rule: in this engine, position accuracy is bought by active pings at cadence ~5 s; any
controller design must either replicate that cadence economy or exploit the opponent's own ping
rhythm (they cannot re-acquire faster than their cycle). Do not re-try the silent-station or
loud-exchange families without a new engine mechanism fact.

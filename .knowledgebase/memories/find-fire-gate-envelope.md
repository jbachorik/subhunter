---
id: find-fire-gate-envelope
title: Every fire gate has a maximum range: the universal immune bubble
kind: finding
tags: [fire-gate, envelope, immune-bubble, doctrine, universal]
applies_to: [src/main/java/**]
source: winning-strategy/find-fire-gate-envelope
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Every fire gate has a maximum range: the universal immune bubble

Measured across waves 8-10 (source + live), per built-in launch gate:
- Claude: tracked dist 800-2800 m (cards section 3) -> cannot launch beyond 2800.
- Codex: activeTrack range 550-3600 m -> cannot launch beyond 3600.
- Gemini: activeFix R<3600 (maturePassive R<3100, closeSnap R<1700) -> cannot launch
  beyond 3600.
- Default: fire gate 800<=dist<=2500 -> cannot launch beyond 2500.
Consequences:
1. UNIVERSAL OPENING: hold beyond the opponent's gate max and NOTHING it does can launch at
   us, regardless of how good its fixes are — the correct early-game posture for every
   opponent until the specific lock (pin/mask/wipe) is in place.
2. The gates also give the approach its shape: the crossing problem is exactly the
   gate-max -> floor band (Codex 3600->550, Claude 2800->800), which is what the mask/
   jinx/fuel-bait chains solve.
3. Corollary (measured live vs Gemini): patrol PROBE pings actively fix a quiet sub at ANY
   unmasked range — silence does NOT defend against active probes; only terrain occlusion
   or a live pinging pin (EVADE lock) does. Quietness only suppresses the passive branch.
[proven:source] card gates (all verified against engine sources in ev-opponent-cards);
[proven:experiment] zero launches while beyond gate max across all measured runs.

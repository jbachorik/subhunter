---
id: find-ping-asymmetry
title: Ping asymmetry and the TMA quality economy
kind: finding
tags: [ping, tma, range, quality]
applies_to: []
source: winning-strategy/find-ping-asymmetry
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Ping asymmetry and the TMA quality economy

1. **Only the pinger gets range.** A ping is a broadcast (everyone hears it as a passive contact
   with SL boosted to 220, bearing only); the tracker fix (2% range, q 0.95, PING_FIX_MEMORY_S=60)
   lands ONLY on the pinger's own tracker (ContactTracker.updateFromPing). Our silence does not
   degrade an enemy's active tracking: a pinging enemy holds a fresh 2% fix on us indefinitely.
2. **Passive solution quality is geometry-bought.** ContactTracker.updateSolutionQuality:
   q = clamp((crossTrackRatio + legBonus)·freshness + timeBonus − debt, 0.05, 0.95);
   crossTrackRatio = accumulated cross-track within GEOMETRY_MEMORY_TICKS=120 s / (2·rangeScale);
   legBonus = +0.12 per ≥15° heading-change leg after ≥25 m travel, cap 0.35; timeBonus ≤0.05.
   A quiet drifter earns nothing. Three legs in 2 min ≈ q 0.35-0.5.
3. **estimatedRange pathology at low q.** First observation: rangeBias = actual·N(0,1.5) → often
   negative → clamped to ~0; at q=0.05 the smoothing alpha is 0.001 → estimatedRange stays ≈0 for
   minutes even while the true distance is 3-5 km.
4. **Bias decay is q-gated**: biasDecay = (q−0.05)²·0.008/tick; at q 0.5, bias halves in ~7 s.
   Fire-control sanity (unc ≤ 35% of range) therefore requires either a ping fix or ~q≥0.5 legs.
5. **Baffles**: ±130° stern cone costs +20 dB on the listener side — a coasting sub's slow orbit
   can drop the enemy into its baffles for long stretches.

## What this changes
- The commit-ping pattern: silence while searching (uncommitted), ONE ping at commit distance to
  buy the 60 s q=0.95 window and shoot. Vs ping-happy enemies (Claude/Default/Codex ping anyway)
  the ping reveals almost nothing they lack; vs Gemini it triggers its counter-ping + salvo, so
  commit only inside the range where our evade/salvo can answer.
- Pure-passive fire control is a trap at long range: legs or ping, nothing else works.
[proven:source] items 1-5; observed pathology item 3 + [proven:experiment].

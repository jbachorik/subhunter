---
id: find-ping-hearing-semantics
title: Ping-hearing semantics: the listener gets bearing-only; only the pinger's own tracker gets the 2% fix
kind: finding
tags: [ping, sonar, tma, range, se-noise]
applies_to: [src/main/java/**]
source: winning-strategy/find-ping-hearing-semantics
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Ping-hearing semantics: the listener gets bearing-only; only the pinger's own tracker gets the 2% fix

Proven from source (SonarModel.computeSubToSubContacts, engine 0.1.4, verified 2026-12-10):
1. Passive block: when a source pings, its SL for every listener is max(radiatedSL, 220). The
   listener receives a passive contact whose range is the engine TMA estimate
   (tracker.estimatedRange) — bearing + biased range, NOT a fix. tracker.update() runs the
   normal bearings-only path.
2. Active block: only when isPinging(listener) — the listener's OWN ping — do active returns
   form, and tracker.updateFromPing(tick, range) (2% noise, q 0.95, bias 0) lands on the
   PINGER's tracker only.
3. Consequence: an enemy's ping cadence gives US precise bearings (bearing sigma at flare SE
   ~100+ is 0.3 deg) but never range; OUR firing-quality range fix requires OUR OWN ping
   (or TMA quality built on a straight-running target — see find-tma-denial).
4. Correction to ev-opponent-cards (Codex E1): "we get a 2% range fix on it every 5 s" is
   WRONG as phrased. Correct: a bearing + engine-TMA-range (wiped/biased by Codex's own
   maneuvers, see find-tma-denial) every 5 s. The fix asymmetry stands (find-ping-asymmetry).
5. SE-ranging on a ping flare is NOT a precision channel: measuredSe = trueSe + per-pair
   FIXED bias (sigma 6 dB, seed-derived, stable per listener/source pair) + wander (sigma
   2 dB, correlated 30 s) — a 6 dB level error is a x4 multiplicative range error via
   TL = 220 - SE - NL. Also measuredActiveStrength carries an independent 3 dB bias/1 dB
   wander, so passive flare SE cannot be subtracted against echo SE to cancel error.
[proven:source] SonarModel L540-612 (passive/active blocks), SensorNoise (L366-395),
constants L49-67.

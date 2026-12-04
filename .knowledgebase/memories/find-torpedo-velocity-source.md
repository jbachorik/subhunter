---
id: find-torpedo-velocity-source
title: Torpedo terminal velocity source: the lock deltas; the sub-side extras are NaN on torpedo returns
kind: finding
tags: [torpedo, terminal, velocity, lead-pursuit, homing, api, engine]
applies_to: [src/main/java/**]
source: winning-strategy/find-torpedo-velocity-source
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Torpedo terminal velocity source: the lock deltas; the sub-side extras are NaN on torpedo returns

Proven twice (a no-op generation, then the conversion):
1. SonarContact.estimatedSpeed()/estimatedHeading() are SUB-SIDE passive extras — on a
   TORPEDO's active sonar returns they are always NaN (the no-op ran byte-identical: the
   lead was zero everywhere; the STC-style lead could never fire from those fields).
2. The torpedo's OWN lock updates give the velocity directly: position deltas between
   consecutive 1-s locks, exponentially smoothed (0.6/0.4), jump-clamped at 25 m/s
   (>25 = a lock jump, not motion). Lead the intercept by estV * (slant/own speed).
3. MEASURED CONSEQUENCE (the session's biggest single-lever jump): pure pursuit at
   20 m/s orbits a maneuvering target at ~300-450 m amplitude (find-pursuit-orbit-
   amplitude) and loses the close-range exchange; the lock-delta lead converted three
   attrition-class losses to wins in one change (Claude 25% -> 41.7% at n=12; games
   1/2/9 flipped LOSS->WIN with our fuse-6 terminals connecting under lead).
PRODUCTION RULE: every kill torpedo MUST lead its terminal with the lock-delta
velocity — pure pursuit is measurably insufficient at exchange ranges.
[proven:experiment] matrices (byte-identical no-op vs a 3-game flip);
[proven:source] SonarModel passive extras are sub-listener only.

---
id: hyp-oneshot-terminal
title: One-shot terminal: fuse 6 + 1-s-ping homing + owner/wreck filters = 1050 dmg per hit
kind: finding
tags: [torpedo, fuse, terminal, homing, one-shot]
applies_to: [src/main/java/**]
source: winning-strategy/hyp-oneshot-terminal
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# One-shot terminal: fuse 6 + 1-s-ping homing + owner/wreck filters = 1050 dmg per hit

VERDICT (wave-8, measured): the terminal stack WORKS when the guidance is clean — v15 killed
Default with 4 launches from 626-859 m (multiple live fuse detonations at full speed on the
target's hull; KILL at 29m43). Measured corrections to the prediction: torpedo effective
speed is 15-19 m/s (not 23), fuel ~250 s at full throttle (~4-5 km), the launcher filter must
be PERMANENT (25 s expiry re-admits the own hull — Claude self-kill bug class), the
classification filter (TORPEDO echoes) is mandatory in BOTH the sub's commit gate and the
torpedo's echo selection, and depth-chase must clamp beyond ~700 m (echo depth sigma = 5% of
range). Original prediction text follows.

Prediction: a torpedo that (a) pings every 1 s from launch (220 dB, active return range map-wide
unless terrain-blocked), (b) filters its OWN launcher (position memory, skip echoes within
~300 m of launch point / launcher dead-reckon), (c) filters wrecks (explosion-event memory +
"echo position identical across pings" test; wrecks never move), (d) closes at full throttle
23 m/s with pure pursuit in terminal (no lead-collision vs stop-start drifters — ev-wave4),
(e) fuse 6 + command detonate below 20 m slant, lands hullDist < 6 m: damage 1200*(1-6/50)^2
= 1050 -> ONE hit kills a full-HP sub. Two hits are guaranteed overkill. 8 torpedoes = 8
one-shot attempts per match.
Wave-4/5 context: the prior arc's glancing ~300-dmg hits came from fuse 18 + wreck-lock +
lead-collision vs drifters, not from a fuse-quality ceiling; ablation E (torpedo swap) was
neutral only because the sub chain never committed (ev-wave7-ablation-parity).
Decision bar: instrumented spikes vs each built-in show hullDist-at-detonation distribution
with median < 10 m on locked targets; kill-per-torpedo-pair >= 50% vs Default/Codex.
Falsifier: enemy evades (Claude perpendicular 12 m/s, Gemini juke, Codex charge) keep median
detonation distance > 15 m (fuse 6 -> <= 620 dmg, 2+ hits needed) — then hyp-opponent-lock
needs a multi-hit or ram-assisted variant.

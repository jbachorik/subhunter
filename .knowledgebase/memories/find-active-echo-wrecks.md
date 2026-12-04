---
id: find-active-echo-wrecks
title: Active sonar echoes are hull-agnostic: wrecks poison fixes and homing
kind: finding
tags: [wrecks, active-sonar, echo, fix-quality]
applies_to: []
source: winning-strategy/find-active-echo-wrecks
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Active sonar echoes are hull-agnostic: wrecks poison fixes and homing

SimulationLoop / SonarModel, verified by experiment + source:
1. **Active ping echoes include wreck hulls.** The active-echo loop excludes only forfeited subs
   and torpedoes-as-sources as classified; wrecks (hp<=0) keep their physical echo
   ("Keep wrecks silent to passive sonar without suppressing their physical echo").
2. **classifyActive() cannot distinguish wrecks**: any non-weapon echo with SE >= CLASSIFY_MIN_SE
   and speed < 12 m/s classifies SUBMARINE (wrecks qualify: speed 0, deep).
   SL > 108 + speed < 12 + depth > -30 => SURFACE_SHIP only near the surface.
3. **Passive path DOES exclude wrecks** (hp > 0 gate in computeSubToSubContacts) — the passive
   tracker is the only reliable alive-hull discriminator available to a controller.
4. **Torpedo self-noise makes torpedoes passive-deaf**: their own SL 124 - 35 isolation = NL 89;
   only sprint-loud targets (SL ~102-114) within ~630 m are audible passively. Drifting subs
   (SL 75) are invisible to their own torpedoes.
5. Torpedo proximity fuse is exact: hullDist < fuseRadius -> detonate at that radius
   (game prints rounded %.1f); damage = 1200*(1-hullDist/50)^2 by HULL SURFACE distance from
   the blast point; fuse-window skipping is impossible (closure 0.66 m/tick at 33 m/s combined).

## What this changes
- The commit fix MUST be bearing-matched to the parent's passive track (<= ~25 deg); SE-rank
  alone = nearest hull = often debris in battle basins. Wreck-aimed salvos deal ZERO damage
  (three torpedoes prox-fused on wrecks mid-run with fuel left, 0-0 result, game-12 seed).
- Torpedo target selection needs lock-on with a continuity gate (Codex-style), corridor
  weighting only pre-lock, and pure pursuit below ~6 m/s target speed (lead-collision against
  stop-start drifters S-curves and starves the fuel budget).
[proven:source] 1-5; [proven:experiment] the zero-damage wreck salvage.

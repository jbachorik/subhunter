---
id: find-tma-denial
title: TMA denial: target motion contradictions wipe the listener's tracker; maneuvers beat silence
kind: finding
tags: [tma, tracker, wipe, maneuver, zigzag, quality]
applies_to: [src/main/java/**]
source: winning-strategy/find-tma-denial
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# TMA denial: target motion contradictions wipe the listener's tracker; maneuvers beat silence

Proven from source (engine ContactTracker, verified 2026-12-10):
1. updateTargetMotion keeps a 5-s displacement window of the TARGET's true position. If the
   current window's motion contradicts the last SAMPLED window (heading delta > 30 deg, or
   speed delta > 2 m/s, or moving/not-moving flip), the tracker WIPES: geometry deque cleared,
   accumulatedCrossTrack=0, legQuality=0, history cleared, pingTick=-1 (the active ping-fix
   memory destroyed!), estimatedHeading=NaN, consistentMotionWindows=0.
   estimatedRange/rangeBias are NOT reset — the range estimate freezes with its bias.
2. After a wipe, solutionQuality = clamp((geoQuality+legBonus)*freshness + timeBonus - debt)
   rebuilds only from NEW listener cross-track geometry; with repeated wipes it is pinned at
   the 0.05 floor. A ping fix (q 0.95) is destroyed on the NEXT passive update tick.
3. Missed-tick decay (target passively undetected): q -= 0.01/s, qualityDebt += 0.01/s,
   rangeUncertainty += maxSubSpeed(15 m)/s. In-baffles observations: identity kept, no
   update, decay only. Tracker expires after 1500 ticks unobserved.
4. Consequences:
   a. AUDIBLE ZIGZAG (e.g. +/-40 deg heading flips every 5 s) pins ANY listener's passive
      TMA on us at q 0.05 and kills their ping-fix memory within one tick of their own ping —
      faster than silence (silence lets their q=0.95 ping fix decay over ~95 s). Zigzag allows
      cruise-speed mobility where silence caps at <2 m/s creep.
   b. The built-ins' own maneuvers wipe OUR passive TMA on THEM: Claude chase weave 35 deg
      every 12 s, Gemini TMA leg flips every 22 s, Default 40-s sprint-drift cycle (5->0 m/s).
      This is the precise mechanism behind a stationary bearings-only "TMA collapse" — not just geometry.
   c. Passive fire control is only buildable on a straight-running target: the only windows
      are Codex QUIET kill-lane runs (6.2-6.8 m/s straight) and Default drift phases.
   d. Default's whole fire chain is engine-q-gated (TRACKING->STALKING at 0.3, fire at 0.5,
      bestSolutionQuality = trackEstimate.solutionQuality(), DefaultAttackSub L421/483/498):
      an audible zigzag target keeps Default in TRACKING forever — it never pings (its ping
      policy is ATTACKING/EVADING-only) and never fires.
[proven:source] ContactTracker.update/updateTargetMotion/decay; DefaultAttackSub gates.

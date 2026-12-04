---
id: find-launch-hull-alignment
title: Torpedo launches exit along the hull: the command bearing/pitch are dead fields
kind: finding
tags: [torpedo, launch, tube, hull-alignment, api]
applies_to: [src/main/java/**]
source: winning-strategy/find-launch-hull-alignment
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Torpedo launches exit along the hull: the command bearing/pitch are dead fields

Proven from source (SimulationLoop L350-370, TorpedoEntity ctor + placeInTube/leaveTube):
1. Of TorpedoLaunchCommand(bearing, pitch, fuseRadius, missionData) the engine reads ONLY
   fuseRadius and missionData. The bearing/pitch parameters are never used (grep: the only
   `cmd.` uses are fuseRadius and missionData).
2. The TorpedoEntity is created with the OWNER's heading/pitch; placeInTube keeps
   heading = o.heading() exactly (no tube arc); leaveTube sets speed = owner speed + ejection.
   The torpedo exits straight along the bow, always.
3. Consequences:
   - Firing at bearing B requires turning the HULL to B first (within the desired accuracy);
     a launch with the hull misaligned costs turn-radius fuel/time (spike measurement: ~90 deg
     off = the torpedo curving toward the mission target hundreds of metres sideways) and
     poisons terminal-homing geometry.
   - The built-ins' bow-alignment fire gates (Claude <=25 deg, Default <=25, Codex <=18-52,
     Gemini <=24-38) are not style: they are forced by tube physics.
   - missionData must carry the intended target (it is the ONLY aiming channel); the launcher
     sub must align-then-launch (turn ~5-15 s at combat ranges — fix age 60 s covers it).
   - Launch transients (SL max(SL,120) 1 s) and the torpedo's initial run point along the hull,
     so post-launch egress must account for the bow being on the enemy at the launch instant.
[proven:source] SimulationLoop.launchTorpedo block; TorpedoEntity.placeInTube/leaveTube;
[proven:experiment] wave-8 gemini spike: torpedo launched with hull ~90 deg off the fix
bearing flew a sideways arc, burning hundreds of metres of turn radius (.evidence/spikes/wave8/v6-gemini-1g.log).

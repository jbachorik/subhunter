# Opponent card: Claude built-in (`ClaudeAttackSub` + `ClaudeAutopilot` + `ClaudeTorpedoController`)
Refs: CAS=ClaudeAttackSub.java, CAP=ClaudeAutopilot.java, CTC=ClaudeTorpedoController.java, SM=engine/SonarModel.java, SLp=engine/SimulationLoop.java. Line numbers are from the snapshot under .evidence/sources.

## 1 MOVEMENT
- Speed comes from `StrategicWaypoint.targetSpeed`. `speedFor` uses it whenever it is >0, so the NoisePolicy tag is effectively ignored (CAP:610 `speedFor`) [proven:source].
  - Patrol: 8.0 m/s, or 7.5 on winding paths (CAS:880 `planPatrolWaypoint`). That gives SL≈106 dB.
  - TRACK cross-leg: 6.0. Passive-TMA weave: 8.0 / 6.5. CHASE: 11 when >3500 m, 9.5 when >1800 m, otherwise 6.5. Shadow/stern: 6.5–7. Evade: 12 (SL≈114). Out of torpedoes: 7 (CAS:757 `planCombatWaypoint`) [proven:source].
  - The floor is about 4.5 m/s (`turnSpeedLimit` max(4.5,..)). It never stops and never disengages the clutch, so it is never below ~SL 99 [proven:source].
- Depth is as deep as practical. `cruiseDepth()` = −400 m, or 50 m below the deepest thermocline, but never past crush+50 (CAP:590). Combat depth is min(cruise, −160..−180). Every point is floor-clamped to floor+45 by `safeDepth` [proven:source].
- Terrain use: A* `PathPlanner` with a strong deep-water bias (depth pref −400, 5× shallow penalty) (CAP ctor). It avoids the boundary (850–950 m margin) and does not deliberately use ridges for masking [proven:source].
- Opening: no firing before tick 500. The first patrol leg is 1400–2200 m, scored on heading alignment + golden-angle sweep from center + floor depth (CAS `planPatrolWaypoint`) [proven:source]. Objectives (`setObjectives`) are only injected in solo nav runs (SubmarineCompetition:313), so they don't matter in duels [proven:source].

## 2 SENSORS
- Passive deafness from its own noise. Hull hydrophone offset 35 dB (VehicleConfig:142), so NL = SL−35 ≈ 71 dB at 8 m/s and ≈ 79 dB at 12.
  - Our sub at 5 m/s (SL 100) gives SE>5 only inside ~250 m. Stopped with clutch off (SL 75) we are inaudible at any range [inferred from SM sonar equation].
- Ping policy (CAS:583 `handlePing`) [proven:source]:
  - No contact: every 600 ticks (12 s).
  - TRACK: every 300 ticks until range is confirmed, then 600.
  - CHASE pings on any of: needFix (dist<2000 & unc>150 & sinceFix>250), lostTrack (sinceFix>500 & unc>600), longShadow (dist<1500 & since>600), longRangeFix (unc>250 & !rangeConfirmed & sinceFix>400).
  - Out of torpedoes: never pings.
  - Every ping broadcasts 220 dB, which gives us a free 2% range fix on Claude.
- Active detection is effectively unlimited: 220−2·10log d+20−71 > 5 holds out to absurd ranges (SM `activeDetect`, TARGET_STRENGTH 20) [inferred]. Terrain blocks it: ridge 15 dB/cell one-way, 30 dB round trip, island 30 dB/cell (SM:71-74 `terrainOcclusionDb`) [proven:source].
- Own tracking is a single alpha-blend track (CAS:416 `updateTrackedContact`) [proven:source]:
  - Position blend: 0.85 for active, 0.22 for passive.
  - Passive range uses the engine TMA range if one exists, else the distance to the previous track point, else the SE heuristic 700–2600 m (`estimatePassiveRange`).
  - It copies the engine `solutionQuality` and `estimatedHeading`.
- TMA legs [proven:source]:
  - TRACK mode: perpendicular legs of 350–850 m at 6 m/s.
  - CHASE without a fix: 35° off-axis weave, sides alternating every 600 ticks (`TMA_WEAVE_*`, `buildingPassiveTma`).
- `pickBestContact` (CAS:397) takes the max-SE contact with **no classification filter**. Active contacts score 1000+SE, so torpedoes count as contacts [proven:source].

## 3 WEAPONS
- Fire gates (CAS:645 `launchTorpedoIfReady`) [proven:source]. All of these must hold:
  - mode CHASE, contactAlive≥0.5, tracked dist 800–2800 m;
  - either rangeConfirmedByActive (an active fix in the last 500 ticks) or (unc≤300 & TMA quality≥0.45); and unc≤400;
  - |leadBearing−heading|≤25° (tubes fire along the hull);
  - 750-tick cooldown; once ≥2 torpedoes have been fired, a 2250-tick gap unless there was a hit in the last 1500 ticks;
  - never while evading.
- Salvo: a second tube fires 40 ticks later, offset 3.5° toward the side of the heading error (`fireScheduledSalvo`, SALVO_*). The second shot is skipped if evasion started in between [proven:source].
- Lead: assumes torpedo speed 25 m/s, lead capped at 40% of range, and only applied if 0.5<trackedSpeed<20 [proven:source].
- missionData format is `"leadX,leadY,depth,heading,speed"`.
  - Depth is −100 unless an active depth estimate exists.
  - If the heading is NaN it is sent as 0 with speed 5, so the torpedo starts with a 5 m/s northward velocity bias (CTC `onLaunch`) [proven:source].
- Fuse 15 m, pitch 0 [proven:source].
- Torpedo homing (CTC `onTick`) [proven:source]:
  - Phases: TRANSIT at 23 m/s until <2500 m, ACQUISITION, then TERMINAL <800 m.
  - Pings every 1 s whenever estimated dist <3000 m (CTC:195), which means from launch onward, since launches happen ≤2800 m.
  - Active fixes snap the target position. Velocity comes from consecutive fixes (0.3/0.7 EMA) capped at 15 m/s.
  - Passive contacts only nudge the estimate by 5% toward the bearing (CTC:391).
  - Steering is lead-collision pursuit of the intercept point (`solveInterceptTime`, lead ≤12 s; CTC:224-229) plus PN damping on the LOS rate. Rudder gain is 2.5, or 3.5 in TERMINAL.
  - Throttle is adaptive, 7–23 m/s.
  - Command detonation when an active slant range <30 m in TERMINAL (CTC:186).
  - Target choice: `pickForwardContact` (cos·100 + SE/2 + 50 for active) excludes TORPEDO-classified contacts but not the launcher.
  - No re-acquisition logic beyond this. There is no search pattern; with no target it holds straight at full throttle.
- [inferred] Fixes 1 s apart with 2% range noise give velocity noise of tens of m/s, so the lead point jitters up to ~180 m at long range. The jitter is mostly radial, so the bearing stays reasonable.
- Torpedo depth (CTC:296-326) [proven:source]:
  - Goal is min(target+30, −60, launchDepth), blended to targetZ inside 1500 m.
  - targetZ is overwritten by every raw active depth sample, which has σ≈2% of range.
  - Terrain floor: goalZ ≥ max over 2..10 s look-ahead of aheadFloor+30+extra, where extra = 32/24/16/8/0 m.
- CPU hotspots (Claude's own budget) [proven:source]: each patrol replan runs 13 bearings × 3 distances = 39 `findPath` A* calls. Every tick it formats `String.format` status, publishes every route point, and runs `worstFloorAhead` twice. printf runs on every launch and explosion. The torpedo controller is cheap.

## 4 EVADE
- Trigger (CAS:523 `detectIncomingTorpedoes`): only Claude's **own active returns** classified TORPEDO at range <900 m. Passive torpedo contacts are ignored [proven:source].
  - Near-miss trigger: a non-own, non-sub-hit explosion <350 m (CAS:252). Proximity-fuse blasts are flagged submarineHit=true, so a damaging hit does not trigger evasion [proven:source; SLp:879].
- Response (CAS:540 `planEvadeWaypoint`): runs for 2500 ticks (50 s) with firing blocked [proven:source].
  - Goes to a point 1500 m perpendicular to the torpedo bearing, choosing the deeper side if both are safe, otherwise heads toward center.
  - Speed 12 m/s (SPRINT), depth min(cruise−80, −250) floor-clamped.
  - Ownership is not checked anywhere [proven:source].
- The evade waypoint is only applied in the combat branch (CAS:302 `switchedToEvade` → `planCombatWaypoint`). In PATROL (no track) Claude doesn't maneuver at all; it only stops firing [proven:source].

## 5 EXPLOITS (testable predictions)
1. **Self-evade after every launch.**
   - Why: the engine adds every torpedo to a pinger's active returns with no owner filter (SM `computeContacts` torpedo loop ~L212). `detectIncomingTorpedoes` (CAS:523) doesn't check ownership, and right after launch Claude's own torpedo is <900 m for ~39 s. Meanwhile `handlePing` needFix/longRangeFix pings every 250–500 ticks [proven:source logic].
   - Prediction: a log line "[Claude] TORPEDO WARNING … (active)" appears 5–15 s after "[Claude] Torpedo launched". Claude then sprints perpendicular to the line of fire at 12 m/s (SL≈114, easy to track) and can't fire for 50 s, so it effectively fires one 2-torpedo salvo per ≥50–60 s.
   - Exploit: counter-fire inside that window and predict its evade point (two perpendicular candidates, deeper side) [inferred outcome].
2. **Track poisoning by any torpedo.**
   - Why: `pickBestContact` (CAS:397) has no classification filter. A torpedo is louder (124 dB, plus a 220 dB ping every 1 s) than any sub. A passive torpedo contact has range 0 and quality 0 (SM `passiveDetect`). It therefore rotates Claude's track onto the torpedo bearing, resets `trackSolutionQuality` to 0 (passive firing becomes impossible), and drags trackedSpeed toward ~23. Above 20 m/s, lead is disabled and missionData speed falls back to 5 [proven:source].
   - Prediction: while any torpedo is running, Claude's published ContactEstimate follows the torpedo, not us. An active ping snaps the track to whichever object is closest (own torpedo included, 1000+SE).
   - Exploit: fire a decoy torpedo on a dogleg away from our hull, then reposition quietly. Claude may chase or shoot the decoy [inferred].
3. **Bottom-hug defeats Claude's torpedo.**
   - Why: on flat seabed the 2-s look-ahead adds +32 m to the 30 m clearance (CTC:313), so the torpedo flies ≥floor+62 m. The −60/target-depth cap (CTC:323-326) only pulls it down briefly at horizontal 100–~150 m. Detonation requires fuse <15 m (hull) or active slant range <30 m (CTC:186) [proven:source].
   - Prediction: our sub at floor+15..20 m over deep (<−150 m) flat terrain gets passed overhead at ≥40 m vertical with no fuse and no command detonation [inferred; needs sim test with our hull's terrain margin].
   - Combine with ridge masking against its pings (30 dB/cell round trip, SM:71) and moving <5 m/s, which puts us below its passive floor.
- Minor: when Claude has no track, an incoming torpedo still triggers the evade flag, but nothing replans (CAS patrol branch ignores `evading`), so it doesn't dodge at all [proven:source].

# Opponent card: Default (DefaultAttackSub + SimpleTorpedoController)
Src: S=.evidence/sources/engine/se/hirt/searobots/engine; DAS=S/ships/DefaultAttackSub.java; STC=S/ships/SimpleTorpedoController.java
States: PATROL→TRACKING→STALKING→ATTACKING; EVADING→REPOSITIONING→PATROL (DAS.updateState) [proven:source]

## 1 MOVEMENT
- PATROL sprint-drift: 750 ticks (15 s) clutch ON at autopilot QUIET (throttle 0.25–0.35, ~5–6 m/s, SL≈100–102 dB), then 1250 ticks (25 s) clutch OFF, throttle 0 (SL 75, near-invisible). Cycle 40 s, first phase = sprint (DAS.applySprintDrift, SPRINT_TICKS/DRIFT_TICKS, inSprintPhase=true; SubmarineAutopilot QUIET_THROTTLE_MIN/MAX) [proven:source]
- Depth: tacticalDepth = max(shallowest-thermocline −30, crush+50); default thermocline −200 if no layers → ~−230; floor clearance 45 m, never above −25 (DAS.tacticalDepth/safeDepth, MIN_DEPTH, FLOOR_CLEARANCE) [proven:source]
- Patrol waypoint: 7 headings × {1500,2000,2500} m, scored floorDepth·1.5 + boundary·0.1 + heading alignment·200 → prefers deep water, forward, ≥900 m from boundary; golden-angle sweep (DAS.planPatrolWaypoint) [proven:source]. Replan ≥100 ticks apart (DAS.onTick `tick - lastPlanTick > 100`) [proven:source]
- STALKING: aims for target stern ±40° at max(500, 0.5·dist) offset at 4.5 m/s QUIET; when behind (±60° of stern) closes at throttle 0.5 (>2000 m) / 0.35; when NOT behind and dist<2500 m → clutch OFF, throttle 0 = silent drift (DAS.planStalkingWaypoint, applySprintDrift) [proven:source]
- REPOSITIONING (after 2 shots or after evasion): clutch OFF, throttle 0 for 2000 ticks (40 s) → silent, essentially stationary/drifting (DAS.applySprintDrift REPOSITIONING branch, REPOSITION_TICKS) [proven:source]
- Terrain use: only in EVADE (seek floor > −80 within 800 m) (DAS.planEvadeWaypoint) [proven:source]

## 2 SENSORS
- Own tracking = api SonarTrack fed with ONE contact/tick: max-SE non-TORPEDO among own active echoes then passive (DAS.pickBestSubContact, updateTrackedContact) — i.e. it consumes engine TMA (range/heading/solutionQuality) [proven:source api/SonarTrack.update]
- TMA legs: TRACKING = one leg perpendicular to contact bearing, length clamp(0.2·range, 300..800) m, 5 m/s QUIET; re-legs on replan (DAS.planTrackingWaypoints) [proven:source]. Gates: STALK at quality≥0.3+resolved motion; fire at ≥0.5 (TMA_TRACKING_QUALITY/TMA_FIRING_QUALITY) [proven:source]
- Ping policy: (a) every time it is in ATTACKING with sonar cooldown 0 and >750 ticks since last launch — a "snapshot" ping right before a shot, REPEATING every 5 s (sub cooldown 250 ticks, SonarModel.ACTIVE_PING_COOLDOWN_TICKS) while stuck in ATTACKING; (b) EVADING with torpedo track lost <500 ticks (DAS.onTick Step 8) [proven:source]. Never pings in PATROL/TRACKING/STALKING [proven:source]
- BUG: "wasPinged" is set from input.activeSonarReturns(), which are ONLY echoes of its OWN ping (SubmarineInput.activeSonarReturns javadoc; SonarModel.computeSubToSubContacts "own ping" block). It never detects OUR pings; preferAboveThermocline is driven by its own target-echo depth (DAS.onTick Step 2) [proven:source]
- Our ping = 220 dB passive contact → max SE → becomes its tracked contact with engine range fix (SonarModel passive `sl=max(sl,ACTIVE_PING_SL_DB)`) [proven:source]

## 3 WEAPONS
- Fires in STALKING or ATTACKING (no stern requirement in STALKING!) when: torps>0, ≥750 ticks since last launch, contactAlive≥0.4, resolved motion, quality≥0.5, 800≤dist≤2500 m, uncertaintyRadius≤250, |heading error to lead|≤25° (DAS.launchTorpedoIfReady) [proven:source]
- Lead: leadDist = min(trackedSpeed·dist/25, 0.4·dist) along trackedHeading (assumes 25 m/s, real max 23) [proven:source]. Launch pitch 0 (own depth), fuse 20 m (TorpedoLaunchCommand(bearing,0,20.0,…)) [proven:source] → hit ≈1200·(1−20/50)²≈432 dmg ⇒ 3 hits to kill [inferred from engine fact]
- Salvo: 2 torps 15 s apart, then REPOSITIONING 40 s silent; ATTACKING→ping→shot each time (DAS.launchTorpedoIfReady `fired % 2 == 0`) [proven:source]
- missionData "leadX,leadY,targetDepth,heading,speed"; targetDepth = max(thermocline+20, −150) (a guess, not measured); STC uses only x,y,z (STC.onLaunch) [proven:source]
- STC homing (exact): throttle 1.0 always; ping whenever cooldown 0 (every 50 ticks=1 s, SonarModel.TORPEDO_PING_COOLDOWN_TICKS); choose active return maximizing cos(bearing−heading)·100 − range·0.01 (ANY sub hull incl. its own launcher and wrecks; SonarModel torpedo active loop excludes only forfeited); fix = bearing/range; vel = 0.5·old + 0.5·(Δfix/Δt) for 0.5<Δt<20 s; intercept = fix + vel·dist/max(speed,5); rudder = clamp(1.5·err,±1) (STC.onTick, pickForwardContact) [proven:source]
- STC depth: dist>500: desiredZ = z + 0.01·(max(targetZ,−150) − z); 200–500 m (with a fix): z + 0.03·(targetZ−z); <200 m: hold current z (planes→0); planes = clamp(dz·0.03|0.06, ±0.4|0.6); terrain clearance 30 m (+10 lookahead 3 s); never above −30 (STC.onTick depth block) [proven:source]. Planes command pitch RATE (TorpedoPhysics step 5) ⇒ depth loop is weak/underdamped [inferred]
- Fuel 240 s (TorpedoEntity.DEFAULT_FUEL_SECONDS) ≈5.5 km run; no self-destruct, no re-attack logic [proven:source]
- CPU: trivial — autopilot.tick + String.format status each tick, 21-candidate patrol scan ≤ every 100 ticks (DAS.onTick) [inferred, no risk to its budget]

## 4 EVADE
- Trigger: any passive contact classified TORPEDO (SE≥8 + blade rate) or HP drop (DAS.detectTorpedoThreat, updateState) [proven:source]
- Geometry: steer 500 m TOWARD torpedo bearing (or 800 m toward a ±45/90° point with floor>−80 if found), NoisePolicy SPRINT 12 m/s, depth = deepest safe (crush+70 / floor+45) (DAS.planEvadeWaypoint) [proven:source]. At 12 m/s SL≈114 dB + cavitation likely shallow ⇒ very loud while evading [inferred]
- Exit: 200 ticks (4 s) with no torpedo contact → REPOSITIONING: silent stop 40 s; contact≥3 ticks → TRACKING (EVADE_CLEAR_TICKS) [proven:source]

## 5 EXPLOITS (testable predictions)
E1 Silent-stop sitting duck: after its 2nd launch or 4 s after losing our torpedo, Default sets clutch OFF/throttle 0 for 40 s (DAS.applySprintDrift REPOSITIONING, launchTorpedoIfReady). Prediction: its speed→~0 and its passive contact vanishes; a torpedo aimed at last-fix (≤200 m drift) with active terminal homing hits. Its own ping+launch transient (120 dB) immediately before gives us a 2% range fix on it. Test: log Default speed for 40 s after `fired%2==0`.
E2 Depth defeat of STC: cruise depth capped at −150 and terminal (<200 m) holds depth; fuse only 20 m (STC.onTick depth block, DAS launch fuse 20.0). Prediction: if we are ≥ ~60 m off the torpedo's depth (e.g. deep, below −220, or shallow −40 when it cruises at −150) when it is 500 m out, and keep changing depth, >50% of its torps miss vertically. Its velocity estimate is noisy (2% range @1 s fixes) → turning hard across its line at <500 m also induces overshoot (160 m turn radius @20 m/s, TorpedoPhysics comment) [inferred].
E3 Own-hull homing / never hears us ping: STC homes on ANY hull echo with forwardness score (pickForwardContact) and the owner's fuse is live after 250 ticks (SimulationLoop.checkProximityFuse `tick - launchTick < 250`). Prediction: if we break its ping path (ridge occlusion 15 dB/cell, island 30 dB/cell, SonarModel.terrainOcclusionDb) so the torpedo gets no echo from us, the only return is its stationary REPOSITIONING launcher → it U-turns onto it. Separately, our pings do NOT trigger its depth-hiding (wasPinged bug, §2), but DO give it a max-SE contact → only ping when its torpedo cooldown/geometry can't use it.
Also: fires from STALKING without being astern; requires |hdg err|≤25° but drifts silent (no rudder authority) when <2500 m & not astern ⇒ it often can't align; staying in its forward sector at 800–2500 m while it is in STALKING is the danger window [inferred].

# StarterSubmarine / StarterTorpedo (baseline we replace) — src/main/java/com/example/mysub
- Modes EVADE→PURSUE→TRACK→PATROL, clutch always ON (StarterSubmarine.steer `setEngineClutch(true)`) [proven:source]; PATROL throttle 0.45 on 4-corner square at −180 (chooseNextGoal), PURSUE/TRACK 0.70, EVADE 1.0 (PATROL_/PURSUE_/EVADE_THROTTLE) → never quiet, SL ≥ ~100–110 dB [inferred via SL=90+2v]
- Pings every 10 s whenever it has any contact/bearing (maybePing, PING_INTERVAL_TICKS=500) → broadcasts 220 dB, hands enemy a range fix [proven:source]
- No TMA: steers straight at track/bearing (pure pursuit) → no cross-track legs, engine passive range bias never decays (onTick PURSUE/TRACK) [proven:source + engine fact]
- Fires with no solutionQuality/uncertainty gate: any track with fix ≤15 s old, 200–2400 m, |hdg err|≤22°, every 12 s until 8 spent; aims at CURRENT position, no lead; fuse 18 m (maybeFireTorpedo) [proven:source]
- Evade: heading = torpedo bearing + 90° (always starboard-relative), full throttle, −240 m, 18 s, re-armed every tick torpedo is heard (onTick evade block) [proven:source]; full throttle ⇒ loudest + likely cavitation [inferred]
- StarterTorpedo: runs to missionData x,y,z; pings only when <1600 m from aim point; picks STRONGEST (max SE) non-TORPEDO echo — no forward filter, so the launcher (closer, behind) can win and the torpedo retargets onto own sub; owner fuse live after 5 s (findBestActiveReturn; SimulationLoop.checkProximityFuse) [proven:source for logic; self-hit outcome inferred]
- Torpedo depth: pitch = atan2(depthErr, dist≥60) ±35°, 35 m floor clearance (StarterTorpedo.onTick) [proven:source]
- Weaknesses confirmed: loud always-on, ping spam, no TMA, no lead, no quality gate, no IFF/forward filter, fixed perpendicular evade, no use of thermocline/terrain/silent drift [proven:source]

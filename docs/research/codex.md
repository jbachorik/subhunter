# Codex built-in — intel card
Src root: `.evidence/sources/engine/se/hirt/searobots/engine/ships/codex/` (A=CodexAttackSub, P=CodexAutopilot, T=CodexTorpedoController). Line refs approximate.

## 1 MOVEMENT
- Opening: first 2 legs RALLY toward map centre, dist clamp(0.6·|pos|,2000,4200), SPRINT **12.2 m/s**, depth min(cruise,−180) [proven:source A#planWaypoint planCount<2].
- Cruise depth = shallowest thermal layer −55 m, or −260 if none; always ≥ floor+90 (A#safeDepth), ≥ crush+50 [proven:source P#preferredCruiseDepth, P#clampDepth].
- No-contact search helm overrides autopilot: steer to centre if |pos|>2700, else orbit **ring r=1850 m around (0,0)**, CW iff worldSeed even, throttle 0.70–0.92 (≈12–14 m/s by P#throttle map ⇒ loud, cavitating at ~−200 m) [proven:source A#applySearchHelm; speed/cavitation inferred].
- Patrol legs (when search helm suppressed by terrain/boundary): NORMAL 8.4–9.8 m/s, 2.6–4.2 km, golden-angle sweep, prefers deep floor [proven:source A#planWaypoint].
- CHASE: >4500 m → SPRINT 12.5 + 1500 m centre pull + 700 m side offset; long-range helm throttle 0.9 when >4400 m [proven:source A#planCombatWaypoint, A#applyLongRangeInterceptHelm].
  <3600 m → "kill lane" 1950 m (1450–2450) from target's stern ±28° or centre-side, QUIET 6.2–6.8 m/s, depth ≤−170 [proven:source A#chooseKillLanePosition].
  <1150 m → backs off to 2000 m, EVADE QUIET 7 m/s [proven:source A#planCombatWaypoint SHADOW_MIN_RANGE].
- TRACK (passive only, no active range): TMA-ish leg ⟂ bearing: fwd 350–1100, cross 700–1800 m, 7.2–8.8 m/s [proven:source A#planCombatWaypoint mode==TRACK].
- Post-launch (900 ticks) / post-damage (1600 ticks) egress to 2850–4100 m off target, prefers target stern ±35°, 7.4–8.8 m/s, depth ≤−180/−200 [proven:source A#planEgressWaypoint].
- Never uses clutch-off/silent drift; QUIET is its slowest regime (5.7–7 m/s ⇒ SL≈101–104 dB) [proven:source: no setEngineClutch(false) anywhere; SL inferred].

## 2 SENSORS
- Ping policy ≈ **every 250-tick cooldown, whole match** [proven:source A#handleActiveSonar]:
  no track → every 250; range-confirmed → every 250 (or any time <2300 m / fix>150 ticks / unc>450); torpedo threat → every 150 (=cooldown-bound 250);
  passive-only TRACK → 250 if solution/closeness gates, else 600 if contact cooling. lastPingTick init MIN ⇒ pings at tick 0.
- Active SE = 220−2TL+20−NL ⇒ its ping sees us map-wide unless terrain-occluded [proven:source SonarModel#activeDetect]. Quietness does NOT hide us from Codex; ridges/islands do.
- Own tracking: two api `SonarTrack`s (passive `sonarTrack`, `activeTrack`) fed by ENGINE contacts; best contact = active(+1000)+SE+quality; TORPEDO class excluded; continuity gate 15–55° [proven:source A#pickBestContact, A#isContinuousContact, A#refreshTrack].
- Own-torpedo hit explosion → 60 m fix, quality ≥0.92 (A#handleExplosionFeedback) [proven:source].
- Active solution is voided when a passive report shows unresolved heading/speed or Δheading>25° / Δspeed>2 m/s vs last ping (within 900 ticks) [proven:source A#updateTrackedContact L~651]. Engine passive heading is NaN until quality>0.5 & 2 windows (ContactTracker#estimatedHeading) ⇒ Codex's shot window often collapses to ping-return ticks when it also hears us [inferred].

## 3 WEAPONS
- Fire gates (A#launchTorpedoIfReady) [proven:source]: tick≥500; mode CHASE; active fix ≤220 ticks; activeTrack range **550–3600 m**; unc ≤280 (+40 behind, +70 >3 km; ≤180/240 if <2800 m);
  own heading vs target ≤75° (≤18° front /28° behind if <2800 m); lead bearing ≤26–52° (≤22/34° close). ⇒ Codex must be bow-on to us to shoot.
- Lead: activeTrack.predict(clamp(R/v_torp,8,45)·0.75 (0.95 behind)); launch bearing = lead bearing [proven:source].
- Salvo: cooldown 350 (430 >2600 m, 240 finisher/after hit), **70 ticks after every odd shot ⇒ pairs** [proven:source]. Salvo limit 3 (>2900)/4/5 (<2200)/6 finisher/all in commit; reserve 3 (>2600 m) or 2, 1 finisher, 0 commit (≤1200 m) or late match (last 18000 ticks) [proven:source A#canSpendTorpedo, A#allowedSalvoLimit].
- Fuse radius 22 / 16 (<2800 m or behind) / 12 (finisher ≤1800) / 10 (commit ≤1200); controller detonate slant-range 14/12/10/9 m [proven:source A#selectFuseRadius, A#selectDetonationRange].
- missionData `leadX;leadY;depth;heading;speed;detRange`; depth = last active-fix depth clamp(crush+70,−40), −90 if unknown [proven:source]. BUG: if target heading unresolved, heading := Codex ownHeading with measured speed ⇒ torpedo seeded believing target runs straight away along launch line [proven:source A L~1419 + SonarTrack#estimateAt].
- Torpedo homing (T#onTick) [proven:source]: straight run ≥6 s & 180–450 m, rudder ≤0.22; then **active ping every 1 s** once run≥850 m or mission range<1600 m.
  Guidance = constant-velocity **predicted-intercept (collision-course/lead) solve** (T#predictedIntercept, quadratic, ≤60 s, halved if fix stale >750 ticks), NOT pure pursuit/PN.
  Velocity from fix differencing, blend 0.45/0.18/0.08 (>650/<650/<260 m); speed clamp **14 m/s far, 10 m/s <650 m** (T#updateVelocityEstimate, MAX_CLOSE_ESTIMATED_TARGET_SPEED).
  Position fix blend 0.75/0.45/0.28 (0.35/0.18/0.08 if jump>allowed) (T#activeFixBlend). Gates: 1400 m from mission point; active gate min(600,max(150,0.1R+14·age)) (T#isPlausibleContact).
  Re-acquire: passive bearing nudge (blend 0.03) after 100 ticks w/o fix. Scuttle if no plausible fix >750 ticks and a ping returns only implausible contacts >200 m (T L~157).
  Depth: cruise shallow clamp(0.4·d,−140,−55) beyond 1600 m, smoothstep to target depth by 450 m; hard floor −650 m (MAX_TARGET_DEPTH); terrain clearance 35 m.
  Terminal throttle cut: <650 m & err>14° → 0.72; <260 m & err>8° → 0.52; <90 m & err>4° → 0.38 (T#computeThrottle) ⇒ steady speeds ≈19.5/16.6/14.2 m/s (thrust∝throttle, drag∝v², TorpedoPhysics L146-149) [inferred].
- CPU: per tick cheap (P#forecastTerrain ≤~24 steps×7 lookups). Spikes: patrol replan up to 54 `PathPlanner.findPath` (A#planWaypoint), combat replan 6 findPath (A#chooseKillLanePosition) ≤every 120 ticks. `orElseThrow`s are guarded ⇒ no forfeit path seen [inferred].

## 4 EVADE
- Threat = TORPEDO-class contact; passive needs SE≥6 unless engagement <1800 m or recent threat; memory 450 ticks [proven:source A#torpedoThreatScore, A#hasTorpedoThreat].
- **Blind cone:** for 750 ticks after its own launch, ignores any torpedo within 40° of its launch bearing or own heading (passive: always; active: if range ≤min(2200,160+41·t s)) [proven:source A#looksLikeOwnOutboundTorpedo].
- Geometry: waypoint 700–1450 m along **threat bearing ±0/18/35/55° — i.e. TOWARD the torpedo** (score (1+cos)·260), unless within 1500 ticks of a confirmed hit → beam (70–110°) [proven:source A#planTorpedoDefenseWaypoint L~948].
  SPRINT 10.5 (12 if threat <1000 m), helm throttle 0.95, clutch forced ON, depth ≤−200/−220, replans every 90 ticks [proven:source A#applyTorpedoDefenseHelm]. No firing solution published but launch logic NOT gated by threat [proven:source].

## 5 EXPLOITS (testable)
E1 Beacon: Codex pings ~every 250 ticks all match (A#handleActiveSonar) ⇒ we get a 2% range fix on it every 5 s with zero emission.
   Predict: in a 2 h match ≥1000 Codex pings; our own ping count can be 0 while holding a <100 m-error solution at 3–5 km. Hiding from it needs terrain occlusion, not silence.
E2 Inside-550 m sanctuary: TORPEDO_MIN_RANGE=550 (A#launchTorpedoIfReady) + backs off at <1150 m at only 7 m/s QUIET (A#planCombatWaypoint).
   Predict: a 15 m/s sub holding 300–550 m off Codex receives 0 Codex launches while firing its own (owner clearance 250 ticks, fuse ≥5 m).
E3 Evade-into-threat + soft terminal: Codex charges toward our torpedo, loud, deep, ~straight 700–1450 m (A#planTorpedoDefenseWaypoint) ⇒ pair-fire 2nd torp on that line.
   Its own torpedoes: speed est clamped 10 m/s & blend 0.08 inside 260/650 m (T#updateVelocityEstimate) + throttle cut on heading error (T#computeThrottle).
   Predict: hard ~90° turn at 14–15 m/s when a Codex torpedo is 250–500 m out (audible by its 1 s pings) raises miss rate vs straight run; measure in sim.
Extra: fire back within 15 s of hearing Codex's launch transient along its bow → its threat detector ignores our weapon (A#looksLikeOwnOutboundTorpedo).

# winning-strategy — wrap-up (session 2026-12-10 complete: 39 nodes / 21 evidence)

## OPERATOR STEERING (2026-12-10, AUTHORITATIVE — q-opponent-agnosticism)
The sub must NOT be statically defined: the opponent pool is OPEN (any
SubmarineController may be loaded), and NO identity is available at runtime (contacts
carry no names). The -Dwave8.mode per-opponent dispatch is a research-harness artifact.
Production architecture: (a) universal identity-free baseline (quiet opening, boundary
+ terrain discipline, EOL torpedoes, lock-delta lead terminals, fuel-bait fallback,
immune-bubble standoff >3600 from unresolved contacts, TMA-denial posture), (b) runtime
BEHAVIORAL CLASSIFIER (ping cadence, launch-range memory, sentry-pin evasion-response
probes, depth/salvo habits — the per-opponent locks are its training labels), (c)
doctrine dispatch on classified behavior with hysteresis + baseline fallback. New open
question: the minimum fingerprint set + the classifier window (bounded by the first
enemy launch — measured 1m14 to 25m00).

FINAL SESSION STATE (read STATE.md Wave-8/9/10 blocks first):
- Kill chains: Default VALIDATED (KILL measured), Codex VALIDATED (KILL measured, mean-axis
  jinx + fuel-bait), Gemini = EVADE-lock + beam-shot damage validated (620-645/1000) with the
  complete self-hit taxonomy solved (arming race -> post-launch deceleration; sentry lock ->
  no-lock sentries; pursuit-orbit amplitude -> 2500 m sentries + terminal damping needed).
- LAST OPEN ITEM (diagnosed, patch written in ev-wave10-jinx-boundary): the jinx outruns
  every mode-level boundary guard — apply the tangential-jinx patch (inside the evade block,
  r>5800) then re-run the Gemini matrix.
- Then: H11 Claude self-evade window crossing, H13 universal fuel-bait, H14 SE-spike beats,
  kill-torp PN-style terminal damping (the orbit-amplitude finding).



LATEST: literature-informed mean-axis jinx converted the FULL Codex chain — FIRST CODEX KILL
(v27 matrix, game 6: 306/0 HP, torps 1/8; the jinx survived the whole 8-torp dump, fuel-bait
gate fired on the empty magazine, one aligned fuse-6 kill). Loss modes: pre-fix center-drift
(early game) + seed-dependent pair-leak — both recorded, both engineering. Kill chains now
validated: Default (ev-wave8-default-kill), Codex (ev-wave9-codex-first-kill). Open:
Gemini ambush geometry, Claude basin-crossing, jinx pair-tuning matrix.
External-literature mapping recorded in ev-lit-doctrine-mapping (Ekelund BOTMA observability,
Hughes salvo exchange, two-pursuer pincer evasion) — it directly produced the mean-axis
refinement that closed the pair on the winning geometry.


## Arc verdict (final for this research arc)
Every doctrine component for all four opponents is now measured and recorded; the remaining
work is a FRESH production sub built from this graph (spike evolution refuted as a method:
0-8 matrix, patch-degradation re-confirmed). Read the STATE.md Wave-8/9 blocks + the evidence
nodes below. The 2026-12-10 earlier sections follow unchanged.


## Question
SeaRobots: dominate the four built-ins (>=80% win vs each, 33-game gauntlets, seed 202612).
Cairn: winning-strategy — 24 nodes / 9 evidence, contract OK. Read this first after compaction.

## Where the investigation stands
Two arcs so far:
1. Wave 1-7 (closed 2026-12-02): doctrine-family arc. Verdict: quiet-ambush REFUTED vs
   continuous pingers (TMA span collapse), loud exchange REFUTED (every exchange lost),
   final candidate 3.6% overall — worse than Starter baseline ~10%. Details: wave-7 block in
   STATE.md + ev-wave6/ev-wave7 nodes; wrap-up history preserved in git history of this file.
2. Wave 8 (2026-12-10, ACTIVE): opponent-lock doctrine — per-built-in structural locks derived
   from engine source, validated by throwaway spikes (.evidence/spikes/wave8, direct javac).

## Wave-8 measured verdict (do not re-derive)
- Default lock CONFIRMED: audible zigzag (±40°/5 s) keeps its engine-tracker wiped (q 0.05) ->
  it never reaches ATTACKING -> 0 launches (4 runs). Leak observed only when OUR course went
  straight (zigzag suspended). Kill chain unconverted: it evades our loud torps (4 s sprint +
  40 s parked window is the hit window) + it RAMS (stalks to 500 m, no collision avoidance).
- Gemini: NEVER ping inside 3.6 km (counter-punch = its firing solution; killed us twice).
  Bearing-only pin launches work; pin lock holds ONLY while a pinging torpedo lives near it
  (its 6 launches all fell in pin gaps; 8 pins ≈ 32 min < 120 min match). Kill needs ambush
  on the flee line (away-from-swarm-bearing, 15 m/s at −388, ±8° weave, 11 s EVADE pings).
- Codex: 550 m fire floor real, but the 3600->550 crossing is continuous fire (6-torp magazine
  dumps in ~4-5 min); knife-hold is an END STATE. Approach levers untested: bow-on fire gate
  (≤18-28°), post-launch blind cone (750 ticks), charge-toward-torp defense (head-on hits).
- Claude: 800 m fire floor real; bottom-hug defeats its floor-hugging torpedo ONLY over deep
  flat basins — floor+15 over shoals is a grounding death spiral (0/0 self-kill run).
- NEW ENGINE FACT: TorpedoLaunchCommand.bearing/pitch are DEAD FIELDS — torpedoes always exit
  along the hull (engine reads only fuseRadius + missionData). Align-then-launch is physics.
- Torpedo telemetry: effective 15-19 m/s (not 23), fuel ~250 s, depth-echo noise σ=5% of range
  (clamp depth-chase <700 m), friendly-torp echoes poison locks without classification filter,
  launcher filter must be permanent (Claude self-kill bug class).
- Structural: every lock is real in source, but navigation/terrain killed the spike in ALL four
  modes before opponent doctrine mattered. Conversion = deep-corridor nav + hull-aligned
  launches + filtered torpedoes + per-opponent kill geometry.

## Wave-8 verdict (final, 2026-12-10 evening)
The opponent-lock doctrine is VALIDATED end-to-end: first doctrine KILL vs Default at 29m43
(ev-wave8-default-kill) via lock -> standoff corollary (the TMA wipe blocks Default's firing
AND stalking — the locked side must do the closing) -> pursue-zigzag -> fix-memory fire control
-> align-then-launch -> fuse-6 filtered terminal. hyp-opponent-lock and hyp-oneshot-terminal
are CONFIRMED. What remains between here and >=80% vs each built-in is measured ENGINEERING
(terrain-first path planning, boundary discipline, Gemini pin+ambush geometry, Codex bow-on
approach, Claude basin-gated commit) — one doctrine-unknown remains: q-approach-survivability — surviving the 2800->800 m crossing
vs Claude (v16: killed the spike at 8m48 mid-crossing, one point-blank fuse hit −596) and
3600->550 vs Codex under their salvo cadence; untested levers: basin-corridor bottom-hug
approach, stern-sector aspect management, post-salvo sprint windows, hard late turns vs
Codex terminal. The production sub
(that implements these chains in src/main/java) is a separate work order.

## Wave-9 addendum (2026-12-10, Codex crossing)
- KB distilled: 9 new knowledgebase memories installed from wave-8 (git add when you commit).
- Stern-sector approach REFUTED (its CHASE re-bows onto the pinger; no commit window under fire).
- TERRAIN-MASK approach CONFIRMED as the crossing: masked 6->2.6 km = ZERO Codex launches in
  25 min; unmasked = launches immediate. The mask is the approach doctrine vs Codex.
- Endgame dash REFUTED: perpendicular sprint eats a 2x376 salvo pair (its terminal solves
  intercepts on a 14 m/s target). Remaining: shadow re-entry via its orbit sweep (creep the
  reopened corridor), late vertical dodge, blind-cone counter-fire.
- Spike engineering lessons (in the trail evidence nodes): absolute fix positions, persistent
  motion fields, search phases (spawn shadow pockets acquire nothing at drift).

## Wave-9 Codex thread — structurally solved (2026-12-10 late)
The full crossing picture, all measured (ev-wave9-* evidence nodes):
- Mask approach: 0 Codex launches over 25 min of closing (6->2.6 km). One mask flicker = one
  fix = full 8-torp dump (its fire gate needs its own active fixes; its rally makes it
  passively deaf; outside 3600 m it cannot launch AT ALL — immune bubble).
- Sustained perpendicular sprint: dies 4/4 to synchronized 2x376 pairs.
- JINX (random reversals ~4.4 s, ±105 deg, alternating terrain-clamped depth bands): defeats
  5/8 of the magazine (3 fuel-starved at 1.7 m/s); ONE pair lands -757 at a jinx-reversal
  moment (margin = exactly one pair at 1000 HP); second 3-torp wave kills at 243 HP.
- Fuel-bait validated as structure: count enemy torpedoes via explosionEvents(!ownTorpedo);
  a survived dump = an empty Codex = free kill (bait-complete gate: >=6 spent + 240 s quiet).
- ONE open parameter: jinx-phase robustness vs synchronized pairs (randomize reversal timing;
  never reverse into the intercept). Needs a multi-seed matrix (single games are noise).
- Spike engineering: evade depth commands MUST be terrain-clamped (unclamped -80/-350 ground
  the hull at 333 HP while all 8 torps missed); ring-station selection must cover the RALLY
  lane too, not just the orbit ring; immune-bubble retreat goes INTO the deep basin, never
  raw radial-out across shoals.

## Roundtrip 3 (v46-v47): third self-hit mechanism SOLVED via direct telemetry
The [W8T] single-game instrumented run decoded the last signature: torpedo pure-pursuit at
20 m/s ORBITS its aim point at ~300-450 m amplitude (turn-radius-limited, never settles;
the loiter never engaged). The orbit band swept our drifting hull near the rear sentry
point — recorded as find-pursuit-orbit-amplitude (it also explains kill-torp terminal
sweeps near targets and demands PN-style rate damping for accurate kills — pure pursuit
with saturated rudder is a wide orbit, not a point strike). Fixes in the spike: sentry
point 2500 m rear (the EVADE lock is map-wide, distance irrelevant), loiter trigger <800.
Remaining Gemini losses: boundary forfeits + edge-compressed geometry — the production fix
(inward guard from r>5500, current-compensated — the CurrentField is known input) is the
next queued experiment.

## Roundtrip 2 (v42-v45b): beam shot CONNECTS; sentry-lock fixed; one signature left
- BEAM SHOT validated as the kill geometry: fire at closest approach (450-900 m) from the
  offset ambush — Gemini took 355-380 damage back-to-back (620-645/1000 at game end).
- SENTRY-LOCK bug: the 25-s hemisphere-filter expiry let sentries lock Gemini and chase
  through our hull; sentries now never lock (mode 'p' skips echo selection entirely).
- UNDIAGNOSED (bounded): one seed still self-fuses the sentry at 31 s from a shallow
  launch — next step: single-game [W8T] telemetry observation run.
- Boundary guards fire too late vs 5+ m/s currents (2 forfeits) — production: inward guard
  from r>5500, current-compensated (CurrentField is known input).

## Wave-10 session end (Gemini roundtrips, honest state)
Six iterations on hyp-gemini-pinned-ambush (v28-v33, all recorded in ev-wave10-gemini-sentry):
- VALIDATED: quiet opening (Gemini fire halved), sentry-pin EVADE lock (0 launches while
  pinned — the pin parks and pings; proximity never needed), envelope discipline (every
  fire gate has a max range — Claude 2800/Codex 3600/Gemini 3600/Default 2500 — the
  universal immune bubble), active probes defeat silence (only terrain/pins defend).
- SELF-HIT MYSTERY SOLVED (v36-v41 roundtrips; ev-wave10-selfhit-taxonomy): three
  engine-mechanical mechanisms — (1) the launch arming race (muzzle-clear 3.6 s vs fuse
  arms 5 s; counter: post-launch deceleration — also applies to kill torps; v15's Default
  kills survived on luck), (2) tube-ride bow rotation (counter: hold heading 10 s),
  (3) corridor sharing (kill torps fused on our hull at 4.7-13 m; counters: 800-1600 band,
  receding-only fire, frozen offset ambush, rear sentry + sprint delay — sentry self-hits
  GONE; remaining: post-fire perpendicular-only maneuver + deconfliction layer for the
  production sub). The PROXIMITY FUSE prints (hull+distance) are the instrument.
- OLD NOTE (superseded): the sentry pin returns to detonate near the launcher
  11-25 s post-launch via the MECHANICAL proximity fuse (engine-side, unfilterable);
  behind/perpendicular/sentry-aligned placements all reproduce (-660/-223/-128). Bounded
  debug: single-game instrumented run logging pin-vs-own geometry for the first 30 s;
  leading suspect: the loiter circle sweeping back across a slow-creeping hull.
- Untested hypotheses on deck: H11 (Claude self-evade window crossing), H13 (universal
  fuel-bait), H14 (jinx SE-spike beat resets), jinx pair-tuning matrix.
Graph: 31 nodes / 18 evidence, contract OK. KB: 12 memories staged for commit.

## Next step (pick up here)
Integrated doctrine spike (v11): deep-corridor navigation (basin-gated bottom-hug, shoal
avoidance at transit speed), align-then-launch state machine, one-torp-at-a-time with
classification filters, per-opponent: Default parked-window kill, Gemini pin+ambush cycle,
Codex bow-on-managed approach, Claude under-800 commit. Then 12-seed matrices, then 33-game
gauntlets (12-game samples are noise — wave-7 lesson).

## Artifacts
- Spike sources: .evidence/spikes/wave8/spike/wave8/{Wave8Spike,Wave8SpikeTorpedo}.java (throwaway,
  System.out instrumented, NOT league-legal). Logs: .evidence/spikes/wave8/*.log.
- Engine sources: .evidence/sources/engine (0.1.4). Jars in ~/.m2 (0.1.4).
- Harness: javac --release 25 -proc:none -cp api.jar -d classes; java LeagueSparringRunner
  --sub FQCN --vs <default|gemini|codex|claude> --games N --threads N --combat-minutes M --seed S.
- Opponent intel: .evidence/intel/cards/*.md; graph nodes in ~/.cairn (see INDEX).

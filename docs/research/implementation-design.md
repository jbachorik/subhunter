# SubHunter — Implementation Design (from the winning-strategy investigation)

This is the production build order, distilled from a ~120-generation measured
investigation. Every claim below is backed by a knowledgebase memory or the
research artifacts in `docs/research/`. Sources of truth:

- `.knowledgebase/memories/` — 27 distilled engine facts + doctrine cores
- `docs/research/*.md` — the per-opponent behavior cards + the full strategy wrap-up
- `docs/research/reference-impl/` — the research spike sources (throwaway; study,
  do not copy: they accumulated shared-code drift, see `hyp-claude-self-evade-window`)

## The architecture: universal floor + opportunistic dispatch

The opponent pool is OPEN (any controller may be loaded) and identity is
unavailable at runtime. Three layers:

1. **Universal floor (always on, identity-free)** — the primary doctrine:
   - quiet opening: no blind pings (every ping gifts the listener our bearing)
   - bubble discipline: active pings only outside 3600 m of unresolved contacts
     (the max observed fire gate — `find-fire-gate-envelope`)
   - boundary guards: inward steer from r>5500 at full throttle (currents run
     5+ m/s; guards must be INSIDE the jinx/evade paths — mode-level guards lose)
   - terrain-safe navigation: conservative depths for transits (900 m lookahead,
     130 m clearance), tight depths for combat postures (phase-dependent rules)
   - every own torpedo: EOL self-detonation as the FIRST statement of onTick
     (a fuel-dead hulk stays alive with an armed fuse — a drifting mine)
   - every own torpedo: lock-delta lead-pursuit terminal (pure pursuit orbits at
     300-450 m amplitude and loses close exchanges)
   - honest launch counter: an increase in simultaneous enemy torpedo contacts
     beyond the match max-so-far is a launch (detonation events undercount —
     fuel-starved torps die without an explosion)
   - fuel-bait kill gate: >=6 enemy launches + no live threats + a FRESH fix
     (ping immediately before the shot; the dumped target drifts) -> align +
     fire the lead fuse-6 terminal
   - the mean-axis jinx vs any torpedo threat (perpendicular to the SE-weighted
     mean of all torpedo contacts, hash-randomized reversal beats, same-side
     jitter, boundary-aware tangential mode past r=5800)

2. **Behavioral classification (observables only, measured limits)**:
   - PRIMARY signal: launch-range memory + launch TEMPO (code-structural):
     first launch ranges and tempo are geometry-dependent — do not trust
     single-seed constants; use tempo ranking (low=Gemini-class, mid=Claude,
     high=Codex) as weak priors only
   - the ONE robust identity-free signal: Default-class never launches at a
     quiet-ish drifter (absence of launches, n=4/4 across seeds)
   - the bounded probe (one sentry pin at the first fix, 15-s pings, observe
     5-10 min, return behind the bubble) yields four distinct response
     signatures: suppression (Gemini-like), counter-punch-at-pinger (Codex-like),
     silent-close-through-pairs (Claude-like), no-response (Default-like)
   - passive contact statistics (first-contact time, duty cycle, SE patterns)
     are WEAK PRIORS ONLY: the opponents are adaptive; single-seed separations
     were posture artifacts (refuted at multi-seed)
   - AMBIGUITY RULE: two independent signals must agree before any per-class
     dispatch; else stay on the floor

3. **Per-class doctrine chains (opportunistic upgrades)**:
   - Claude-like: basin-gated bottom-hug (local floor+100, a 150-m glance — NOT
     +15), press in under the 800 m fire floor (the sanctuary: it cannot launch
     inside), align-then-launch, lead terminal
   - Default-like: TMA-denial basin ambush (audible zigzag wipes its tracker;
     the lock is drift-proof), fire at fixes in the 700-1200 m band
   - Codex-like: mask where terrain corridors exist (greedy occluded descent —
     the mask suppresses its launches to ZERO), floor posture where they do not
   - Gemini-like: draw-play — clock-gated pin bursts (each pin buys a ~30 s
     EVADE pulse that crashes its TMA; recovery ~60 s), any-SE flare bearings
     for pin anchors (SE carries NO range information), layer-side stationing,
     survive the 90 minutes

## Known limits (measured, do not re-derive)

- No measured posture beats Gemini-class's close-range pair exchange (jinx,
  boundary-tangent, vertical dodge all refuted; the thermocline layer-cross
  dodge dies by arithmetic: 6-24 dB penalty vs ~136-160 dB terminal active SE).
- Passive fingerprints do NOT separate classes (multi-seed refuted).
- Launch-range constants are geometry-dependent (multi-seed refuted).
- The classifier window is bounded by the first enemy launch (1m14-25m00 across
  the record).

## Build order

1. Universal floor (the whole layer 1) + the league-legal sparring harness.
2. Multi-seed validation: the floor alone vs each built-in (the floor must
   survive, not win — the 90-min draw is the guarantee).
3. The classifier (layer 2) with per-seed response validation.
4. The per-class chains (layer 3), rebuilt from the recorded parameters in the
   memories — NOT from the drifted spike sources.
5. Regression discipline: ALL modes' matrices run together whenever shared code
   changes (the drift-vs-rebuild lesson, measured twice).

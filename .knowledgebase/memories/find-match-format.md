---
id: find-match-format
title: League match format and CPU guardrails
kind: finding
tags: [match-rules, guardrails, cpu]
applies_to: [src/main/java/**]
source: winning-strategy/find-match-format
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# League match format and CPU guardrails

Proven from source (searobots-engine 0.1.4, LeagueSparringRunner).

- `LeagueSparringRunner` = the `mvn -Pmatch33` runner. Best-of-33 per opponent; **even games
  swap spawn slots** (slot fairness). Master seed derives per-game seeds; default 120 combat
  minutes = 360,000 ticks at 50 Hz.
- Outcome per game (`runSingleGame`): opponent hp≤0 or forfeited → WIN (reason KILL or FORFEIT);
  both alive at timeout → DRAW/TIMEOUT; both dead → MUTUAL (draw-ish); no draws count as wins.
- `ControllerLimits.leagueDefaults()` (`SimulationLoop`): **forfeit on any controller exception**;
  **per-tick CPU soft limit 250 ms** (5 overruns allowed, then forfeit); **cumulative 30 s CPU per
  match** (sub + its torpedoes share the budget) → forfeit when breached. CPU is measured via
  ThreadMXBean per sub incl. torpedo controllers.
- Torpedoes: `MatchConfig.withDefaults` = 8 per sub, per-launch fuse radius clamped to [5, 30] m.
- Match duration in match33 is `--combat-minutes 120` overridable via `-DcombatMinutes`.

Consequence: a sub that throws uncaught exceptions or burns >30 s CPU total loses by forfeit;
algorithms must be CPU-cheap (≈30 s budget across a 2-hour match ⇒ amortized ~0.6% of one core).

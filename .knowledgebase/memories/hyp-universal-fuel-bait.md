---
id: hyp-universal-fuel-bait
title: SeaRobots universal fuel-bait: any dumped magazine disarms its owner; a lead-pursuit terminal converts before the dump even matters
kind: finding
tags: [searobots, fuel-bait, magazine, universal, doctrine, terminal]
applies_to: [src/main/java/**]
source: winning-strategy/hyp-universal-fuel-bait
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---


# SeaRobots universal fuel-bait: any dumped magazine disarms its owner; a lead-pursuit terminal converts before the dump even matters

All built-ins carry 8-10 torpedoes, no resupply. Two independent dump-survival->kill
conversions were measured (Codex: survived the full 8-torp dump at 306 HP -> killed the
empty sub; Claude: survived 6 spent at 193 HP -> the kill converted). With a lead-pursuit
terminal the dumps mostly stop mattering (the terminal converts the exchange before the
magazine race). THE DOCTRINE: fuel-bait is the FALLBACK layer — survive the dump with
the evasion stack (jinx + hug + boundary discipline), then the empty opponent is a free
kill on a fresh fix.

Instrumentation caveats (measured):
1. Detonation-event counting (explosionEvents, !ownTorpedo) UNDERCOUNTS the dump —
   fuel-starved torpedoes die via kill() with no explosion event, and they are the
   majority of a long-range dump. Count LAUNCHES instead: an increase in simultaneous
   enemy torpedo contacts beyond the match max-so-far is a launch (a raw tick-over-tick
   delta overcounts — contacts drop out and re-appear with signal-excess fluctuations;
   only the match-max increase is a true launch).
2. Fire the bait-kill on a FRESH fix only (ping immediately before the shot; the
   dumped target drifts post-dump — a fix even 90 s old misses at 1200+ m).
Falsifier: an opponent with magazine resupply or a hidden regen mechanic (none found in
the built-ins' source).

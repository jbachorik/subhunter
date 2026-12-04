---
id: find-terrain-lethality
title: Terrain is the first-order killer: grounding loops, depth-clamp traps, boundary forfeits
kind: finding
tags: [terrain, grounding, beaching, damage, navigation, boundary]
applies_to: [src/main/java/**]
source: winning-strategy/find-terrain-lethality
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Terrain is the first-order killer: grounding loops, depth-clamp traps, boundary forfeits

Measured across 20+ wave-8 spike games (all four modes) — terrain killed or crippled our sub
in EVERY mode before opponent doctrine mattered; no enemy torpedo ever hit us in most runs.
1. GROUNDING LOOP: once the hull rests on a shoal (z~0 over floor > -40), speed collapses
   (~0-5 m/s), depth control loses authority, and repeated scraping impacts grind the hull
   (observed 1000->0 over ~20 min with the opponent untouched; per-event damage -1..-630).
   HullContactSolver resolves terrain penetration by pushing the sub UP (setZ +=
   terrainPenetration) — a beached hull cannot dive out through the floor.
2. DEPTH-CLAMP TRAP: commanding floor+clearance over a shoal pushes the commanded depth above
   the -35 surface clamp; the sub is forced to hug the surface over shallow banks and scrapes
   on steep flanks. Bottom-hug doctrines are BASIN-GATED: floor+15 is only valid over deep
   (> ~-280) flat floor (measured: Claude-mode floor+15 grounding death spiral, 0/0 loss).
3. TRANSIT SCRAPING: a 100-500 m lookahead with clearance 75-100 m is insufficient at 7-13
   m/s over steep Perlin banks (-60..-290 per event even when not grounded); deepest-water
   sector steering (12 sectors @ 600 m) follows deep channels but can lead INTO shoal
   labyrinths and away from the objective (measured: pursuit overridden into a deep channel,
   60-min draw).
4. BOUNDARY FORFEIT: evade/anti-ram sprints (perpendicular, full throttle, 30 s) can exit the
   7000 m battle circle -> forfeit (measured once). Boundary pull must precede sprint exits.
Design consequence for the production sub: terrain-first path planning (deep-corridor mask
from the full TerrainMap, basin-to-basin waypoints, clearance >= 100 m at transit speed,
shoal avoidance as a hard constraint on any loiter/station point) is a prerequisite for ANY
doctrine; a 12-sector local gradient is not sufficient.
[proven:experiment] .evidence/spikes/wave8/v4-v16 logs (HP DROP attribution lines carry
pos/floor/clearance); [proven:source] HullContactSolver.resolve terrain penetration block.

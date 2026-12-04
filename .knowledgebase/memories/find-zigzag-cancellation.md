---
id: find-zigzag-cancellation
title: Zigzag controllers must gate on base-course alignment or the rudder cancels itself
kind: finding
tags: [zigzag, steering, rudder, wipe, controller, trap]
applies_to: [src/main/java/**]
source: winning-strategy/find-zigzag-cancellation
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# Zigzag controllers must gate on base-course alignment or the rudder cancels itself

Measured (wave-8 spike v1: sub held spawn heading 150 deg for 160 s while commanded
256/336 deg, sailed onto an island; fixed and re-measured):
Commanding desired = base ± 40 deg while the hull is still FAR from base alternates the
shortest-path error sign every flip (e.g. heading 150, base 296.6: +106.6 vs -173.4) — full
starboard rudder for 5 s, then full port for 5 s: the boat oscillates near its old heading and
never converges. The TMA-denial wipe then silently stops (straight running lets the enemy's
tracker q build — measured as Default's single launch leak in v13).
Design rule for the production wipe controller: only apply the ±heading flip once
|shortestAngle(current, base)| < ~45 deg; until then steer plain base. Same trap applies to
any alternating-course pattern generator (orbit tangents, pursuit zigzags): check the
alternating commands don't straddle ±180 deg from the current heading.
[proven:experiment] .evidence/spikes/wave8/smoke-default-2g.log (heading 150 deg frozen,
beaching) vs all later runs with the alignment gate.

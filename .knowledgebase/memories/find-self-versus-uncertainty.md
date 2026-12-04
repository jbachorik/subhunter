---
id: find-self-versus-uncertainty
title: What the API gives you per tick (and what it withholds)
kind: finding
tags: [sensors, api, tracking]
applies_to: [src/main/java/**]
source: winning-strategy/find-self-versus-uncertainty
status: active
recorded: 2026-12-04
valid_at: 2026-12-04
---



# What the API gives you per tick (and what it withholds)

Proven from source (`SubmarineInput`, `SubmarineOutput`, `TorpedoInput/Output`, `ContactTracker`).

SubmarineInput per tick: exact self pose/velocity/hp/torpedoesRemaining; full terrain; thermal
layers; current field; passive sonar contacts (bearing, measured SE, engine-TMA estimated range +
rangeUncertainty, solutionQuality, estimatedHeading, estimatedSpeed(blade-rate), estimatedDepth,
classification); own active returns (exact-ish range ±2%, bearing noise, depth estimate);
explosion events (bearing/range of each nearby detonation, owner flag); own ping cooldown.

SubmarineOutput per tick: rudder, stern planes, throttle (slew-limited 0.25/tick→4 s full power),
ballast, engine clutch (−15 dB when disengaged+zero throttle), activeSonarPing (5 s cooldown),
launchTorpedo(bearing, pitch, fuseRadius, missionData), viewer-publish hooks (no gameplay effect).

Torpedo: own controller instance per launch (createTorpedoController), gets passive contacts +
own 1 s-cycle active returns, fuelRemaining, rudder/planes/throttle, detonate(). Torp CPU counts
against the owner's 30 s budget. `missionData` (≤4096 chars) is passed from launch command to
the torpedo controller — a side-channel for target parameters (e.g. firing solution) at launch.

Consequence (inferred): the engine's ContactTracker already does bearing-only TMA fusion — the
quality of MY kill chain hinges on (1) driving legs that let TMA converge (cross-track maneuvering),
(2) firing geometry, (3) torpedo terminal homing — all of which MY code can push far past what the
built-ins plausibly do (to be validated by q-opponent-tactics).

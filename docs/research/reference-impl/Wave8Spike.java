package spike.wave8;

import se.hirt.searobots.api.MatchContext;
import se.hirt.searobots.api.Pose;
import se.hirt.searobots.api.SonarContact;
import se.hirt.searobots.api.SubmarineController;
import se.hirt.searobots.api.SubmarineInput;
import se.hirt.searobots.api.SubmarineOutput;
import se.hirt.searobots.api.TerrainMap;
import se.hirt.searobots.api.TorpedoController;
import se.hirt.searobots.api.TorpedoLaunchCommand;
import se.hirt.searobots.api.Vec3;

import java.util.Locale;

/**
 * WAVE 8 RESEARCH SPIKE (v12) — throwaway instrumented controller, NOT league-legal code.
 * Validates hyp-opponent-lock chains per opponent via -Dwave8.mode=<default|gemini|codex|claude>.
 * Logs via System.out (spikes only). All steering constants follow the wave-8 measured facts.
 */
public class Wave8Spike implements SubmarineController {

	private static final String MODE = System.getProperty("wave8.mode", "default");
	private static final double FUSE = 6.0;
	private static final long PING_INTERVAL = 750; // 15 s blind ping (free vs Default)

	private MatchContext ctx;
	private TerrainMap terrain;
	private long lastPing = -10000;
	private long lastLaunch = -10000;
	private long zigSign = 1;
	private long lastZigFlip;
	private int launches = 0;
	private int enemyTorpContacts = 0;
	private int explosionsSeen = 0;
	private double lastHp = 1000;
	private int hpDrops = 0;
	private int fixTicks = 0;
	private long lastFixLog = -1000;
	// fix memory (fire control): the active return exists only on the tick after our ping;
	// the tracker's pingFixFactor keeps the fix meaningful for 60 s — remember it
	private double memBrg = Double.NaN, memRange = Double.NaN;
	private long memTick = -100000;
	private double lastFixPosX, lastFixPosY;
	private double lastMotionHeading = Double.NaN;
	private double ringR = -1, staX, staY;
	private int ringConfirm;
	private long lastRingObsTick = -100000;
	private double memTX, memTY;
	private long lastFixPosTick = -100000;
	private boolean lastFixPosValid;
	private int ourTorpsInFlight = 0;
	private long lastThreatSeen = -10000;
	private int evadeSign = 1;
	private double spawnX, spawnY;
	private double basinX = Double.MIN_VALUE, basinY, basinFloor;
	private long lastGeminiPingTick = -1;
	private double lastFleeBearing = Double.NaN;
	private boolean claudePress; // v81: sanctuary press-in active (bottom-hug IS the dodge)
	private double claudeApprBrg = Double.NaN; // v94: phantom-filter bearing memory
	private double memTZ = -200; // v103: the fix target's depth (layer-side stationing)
	private long lastFlareLogTick; // H15: mode-agnostic contact-pattern logging
	private double lastThreatSE; // H14: SE-spike detection for jinx beat resets
	private long beatEpoch; // H14: the jinx beat clock restarts at SE spikes
	private boolean claudeApprConf; // v94: bearing corroborated twice -> sprint allowed
	private int geminiPingCount = 0;
	private int enemyTorpsExpended = 0;
	private int enemyTorpsLaunched = 0; // H18: launch counting (detonations miss fuel-starved torps)
	private int lastEnemyTorpCount;
	private int maxSimulEnemyTorps; // v111: dedup — count only beyond the match max
	private double pinOriginX, pinOriginY;
	private double lastLaunchBrg;
	private double ambX = Double.NaN, ambY = Double.NaN;
	private double lastFixRange = -1;
	private double minRange = Double.MAX_VALUE;
	private long minRangeTick = -100000;
	private int killLaunches;
	private long lastDetTick = -100000;

	@Override
	public String name() {
		return "Wave8Spike-" + MODE;
	}

	@Override
	public String shortName() {
		return "W8";
	}

	@Override
	public void onMatchStart(MatchContext context) {
		this.ctx = context;
		this.terrain = context.terrain();
		this.basinX = Double.MIN_VALUE;
		System.out.printf("[W8] mode=%s matchStart rated=%s%n", MODE, ctx.config().ratedDepth());
	}

	@Override
	public TorpedoController createTorpedoController() {
		return new Wave8SpikeTorpedo();
	}

	@Override
	public void onTick(SubmarineInput input, SubmarineOutput output) {
		long tick = input.tick();
		var self = input.self();
		var pos = self.pose().position();
		double heading = self.pose().heading();
		if (tick == 0) {
			spawnX = pos.x();
			spawnY = pos.y();
		}

		// instrumentation: enemy torpedo contacts, explosions, hp drops (with attribution fields)
		int nowEnemyTorps = 0;
		for (SonarContact c : input.sonarContacts()) {
			if (c.classification() == SonarContact.Classification.TORPEDO) {
				enemyTorpContacts++;
				nowEnemyTorps++;
			}
		}
		// H18 LAUNCH COUNTING: detonation events miss fuel-starved torps (kill() fires no
		// explosion) — the majority of a long-range dump. Each INCREASE in simultaneous
		// enemy torp contacts = a launch; the dump threshold is launches, not detonations.
		if (nowEnemyTorps > maxSimulEnemyTorps) { // v111: only a NEW match-max is a launch
			enemyTorpsLaunched += nowEnemyTorps - maxSimulEnemyTorps;
			maxSimulEnemyTorps = nowEnemyTorps;
			System.out.printf("[W8] enemy torp launch detected t=%.1f launched=%d%n",
					tick / 50.0, enemyTorpsLaunched);
		}
		lastEnemyTorpCount = nowEnemyTorps;
		for (var e : input.explosionEvents()) {
			explosionsSeen++;
			ourTorpsInFlight = 0; // any detonation resets the single-torp gate
			if (!e.ownTorpedo()) {
				enemyTorpsExpended++; // FUEL-BAIT: every enemy torpedo spent is one it cannot fire again
			}
			lastDetTick = tick;
		}
		if (tick - lastLaunch > 15000) {
			ourTorpsInFlight = 0; // 300 s max torpedo runtime — it is dead
		}
		if (self.hp() < lastHp - 1) {
			double fl = terrain.elevationAt(pos.x(), pos.y());
			System.out.printf("[W8] t=%.1fs HP DROP %d -> %d pos=(%.0f,%.0f,%.0f) floor=%.0f spd=%.1f hdg=%.0f%n",
					tick / 50.0, (int) lastHp, self.hp(), pos.x(), pos.y(), pos.z(), fl, self.surgeSpeed(),
					Math.toDegrees(heading));
			hpDrops++;
		}
		lastHp = self.hp();

		// H15 FINGERPRINT LOGGER (q-opponent-agnosticism): the best SUB-classified contact
		// every 2 s, any SE, any mode — the raw dataset for the runtime behavioral
		// classifier (cadence/SE-pattern separates the classes; identity is unavailable)
		SonarContact anySub = bestSubContact(input);
		if (anySub != null && tick - lastFlareLogTick > 100) {
			lastFlareLogTick = tick;
			System.out.printf("[W8F] t=%.1f brg=%.1f se=%.1f v=%s%n", tick / 50.0,
					Math.toDegrees(anySub.bearing()), anySub.signalExcess(),
					Double.isFinite(anySub.estimatedSpeed()) ? String.format("%.1f", anySub.estimatedSpeed()) : "-");
		}

		// per-tick fix capture (active returns exist only on the tick after our ping)
		SonarContact fixNow = bestActiveReturn(input);
		if (fixNow != null) {
			fixTicks++;
			memBrg = fixNow.bearing();
			memRange = fixNow.range();
			memTick = tick;
			// ABSOLUTE target position at the fix tick — recomputing it later from the CURRENT
			// own position smears it by our own transit motion (measured: 330 m "jumps")
			memTX = pos.x() + Math.sin(fixNow.bearing()) * fixNow.range();
			memTY = pos.y() + Math.cos(fixNow.bearing()) * fixNow.range();
			if (Double.isFinite(fixNow.estimatedDepth()))
				memTZ = fixNow.estimatedDepth(); // v103: layer-side stationing anchor
			if (tick - lastFixLog >= 100) {
				System.out.printf("[W8] FIX t=%.1fs brg=%.0f r=%.0f se=%.0f q=%.2f d=%.0f%n", tick / 50.0,
						Math.toDegrees(fixNow.bearing()), fixNow.range(), fixNow.signalExcess(),
						fixNow.solutionQuality(), fixNow.estimatedDepth());
				lastFixLog = tick;
			}
		}

		// per-5s status line
		if (tick % 250 == 0) {
			SonarContact best = bestSubContact(input);
			System.out.printf(
					"[W8] t=%.1fs pos=(%.0f,%.0f,%.0f) hdg=%.0f spd=%.1f hp=%d torps=%d launches=%d enemyTorpCt=%d expl=%d hpDrops=%d fixTk=%d%n",
					tick / 50.0, pos.x(), pos.y(), pos.z(), Math.toDegrees(heading), self.surgeSpeed(), self.hp(),
					self.torpedoesRemaining(), launches, enemyTorpContacts, explosionsSeen, hpDrops, fixTicks);
		}

		// common evade: MEAN-AXIS jinx (ev-lit-doctrine-mapping #3) — perpendicular to the
		// SE-weighted mean bearing of ALL torpedo contacts, sign fixed per dump (never cross
		// the pincer axis), hash-randomized reversal beats
		SonarContact threat = nearestTorpedoContact(input);
		double meanAxis = Double.NaN;
		{
			double sx = 0, sy = 0;
			for (SonarContact c : input.sonarContacts()) {
				if (c.classification() == SonarContact.Classification.TORPEDO) {
					double w = Math.max(1, c.signalExcess());
					sx += Math.sin(c.bearing()) * w;
				sy += Math.cos(c.bearing()) * w;
				}
			}
			if (sx != 0 || sy != 0)
				meanAxis = Math.atan2(sx, sy);
		}
		boolean threatClose = threat != null && (threat.signalExcess() > 30
				|| (threat.range() > 0 && threat.range() < 1200));
		// CLAUDE OVERRIDE (v81, v80-diag game-3): during the sanctuary press-in the
		// bottom-hug at floor+15 IS the measured vertical defense vs Claude's floor-hugging
		// torps; the generic jinx abandons that band and stalls the crossing at ~2000 m
		// for 600+ s. antiClaude clears the flag each tick it presses; when set, skip the
		// jinx entirely and let the press-in run.
		if (threatClose && claudePress) {
			claudePress = false; // one-shot: antiClaude re-sets it on its next press tick
			threatClose = false;
		}
		if (threatClose) {
			if (tick - lastThreatSeen > 500) {
				evadeSign = -evadeSign;
				lastThreatSeen = tick;
				System.out.printf("[W8] EVADE torp brg=%.0f r=%.0f se=%.0f%n", Math.toDegrees(threat.bearing()),
						threat.range(), threat.signalExcess());
			}
			if (tick - lastThreatSeen < 1500) {
				// v24 JINX: pseudo-random course/depth changes every ~4-9 s — a sustained
				// perpendicular sprint is a solvable constant-bearing for a predicted-intercept
				// terminal (measured: 4/4 dump deaths); the jinx breaks the velocity estimate
				// hash-randomized reversal timing: a fixed beat can sync with synchronized pair
				// arrivals (measured: the one pair hit landed at a reversal moment)
				// (H14 SE-spike beats REFUTED vs Claude's pairs: 4-8 vs the v90 baseline 5-7 —
				// the spike resets disturb the jinx timing more than the pairs cost; v100 final)
				long beat = 180 + ((tick * 2654435761L) >>> 28) % 120; // 180-300 ticks pseudo-random
				long phase = (tick / beat) % 4;
				// same-side jitter only (-105..+105 around the perpendicular, never crossing the
				// mean axis): the pincer stays on one beam
				double jitter = Math.toRadians(phase * 70 - 105);
				double axisBase = Double.isFinite(meanAxis) ? meanAxis : threat.bearing();
				double away = axisBase + Math.PI / 2 * evadeSign + jitter;
				// BOUNDARY-AWARE JINX: the evade outruns every mode-level guard (measured: a
				// 250-s jinx carried the sub 2 km past r=5500 to forfeit) — near the boundary,
				// jinx tangentially to the inward radius (no outward radial component)
				if (Math.hypot(pos.x(), pos.y()) > 5800) {
					away = Math.atan2(-pos.x(), -pos.y()) + Math.PI / 2 * evadeSign;
				}
				double fl = terrain.elevationAt(pos.x(), pos.y());
				// VERTICAL DODGE (v64, lever #3e-d): at <1200 m the PN terminal needs <6 m SLANT
				// to fuse — commit to the vertical extreme AWAY from the torpedo's estimated
				// depth (its depth-correction lags; the fuse is 3D slant, a 150+ m separation
				// beats it even on a perfect horizontal intercept). Start at 1200 m: 50 s out,
				// a 150 m cut at ~5 m/s vertical completes in ~30 s.
				boolean deep = (tick / 440) % 2 == 0;
				double evadeDepth = deep ? Math.max(fl + 60, -350) : -80;
				if (threat.range() > 0 && threat.range() < 1200
						&& Double.isFinite(threat.estimatedDepth())) {
					if (threat.estimatedDepth() > -200) {
						evadeDepth = Math.max(fl + 60, -380); // torp high/upper: go DEEP
					} else {
						evadeDepth = Math.min(-60, fl - 40); // torp deep: climb SHALLOW
					}
				}
				// terrain clamp: raw evade depths over shoals ground the hull mid-jinx (measured:
				// 333 HP ground away in -1..-10 increments while dodging 8 torpedoes successfully)
				evadeDepth = safeDepth(tick, pos, away, evadeDepth);
				steer(output, self.pose(), away, evadeDepth, 1.0);
				output.setBallast(deep ? 0 : 1);
				return;
			}
		}

		// post-launch DECELERATION (v36, find-tube-launch-clearance-race): muzzle-clear is
		// ~3.6 s after the command (door 1 s + 7.8 m slide at 3 m/s) but the fuse arms at
		// 5 s and the owner-skip window ends with it — at the first armed check the pin is
		// ~4-8 m past our bow, inside any fuse radius. The race is won by our DECELERATION:
		// clutch out, zero throttle, hold the launch heading 10 s (adds ~5-10 m separation).
		// Never turn during the ride (the exit vector follows the current bow) and never
		// sprint (the wave-10 "self-hits" were exactly this race, lost).
		if (lastLaunch > 0 && tick - lastLaunch < 500) {
			output.setEngineClutch(false);
			output.setThrottle(0);
			output.setRudder(0);
			double depthError = safeDepth(tick, pos, lastLaunchBrg, -260) - pos.z();
			output.setSternPlanes(Math.clamp(depthError / 200.0, -0.3, 0.3));
			output.setBallast(0.5);
			return;
		}

		switch (MODE) {
			case "default" -> antiDefault(tick, input, output, pos, heading);
			case "gemini" -> antiGemini(tick, input, output, pos, heading);
			case "codex" -> antiCodex(tick, input, output, pos, heading);
			case "claude" -> antiClaude(tick, input, output, pos, heading);
			case "probe" -> antiProbe(tick, input, output, pos, heading);
			default -> steer(output, self.pose(), heading, safeDepth(tick, pos, heading, -200), 0.4);
		}
	}

	// ── H17 PROBE MODE: the classification experiment. Quiet creep to the center,
	//    blind pings ONLY from outside the 3600 immune bubble (find-fire-gate-envelope),
	//    ONE sentry pin at the first fix, then pure observation: the opponent's response
	//    fingerprint (EVADE-shift / launch-at-pin / silent-continue) for the classifier.
	private boolean probeLaunched;
	private long probeTick = -1;
	private void antiProbe(long tick, SubmarineInput input, SubmarineOutput output, Vec3 pos, double heading) {
		var self = input.self();
		SonarContact best = bestSubContact(input);
		double bestR = best != null && best.range() > 0 ? best.range() : Double.POSITIVE_INFINITY;
		// quiet boundary-guarded creep toward the center
		double rB = Math.hypot(pos.x(), pos.y());
		if (rB > 5500) {
			double inBrg = Math.atan2(-pos.x(), -pos.y());
			steer(output, self.pose(), inBrg, safeDepth(tick, pos, inBrg, -240), 0.95);
			return;
		}
		// H17 KEEP-PINGING PROTOCOL (v106 lesson): each class's RESPONSE to being pinged
		// IS the fingerprint (EVADE+suppress / counter-punch-at-ping / silent-stalk-pairs)
		// — the immune-bubble rule blinded the probe exactly when the stalker closed
		if (!probeLaunched && input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 750) {
			output.activeSonarPing();
			lastPing = tick;
			System.out.printf("[W8PROBE] ping t=%.1f bestR=%s%n", tick / 50.0,
					best == null ? "-" : String.format("%.0f", bestR));
		}
		// one pin at the first usable fix
		if (!probeLaunched) {
			SonarContact fix = bestActiveReturn(input);
			if (fix != null && fix.range() > 200 && fix.range() < 4000 && self.torpedoesRemaining() > 0) {
				memTX = pos.x() + Math.sin(fix.bearing()) * fix.range();
				memTY = pos.y() + Math.cos(fix.bearing()) * fix.range();
				memTZ = Double.isFinite(fix.estimatedDepth()) ? fix.estimatedDepth() : -200;
				double brg = Math.atan2(memTX - pos.x(), memTY - pos.y());
				double hdgErr = Math.abs(shortestAngle(heading, brg));
				if (hdgErr > Math.toRadians(10)) {
					steer(output, self.pose(), brg, safeDepth(tick, pos, brg, -240), 0.5);
					return;
				}
				String mission = String.format(Locale.ROOT, "%.1f,%.1f,%.1f,p",
						memTX + Math.sin(brg) * 800.0, memTY + Math.cos(brg) * 800.0, -200.0);
				output.launchTorpedo(new TorpedoLaunchCommand(brg, 0, FUSE, mission));
				lastLaunch = tick;
				launches++;
				probeLaunched = true;
				probeTick = tick;
				System.out.printf("[W8PROBE] PIN LAUNCHED t=%.1f at fix=(%.0f,%.0f) rng=%.0f%n",
						tick / 50.0, memTX, memTY, fix.range());
				return;
			}
			// pre-pin: slow inward creep (the 7-km spawn gap needs closing before ping
			// returns exist; 0.25 = semi-quiet SL, the boundary guard is above)
			if (Math.hypot(pos.x(), pos.y()) > 2500) {
				double inBrg = Math.atan2(-pos.x(), -pos.y());
				steer(output, self.pose(), inBrg, safeDepth(tick, pos, inBrg, -240), 0.25);
			} else {
				steerQuiet(output, input, pos, heading, -240);
			}
			return;
		}
		// H18+H13 UNIVERSAL FUEL-BAIT KILL GATE: once the opponent's magazine dumps
		// (>= 6 enemy torp contacts observed — H13: any dumped magazine disarms its owner)
		// and we hold a fresh fix with no live threat, take the kill with the lead
		// fuse-6 terminal. This is the identity-free kill layer: no class assumptions.
		int enemyTorps = 0;
		for (SonarContact c : input.sonarContacts()) {
			if (c.classification() == SonarContact.Classification.TORPEDO)
				enemyTorps++;
		}
		if (enemyTorpsLaunched >= 6 && enemyTorps < 3
				&& self.torpedoesRemaining() > 0 && nearestTorpedoContact(input) == null) {
			// v111 FRESH-FIX GATE: the dumped target drifts post-dump — fire ONLY on the
			// fix from our own ping this pass (ping when ready, wait for the return, then
			// fire if the fix is <600 ticks old; the pin masks the ping)
			if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 750) {
				output.activeSonarPing();
				lastPing = tick;
			}
			if (tick - memTick > 600) {
				steerQuiet(output, input, pos, heading, -240); // waiting for the fresh return
				return;
			}
			double brg = Math.atan2(memTX - pos.x(), memTY - pos.y());
			double rng = Math.hypot(memTX - pos.x(), memTY - pos.y());
			if (rng < 2500 && fireAtBrg(output, self, brg, rng, tick, pos)) {
				System.out.printf("[W8PROBE] FUEL-BAIT KILL fired t=%.1f rng=%.0f launched=%d%n",
						tick / 50.0, rng, enemyTorpsLaunched);
				return;
			}
			return; // aligning
		}
		// post-pin: observe — slow drift, periodic pings (the pin masks), log the response
		if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 750 && tick - probeTick > 6000) {
			output.activeSonarPing();
			lastPing = tick;
		}
		SonarContact fix2 = bestActiveReturn(input);
		if (fix2 != null && tick - lastPing < 300) {
			System.out.printf("[W8PROBE] fix t=%.1f brg=%.0f rng=%.0f d=%s%n", tick / 50.0,
					Math.toDegrees(fix2.bearing()), fix2.range(),
					Double.isFinite(fix2.estimatedDepth()) ? String.format("%.0f", fix2.estimatedDepth()) : "-");
		}
		steerQuiet(output, input, pos, heading, -240);
	}

	// ── ANTI-DEFAULT: basin ambush. Default stalks US (500 m offset) when locked out of
	//    firing; we park in a deep basin (terrain-safe), audible-zigzag (TMA wipe), fire at
	//    fixes in the 700-1200 m band. Lock measured: 8 games, 0 Default launches.
	private void antiDefault(long tick, SubmarineInput input, SubmarineOutput output, Vec3 pos, double heading) {
		var self = input.self();
		if (basinX == Double.MIN_VALUE) {
			findDeepBasin();
			System.out.printf("[W8] basin target=(%.0f,%.0f) floor=%.0f%n", basinX, basinY, basinFloor);
		}
		double toBasin = Math.atan2(basinX - pos.x(), basinY - pos.y());
		double toBasinDist = Math.hypot(basinX - pos.x(), basinY - pos.y());
		SonarContact fix = bestActiveReturn(input);
		boolean inBasin = toBasinDist < 600;

		// remembered fix (fresh <45 s): Default parks/stalks at ~500 m — act on memory,
		// not on the 1-tick return
		boolean memFresh = tick - memTick < 2250;
		double mBrg = memBrg, mRange = memRange;
		if (memFresh && mRange < 300 && tick - lastLaunch >= 200) {
			// anti-ram: open range (Default rams locked-out targets)
			steer(output, self.pose(), mBrg + Math.PI, combatDepth(tick, pos, mBrg + Math.PI, -240), 0.5); // v120
			return;
		}
		if (memFresh && mRange < 1100 && mRange > 350 && self.torpedoesRemaining() > 0
				&& tick - lastLaunch >= 3000 && ourTorpsInFlight == 0) {
			// one torpedo in flight; fire band 350-1100 m on the remembered fix
			if (fireAtBrg(output, self, mBrg, mRange, tick, pos)) {
				ourTorpsInFlight = 1;
				return;
			}
			return; // aligning — do not overwrite with the loiter steer
		}
		if (memFresh && mRange >= 1100) {
			// THE LOCK IS A STANDOFF: the TMA wipe blocks Default's firing AND its stalking
		// (STALKING gate q>=0.3) — it NEVER closes on a wiped target (measured: 111 fixes,
		// min range >1500 m). WE must close, zigzagging (the wipe holds while we move).
			double desired = zigzagCourse(tick, mBrg);
			steer(output, self.pose(), desired, safeDepth(tick, pos, desired, -240), 0.55);
			return;
		}
		// blind ping every 15 s (free vs Default: wasPinged bug — never counters)
		if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= PING_INTERVAL) {
			output.activeSonarPing();
			lastPing = tick;
		}
		// v101 BOUNDARY GUARD (the measured default-mode forfeits: 2/8 games — the
		// transit/loiter paths never got the r>5500-class guard the other modes have)
		if (Math.hypot(pos.x(), pos.y()) > 6000) {
			double inBrg = Math.atan2(-pos.x(), -pos.y());
			steer(output, self.pose(), inBrg, safeDepth(tick, pos, inBrg, -240), 0.95);
			return;
		}
		if (!inBasin) {
			// transit: slow, deep-corridor, zigzag ON — straight stretches let Default's
			// tracker q build and it fires (measured leak, twice)
			double desired = toBasin;
			double aheadFloor = terrain.elevationAt(pos.x() + Math.sin(desired) * 700,
					pos.y() + Math.cos(desired) * 700);
			if (terrain.elevationAt(pos.x(), pos.y()) > -250 || aheadFloor > -250) {
				desired = deepestWaterHeading(pos);
			} else {
				desired = zigzagCourse(tick, desired);
			}
			// v116 TEMPO DIAL: the v115 conservative clearance slowed approaches into
			// near-kill timeouts (Default 69/1000 at 90 min) — recover the approach speed
			// under the SAFE clearance (the terrain fix stays; the throttle rises)
			steer(output, self.pose(), desired, combatDepth(tick, pos, desired, -240), 0.6); // v120
			if (tick % 500 == 0) {
				System.out.printf("[W8] transit dist=%.0f pos=(%.0f,%.0f,%.0f) floor=%.0f%n", toBasinDist,
						pos.x(), pos.y(), pos.z(), terrain.elevationAt(pos.x(), pos.y()));
			}
			return;
		}
		// v102 LOITER GROUNDING GUARD: the orbit drifts with the 5+ m/s currents outside
		// the checked basin ring over 75-min games (measured: 0-launch mutual-silence
		// grounding deaths, games 2/7) — re-center on the basin when past 900 m of it
		if (Math.hypot(pos.x() - basinX, pos.y() - basinY) > 900) {
			double back = Math.atan2(basinX - pos.x(), basinY - pos.y());
			steer(output, self.pose(), back, safeDepth(tick, pos, back, -240), 0.5);
			return;
		}
		// in-basin loiter: audible zigzag orbit — the TMA wipe (its fire chain needs q>=0.5)
		if (tick - lastZigFlip >= 250) {
			zigSign = -zigSign;
			lastZigFlip = tick;
		}
		double base = toBasin + Math.PI / 2;
		double desired = base + zigSign * Math.toRadians(40);
		steer(output, self.pose(), desired, combatDepth(tick, pos, desired, -240), 0.6); // v120
	}

	/** Deepest basin within ~3.5 km of spawn: deepest cell whose 1.2 km ring is all < -240. */
	private void findDeepBasin() {
		double bx = spawnX, by = spawnY, bestScore = Double.MAX_VALUE;
		double fx = spawnX, fy = spawnY, deepestFloor = Double.MAX_VALUE;
		for (double dx = -3500; dx <= 3500; dx += 250) {
			for (double dy = -3500; dy <= 3500; dy += 250) {
				double cx = spawnX + dx, cy = spawnY + dy;
				if (cx * cx + cy * cy > 5600 * 5600)
					continue;
				double f = terrain.elevationAt(cx, cy);
				if (f < deepestFloor) { // track the deepest cell as fallback
					deepestFloor = f;
					fx = cx;
					fy = cy;
				}
				if (f > -280)
					continue;
				boolean ringDeep = true;
				for (double a = 0; a < Math.PI * 2 - 0.01 && ringDeep; a += Math.PI / 8) {
					if (terrain.elevationAt(cx + Math.sin(a) * 1200, cy + Math.cos(a) * 1200) > -240) {
						ringDeep = false;
					}
				}
				if (!ringDeep)
					continue;
				double score = Math.hypot(dx, dy) - (-f);
				if (score < bestScore) {
					bestScore = score;
					bx = cx;
					by = cy;
				}
			}
		}
		if (bestScore == Double.MAX_VALUE) {
			bx = fx;
			by = fy; // no ring-deep basin: settle for the deepest nearby cell
		}
		basinX = bx;
		basinY = by;
		basinFloor = terrain.elevationAt(bx, by);
	}

	// v103 LAYER-SIDE STATIONING (the flare-silence gap fix, find-thermocline-acoustics):
	// same-clear-side of the deepest layer buys the -2 dB waveguide hearing bonus and
	// avoids the +3..12 dB crossing penalty — Gemini's patrol pings stay audible through
	// its passive-silent approach, keeping the pin anchor live.
	private double layerSideDepth(double fallback) {
		se.hirt.searobots.api.ThermalLayer deepest = null;
		for (var l : ctx.thermalLayers()) {
			if (deepest == null || l.bottom() < deepest.bottom())
				deepest = l;
		}
		if (deepest == null || !Double.isFinite(memTZ))
			return fallback;
		if (memTZ > deepest.top()) { // Gemini above the layer: station above (z > top)
			return Math.max(deepest.top() + 15, -35);
		}
		return deepest.bottom() - 40; // Gemini below: station below the band
	}

	// ── ANTI-GEMINI (H12 pinned-ambush): ping free outside its 3600 gate; once a pin
	//    torpedo lives it is in EVADE and NEVER launches — pings free at all ranges; its flee
	//    ray (away from the pin) is predictable — pre-position, aligned fuse-6 as it passes.
	private void antiGemini(long tick, SubmarineInput input, SubmarineOutput output, Vec3 pos, double heading) {
		var self = input.self();
		SonarContact best = bestSubContact(input);
		// v76 ANY-SE BEARING (#3k): the bearing is the payload — update it on EVERY flare
		// (SE>70 drops Gemini's weakened pings during its silent TMA approach, leaving the
		// maintenance pin a stale bearing that lands off-Gemini: no EVADE, TMA matures).
		// The strong-flare (>70) flag stays: it gates the FIRST pin launch only.
		if (best != null && tick - lastGeminiPingTick > 100) {
			lastFleeBearing = best.bearing();
			if (best.signalExcess() > 70) {
				geminiPingCount++;
				lastGeminiPingTick = tick;
			}
			System.out.printf("[W8FLARE] t=%.1f brg=%.1f se=%.1f%n", tick / 50.0,
					Math.toDegrees(best.bearing()), best.signalExcess());
		}
		boolean memFresh = tick - memTick < 4500;
		// OVERLAPPING PIN CADENCE (v58, the duty-cycle fix): sentry fuel burns at wall-clock
		// ~250 s regardless of throttle (consumeFuel is time-based), the old 260-s maintenance
		// gate left a 20-30 s uncovered gap and Gemini launched in it (measured: its pair
		// killed us in every gap). Re-pin at 200 s — 50 s of two-pinger overlap.
		boolean pinAlive = tick - lastLaunch < 10000; // 200 s: re-pin BEFORE fuel-out
		// ping policy (v29 fix): NEVER blind-ping — a blind ping inside its 3600 gate IS the
		// counter-punch trigger (measured: -669 pair before any pin existed). Acquire from ITS
		// flare bearings; ping freely only once a pin holds it in EVADE.
		boolean safeToPing = pinAlive;
		if (safeToPing && input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 750) {
			output.activeSonarPing();
			lastPing = tick;
		}
		// acquisition: flare bearing (2 corroborating flares) -> bearing-only pin, zero emission
		if (!pinAlive && lastGeminiPingTick > 0 && tick - lastGeminiPingTick < 900
				&& self.torpedoesRemaining() > 1 && tick - lastLaunch >= 13000) {
			// v71 BEARING-ONLY FRESH PIN (#3i): SE carries no range information (empirical
			// 17-flare fit, exponent 0.003) and commit-pings feed its tracker (#3h) — so anchor
			// on the one thing the flare gives FRESH and accurately: its BEARING. Pin at a fixed
			// ~3500 m along the current flare bearing, zero emission: the transit SWEEPS the
			// bearing line and crosses Gemini's vicinity anywhere in the 1.5-5.5 km band (the
			// threat-RANGE-gated EVADE fires as it passes), then loiters at 3500 m on the line.
			double brg = lastFleeBearing;
			double sideXpre = pos.x() + Math.cos(brg) * 900.0;
			double sideYpre = pos.y() - Math.sin(brg) * 900.0;
			double staBrg = Math.atan2(sideXpre - pos.x(), sideYpre - pos.y());
			// v33: align the HULL to the SENTRY-POINT bearing — the tube exits along the bow;
			// aligning to the flare bearing sends the pin's exit run along the us->Gemini line,
			// crossing our own ambush approach (measured -660-class self-hits, fuel 174-225)
			double hdgErr = Math.abs(shortestAngle(heading, staBrg));
			if (hdgErr > Math.toRadians(10)) {
				steer(output, self.pose(), staBrg, safeDepth(tick, pos, staBrg, -260), 0.5);
				return;
			}
			// SENTRY pin (v32): park it 900 m PERPENDICULAR to the flare bearing (side, not behind)
			// — the pin's transit corridor must never cross our ambush approach, and the
			// proximity fuse is engine-mechanical (controller-unfilterable): v31's behind-us
			// placement crossed our sprint path — measured -661 self-hit at fuel 174.
			// The threat lock needs only its pings (map-wide), not proximity.
			// OVER-THE-SHOULDER PIN (v60, the flee-line reversal): Gemini flees RADIALLY from the
			// pinger — a rear-of-us sentry makes it flee AWAY from us (measured: 2600 m standoff,
			// the 450-900 m beam gate never opens). Park the pin BEYOND Gemini along the flare
			// bearing: the flee line then runs TOWARD us and crosses our beam. The orbit stays
			// >2 km from our hull (5200 m out), and the transit may even fuse on Gemini mid-run.
			// v61 FIX: anchor the point at GEMINI'S FIX + 2000 m along our line of sight (the
			// v60 radial clamp from OUR near-edge position projected the point to the wrong side
			// of the map — measured: Gemini's flee line never reversed, dist floor 4133 m)
			double sideX = pos.x() + Math.sin(brg) * 1500.0; // along the FRESH flare bearing —
			double sideY = pos.y() + Math.cos(brg) * 1500.0; // the transit sweeps the line to it
			if (Math.hypot(sideX, sideY) > 5000) { // keep the pinger inside the battle area
				double s1 = 5000 / Math.max(1, Math.hypot(sideX, sideY));
				sideX *= s1;
				sideY *= s1;
			}
			String mission = String.format(Locale.ROOT, "%.1f,%.1f,%.1f,p", sideX, sideY, -200.0);
			output.launchTorpedo(new TorpedoLaunchCommand(brg, 0, 5.0, mission));
			lastLaunch = tick;
			lastLaunchBrg = staBrg;
			launches++;
			pinOriginX = sideX;
			pinOriginY = sideY;
			// FREEZE the ambush (v39): compute it ONCE from this fix — a per-tick recomputed
			// ambush drifts 1:1 with the fleeing target (we chase a point 3.5 km ahead of a
			// 15 m/s target and end up ON the flee line — the corridor that fuses on our hull)
			// BEAM-POINT AMBUSH (v60): with the over-the-shoulder pin the flee line runs toward
			// US — the beam is our own position; freeze it (hold here, target crosses 450-900 m)
			ambX = pos.x();
			ambY = pos.y();
			if (Math.hypot(ambX, ambY) > 5600) {
				double s0 = 5600 / Math.max(1, Math.hypot(ambX, ambY));
				ambX *= s0;
				ambY *= s0;
			}
			System.out.printf("[W8] SENTRY-PIN at t=%.1fs; ambush FROZEN at (%.0f,%.0f)%n", tick / 50.0, ambX, ambY);
			return;
		}
		// CLOCK-GATED RE-PIN (v74, diag-decoded, ABOVE the memFresh returns): each pin
		// triggers Gemini's EVADE for ~30 s and every EVADE crashes its TMA quality
		// (Q92->Q50s — the find-tma-denial wipe). The flare-gated maintenance left a 300 s
		// silent gap (Gemini goes passive-silent during TMA approach: no flares -> no re-pin
		// -> ALIGN SHOT -> the pair), and the gate sat BELOW the !memFresh early-returns so
		// stale memory (we do not ping) made it unreachable (measured: games 2/3 never
		// re-pinned). Re-pin on the CLOCK, before any branch can return.
		// CLOCK-GATED RE-PIN (v73, diag-decoded): each pin triggers Gemini's EVADE for ~30 s
		// and every EVADE crashes its TMA quality (Q92->Q50s — the find-tma-denial wipe on its
		// own tracker). The flare-gated maintenance left a 300 s silent gap (Gemini goes
		// passive-silent during TMA approach: no flares -> no re-pin -> its quality matured to
		// ALIGN SHOT -> the pair, with our next pin arriving AFTER). Re-pin on the CLOCK,
		// flares needed only for the FIRST bearing.
		if (self.torpedoesRemaining() > 2 && tick - lastLaunch >= 4500
				&& (lastGeminiPingTick > 0 || launches > 0)) { // v77: 90-s burst cadence
			double brg = Double.isFinite(lastFleeBearing) ? lastFleeBearing
					: Math.atan2(memTX - pos.x(), memTY - pos.y());
			double hdgErr = Math.abs(shortestAngle(heading, brg));
			if (hdgErr > Math.toRadians(10)) {
				steer(output, self.pose(), brg, safeDepth(tick, pos, brg, -260), 0.5);
				return;
			}
			// PIN MUST BE MODE 'p' (never lock): a mode-k maintenance pin locks the freshest
			// echo en route to a stale fix and self-fuses on our hull (measured 5.0-13.0 m,
			// byte-identical across three torpedo-filter generations because the mission
			// PURSUIT, not the lock, carried them to us)
			// maintenance pin target: along the bearing at 1500 m (v78: STAY inside Gemini's
			// threat radius — a 3500 m point overshoots its 1.5-2.5 km band and the EVADE
			// pulse ends as the pin recedes; near-continuous suppression needs proximity
			// as the first pin — fresh flare bearing when available, stale otherwise)
			double sideXm = pos.x() + Math.sin(brg) * 1500.0;
			double sideYm = pos.y() + Math.cos(brg) * 1500.0;
			if (Math.hypot(sideXm, sideYm) > 5000) {
				double s2 = 5000 / Math.max(1, Math.hypot(sideXm, sideYm));
				sideXm *= s2;
				sideYm *= s2;
			}
			String mission = String.format(Locale.ROOT, "%.1f,%.1f,%.1f,p", sideXm, sideYm, -200.0);
			output.launchTorpedo(new TorpedoLaunchCommand(brg, 0, FUSE, mission));
			lastLaunch = tick;
			launches++;
			pinOriginX = pos.x();
			pinOriginY = pos.y();
			System.out.printf("[W8] PIN launched at t=%.1fs toward (%.0f,%.0f) brg=%.0f%n",
					tick / 50.0, sideXm, sideYm, Math.toDegrees(brg));
			return;
		}

		// search (v30): drift INVISIBLE at spawn (SL 75 stopped/clutch-off) — a loud center
		// transit is audible map-wide to its coasting hydrophones, and its patrol probe pings
		// actively fix us at ANY range; only terrain/pins defend against active probes
		if (!memFresh && lastGeminiPingTick < 0 && tick < 5400) { // ~first 108 s: hold quiet
			steerQuiet(output, input, pos, heading, layerSideDepth(-240));
			return;
		}
		if (!memFresh) {
			double rB = Math.hypot(pos.x(), pos.y());
			if (rB > 6200) { // strong guard — currents run 5+ m/s (drift forfeited a game)
				steer(output, self.pose(), Math.atan2(-pos.x(), -pos.y()),
						safeDepth(tick, pos, Math.atan2(-pos.x(), -pos.y()), -240), 0.8);
			} else if (rB > 5500) { // early guard: counter the current before it compounds
				steer(output, self.pose(), Math.atan2(-pos.x(), -pos.y()),
						safeDepth(tick, pos, Math.atan2(-pos.x(), -pos.y()), -240), 0.95); // full: currents run 5.6 m/s
			} else if (launches > 0 && Double.isFinite(lastFleeBearing)) {
				// v77 HERD-TO-BEAM: with the 90-s suppression burst active (no launches survive
				// the TMA wipes), closing range is SAFE — creep slowly along the flare bearing
				// toward the 450-900 m beam window; slow = low SL, pins mask us anyway
				steer(output, self.pose(), lastFleeBearing, safeDepth(tick, pos, lastFleeBearing, -240), 0.2);
			} else if (launches > 0 && Double.isFinite(lastFleeBearing)) {
				// v103: the creep-to-beam stays on Gemini's LAYER SIDE (the hearing posture)
				steer(output, self.pose(), lastFleeBearing,
						safeDepth(tick, pos, lastFleeBearing, layerSideDepth(-240)), 0.2);
			} else {
				steer(output, self.pose(), heading, safeDepth(tick, pos, heading, layerSideDepth(-240)), 0.1); // creep
			}
			return;
		}
		double tx = memTX, ty = memTY;
		double distToTarget = Math.hypot(tx - pos.x(), ty - pos.y());
		// pin maintenance: no pin alive + torps left -> launch the pin AT its position

		if (tick % 500 == 0) {
			System.out.printf("[W8] gem tgt=(%.0f,%.0f) dist=%.0f pinAlive=%b torps=%d hp=%d%n", tx, ty,
					distToTarget, pinAlive, self.torpedoesRemaining(), self.hp());
		}
		// kill window: pinned target at 800-1600 m ONLY — closer shots fuse on OUR hull (the
		// terminal corridor passes through our position when firing at an incoming target;
		// measured: our kill torps proximity-fused on our own hull at 4.8-12.9 m, -977 once)
		// BEAM SHOT (v42): from the offset ambush the pinned target crosses abeam at ~600 m —
		// firing at CLOSEST APPROACH sends the torpedo down a corridor perpendicular to the
		// flee line (away from our hull; the terminal fires 600+ m out, blast radius 50 m).
		// Receding-fire starves the kill: a 15 m/s fleeing target closes against our 20-23 m/s
		// torpedo at only 5-8 m/s (100-320 s — fuel-marginal). Fire at the range-curve minimum.
		if (memFresh && (distToTarget < minRange || tick - minRangeTick > 5000)) {
			minRange = distToTarget;
			minRangeTick = tick;
		}
		boolean atClosest = tick - minRangeTick < 1200 && distToTarget < minRange + 150;
		if (pinAlive && atClosest && distToTarget < 900 && distToTarget > 450
				&& self.torpedoesRemaining() > 0
				&& tick - lastLaunch >= 3000 && ourTorpsInFlight == 0) {
			if (fireAtBrg(output, self, Math.atan2(tx - pos.x(), ty - pos.y()), distToTarget, tick, pos)) {
				ourTorpsInFlight = 1;
				killLaunches++;
				System.out.printf("[W8] KILL SHOT #%d at t=%.1fs range=%.0f (beam)%n", killLaunches,
						tick / 50.0, distToTarget);
				return;
			}
			return; // aligning
		}
		// ambush (v39/v41): the FROZEN point — hold it, the target comes to us; wait 45 s
		// post-launch before sprinting (the sentry's transit must complete first)
		double ax = ambX, ay = ambY;
		if (tick - lastLaunch < 2250 && lastLaunch > 0) {
			steerQuiet(output, input, pos, heading, -260);
			return;
		}
		// POST-FIRST-KILL HOLD (v43): after the first kill launch, STOP repositioning along the
		// flee line — the ambush sprint resumes the chase corridor (measured: our kill torps
		// fused on our hull at 5.0-12.8 m while we sprinted to the frozen ambush post-fire).
		// Hold position (boundary-guarded drift), keep re-pinning, keep the beam-shot gate for
		// follow-up passes.
		if (killLaunches > 0) {
			double rB = Math.hypot(pos.x(), pos.y());
			if (rB > 6200) {
				double inward = Math.atan2(-pos.x(), -pos.y());
				steer(output, self.pose(), inward, safeDepth(tick, pos, inward, -260), 0.8);
			} else if (rB > 5500) {
				double inward = Math.atan2(-pos.x(), -pos.y());
				steer(output, self.pose(), inward, safeDepth(tick, pos, inward, -260), 0.95); // full: currents run 5.6 m/s
			} else {
				steerQuiet(output, input, pos, heading, -260);
			}
			return;
		}
		// pre-first-kill post-fire: perpendicular only, 60 s, boundary-guarded
		if (launches > 0 && tick - lastLaunch < 3000 && tick - lastLaunch >= 500) {
			double perp = lastLaunchBrg + Math.PI / 2 * evadeSign;
			if (Math.hypot(pos.x() + Math.sin(perp) * 1500, pos.y() + Math.cos(perp) * 1500) > 6800) {
				perp = lastLaunchBrg - Math.PI / 2 * evadeSign;
			}
			steer(output, self.pose(), perp, safeDepth(tick, pos, perp, -260), 0.5);
			return;
		}
		double toAmbush = Math.atan2(ax - pos.x(), ay - pos.y());
		if (Math.hypot(ax - pos.x(), ay - pos.y()) > 300) {
			double desired = zigzagCourse(tick, toAmbush);
			if (terrain.elevationAt(pos.x(), pos.y()) > -150
					|| terrain.elevationAt(pos.x() + Math.sin(desired) * 500,
							pos.y() + Math.cos(desired) * 500) > -150) {
				desired = deepestWaterHeading(pos);
			}
			steer(output, self.pose(), desired, safeDepth(tick, pos, desired, -260), 0.8);
			return;
		}
		// at ambush: drift quiet, hull pre-aligned to the expected arrival bearing
		steer(output, self.pose(), Math.atan2(tx - ax, ty - ay), -320, 0.1);
	}

	// ── ANTI-CODEX (v23): immune-bubble + ring ambush. Outside 3600 m its fire gate is SHUT
	//    (range 550-3600); the mask suppresses its fixes inside. Phase A: drift beyond 3600
	//    until fixes show it ON the ring (rally done); Phase B: masked creep to a ring-adjacent
	//    station; it orbits into <550 where BOTH its floor and the mask silence it — fire there.
	private void antiCodex(long tick, SubmarineInput input, SubmarineOutput output, Vec3 pos, double heading) {
		var self = input.self();
		boolean memFresh = tick - memTick < 4500;
		if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 750) {
			output.activeSonarPing();
			lastPing = tick;
		}
		if (!memFresh) {
			// v98 QUIET OPENING (the v97 regression decode): the 0.55 creep runs ~10.6 m/s —
			// LOUD — Codex abandons its ring patrol (C/TRACK hunt), the ring never confirms,
			// we close unmasked and its quality builds to the pair (measured: dead at t=440,
			// masked=false all game). Quiet drift until the first fix; Codex must keep
			// patrolling for Phase A to exist. Boundary-guarded (the jinx-boundary lesson).
			double rB = Math.hypot(pos.x(), pos.y());
			double toCenter = Math.atan2(-pos.x(), -pos.y());
			if (rB > 5500) {
				steer(output, self.pose(), toCenter, safeDepth(tick, pos, toCenter, -240), 0.95);
			} else if (rB > 2300) {
				steer(output, self.pose(), toCenter, safeDepth(tick, pos, toCenter, -240), 0.15);
			} else {
				steerQuiet(output, input, pos, heading, -220);
			}
			return;
		}
		double tx = memTX, ty = memTY;
		double distToTarget = Math.hypot(tx - pos.x(), ty - pos.y());
		double tgtR = Math.hypot(tx, ty);
		if (tick % 500 == 0) {
			System.out.printf("[W8] codex tgt=(%.0f,%.0f) r=%.0f dist=%.0f phase=%s masked=%b%n", tx, ty, tgtR,
					distToTarget, ringR > 0 ? "AMBUSH" : "WATCH", pathOccluded(pos, tx, ty, -220));
		}
		// v113 MASK-WALK (the wave-9 doctrine rebuilt, ev-wave9-codex-shadow: masked
		// 6->2.6 km = ZERO launches; unmasked = immediate launches; the mask IS the
		// crossing): greedy occluded descent toward Codex — sample candidate bearings,
		// advance ONLY through segments occluded from its last position; hold when no
		// masked advance exists (never close unmasked — the v97/v98 regression class).
		// Only OUTSIDE 1400 m — inside, the fuel-bait/kill gates below take over.
		if (distToTarget > 1400) {
			double appBrg = Math.atan2(tx - pos.x(), ty - pos.y());
			double bestB = Double.NaN;
			double bestScore = Double.NEGATIVE_INFINITY;
			for (int d = -90; d <= 90; d += 15) {
				double cand = appBrg + Math.toRadians(d);
				double px = pos.x() + Math.sin(cand) * 600, py = pos.y() + Math.cos(cand) * 600;
				boolean masked = pathOccluded(new Vec3(px, py, -220), tx, ty, -220);
				double newDist = Math.hypot(tx - px, ty - py);
				double score = (masked ? 0 : -8000) - newDist;
				if (score > bestScore) {
					bestScore = score;
					bestB = cand;
				}
			}
			if (Double.isFinite(bestB) && bestScore > -4000) { // a masked advance exists
				steer(output, self.pose(), bestB, safeDepth(tick, pos, bestB, -220), 0.3);
				return;
			}
			// no masked advance: hold quiet behind the bubble (never close unmasked)
			steerQuiet(output, input, pos, heading, -220);
			return;
		}
		// (v113: the Phase-A ring-wait/retreat block REMOVED — the mask-walk above
		// replaces it; the wave-9 doctrine restored)

		// FUEL-BAIT COMPLETE: >= 6 enemy torps spent and 240 s quiet — its magazine is nearly
		// empty; close and kill. Every further pair it fires gets counted by the same gate.
		if (enemyTorpsExpended >= 6 && tick - lastDetTick > 12000) {
			if (tick % 500 == 0) {
				System.out.printf("[W8] BAIT-COMPLETE expended=%d dist=%.0f — closing to kill%n",
						enemyTorpsExpended, distToTarget);
			}
			if (distToTarget < 1400 && self.torpedoesRemaining() > 0 && tick - lastLaunch >= 2500
					&& ourTorpsInFlight == 0) {
				if (fireAtBrg(output, self, Math.atan2(tx - pos.x(), ty - pos.y()), distToTarget, tick, pos)) {
					ourTorpsInFlight = 1;
					return;
				}
				return;
			}
			steer(output, self.pose(), Math.atan2(tx - pos.x(), ty - pos.y()),
					safeDepth(tick, pos, Math.atan2(tx - pos.x(), ty - pos.y()), -260), 0.95);
			return;
		}
		// Phase B: kill window — it passes inside its own 550 floor (and mask holds)
		if (distToTarget < 800 && self.torpedoesRemaining() > 0 && tick - lastLaunch >= 3000
				&& ourTorpsInFlight == 0) {
			if (distToTarget < 550 || tick % 250 < 50) {
				if (fireAtBrg(output, self, Math.atan2(tx - pos.x(), ty - pos.y()), distToTarget, tick, pos)) {
					ourTorpsInFlight = 1;
					return;
				}
				return;
			}
			steer(output, self.pose(), Math.atan2(tx - pos.x(), ty - pos.y()),
					safeDepth(tick, pos, Math.atan2(tx - pos.x(), ty - pos.y()), -260), 0.3);
			return;
		}
		double staDist = Math.hypot(staX - pos.x(), staY - pos.y());
		if (staDist > 400) {
			// masked creep toward the station
			double bestHdg = Math.atan2(staX - pos.x(), staY - pos.y());
			double bestScore = Double.MAX_VALUE;
			for (double a = 0; a < Math.PI * 2 - 0.01; a += Math.PI / 12) {
				Vec3 probe = new Vec3(pos.x() + Math.sin(a) * 300, pos.y() + Math.cos(a) * 300, pos.z());
				double dNew = Math.hypot(staX - probe.x(), staY - probe.y());
				boolean masked = pathOccluded(probe, tx, ty, -220);
				double score = dNew + (masked ? 0 : 8000) + Math.abs(shortestAngle(heading, a)) * 200;
				if (score < bestScore) {
					bestScore = score;
					bestHdg = a;
			}
			}
			steer(output, self.pose(), bestHdg, safeDepth(tick, pos, bestHdg, -240), 0.6);
			return;
		}
		steerQuiet(output, input, pos, heading, -240);
	}

	/**
	 * True if the straight path p->target is STRONGLY terrain-blocked: the engine's ridge model
	 * costs +15 dB/cell scaled by height excess (full at 50 m above the path); an active fix at
	 * 4 km needs ~24 dB accumulated -> require >= ~100 m of summed height excess. A single poke
	 * is NOT enough (measured: Codex fixed us through a 1-poke "mask" and fired).
	 */
	private boolean pathOccluded(Vec3 p, double tx, double ty, double tz) {
		double dx = tx - p.x(), dy = ty - p.y();
		double len = Math.hypot(dx, dy);
		if (len < 150)
			return false;
		double excessSum = 0;
		for (double s = 50; s < len - 50; s += 50) {
			double lineZ = p.z() + (tz - p.z()) * (s / len);
			double floor = terrain.elevationAt(p.x() + dx * s / len, p.y() + dy * s / len);
			if (floor > lineZ) {
				excessSum += Math.min(50, floor - lineZ);
			}
		}
		return excessSum >= 100;
	}

	// ── ANTI-CLAUDE: basin-gated bottom-hug (floor+15 ONLY over deep flat floor; shoals are
	//    a grounding death spiral — measured), close under its 800 m fire floor, align+fire.
	private void antiClaude(long tick, SubmarineInput input, SubmarineOutput output, Vec3 pos, double heading) {
		var self = input.self();
		SonarContact best = bestSubContact(input);
		SonarContact fix = bestActiveReturn(input);
		double floorHere = terrain.elevationAt(pos.x(), pos.y());
		boolean deepFlat = floorHere < -280;
		double hugDepthVal = Math.min(floorHere + 15, -60); // only meaningful when deepFlat
		double cruiseDepth = deepFlat ? hugDepthVal : -300;

		boolean memFresh = tick - memTick < 2250;
		if (memFresh && memRange > 780 && memRange < 4000) {
			// press in under its fire floor (bottom-hug over deep flat floor only)
			claudePress = false; // v93 FINAL: blanket-jinx + lock-delta lead is the best
			// measured posture — the ladder at n=12: blanket-jinx 25% (v83) -> +lead 41.7%
			// (v90, BEST) -> gated-override+lead 33.3% (v92). The override loses in every
			// stack; the jinx's depth changes are net-positive even against Claude.
			double dd = deepFlat ? hugDepth(pos, memBrg) : combatDepth(tick, pos, memBrg, -300); // v120 combat rule
			steer(output, self.pose(), memBrg, dd, 0.9);
		} else if (memFresh && memRange <= 780 && self.torpedoesRemaining() > 0
				&& tick - lastLaunch >= 200 && ourTorpsInFlight == 0) {
			// inside 800 m: Claude cannot launch; align + fire on the remembered fix
			if (fireAtBrg(output, self, memBrg, memRange, tick, pos)) {
				ourTorpsInFlight = 1;
				return;
			}
			return; // aligning
		} else if (best == null && !memFresh) {
			// v84 OPENING POSTURE (the 1m14-9m40 opening-salvo class): no-contact sprinting
			// at 0.9 feeds Claude's TMA instantly at adversarial close spawns — quiet drift
			// at the hug depth so the vertical defense PRE-EXISTS the first salvo.
			// v85: BOUNDARY-GUARDED (the v84 drift forfeited 3 games: the 5+ m/s current
			// carries an unguarded 0.1 drift out — the jinx-boundary lesson) and the ping
			// runs INLINE (the v84 return skipped the branch ping -> no fixes -> the
			// approach never engaged: game 1's 0/2 regression)
			double dd = deepFlat ? hugDepth(pos, heading) : combatDepth(tick, pos, heading, Math.max(floorHere + 40, -300)); // v120
			if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 900) {
				output.activeSonarPing();
				lastPing = tick;
			}
			double rB = Math.hypot(pos.x(), pos.y());
			if (rB > 5500) {
				double inBrg = Math.atan2(-pos.x(), -pos.y());
				steer(output, self.pose(), inBrg, Math.max(dd, safeDepth(tick, pos, inBrg, dd)), 0.95);
			} else {
				steer(output, self.pose(), heading, dd, 0.1);
			}
			return;
		} else {
			// approach: zigzag bottom-hug toward the bearing (basin-gated)
			// (v95 FINAL: the v94 phantom filter STARVED the approach — 16.7%, all three v90
			// wins flipped; the prompt engagement is worth more than the phantom sprint costs)
			double approachBrg = best != null ? best.bearing() : Math.atan2(-pos.x(), -pos.y());
			double alignErr = Math.abs(shortestAngle(heading, approachBrg));
			double zigged = alignErr < Math.toRadians(45) ? zigzagCourse(tick, approachBrg) : approachBrg;
			double dd = deepFlat ? hugDepth(pos, zigged) : combatDepth(tick, pos, zigged, -300); // v120
			steer(output, self.pose(), zigged, dd, 0.9);
		}
		if (input.activeSonarCooldownTicks() == 0 && tick - lastPing >= 900) {
			output.activeSonarPing(); // Claude holds active fixes on us anyway — nothing to lose
			lastPing = tick;
		}
	}

	// ── helpers ───────────────────────────────────────────────

	private boolean fireAtBrg(SubmarineOutput output, se.hirt.searobots.api.SubmarineState self, double brg,
			double rng, long tick, Vec3 pos) {
		double hdgErr = Math.abs(shortestAngle(self.pose().heading(), brg));
		if (hdgErr > Math.toRadians(10)) {
			steer(output, self.pose(), brg, combatDepth(tick, pos, brg, -220), 0.7); // v120
			return false;
		}
		double tx = pos.x() + Math.sin(brg) * rng;
		double ty = pos.y() + Math.cos(brg) * rng;
		String mission = String.format(Locale.ROOT, "%.1f,%.1f,%.1f,k", tx, ty, -150.0);
		System.out.printf("[W8] LAUNCH REQ #%d at t=%.1fs brg=%.0f rng=%.0f torpsLeft=%d%n", launches + 1,
				tick / 50.0, Math.toDegrees(brg), rng, self.torpedoesRemaining());
		output.launchTorpedo(new TorpedoLaunchCommand(brg, 0, FUSE, mission));
		System.out.printf("[W8] LAUNCH RESULT torpsLeft=%d%n", self.torpedoesRemaining());
		lastLaunch = tick;
		launches++;
		return true;
	}

	private boolean fireAtFix(SubmarineInput input, SubmarineOutput output, SonarContact fix, long tick) {
		var self = input.self();
		var pos = self.pose().position();
		double brg = fix.bearing();
		double rng = fix.range();
		double spd = Double.isFinite(fix.estimatedSpeed()) ? fix.estimatedSpeed() : 0;
		double hdg = Double.isFinite(fix.estimatedHeading()) ? fix.estimatedHeading() : Double.NaN;
		// hull alignment gate: the tube exits along the bow (find-launch-hull-alignment)
		double hdgErr = Math.abs(shortestAngle(self.pose().heading(), brg));
		if (hdgErr > Math.toRadians(10)) {
			steer(output, self.pose(), brg, combatDepth(tick, pos, brg, -220), 0.7); // v120
			return false;
		}
		double flight = rng / 20.0;
		double tx = pos.x() + Math.sin(brg) * rng;
		double ty = pos.y() + Math.cos(brg) * rng;
		if (Double.isFinite(hdg)) {
			tx += Math.sin(hdg) * spd * flight * 0.8;
			ty += Math.cos(hdg) * spd * flight * 0.8;
		}
		String mission = String.format(Locale.ROOT, "%.1f,%.1f,%.1f,k", tx, ty,
				Double.isFinite(fix.estimatedDepth()) ? fix.estimatedDepth() : -150.0);
		output.launchTorpedo(new TorpedoLaunchCommand(brg, 0, FUSE, mission));
		lastLaunch = tick;
		lastLaunchBrg = brg;
		launches++;
		System.out.printf("[W8] LAUNCH #%d at t=%.1fs brg=%.0f rng=%.0f (estSpd=%.1f)%n", launches, tick / 50.0,
				Math.toDegrees(brg), rng, spd);
		return true;
	}

	private SonarContact bestSubContact(SubmarineInput input) {
		SonarContact best = null;
		for (SonarContact c : input.sonarContacts()) {
			if (c.classification() == SonarContact.Classification.TORPEDO)
				continue;
			if (best == null || c.signalExcess() > best.signalExcess())
				best = c;
		}
		return best;
	}

	private SonarContact bestActiveReturn(SubmarineInput input) {
		SonarContact best = null;
		for (SonarContact c : input.activeSonarReturns()) {
			if (c.classification() == SonarContact.Classification.TORPEDO)
				continue; // our own running torpedoes echo loudest — never commit on them
			if (best == null || c.signalExcess() > best.signalExcess())
				best = c;
		}
		return best;
	}

	private SonarContact nearestTorpedoContact(SubmarineInput input) {
		SonarContact best = null;
		for (SonarContact c : input.sonarContacts()) {
			if (c.classification() != SonarContact.Classification.TORPEDO)
				continue;
			if (best == null || c.signalExcess() > best.signalExcess())
				best = c;
		}
		return best;
	}

	private double deepestLayerBottom() {
		double d = -200;
		if (ctx != null) {
			for (var l : ctx.thermalLayers()) {
				d = Math.min(d, l.bottom());
			}
		}
		return d;
	}

	// v118 HUG DEPTH (the claude-regression fix): the bottom-hug is a DELIBERATE
	// terrain-riding posture — the measured vertical defense vs Claude's floor-hugging
	// torps. The v115 transit-safeDepth (900-m lookahead) clamps the hug up toward the
	// BASIN WALLS' height inside a basin, lifting us into the torp band (measured: claude
	// 41.7% -> 8.3%). The hug follows the LOCAL floor (150-m glance only); the transit
	// keeps the conservative rule.
	private double hugDepth(Vec3 pos, double heading) {
		double f = terrain.elevationAt(pos.x(), pos.y());
		double fa = terrain.elevationAt(pos.x() + Math.sin(heading) * 150, pos.y() + Math.cos(heading) * 150);
		return Math.max(f, fa) + 100; // v119: the MEASURED defense band is floor+100 (the
		// v90 posture rode the old-clamp depth, not +15; v118's +15 died 0-11-1)
	}

	// v120 COMBAT DEPTH (the phase-dependent rule): transits keep the conservative
	// 900/130 (the attrition fix, validated); COMBAT phases (press-ins, pursuits, loiter
	// orbits, fire alignments) use the v90-era 500/100 — the measured Claude regression
	// (41.7% -> 8.3% under the blanket transit rule) says the combat tempo needs it.
	private double combatDepth(long tick, Vec3 pos, double heading, double desired) {
		double shallowest = terrain.elevationAt(pos.x(), pos.y());
		double sinH = Math.sin(heading);
		double cosH = Math.cos(heading);
		for (double ahead = 100; ahead <= 500; ahead += 100) {
			double f = terrain.elevationAt(pos.x() + sinH * ahead, pos.y() + cosH * ahead);
			if (f > shallowest)
				shallowest = f;
		}
		return Math.clamp(Math.max(desired, shallowest + 100), -360, -35);
	}

	private double safeDepth(long tick, Vec3 pos, double heading, double desired) {
		double shallowest = terrain.elevationAt(pos.x(), pos.y());
		double sinH = Math.sin(heading);
		double cosH = Math.cos(heading);
		// v115 SHELF-ATTRITION FIX (the games-2/7 class: six in-column hits at 30-60 m
		// clearance over 75-min mutual-silence transits — the steep-Perlin-shelf class
		// outpaces the old 100-500 m lookahead at 4-8 m/s): look 900 m ahead and keep
		// 130 m clearance — the shared nav-conservatism backing the measured deaths
		for (double ahead = 100; ahead <= 900; ahead += 150) {
			double f = terrain.elevationAt(pos.x() + sinH * ahead, pos.y() + cosH * ahead);
			if (f > shallowest)
				shallowest = f;
		}
		double safe = shallowest + 130;
		double maxDeep = ctx != null ? ctx.config().ratedDepth() + 40 : -360;
		return Math.clamp(Math.max(desired, safe), maxDeep, -35);
	}

	private double deepestWaterHeading(Vec3 pos) {
		double bestHdg = Math.atan2(-pos.x(), -pos.y());
		double bestFloor = Double.MAX_VALUE;
		for (double a = 0; a < Math.PI * 2 - 0.01; a += Math.PI / 6) {
			double f = terrain.elevationAt(pos.x() + Math.sin(a) * 600, pos.y() + Math.cos(a) * 600);
			if (f < bestFloor) {
				bestFloor = f;
				bestHdg = a;
			}
		}
		return bestHdg;
	}

	private double zigzagCourse(long tick, double base) {
		if (tick - lastZigFlip >= 250) {
			zigSign = -zigSign;
			lastZigFlip = tick;
		}
		return base + zigSign * Math.toRadians(40);
	}

	private void steer(SubmarineOutput output, Pose pose, double desiredHeading, double desiredDepth,
			double throttle) {
		double headingError = shortestAngle(pose.heading(), desiredHeading);
		double rudder = Math.clamp(headingError / Math.toRadians(35), -1, 1);
		double depthError = desiredDepth - pose.position().z();
		double targetPitch = Math.clamp(depthError / 120.0, -Math.toRadians(20), Math.toRadians(20));
		double pitchError = targetPitch - pose.pitch();
		output.setEngineClutch(true);
		output.setThrottle(throttle);
		output.setRudder(rudder);
		output.setSternPlanes(Math.clamp(pitchError / Math.toRadians(12), -1, 1));
		output.setBallast(0.5);
	}

	private void steerQuiet(SubmarineOutput output, SubmarineInput input, Vec3 pos, double heading, double depth) {
		double dd = Math.max(depth, safeDepth(input.tick(), pos, heading, depth));
		double depthError = dd - pos.z();
		output.setEngineClutch(false);
		output.setThrottle(0);
		output.setRudder(0);
		output.setSternPlanes(Math.clamp(depthError / 200.0, -0.4, 0.4));
		output.setBallast(0.5);
	}

	private static double shortestAngle(double from, double to) {
		return Math.atan2(Math.sin(to - from), Math.cos(to - from));
	}

	private static double dist(double x1, double y1, double x2, double y2) {
		return Math.hypot(x2 - x1, y2 - y1);
	}
}

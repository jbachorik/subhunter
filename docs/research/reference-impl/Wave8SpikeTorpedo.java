package spike.wave8;

import se.hirt.searobots.api.SonarContact;
import se.hirt.searobots.api.TorpedoController;
import se.hirt.searobots.api.TorpedoInput;
import se.hirt.searobots.api.TorpedoLaunchContext;
import se.hirt.searobots.api.TorpedoOutput;

/**
 * WAVE 8 RESEARCH SPIKE torpedo — throwaway, NOT league-legal (System.out logging).
 * Doctrine under test (hyp-oneshot-terminal): ping every 1 s from launch; launcher-hemisphere
 * filter (never home on own sub — Claude's self-kill bug); pure pursuit terminal; fuse 6;
 * command detonate below 25 m slant. missionData "x,y,z,mode" (mode k=kill).
 */
public class Wave8SpikeTorpedo implements TorpedoController {

	private double launchX, launchY, launchZ;
	private double launchBrg = Double.NaN;
	private double targetX, targetY, targetZ;
	private String mode = "k";
	// lock state
	private boolean locked = false;
	private double lockX, lockY, lockZ;
	private long lastSeenTick = -1;
	private int pings = 0;
	private long bornTick;
	private double estVx, estVy; // v86: target velocity estimate for lead pursuit
	private double prevLockX, prevLockY, prevLockTick = -1; // v89: lock-delta velocity

	@Override
	public void onLaunch(TorpedoLaunchContext context) {
		var md = context.missionData();
		try {
			String[] parts = md == null ? new String[0] : md.split(",");
			if (parts.length >= 4) {
				targetX = Double.parseDouble(parts[0]);
				targetY = Double.parseDouble(parts[1]);
				targetZ = Double.parseDouble(parts[2]);
				mode = parts[3];
			}
		} catch (RuntimeException e) {
			// default mission: straight run
		}
		launchX = context.launchPosition().x();
		launchY = context.launchPosition().y();
		launchZ = context.launchPosition().z();
		// launch bearing (to the mission target): the kill torp accepts echoes ONLY in this
		// forward half-plane — the launcher egresses behind/aft of it, so any echo astern of
		// the launch bearing is our own sub (spatial launch filter defeats our post-fire
		// movement; measured: the pair locked our hull 900 m from the launch point and
		// self-fused at 5.0/12.9 m — our own beam-shot ping painted us for our torpedoes)
		if (targetX != 0 || targetY != 0)
			launchBrg = Math.atan2(targetX - launchX, targetY - launchY);
		System.out.printf("[W8T] launched mode=%s target=(%.0f,%.0f,%.0f)%n", mode, targetX, targetY, targetZ);
	}

	@Override
	public void onTick(TorpedoInput input, TorpedoOutput output) {
		long tick = input.tick();
		if (bornTick < 0)
			bornTick = tick;
		long age = tick - bornTick;
		// END-OF-LIFE SELF-DETONATION (find-drifting-mine): a fuel-dead torpedo keeps its
		// ARMED fuse and drifts on the 5+ m/s current — an armed drifting mine in our own
		// operating area (measured: the sentry fused on our hull 830 s AFTER fuel-out, and the
		// loiter branch RETURNS before any late check, so a fuel-out loiter is undefusable).
		// EVERY own torpedo must detonate BEFORE thrust loss — this check must be the FIRST
		// statement of onTick so no early return can swallow it.
		if (input.fuelRemaining() < 10) {
			System.out.printf("[W8T] EOL DETONATE at t=%.1fs fuel=%.0f mode=%s%n", age / 50.0,
					input.fuelRemaining(), mode);
			output.detonate();
			return;
		}
		var self = input.self();
		var pos = self.position();
		double heading = self.heading();

		// ping every cooldown (1 s)
		if (input.activeSonarCooldownTicks() == 0) {
			output.activeSonarPing();
			pings++;
		}

		// SENTRY mode: NEVER lock echoes — a sentry's job is to loiter and ping (the EVADE
		// lock is map-wide). Locking Gemini made sentries abandon their point and chase
		// THROUGH OUR HULL (the rear loiter point sits on the us->Gemini line's reverse —
		// measured: sentries fused on our hull at 4.9-5.0 m at 31-33 s; the 25-s hemisphere
		// filter expiry is what first admitted the lock).
		SonarContact chosen = null;
		if (!"p".equals(mode)) {
		double bestScore = Double.NEGATIVE_INFINITY;
		var returns = input.activeSonarReturns();
		for (SonarContact c : returns) {
			double rng = c.range();
			if (rng <= 0)
				continue;
			if (c.classification() == SonarContact.Classification.TORPEDO)
				continue; // friendly torpedoes echo louder than any sub — never chase them
			double ex = pos.x() + Math.sin(c.bearing()) * rng;
			double ey = pos.y() + Math.cos(c.bearing()) * rng;
			double dLaunch = Math.hypot(ex - launchX, ey - launchY);
			if (dLaunch < 400)
				continue;
			// FORWARD-CONE filter: the launcher filter must be PERMANENT and must follow the
			// torp, not the launch point — the beam-shot mission point sits near our own hull
			// (so the -distToTarget score PREFERS our hull echo: measured 3/3 self-fuses), and
			// the post-fire perpendicular egress lands our hull exactly on any hemisphere
			// boundary. The torp accepts only echoes within 60 deg of its own pursuit heading:
			// the launcher sits AFT within seconds (the torp pulls away at 10+ m/s relative),
			// and the first ~3 s of overlap are covered by the arming-race counter.
			double pursueBrg = Math.atan2(targetX - pos.x(), targetY - pos.y());
			double coneDiff = Math.atan2(Math.sin(c.bearing() - pursueBrg), Math.cos(c.bearing() - pursueBrg));
			if (Math.abs(coneDiff) > Math.toRadians(60))
				continue;
			// switch-gate: while locked, ignore far-away new echoes (own sub appears when we circle back)
			if (locked && Math.hypot(ex - lockX, ey - lockY) > 600 && Math.hypot(pos.x() - lockX, pos.y() - lockY) > 500)
				continue;
			double distToTarget = Math.hypot(ex - targetX, ey - targetY);
			// lock continuity bonus
			double lockBonus = locked ? -0.0 : 0;
			double lockDist = locked ? Math.hypot(ex - lockX, ey - lockY) : 0;
			double score = -distToTarget + (locked ? (lockDist < 800 ? 3000 : 0) : 0) + c.signalExcess() * 0.1;
			if (score > bestScore) {
				bestScore = score;
				chosen = c;
				lockX = ex;
				lockY = ey;
			}
		}
		}
		if (chosen != null) {
			locked = true;
			lastSeenTick = tick;
			targetX = lockX;
			targetY = lockY;
			targetZ = Double.isFinite(chosen.estimatedDepth()) ? chosen.estimatedDepth() : targetZ;
			// v89 LOCK-DELTA VELOCITY (v86-88 was a no-op: estimatedSpeed/Heading are NaN on
			// torpedo active returns — sub-side extras). The torpedo's OWN lock updates give
			// the velocity directly: position deltas between consecutive locks, smoothed.
			if (prevLockTick > 0 && tick > prevLockTick) {
				double dt = (tick - prevLockTick) / 50.0;
				double dvx = (lockX - prevLockX) / dt;
				double dvy = (lockY - prevLockY) / dt;
				double sp = Math.hypot(dvx, dvy);
				if (sp < 25) { // clamp: >25 m/s = a lock jump, not motion
					estVx = estVx * 0.6 + dvx * 0.4; // exponential smoothing
					estVy = estVy * 0.6 + dvy * 0.4;
				}
			}
			prevLockX = lockX;
			prevLockY = lockY;
			prevLockTick = tick;
		} else if (locked && tick - lastSeenTick > 500) {
			locked = false;
		}

		// guidance: pure pursuit at the (updated) target position; SENTRY mode ('p') loiters
		// at the mission point (the threat lock needs only our pings, not proximity)
		double dx = targetX - pos.x();
		double dy = targetY - pos.y();
		// TERMINAL DAMPING (find-pursuit-orbit-amplitude): inside 400 m of the aim point,
		// cut throttle and tighten the rudder gain — the 20 m/s turn radius sets a 300-450 m
		// orbit amplitude; slower + tighter = smaller orbit = a point strike, not a sweep
		boolean terminalClose = Math.hypot(dx, dy) < 400;
		double rudderGain = terminalClose ? Math.toRadians(15) : Math.toRadians(30);
		double throttleCmd = terminalClose ? 0.75 : 1.0;
		if ("p".equals(mode) && !locked && Math.hypot(dx, dy) < 800 && age > 600) {
			output.setRudder(0.6); // loiter circle
			output.setSternPlanes(0);
			output.setThrottle(0.25); // stretch the ~250 s fuel far beyond the chase burn
			return;
		}
		double tGo = Math.hypot(dx, dy) / Math.max(10, input.speed()); // STC uses input.speed()
		double leadX = targetX + estVx * tGo * 0.9; // lead pursuit: aim at the predicted
		double leadY = targetY + estVy * tGo * 0.9; // intercept (damps the orbit overshoot)
		double desiredHeading = Math.atan2(leadX - pos.x(), leadY - pos.y());
		double headingError = Math.atan2(Math.sin(desiredHeading - heading), Math.cos(desiredHeading - heading));
		output.setRudder(Math.clamp(headingError / rudderGain, -1, 1));
		// depth: pursue echo depth only in terminal (<700 m) — depth noise sigma=5% of range
		// makes long-range depth chasing pure porpoising fuel waste
		double horiz = Math.hypot(dx, dy);
		double desiredZ = horiz < 700 ? targetZ : -200;
		double depthErr = desiredZ - pos.z();
		double targetPitch = Math.clamp(depthErr / 80.0, -Math.toRadians(25), Math.toRadians(25));
		output.setSternPlanes(Math.clamp((targetPitch - self.pitch()) / Math.toRadians(12), -1, 1));
		output.setThrottle(throttleCmd);

		// command detonate below 15 m slant to the tracked echo — NEVER on echoes within 60 m
		// of the launch point (our hull guards that zone; a stale/near echo there is us)
		if (chosen != null && chosen.range() < 15
				&& Math.hypot(lockX - launchX, lockY - launchY) > 60) {
			System.out.printf("[W8T] CMD DETONATE at t=%.1fs r=%.1f fuel=%.0f%n", age / 50.0, chosen.range(),
					input.fuelRemaining());
			output.detonate();
			return;
		}

		if (tick % 100 == 0) {
			System.out.printf("[W8T] t=%.1fs pos=(%.0f,%.0f,%.0f) tgt=(%.0f,%.0f,%.0f) lock=%s slantR=%.0f fuel=%.0f pings=%d rets=%d%n",
					age / 50.0, pos.x(), pos.y(), pos.z(), targetX, targetY, targetZ, locked,
					Math.hypot(dx, dy), input.fuelRemaining(), pings, input.activeSonarReturns().size());
		}
	}
}

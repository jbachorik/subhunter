package spike.wave8;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import se.hirt.searobots.api.MatchConfig;
import se.hirt.searobots.api.SubmarineController;
import se.hirt.searobots.api.VehicleConfig;
import se.hirt.searobots.engine.SimulationListener;
import se.hirt.searobots.engine.SimulationLoop;
import se.hirt.searobots.engine.SubmarineSnapshot;
import se.hirt.searobots.engine.TorpedoSnapshot;
import se.hirt.searobots.engine.WorldGenerator;

/** WAVE 8 DIAGNOSTIC RUNNER — replicates LeagueSparringRunner's game setup exactly, adds a
 * per-second state listener: both subs' STATUS strings (the AI state machines publish them),
 * HP, positions, and every torpedo's birth/fuel/owner — the instrument for WHY Gemini
 * launches despite a live pin (the map-wide-lock contradiction from v59-v61). Throwaway. */
public class Wave8DiagRunner {
	public static void main(String[] args) throws Exception {
		String seedHex = "9a5e4240990ee75e";
		String sub = "spike.wave8.Wave8Spike";
		String vs = "se.hirt.searobots.engine.ships.gemini.GeminiAttackSub";
		int minutes = 40;
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
				case "--seed" -> seedHex = args[++i];
				case "--sub" -> sub = args[++i];
				case "--vs" -> vs = args[++i];
				case "--combat-minutes" -> minutes = Integer.parseInt(args[++i]);
			}
		}
		long seed = Long.parseUnsignedLong(seedHex, 16);
		System.setProperty("wave8.mode", System.getProperty("wave8.mode", "gemini"));
		int durationTicks = minutes * 60 * 50;

		MatchConfig config = MatchConfig.withDefaults(seed).withMatchDurationTicks(durationTicks);
		var world = new WorldGenerator().generate(config);
		var sim = new SimulationLoop();
		sim.setSpeedMultiplier(1e9);

		List<SubmarineController> controllers = List.of(
				(SubmarineController) Class.forName(sub).getDeclaredConstructor().newInstance(),
				(SubmarineController) Class.forName(vs).getDeclaredConstructor().newInstance());
		List<VehicleConfig> vehicles = List.of(VehicleConfig.submarine(), VehicleConfig.submarine());

		final Map<Integer, TorpedoSnapshot> lastTorps = new HashMap<>();
		final long t0 = System.nanoTime();
		sim.run(world, controllers, vehicles, new SimulationListener() {
			@Override
			public void onTick(long tick, List<SubmarineSnapshot> subs, List<TorpedoSnapshot> torps) {
				// launch events: new torp ids
				for (TorpedoSnapshot t : torps) {
					if (!lastTorps.containsKey(t.id())) {
						System.out.printf(Locale.ROOT,
								"[DIAG] t=%.1fs LAUNCH torp=%d owner=%d pos=(%.0f,%.0f,%.0f)%n",
								tick / 50.0, t.id(), t.ownerId(), t.pose().position().x(), t.pose().position().y(),
								t.pose().position().z());
					}
				}
				lastTorps.clear();
				for (TorpedoSnapshot t : torps)
					lastTorps.put(t.id(), t);
				// per-second state line
				if (tick % 50 == 0) {
					StringBuilder sb = new StringBuilder();
					sb.append(String.format(Locale.ROOT, "[DIAG] t=%.1fs", tick / 50.0));
					for (SubmarineSnapshot s : subs) {
						sb.append(String.format(Locale.ROOT, " | %s st=%-14s hp=%3d pos=(%.0f,%.0f,%.0f) v=%.1f",
								s.shortName(), s.status(), s.hp(), s.pose().position().x(), s.pose().position().y(),
								s.pose().position().z(), s.speed()));
					}
					for (TorpedoSnapshot t : torps) {
						sb.append(String.format(Locale.ROOT, " | T%d(o%d) f=%.0f p=(%.0f,%.0f)", t.id(), t.ownerId(),
								t.fuelRemaining(), t.pose().position().x(), t.pose().position().y()));
					}
					System.out.println(sb);
				}
			}

			@Override
			public void onMatchEnd() {
				System.out.printf(Locale.ROOT, "[DIAG] match end in %.1fs wall%n",
						(System.nanoTime() - t0) / 1e9);
			}
		});
	}
}

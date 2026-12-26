package dev.groundwave.link;

import dev.groundwave.ionosphere.RadioSky;
import dev.groundwave.noise.ReceiverNoise;
import dev.groundwave.propagation.Atmosphere;
import dev.groundwave.propagation.Deygout;
import dev.groundwave.propagation.FresnelDiffraction;
import dev.groundwave.propagation.GroundReflection;
import dev.groundwave.propagation.RfDetail;
import dev.groundwave.propagation.SmoothEarthDiffraction;
import dev.groundwave.rf.RadioPhysics;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.VirtualWorld;
import java.util.ArrayList;
import java.util.List;

/**
 * One server-side link budget over a {@link VirtualWorld}: HF uses HamRadio's
 * multi-layer RadioSky rays, VHF/UHF uses FSPL + Deygout terrain + P.526 smooth
 * Earth + rain. Noise comes from the P.372 environment and the result explains
 * every component for PROP_REPORT / teaching tools.
 */
public final class LinkEngine {
	private LinkEngine() {
	}

	public static LinkReport evaluate(VirtualWorld world, LinkRequest request) {
		if (world == null || request == null || !(request.transmitPowerWatts() > 0.0)
			|| request.frequencyHz() <= 0L) {
			return LinkReport.unsupported("invalid", 0.0, "invalid world/request/power/frequency");
		}
		double distance = request.tx().distanceTo(request.rx());
		double noiseFloor = ReceiverNoise.floor(request.frequencyHz(), request.bandwidthHz(),
			world.noiseEnvironment().index(), world.clock().daylight() ? 1.0 : 0.0,
			request.weather(), request.thunder());
		if (request.frequencyHz() >= 1_500_000L && request.frequencyHz() <= 30_000_000L) {
			return evaluateHf(world, request, distance, noiseFloor);
		}
		return evaluateVhf(world, request, distance, noiseFloor);
	}

	private static LinkReport evaluateHf(VirtualWorld world, LinkRequest request, double distance,
			double noiseFloor) {
		var field = world.ionosphere();
		RadioSky.Surface surface = new WorldSurface(world);
		List<RadioSky.Hop> hops = RadioSky.hops(field, request.frequencyHz() / 1_000_000.0,
			request.tx(), request.rx(), surface);
		if (hops.isEmpty()) {
			// Near-range HF has no skywave hop. Do not make the link unsupported:
			// use the ground/space-wave path so both HamRadio radios and the
			// Skyfield<->HamRadio bridge can hear short-range HF transmissions.
			double d = Math.max(1.0, distance);
			double free = FresnelDiffraction.freeSpaceLossDb(d, request.frequencyHz());
			double obstacle = world.obstacles().extraLossDb(request.tx(), request.rx(), request.frequencyHz());
			// Ground wave / surface wave excess loss grows with distance; a
			// bounded heuristic keeps the fallback monotonic for game range.
			double ground = 6.0 + 18.0 * Math.log10(Math.max(1.0, d / 10.0));
			double pathLoss = free + Math.max(0.0, ground) + Math.max(0.0, obstacle);
			double received = RadioPhysics.wattsDbm(request.transmitPowerWatts())
				- pathLoss + request.txGainDbi() + request.rxGainDbi();
			String explanation = String.format(java.util.Locale.ROOT,
				"HF groundwave fallback (no skywave hop), pathLoss=%.2f dB, noiseFloor=%.2f dBm",
				pathLoss, noiseFloor);
			return new LinkReport(true, "HF groundwave fallback", distance, pathLoss, free,
				Math.max(0.0, ground), Math.max(0.0, obstacle), 0.0, noiseFloor, received,
				received - noiseFloor, 0, explanation);
		}
		RadioSky.Hop best = hops.get(0);
		for (RadioSky.Hop hop : hops) {
			if (hop.loss() < best.loss()) {
				best = hop;
			}
		}
		double free = FresnelDiffraction.freeSpaceLossDb(distance, request.frequencyHz());
		double received = RadioPhysics.wattsDbm(request.transmitPowerWatts())
			- best.loss() + request.txGainDbi() + request.rxGainDbi();
		String explanation = String.format(java.util.Locale.ROOT,
			"HF %d hop(s), txEl=%.4f rad, rxEl=%.4f rad, pathLoss=%.2f dB, noiseFloor=%.2f dBm",
			best.number(), best.txEl(), best.rxEl(), best.loss(), noiseFloor);
		return new LinkReport(true, "HF multi-layer", distance, best.loss(), free,
			best.loss() - free, 0.0, 0.0, noiseFloor, received, received - noiseFloor,
			best.number(), explanation);
	}

	private static LinkReport evaluateVhf(VirtualWorld world, LinkRequest request, double distance,
			double noiseFloor) {
		double frequencyHz = request.frequencyHz();
		double horizontal = Math.hypot(request.rx().x() - request.tx().x(),
			request.rx().z() - request.tx().z());
		if (!(horizontal > 0.0)) {
			return LinkReport.unsupported("VHF/UHF", distance, "zero horizontal distance");
		}
		TerrainProvider terrain = world.terrain();
		double h1 = heightAboveGround(terrain, request.tx());
		double h2 = heightAboveGround(terrain, request.rx());
		double k = Atmosphere.STANDARD.kFactorAt((h1 + h2) * 0.0005);
		double smooth = SmoothEarthDiffraction.lossDb(horizontal, frequencyHz, h1, h2, k);
		int steps = Math.clamp((int)Math.ceil(horizontal / 4.0), 8, 96);
		List<Deygout.ProfilePoint> profile = new ArrayList<>(steps + 1);
		for (int i = 0; i <= steps; i++) {
			double t = i / (double)steps;
			if (i == 0) {
				profile.add(new Deygout.ProfilePoint(0.0, request.tx().y()));
				continue;
			}
			if (i == steps) {
				profile.add(new Deygout.ProfilePoint(horizontal, request.rx().y()));
				continue;
			}
			double px = request.tx().x() + (request.rx().x() - request.tx().x()) * t;
			double pz = request.tx().z() + (request.rx().z() - request.tx().z()) * t;
			double ground = terrain.groundHeight((int)Math.floor(px), (int)Math.floor(pz));
			double d1 = horizontal * t;
			double d2 = horizontal - d1;
			double bulge = d1 * d2 / (2.0 * 6_371_000.0 * k);
			profile.add(new Deygout.ProfilePoint(d1, ground + bulge));
		}
		double deygout = Deygout.lossDb(profile, frequencyHz);
		// Deygout and P.526 are alternative models. A terrain edge that is actually
		// above the ray takes priority; smooth-Earth is the fallback when the
		// terrain profile has no blocking edge. Taking the maximum of both
		// historically double-counted curvature/topography and inflated paths by
		// hundreds of dB.
		double diffraction = deygout > 0.0 ? deygout : smooth;
		double reflectionGain = 0.0;
		if (horizontal <= FresnelDiffraction.radioHorizonMeters(h1, h2, k)) {
			int midX = (int)Math.floor((request.tx().x() + request.rx().x()) * 0.5);
			int midZ = (int)Math.floor((request.tx().z() + request.rx().z()) * 0.5);
			reflectionGain = GroundReflection.reflectionGainDb(
				reflectionMaterial(terrain.surface(midX, midZ)), frequencyHz, horizontal, h1, h2, 0.2);
		}
		double rain = RfDetail.rainLoss(frequencyHz / 1_000_000.0, distance, request.thunder() > 0.0);
		double free = FresnelDiffraction.freeSpaceLossDb(distance, frequencyHz);
		double obstacleLoss = world.obstacles().extraLossDb(request.tx(), request.rx(), frequencyHz);
		double pathLoss = free + diffraction - reflectionGain + rain + obstacleLoss;
		double received = RadioPhysics.wattsDbm(request.transmitPowerWatts())
			- pathLoss + request.txGainDbi() + request.rxGainDbi();
		String explanation = String.format(java.util.Locale.ROOT,
			"VHF/UHF h1=%.2f m h2=%.2f m, Deygout=%.2f dB, P.526=%.2f dB, rain=%.2f dB, noiseFloor=%.2f dBm",
			h1, h2, deygout, smooth, rain, noiseFloor);
		return new LinkReport(true, "VHF/UHF", distance, pathLoss, free, diffraction, obstacleLoss, rain,
			noiseFloor, received, received - noiseFloor, 0, explanation);
	}

	private static GroundReflection.Material reflectionMaterial(RfDetail.Ground ground) {
		return switch (ground) {
			case SEA, FRESH -> GroundReflection.WATER;
			case DRY -> GroundReflection.SAND;
			case BUILT -> GroundReflection.ROCK;
			case SOIL -> GroundReflection.GRASS;
		};
	}

	private static double heightAboveGround(TerrainProvider terrain, Vector3 point) {
		int x = (int)Math.floor(point.x());
		int z = (int)Math.floor(point.z());
		int ground = terrain.groundHeight(x, z);
		return Math.max(0.5, point.y() - ground);
	}

	private static final class WorldSurface implements RadioSky.Surface {
		private final VirtualWorld world;

		private WorldSurface(VirtualWorld world) {
			this.world = world;
		}

		@Override
		public double reflect(Vector3 at) {
			return 0.0;
		}

		@Override
		public double reflect(Vector3 at, double elevation, double mhz) {
			return RfDetail.bounce(world.terrain().surface((int)Math.floor(at.x()), (int)Math.floor(at.z())),
				mhz, elevation);
		}

		@Override
		public double obstruction(Vector3 from, Vector3 to) {
			double distance = from.distanceTo(to);
			int samples = Math.clamp((int)(distance / 80.0), 2, 16);
			for (int i = 1; i < samples; i++) {
				Vector3 p = from.lerp(to, i / (double)samples);
				double ground = world.terrain().groundHeight((int)Math.floor(p.x()), (int)Math.floor(p.z()));
				if (ground > p.y()) {
					return 25.0;
				}
			}
			return 0.0;
		}
	}
}

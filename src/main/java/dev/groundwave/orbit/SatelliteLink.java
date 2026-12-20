package dev.groundwave.orbit;

import dev.groundwave.propagation.FresnelDiffraction;

/**
 * One Earth-to-satellite slant link: look angles, FSPL and Doppler from the
 * range rate of the SGP4 position. Frequencies are Hz, utc is Unix seconds.
 */
public final class SatelliteLink {
	private SatelliteLink() {
	}

	public static Report evaluate(Orbit orbit, Orbit.Observer observer, long utcSeconds, double frequencyHz) {
		Orbit.Look look = orbit.look(utcSeconds, observer);
		if (look == null || look.el() <= 0.0) {
			return new Report(false, look == null ? 0.0 : look.az(), look == null ? 0.0 : look.el(),
				look == null ? Double.POSITIVE_INFINITY : look.range(), Double.POSITIVE_INFINITY, 0.0);
		}
		Orbit.Look before = orbit.look(utcSeconds - 1L, observer);
		Orbit.Look after = orbit.look(utcSeconds + 1L, observer);
		double rangeRateKmPerSec = before == null || after == null ? 0.0 : (after.range() - before.range()) * 0.5;
		double wavelength = FresnelDiffraction.SPEED_OF_LIGHT / frequencyHz;
		double dopplerHz = -rangeRateKmPerSec * 1000.0 / wavelength;
		double rangeMeters = Math.max(1.0, look.range() * 1000.0);
		double slantLossDb = FresnelDiffraction.freeSpaceLossDb(rangeMeters, frequencyHz);
		return new Report(true, look.az(), look.el(), look.range(), slantLossDb, dopplerHz);
	}

	public record Report(boolean visible, double azimuthDeg, double elevationDeg, double rangeKm,
			double slantLossDb, double dopplerHz) {
	}
}

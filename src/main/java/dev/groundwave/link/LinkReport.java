package dev.groundwave.link;

/** Explainable immutable result of one link calculation (VARadio PROP_REPORT style). */
public record LinkReport(boolean supported, String model, double distanceMeters, double pathLossDb,
		double freeSpaceDb, double diffractionLossDb, double obstacleLossDb, double rainLossDb, double noiseFloorDbm,
		double receivedPowerDbm, double snrDb, int hops, String explanation) {
	public static LinkReport unsupported(String model, double distance, String explanation) {
		return new LinkReport(false, model, distance, Double.POSITIVE_INFINITY, 0, 0, 0, 0, 0,
			Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, 0, explanation);
	}
}

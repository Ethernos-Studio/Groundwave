package dev.groundwave.propagation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundWaveTest {
	@Test
	void matchesNecNearFieldAndGroundwaveCalibrationPoints() {
		// NEC-2 two-port transducer loss (50-ohm generator to 50-ohm load, LD 0 on RX
		// centre segment) at 7.1 MHz for 20.2 m dipoles at heights 1.962 m and 0.962 m
		// over average ground (epsr 13, sigma 0.005).
		double[][] rows = {
			{1.0, 2.88}, {2.0, 4.30}, {3.0, 6.44}, {5.0, 11.24}, {8.0, 17.48},
			{10.0, 20.89}, {15.0, 27.17}, {20.0, 31.69}, {30.0, 38.48}, {50.0, 47.52},
			{100.0, 59.74}, {200.0, 72.02}, {500.0, 87.87}, {1000.0, 99.64},
			{2000.0, 111.46}, {5000.0, 127.24},
		};
		double sumSq = 0.0;
		for (double[] row : rows) {
			double model = GroundWave.pathLossDb(row[0], 1.962, 0.962, 7_100_000.0, true);
			double err = model - row[1];
			sumSq += err * err;
			assertEquals(row[1], model, 3.5, "distance " + row[0] + " m");
		}
		double rms = Math.sqrt(sumSq / rows.length);
		assertTrue(rms < 2.0, "RMS error vs NEC should be < 2 dB, got " + rms);
	}

	@Test
	void closeLinksNeverProduceUndergroundNullsAndPolBehaves() {
		double close = GroundWave.pathLossDb(2.0, 1.96, 0.96, 7_100_000.0, true);
		assertTrue(close < 10.0, "2 m groundwave loss must stay near-field realistic: " + close);
		double highV = GroundWave.pathLossDb(1000.0, 5.0, 5.0, 7_100_000.0, false);
		double highH = GroundWave.pathLossDb(1000.0, 5.0, 5.0, 7_100_000.0, true);
		assertTrue(Double.isFinite(highV) && Double.isFinite(highH));
		assertTrue(highV < highH, "vertical TM groundwave should beat horizontal TE over soil at grazing angles");
	}
}

package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NecPatternTest {
	private static NecPattern linearPattern() {
		float[] values = new float[NecPattern.AZIMUTH_COUNT * NecPattern.ELEVATION_COUNT];
		for (int el = 0; el < NecPattern.ELEVATION_COUNT; el++) {
			double elevation = -90.0 + el * NecPattern.ELEVATION_STEP_DEG;
			for (int az = 0; az < NecPattern.AZIMUTH_COUNT; az++) {
				double azimuth = az * NecPattern.AZIMUTH_STEP_DEG;
				values[el * NecPattern.AZIMUTH_COUNT + az] = (float)(10.0 + 0.1 * azimuth + 0.01 * elevation);
			}
		}
		return new NecPattern(values);
	}

	@Test
	void bilinearInterpolationAndAzimuthWrapAreExactForALinearField() {
		NecPattern pattern = linearPattern();
		assertEquals(10.0 + 0.1 * 17.5 + 0.01 * 32.5, pattern.gainDbi(17.5, 32.5), 1.0e-4);
		// 357.5 degrees lies halfway between the 355-degree sample and the wrapped 0-degree sample.
		assertEquals(((10.0 + 0.1 * 355.0) + 10.0) * 0.5, pattern.gainDbi(357.5, 0.0), 1.0e-4);
		assertEquals(pattern.gainDbi(1.0, 10.0), pattern.gainDbi(361.0, 10.0), 1.0e-9);
		assertEquals(pattern.gainDbi(1.0, -90.0), pattern.gainDbi(1.0, -140.0), 1.0e-9);
	}

	@Test
	void vectorMappingUsesCompassAzimuthAndSignedElevation() {
		NecPattern pattern = linearPattern();
		assertEquals(pattern.gainDbi(0.0, 0.0), pattern.gainDbiToward(0.0, 0.0, -10.0), 1.0e-6);
		assertEquals(pattern.gainDbi(90.0, 0.0), pattern.gainDbiToward(10.0, 0.0, 0.0), 1.0e-6);
		assertEquals(pattern.gainDbi(180.0, 0.0), pattern.gainDbiToward(0.0, 0.0, 10.0), 1.0e-6);
		assertEquals(pattern.gainDbi(270.0, 0.0), pattern.gainDbiToward(-10.0, 0.0, 0.0), 1.0e-6);
		assertEquals(pattern.gainDbi(45.0, 30.0), pattern.gainDbiToward(1.224744871, 1.0, -1.224744871), 1.0e-6);
		assertEquals(10.0 + 0.1 * 0.0 + 0.01 * 90.0, pattern.gainDbiToward(0.0, 10.0, 0.0), 1.0e-4);
	}

	@Test
	void oneDegreeElevationGridUsesItsOwnStep() {
		float[] values = new float[NecPattern.AZIMUTH_COUNT * 181];
		for (int el = 0; el < 181; el++) {
			double elevation = -90.0 + el;
			for (int az = 0; az < NecPattern.AZIMUTH_COUNT; az++) {
				double azimuth = az * NecPattern.AZIMUTH_STEP_DEG;
				values[el * NecPattern.AZIMUTH_COUNT + az] = (float)(10.0 + 0.1 * azimuth + 0.01 * elevation);
			}
		}
		NecPattern pattern = new NecPattern(values, 181);
		assertEquals(1.0, pattern.elevationStepDeg(), 1.0e-9);
		assertEquals(10.0 + 0.1 * 17.5 + 0.01 * 32.5, pattern.gainDbi(17.5, 32.5), 1.0e-4);
		assertEquals(10.0 + 0.1 * 0.0 + 0.01 * 0.0, pattern.gainDbi(0.0, 0.0), 1.0e-4);
	}

	@Test
	void invalidPatternsAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> new NecPattern(new float[10]));
		float[] nan = new float[NecPattern.AZIMUTH_COUNT * NecPattern.ELEVATION_COUNT];
		nan[4] = Float.NaN;
		assertThrows(IllegalArgumentException.class, () -> new NecPattern(nan));
	}
}

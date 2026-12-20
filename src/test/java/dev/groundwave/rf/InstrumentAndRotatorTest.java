package dev.groundwave.rf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.ionosphere.RotatorPropagation;
import dev.groundwave.ionosphere.SpaceWeather;
import org.junit.jupiter.api.Test;

class InstrumentAndRotatorTest {
	@Test
	void smeterReferenceAndFormattingWorkForHfAndVhf() {
		assertEquals(-73.0, Instrument.reference(7_000_000L));
		assertEquals(-93.0, Instrument.reference(145_500_000L));
		assertEquals("S9", Instrument.sText(-73.0, 7_000_000L));
		assertEquals("S9 +10 dB", Instrument.sText(-63.0, 7_000_000L));
		assertEquals(1.0, Instrument.foldback(1.0), 0.0);
		assertTrue(Instrument.foldback(3.0) < 1.0);
		assertTrue(Instrument.approach(0.0, 1.0, 0.05) > 0.0
			&& Instrument.approach(0.0, 1.0, 0.05) < 1.0);
	}

	@Test
	void rotatorPropagationReturnsHfModes() {
		SpaceWeather.Conditions day = SpaceWeather.at(6000, 45.0);
		assertTrue(!RotatorPropagation.paths(7.0, 500_000.0, day).isEmpty());
		assertNotNull(RotatorPropagation.solve(7.0, 500_000.0, day));
		assertTrue(RotatorPropagation.paths(145.0, 500_000.0, day).isEmpty());
	}
}

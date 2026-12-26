package dev.groundwave.rf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class AtuModelTest {
	@Test void tunerSettlesAndOnlyMatchesItsNarrowWindow() {
		AtuModel atu = new AtuModel();
		atu.startTune(7_030_000L, 100L);
		assertTrue(atu.tuning());
		atu.tickTune(139L);
		assertTrue(atu.tuning());
		atu.tickTune(140L);
		assertTrue(!atu.tuning());
		atu.tuneNow(4.0);
		assertEquals(atu.matchedSwr(4.0), atu.shownSwr(7_030_000L, 4.0), 1e-9);
		assertTrue(atu.insertionLossDb(7_030_000L, 4.0) >= 0.5);
		assertEquals(4.0, atu.shownSwr(7_050_000L, 4.0), 1e-9);
		assertEquals(0.0, atu.insertionLossDb(7_050_000L, 4.0), 1e-9);
	}
}

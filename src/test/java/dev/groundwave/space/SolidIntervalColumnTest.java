package dev.groundwave.space;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SolidIntervalColumnTest {
	private final SolidIntervalColumn column = new SolidIntervalColumn(List.of(
		new SolidInterval(-64, 4, 3),   // terrain
		new SolidInterval(100, 1, 4),   // wind-turbine generator
		new SolidInterval(160, 1, 4)    // high-voltage cable
	));

	@Test
	void airAndFloatingBlocksAreRepresentedByComplementIntervals() {
		assertTrue(column.isSolid(-64));
		assertTrue(column.isSolid(-61));
		assertFalse(column.isSolid(-60));
		assertFalse(column.isSolid(99));
		assertTrue(column.isSolid(100));
		assertFalse(column.isSolid(101));
		assertFalse(column.isSolid(159));
		assertTrue(column.isSolid(160));
		assertFalse(column.isSolid(161));
	}

	@Test
	void highestSolidRespectsBaseHeightCap() {
		assertEquals(-61, column.highestSolidAtOrBelow(-59));
		assertEquals(100, column.highestSolidAtOrBelow(120));
		assertEquals(160, column.highestSolidAtOrBelow(200));
		assertEquals(Integer.MIN_VALUE, column.highestSolidAtOrBelow(-65));
	}
}

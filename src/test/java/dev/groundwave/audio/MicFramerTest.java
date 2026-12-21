package dev.groundwave.audio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class MicFramerTest {
	@Test
	void fifoFramesSurviveJitteredArrival() {
		MicFramer framer = new MicFramer(4, 4);
		double[] a = {1, 2, 3, 4};
		double[] b = {5, 6, 7, 8};
		double[] c = {9, 10, 11, 12};
		framer.accept(a, 0);
		framer.accept(b, 0);
		assertArrayEquals(new double[]{1, 2, 3, 4}, framer.next(0, 10));
		assertArrayEquals(new double[]{1, 2, 3, 4}, framer.next(0, 10));
		framer.accept(c, 1);
		assertArrayEquals(new double[]{5, 6, 7, 8}, framer.next(1, 10));
		assertArrayEquals(new double[]{9, 10, 11, 12}, framer.next(2, 10));
	}
}

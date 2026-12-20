package dev.groundwave.ionosphere;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.space.Vector3;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Golden values from HamRadio 3.1.0 RadioSky/Meteors (2026-12-20). */
class RadioSkyGoldenTest {
	private static final RadioSky.Surface FREE_SPACE_SURFACE = new RadioSky.Surface() {
		@Override
		public double reflect(Vector3 at) {
			return 0.0;
		}

		@Override
		public double obstruction(Vector3 from, Vector3 to) {
			return 0.0;
		}
	};

	private static void close(double expected, double actual) {
		assertEquals(expected, actual, Math.max(1.0e-5, Math.abs(expected) * 1.0e-9));
	}

	@Test
	void multiHopPathsMatchHamRadioVectors() {
		Ionosphere.Field field = new Ionosphere.Field(6000L, 45.0, 0.0, 1.0);
		Vector3 a = new Vector3(0, 64, 0);
		List<RadioSky.Hop> fiveHundred = RadioSky.hops(field, 7.0, a, new Vector3(500_000, 64, 0), FREE_SPACE_SURFACE);
		assertEquals(5, fiveHundred.size());
		close(134.502310265, fiveHundred.get(0).loss());
		close(0.390405759, fiveHundred.get(0).txEl());
		close(153.767040675, fiveHundred.get(3).loss());
		assertEquals(2, fiveHundred.get(3).number());
		assertEquals(1, fiveHundred.get(0).peaks().size());
		assertEquals(5, fiveHundred.get(4).peaks().size());

		List<RadioSky.Hop> twoThousand = RadioSky.hops(field, 7.0, a, new Vector3(2_000_000, 64, 0), FREE_SPACE_SURFACE);
		assertEquals(10, twoThousand.size());
		close(154.573910592, twoThousand.get(0).loss());
		close(204.676780074, twoThousand.get(2).loss());
	}

	@Test
	void landingHorizonScatterAndMeteorSeedsMatchHamRadio() {
		Ionosphere.Field field = new Ionosphere.Field(6000L, 45.0, 0.0, 1.0);
		Vector3 a = new Vector3(0, 64, 0);
		RadioSky.Landing landing = RadioSky.landing(field, 7.0, a,
			new Vector3(Math.cos(Math.toRadians(30)), Math.sin(Math.toRadians(30)), 0));
		assertNotNull(landing);
		close(638496.554099335, landing.distance());
		close(198219.023733621, landing.height());
		close(0.0, RadioSky.horizonLoss(0, 1, 1));
		close(66.640611741, RadioSky.horizonLoss(1_000_000, 1, 1));

		RadioSky.Path scatter = RadioSky.scatter(field, 50.0, a, new Vector3(1_000_000, 64, 0), FREE_SPACE_SURFACE);
		assertNotNull(scatter);
		assertEquals("scatter", scatter.kind());
		close(170.720537, scatter.loss());
		assertEquals(1, scatter.points().size());
		assertTrue(!Meteors.shower(0) && !Meteors.showerNight(15000));
		assertTrue(!Meteors.schedule(123L, 0L).isEmpty());
	}
}

package dev.groundwave.ionosphere;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Golden values produced by the HamRadio 3.1.0 JAR on 2026-12-20. */
class HamRadioGoldenVectorsTest {
	private static void close(double expected, double actual) {
		assertEquals(expected, actual, Math.max(1.0e-5, Math.abs(expected) * 1.0e-9));
	}

	@Test
	void spaceWeatherMatchesHamRadioVectors() {
		SpaceWeather.Conditions midnight = SpaceWeather.at(0, 0.0);
		close(0.0, midnight.sunlight());
		close(292525.101208, midnight.height());
		close(4.549882, midnight.criticalMHz());
		close(1.5, midnight.absorption());
		close(0.0, midnight.extraNoise());
		close(0.0, midnight.sporadicE());

		SpaceWeather.Conditions noon = SpaceWeather.at(6000, 45.0);
		close(1.0, noon.sunlight());
		close(248077.203677, noon.height());
		close(7.402508, noon.criticalMHz());
		close(8.5, noon.absorption());

		SpaceWeather.Conditions sunset = SpaceWeather.at(12000, 45.0);
		close(0.0, sunset.sunlight());
		close(264474.898792, sunset.height());
		close(6.350118, sunset.criticalMHz());
		close(1.5, sunset.absorption());
	}

	@Test
	void ionosphereFieldAndAbsorptionMatchHamRadioVectors() {
		Ionosphere.Field field = new Ionosphere.Field(0L, 45.0, 0.0, 1.0);
		Ionosphere.Geo geo = field.at(10.0, -10.0);
		Ionosphere.Column column = field.at(geo);
		close(58247799.999301, column.d().electrons());
		close(1633021413.562532, column.e().electrons());
		close(0.0, column.f1().electrons());
		close(275966251624.424, column.f2().electrons());
		close(1175863229.336387, column.electrons(100000.0));
		close(0.109215, column.absorption());
		close(0.0, column.contrast());

		SkyAbsorption.Column cc = (index, ray) -> column;
		close(0.237973, SkyAbsorption.integrate(7.0, Math.toRadians(15.0), 4, cc));
		close(0.059955, SkyAbsorption.integrate(14.0, Math.toRadians(15.0), 4, cc));
		close(0.529733, SkyAbsorption.integrate(3.5, Math.toRadians(30.0), 4, cc));
		assertTrue(SkyAbsorption.shellLength(Math.toRadians(15.0)) > 0.0);
	}
}

package dev.groundwave.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class SstvCompatibilityTest {
	@Test
	void modesAndEncoderCoverTheHamRadioSstvTable() {
		assertTrue(SstvModes.MODES.size() >= 30);
		SstvModes.Mode martin = SstvModes.MODES.stream().filter(m -> m.name().equals("Martin M1"))
			.findFirst().orElseThrow();
		assertEquals(44, martin.vis());
		assertEquals(320, martin.width());
		assertEquals(256, martin.rows());
		assertTrue(SstvModem.frameCount(martin) > 0);
		BufferedImage image = new BufferedImage(martin.width(), martin.rows(), BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < martin.rows(); y++) {
			for (int x = 0; x < martin.width(); x++) {
				image.setRGB(x, y, ((x * 3) << 16) | ((y * 2) << 8) | (x ^ y));
			}
		}
		SstvModem.Encoder encoder = new SstvModem.Encoder(martin, image);
		byte[] first = encoder.next();
		assertNotNull(first);
		assertTrue(first.length > 0);
		SstvModem.Decoder decoder = new SstvModem.Decoder(image1 -> { });
		decoder.select(martin);
		decoder.push(0.5);
	}

	@Test
	void eightBitCompandingIsBoundedAndHasAQuietFloor() {
		for (int x : new int[]{0, 100, 1000, 16384, 32767, -32767}) {
			byte b = PcmCompanding.encode(x);
			short decoded = PcmCompanding.decode(b);
			assertTrue(Math.abs(decoded) <= 32767);
			if (x == 0) assertEquals(0, decoded);
		}
	}
}

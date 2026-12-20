package dev.groundwave.aprs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.digital.Ft8Messages;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Golden values from HamRadio 3.1.0 AX.25/AFSK/FT8 helpers (2026-12-20). */
class DigitalCompatibilityTest {
	@Test
	void ax25BodyAndCrcMatchHamRadioAndDecodeRoundTrips() {
		Ax25.Frame frame = new Ax25.Frame(Ax25.Address.parse("APRS"), Ax25.Address.parse("N0CALL-5"),
			List.of(Ax25.Address.parse("WIDE1-1")), ">test 1".getBytes(StandardCharsets.US_ASCII));
		byte[] body = Ax25.body(frame);
		assertEquals(32, body.length);
		assertEquals(3911, Ax25.crc(body));
		assertEquals("82a0a4a64040609c60868298986aae92888a62406303f03e746573742031c8a5",
			HexFormat.of().formatHex(body));
		boolean[] bits = Ax25.encode(frame);
		assertEquals(305, bits.length);
		Ax25.Frame decoded = Ax25.decode(bits);
		assertEquals("N0CALL-5", decoded.source().toString());
		assertEquals("APRS", decoded.destination().toString());
		assertArrayEquals(">test 1".getBytes(StandardCharsets.US_ASCII), decoded.info());
		assertEquals(List.of(Ax25.Address.parse("WIDE1-1")), decoded.path());
	}

	@Test
	void afskModulationMatchesHamRadioVector() {
		Ax25.Frame frame = new Ax25.Frame(Ax25.Address.parse("APRS"), Ax25.Address.parse("N0CALL-5"),
			List.of(Ax25.Address.parse("WIDE1-1")), ">test 1".getBytes(StandardCharsets.US_ASCII));
		short[] pcm = Afsk.modulate(Ax25.encode(frame), Afsk.Profile.VHF);
		assertEquals(4067, pcm.length);
		assertEquals(0, pcm[0]);
		assertEquals(15556, pcm[100]);
		assertEquals(0, pcm[1000]);
		assertTrue(Afsk.profile(145_500_000L) == Afsk.Profile.VHF);
	}

	@Test
	void ft8TextHelpersMatchHamRadio() {
		assertEquals("CQ Q1ABC", Ft8Messages.normalize(" cq q1abc "));
		assertTrue(Ft8Messages.call("Q1ABC"));
		assertEquals("IO91", Ft8Messages.grid4("IO91wm"));
		assertEquals("-10", Ft8Messages.report(-10));
		assertEquals("Q1ABC", Ft8Messages.cq("CQ Q1ABC IO91").call());
		assertEquals(List.of("Q2XYZ Q1ABC IO91", "Q2XYZ Q1ABC -10", "Q2XYZ Q1ABC R-10",
			"Q2XYZ Q1ABC RR73", "Q2XYZ Q1ABC 73", "CQ Q1ABC IO91"),
			Ft8Messages.standard("Q1ABC", "Q2XYZ", "IO91", -10, false));
	}
}

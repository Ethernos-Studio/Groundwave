package dev.groundwave.repeater;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepeaterCoreTest {
	private static final RepeaterController.Config CFG = new RepeaterController.Config(
		20, 8, 10, 100, 6, '*', '#');

	@Test
	void repeatTailTimeoutAndIdentStateMachine() {
		RepeaterController rc = new RepeaterController(CFG);
		for (int i = 0; i < 5; i++) {
			var out = rc.tick(true);
			assertTrue(out.transmitterKeyed());
			assertTrue(out.userAudioForwarded());
		}
		for (int i = 0; i < 7; i++) {
			var out = rc.tick(false);
			assertEquals(RepeaterController.State.TAIL, out.state());
			assertTrue(out.transmitterKeyed());
		}
		assertEquals(RepeaterController.State.IDLE, rc.tick(false).state());

		for (int i = 0; i < 20; i++) rc.tick(true);
		assertEquals(RepeaterController.State.TIMEOUT, rc.tick(true).state());
		assertFalse(rc.tick(true).transmitterKeyed());

		rc.onDtmf('*');
		assertFalse(rc.repeaterEnabled());
		rc.onDtmf('*');
		assertTrue(rc.repeaterEnabled());
	}

	@Test
	void dtmfDecoderReadsTonePairs() {
		List<Character> digits = new ArrayList<>();
		DtmfDecoder decoder = new DtmfDecoder(16_000, 20, digits::add);
		for (char digit : new char[]{'1', '2', '3', '*'}) {
			double low = switch (digit) {
				case '1', '2', '3' -> 697;
				case '*' -> 941;
				default -> 770;
			};
			double high = switch (digit) {
				case '1' -> 1209;
				case '2' -> 1336;
				case '3' -> 1477;
				case '*' -> 1209;
				default -> 1336;
			};
			double[] tone = new double[16_000 / 10];
			for (int i = 0; i < tone.length; i++) {
				tone[i] = 0.3 * (Math.sin(2 * Math.PI * low * i / 16_000)
					+ Math.sin(2 * Math.PI * high * i / 16_000));
			}
			decoder.push(tone);
			decoder.push(new double[16_000 / 10]);
		}
		assertEquals(List.of('1', '2', '3', '*'), digits);
	}
}

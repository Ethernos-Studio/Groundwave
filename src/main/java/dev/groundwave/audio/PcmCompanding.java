package dev.groundwave.audio;

/** 8-bit mu-law-like speech companding from HamRadio 3.1.0 (Apache-2.0). */
public final class PcmCompanding {
	private PcmCompanding() {
	}

	public static byte encode(int x) {
		return (byte)(Math.signum(x) * (float)Math.round(127.0 * Math.log1p(255.0
			* Math.abs((double)x) / 32768.0) / Math.log(256.0)));
	}

	public static short decode(byte b) {
		return (short)(Math.signum(b) * (float)Math.min(32767L, Math.round(32768.0
			* Math.expm1(Math.log(256.0) * (double)Math.abs(b) / 127.0) / 255.0)));
	}
}

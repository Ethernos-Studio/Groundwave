package dev.groundwave.space;

/** HamRadio/P.372 environment categories (0 quiet rural … 3 city). */
public enum NoiseEnvironment {
	QUIET_RURAL(0), RURAL(1), SUBURBAN(2), CITY(3);

	private final int index;

	NoiseEnvironment(int index) {
		this.index = index;
	}

	public int index() {
		return index;
	}

	public static NoiseEnvironment ofIndex(int index) {
		for (NoiseEnvironment environment : values()) {
			if (environment.index == index) {
				return environment;
			}
		}
		return RURAL;
	}
}

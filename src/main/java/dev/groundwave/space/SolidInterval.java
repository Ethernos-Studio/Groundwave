package dev.groundwave.space;

/** One inclusive-bottom, inclusive-top run of solid blocks in a vertical column. */
public record SolidInterval(int bottomY, int height, int materialId) {
	public SolidInterval {
		if (height <= 0) {
			throw new IllegalArgumentException("solid interval height must be positive");
		}
	}

	public int topY() {
		return bottomY + height - 1;
	}

	public boolean contains(int y) {
		return y >= bottomY && y <= topY();
	}
}

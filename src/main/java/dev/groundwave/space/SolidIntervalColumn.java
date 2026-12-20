package dev.groundwave.space;

import java.util.Comparator;
import java.util.List;

/** Sorted solid runs for one world column; air is the complement and the sky is implicit. */
public final class SolidIntervalColumn {
	private final List<SolidInterval> intervals;

	public SolidIntervalColumn(List<SolidInterval> intervals) {
		this.intervals = intervals.stream().sorted(Comparator.comparingInt(SolidInterval::bottomY)).toList();
	}

	public List<SolidInterval> intervals() {
		return intervals;
	}

	public boolean isSolid(int y) {
		for (SolidInterval interval : intervals) {
			if (interval.bottomY() > y) {
				return false;
			}
			if (interval.contains(y)) {
				return true;
			}
		}
		return false;
	}

	/** Highest solid Y at or below {@code y}; MIN_VALUE when the column has no such solid. */
	public int highestSolidAtOrBelow(int y) {
		int best = Integer.MIN_VALUE;
		for (SolidInterval interval : intervals) {
			if (interval.bottomY() > y) {
				break;
			}
			best = Math.max(best, Math.min(y, interval.topY()));
		}
		return best;
	}
}

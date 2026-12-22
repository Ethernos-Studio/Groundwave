package dev.groundwave.core.rf;

/** First-order DL-1 TX/RX duplexer data used when both paths share one antenna. */
public final class DuplexerModel {
	public static final double TX_INSERTION_LOSS_DB = 1.2;
	public static final double RX_INSERTION_LOSS_DB = 1.2;
	public static final double TX_TO_RX_ISOLATION_DB = 70.0;

	private DuplexerModel() {
	}
}

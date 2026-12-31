package dev.groundwave.antenna;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * Loads the versioned NEC-2 pattern pack bundled with Groundwave. The pack is
 * generated from real NEC-2 runs; see docs/nec2 in the Skyfield repository.
 */
public final class NecPatternLibrary {
	private static final int MAGIC = 0x53464E31; // "SFN1"
	private static final int VERSION = 2;
	private static final String RESOURCE = "/dev/groundwave/antenna/nec_patterns.bin.gz";
	private static final Map<String, NecPattern> PATTERNS = load();

	private NecPatternLibrary() {
	}

	public static NecPattern require(String id) {
		NecPattern pattern = PATTERNS.get(id);
		if (pattern == null) throw new IllegalArgumentException("missing NEC pattern: " + id);
		return pattern;
	}

	public static Set<String> ids() {
		return Collections.unmodifiableSet(PATTERNS.keySet());
	}

	private static Map<String, NecPattern> load() {
		Map<String, NecPattern> result = new LinkedHashMap<>();
		try (InputStream raw = NecPatternLibrary.class.getResourceAsStream(RESOURCE)) {
			if (raw == null) throw new IllegalStateException("NEC pattern pack not found: " + RESOURCE);
			try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw)))) {
				if (in.readInt() != MAGIC) throw new IllegalStateException("bad NEC pattern pack magic");
				int version = in.readUnsignedShort();
				if (version != VERSION) throw new IllegalStateException("unsupported NEC pattern pack version " + version);
				int count = in.readInt();
				if (count <= 0 || count > 1024) throw new IllegalStateException("bad NEC pattern count " + count);
				for (int p = 0; p < count; p++) {
					String id = in.readUTF();
					int elevationCount = in.readUnsignedShort();
					if (elevationCount < 2 || elevationCount > 721) {
						throw new IllegalStateException("bad NEC elevation count " + elevationCount);
					}
					float[] values = new float[NecPattern.AZIMUTH_COUNT * elevationCount];
					for (int i = 0; i < values.length; i++) {
						// 0.1 dBi quantisation; -32768 stays reserved for a future sparse/null marker.
						values[i] = in.readShort() / 10.0f;
					}
					if (result.put(id, new NecPattern(values, elevationCount)) != null) {
						throw new IllegalStateException("duplicate NEC pattern id: " + id);
					}
				}
				if (in.read() != -1) throw new IllegalStateException("trailing data in NEC pattern pack");
			}
		} catch (IOException e) {
			throw new ExceptionInInitializerError(e);
		}
		return Collections.unmodifiableMap(result);
	}
}

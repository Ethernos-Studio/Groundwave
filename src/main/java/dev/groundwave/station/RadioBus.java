package dev.groundwave.station;

import dev.groundwave.space.VirtualWorld;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Cross-mod station bus. Adapters publish their stations here instead of
 * keeping an independent receiver universe; every tick is mixed by the same
 * server-authoritative {@link BandShard}. This is the pure-Java seam that the
 * Minecraft adapters will use for Skyfield <-> HamRadio interoperation.
 */
public final class RadioBus {
	/** Shared seed contract for adapters using the same radio bus. */
	public static final long BUS_NOISE_SEED = 0x47574C494E4BL;
	private final BandShard shard;
	private final Map<UUID, StationEndpoint> endpoints = new LinkedHashMap<>();

	public RadioBus(VirtualWorld world, long noiseSeed) {
		this.shard = new BandShard(world, noiseSeed);
	}

	public void put(StationEndpoint endpoint) {
		endpoints.put(endpoint.id(), endpoint);
		shard.updateStation(endpoint.toVirtualStation());
	}

	public void remove(UUID id) {
		endpoints.remove(id);
		shard.removeStation(id);
	}

	public StationEndpoint endpoint(UUID id) {
		return endpoints.get(id);
	}

	public Optional<String> sourceOf(UUID id) {
		StationEndpoint endpoint = endpoints.get(id);
		return endpoint == null ? Optional.empty() : Optional.of(endpoint.source());
	}

	public List<BusReception> tick() {
		List<BandShard.Reception> raw = shard.tick();
		List<BusReception> result = new ArrayList<>(raw.size());
		for (BandShard.Reception reception : raw) {
			result.add(new BusReception(reception.receiverId(),
				sourceOf(reception.receiverId()).orElse("unknown"), reception.callsign(),
				reception.audio(), reception.snrDb(), reception.signalPowerDbm(),
				reception.squelched(), reception.bestLink(), reception.transmitterId()));
		}
		return result;
	}

	public Map<UUID, StationEndpoint> endpoints() {
		return Map.copyOf(endpoints);
	}

	public record BusReception(UUID receiverId, String receiverSource, String callsign, double[] audio,
			double snrDb, double signalPowerDbm, boolean squelched, dev.groundwave.link.LinkReport bestLink,
			UUID transmitterId) {
	}
}

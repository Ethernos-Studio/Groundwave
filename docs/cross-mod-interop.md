# Cross-mod radio interoperability contract

Groundwave is the shared, server-authoritative radio space. Shared math alone is
not interoperation: stations from Skyfield and HamRadio publish into the same
station bus and consume filtered receptions from the same authoritative chain.

## Pure-Java seam

- `dev.groundwave.station.StationEndpoint` — id, adapter source (`skyfield` /
  `hamradio`), position, frequency, modulation, power/gains, transmit state and
  the current audio frame.
- `dev.groundwave.station.RadioBus` — registers endpoints and ticks one shared
  `BandShard`; `BusReception` carries the receiver's source so each mod adapter
  can route the decoded frame back into its own session.
- `BandShard.updateStation(VirtualStation)` updates an audio frame without a
  control-plane event.
- `BandShard` applies FM capture / co-channel interference and skips a station
  that is transmitting while it would be receiving on the same half-duplex path.
- `dev.groundwave.audio.AudioResampler`, `MicFramer` and `Agc` are the adapter
  boundary helpers between 16 kHz client/capture audio and 48 kHz shared frames.
- `dev.groundwave.repeater` owns the platform-independent DTMF and repeater
  control state machine.

## Minecraft adapters

- **Skyfield → Groundwave**: `SkyfieldBridge.activeTransmitters(level)` and
  `.world(level, reference)` publish station state and 48 kHz audio frames;
  Groundwave's BandShard can then feed HamRadio receivers.
- **HamRadio → Groundwave**: `RadioInterop.capture(...)` captures transmitted
  HamRadio FM/NFM audio; `externalTransmitters(level)` exposes 48 kHz frames
  with position, frequency and power. Skyfield's `ReceptionService` appends
  these reflectively and uses its normal FM receive path.
- **Groundwave → HamRadio**: `RadioInterop` consumes RadioBus receptions and
  sends decoded audio back through the normal HamRadio packets path.
- **Groundwave → Skyfield**: Skyfield's receive path mixes captured HamRadio
  transmitters with its own via the same Groundwave models.

Adapters are optional at compile time where possible; the base mods must still
load and work without the other mod being installed.

## Packaging

Groundwave is its own Fabric library mod (`groundwave`), installed once in the
mods directory. Skyfield Radio and HamRadio declare a dependency and must not
bundle private nested copies, because propagation profile, RadioBus and
resampler state need to be shared once per JVM. Pure Java APIs and shared
constants (for example `RadioBus.BUS_NOISE_SEED`) live here; Minecraft blocks,
items, UI and energy remain in the adapters.

## Testing and limits

- `RadioBusInteropTest` is a pure Java loopback proof between Skyfield and
  HamRadio sources; it does not substitute for an in-game audio check.
- Cross-mod audio still depends on the same propagation profile, antenna data,
  modulation, bandwidth and resampling conventions on both sides.
- Digital modes (FT8/APRS) need shared decoded messages or shared modems/time
  slots, not just sample forwarding; the bridge currently targets FM voice.

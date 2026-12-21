# Cross-mod radio interoperability contract

Groundwave is the shared, server-authoritative radio space. Shared math alone is
not interoperation: stations from Skyfield and HamRadio must publish into the
same station bus and consume receptions from the same authoritative chain.

## Pure-Java seam (implemented)

- `dev.groundwave.station.StationEndpoint` — id, adapter source (`skyfield` /
  `hamradio`), position, frequency, modulation, power/gains, transmit state and
  the current audio frame.
- `dev.groundwave.station.RadioBus` — registers endpoints and ticks one
  shared `BandShard`; `BusReception` carries the receiver's source so each mod
  adapter can route the decoded frame back into its own session.
- `BandShard.updateStation(VirtualStation)` updates an audio frame without a
  control-plane event.
- `dev.groundwave.audio.AudioResampler.linear(...)` is the adapter boundary
  for 48 kHz Groundwave frames and HamRadio's 16 kHz session audio.

`RadioBusInteropTest` is a loopback proof: a **Skyfield source** publishes an FM
station at 145.500 MHz and a **HamRadio source** at the same frequency/mode
receives the shared frame with a valid link report.

## Still required for Minecraft gameplay interop

1. Server-level (per dimension) `RadioBus` lifetime and tick binding.
2. Skyfield adapter: publish actual station state/audio and consume
   `BusReception` back into `ReceptionService`.
3. HamRadio adapter: publish actual `RadioServer` device state/audio and inject
   received audio/messages into its receiver session.
4. Align channel semantics: modulation, bandwidth, squelch, audio codec/rate,
   power units, antenna gain/height and weather/environment. Start with FM
   145.500, then SSB/AM/CW; digital FT8/APRS needs shared decoded messages or
   shared audio modems/time slots, not just sample forwarding.
5. Guard double-counting: initially the bus computes only cross-mod links while
   existing same-mod links remain unchanged; migrate same-mod links after tests.

## First Minecraft-side bridge (compile-verified prototype)

- Skyfield exposes `skyfield.fabric.SkyfieldBridge.activeTransmitters(level)`
  and `.world(level, reference)`. It snapshots transmitting block radios and
  handhelds, including their current 48 kHz audio frame.
- HamRadio adds `radio.RadioInterop`, called from `RadioServer.tick(server)`.
  It finds Skyfield by reflection (no compile-time Skyfield dependency),
  publishes Skyfield transmit endpoints and HamRadio receiver endpoints into a
  per-level `RadioBus`, resamples 48 kHz to 16 kHz, and sends the decoded audio
  to the HamRadio client through the existing `Packets.Audio` path.
- Existing local HamRadio routing remains untouched; initially only
  Skyfield -> HamRadio is bridged. In-game verification is still required
  after a server/client restart; this is not yet claimed as a finished
  experience.

## Second bridge direction (HamRadio -> Skyfield, compile-verified)

- `RadioInterop.capture(...)` is called from `RadioServer.route` for each
  transmitted FM/NFM voice frame. It keeps a short rolling 16 kHz PCM capture
  per HamRadio transmitter.
- `RadioInterop.externalTransmitters(level)` exposes HamRadio captures at
  48 kHz with position/frequency/power.
- Skyfield `ReceptionService` reflectively appends these transmitters to its
  normal FM receive list and runs them through the same Skyfield
  `FmReceiver`/S-meter path.
- Logs: `Cross-mod bridge received N HamRadio FM transmitter(s)` in Skyfield
  and `Cross-mod bridge delivering Skyfield reception to HamRadio receiver ...`
  in HamRadio.

Both directions are now compile-verified and installed in the test instance,
but actual in-game audio/level verification is still outstanding.

The current RadioBus is the pure Java contract and a tested single-node
loopback; the reflection bridge above is the first Minecraft integration seam
for "Skyfield transmits, HamRadio receives".

## Packaging and shared state

Groundwave is now its own Fabric library mod (`groundwave`), installed as
`groundwave-0.2.0-SNAPSHOT.jar`. Skyfield and HamRadio depend on it instead of
bundling private nested copies, so static state such as
`PropagationProfile.current` and `RadioBus` is shared once per JVM. The bus
noise seed contract is `RadioBus.BUS_NOISE_SEED` (`0x47574C494E4B`, ASCII
"GWLINK").

FM modulation is stateful (`FmModulator`) across 50 ms frames. Resetting the
carrier phase at each frame boundary produced a 20 Hz click/buzz on held
tones and broke timing-sensitive SSTV reception; both Skyfield's receiver and
BandShard now carry phase across frames.

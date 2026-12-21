# HamRadio 3.1.0 / 3.2.0 compatibility status

Groundwave's shared physics was ported from the public `hamradio-3.1.0.jar`
(Apache-2.0). The JAR was decompiled only to understand the algorithm and to
generate golden values; Groundwave does not load HamRadio or Minecraft classes.

## Drop-in compatible pure classes

| HamRadio 3.1.0 | Groundwave 0.1.0 | Golden regression |
|---|---|---|
| `radio.SpaceWeather` | `dev.groundwave.ionosphere.SpaceWeather` | `HamRadioGoldenVectorsTest`, `HamRadioGoldenNoiseTest` |
| `radio.Ionosphere` | `dev.groundwave.ionosphere.Ionosphere` | `HamRadioGoldenVectorsTest` |
| `radio.SkyAbsorption` | `dev.groundwave.ionosphere.SkyAbsorption` | `HamRadioGoldenVectorsTest` |
| `radio.ReceiverNoise` | `dev.groundwave.noise.ReceiverNoise` | `HamRadioGoldenNoiseTest` |
| `radio.RadioPhysics` | `dev.groundwave.rf.RadioPhysics` | `HamRadioRfGoldenTest` |
| `radio.RfDetail` | `dev.groundwave.propagation.RfDetail` | `HamRadioRfGoldenTest` |
| `radio.WeatherPhysics` (pure helpers) | `dev.groundwave.propagation.WeatherPhysics` | RF golden tests |
| `radio.RadioSky`, `radio.Meteors` | `dev.groundwave.ionosphere.RadioSky`, `Meteors` | `RadioSkyGoldenTest` |
| `radio.TunerMatch` | `dev.groundwave.rf.TunerMatch` | `TunerMatchGoldenTest` |
| `radio.Instrument` | `dev.groundwave.rf.Instrument` | `InstrumentAndRotatorTest` |
| `radio.RotatorPropagation` | `dev.groundwave.ionosphere.RotatorPropagation` | `InstrumentAndRotatorTest` |
| `radio.audio.Agc`, `IfFilter`, `Hilbert`, `CwTone`, `ChannelNoise`, `AntiAlias`, `ComplexMixer`, `ChannelRules` | `dev.groundwave.audio.*` | `AudioCompatibilityTest` |
| `radio.audio.SstvModes`, `SstvModem` | `dev.groundwave.audio.*` + `PcmCompanding` | `SstvCompatibilityTest` |
| `radio.aprs.Afsk`, `Ax25` | `dev.groundwave.aprs.*` | `DigitalCompatibilityTest` |
| `radio.Ft8Messages` | `dev.groundwave.digital.Ft8Messages` | `DigitalCompatibilityTest` |
| `radio.orbit.SGP4`, `TLE`, `ElsetRec`, `Orbit` | `dev.groundwave.orbit.*` | `OrbitGoldenTest` |
| `radio.SatelliteService` pass math | `dev.groundwave.orbit.SatelliteLink` | `SatelliteLinkTest` |

Golden tests compare outputs produced by the actual HamRadio 3.1.0 JAR.
`RadioSky` was run with a minimal `net.minecraft.world.phys.Vec3` stub because
the HamRadio class only needs vector arithmetic; no Minecraft code is used by
the Groundwave port.

## Still tied to HamRadio's Minecraft glue

These remain in the HamRadio mod until its source is available (or the
HamRadio author supplies the adapter target):

- `RadioServer` — sessions, Minecraft inventory/energy, packet dispatch, tick loop
- `Device`, `DeviceBlock`, `GearItems`, `Packets`, `AntennaPlacement`,
  `FixedAiming`, `AntennaGeometry`, `RotatorGeometry`
- `RadioCatalog` — includes the mod's model-extension and Minecraft item ID API
- `SatelliteService` — network/TLE fetch and server-player bridge
- `AprsChannel`, `TailAudio`, `MeteorService` — server-player/replay glue
- client rendering/UI classes under `radio.client.*`

## Adapter contract for HamRadio

The intended migration is mechanical:

1. Replace pure physics calls with the Groundwave classes listed above.
2. Keep HamRadio blocks/items/screens unchanged; map the Minecraft world to
   `VirtualWorld`, `TerrainProvider`, `WorldClock`, `NoiseEnvironment`.
3. Feed station state into `LinkEngine`/`BandShard`; keep `RadioServer`'s
   session semantics and UI payloads as the Minecraft-facing adapter.
4. Verify with the golden vectors before switching a model on by default;
   expose new models behind a config/version switch until all sessions match.

The golden tests currently cover the numerical behaviour of the ported physics,
not the Minecraft session/user-interface layer.

## HamRadio 3.2.0 source update

The full 3.2.0 source ZIP and usage guide were provided on 2026-12-20. First
ported pure changes:

- `RainAttenuation` — ITU-R P.838-3 equations/tables; `RfDetail.rainLoss`
  now delegates to it (including elevation/vertical overloads)
- `LinkMath` — shared FSPL/horizon/directPath/hopDistance arithmetic
- `DelaySpread` — two fixed complex echo taps; `ComplexMixer` 3.2 update
- `CwTone` 3.2 chirp/frequency decay
- `RfDetail.yagiElevation` and near-neighbor coupling helper
- Updated rain golden values to the 3.2.0 JAR: 24 GHz/10 km 8.706044529 dB
  (normal), 41.265931408 dB (thunder)
- First real HamRadio source adapter: copied 3.2.0 source to
  `AIWorkspace/hamradio-3.2.0`, added the Groundwave composite dependency and
  replaced package-private `radio.LinkMath` arithmetic with the Groundwave
  implementation. `compileJava`, `radioSelfTest`, `build` and
  `verifyReleaseContents` pass.
- Expanded the HamRadio source adapter to delegate `RadioPhysics`/`LinkMath`,
  `RainAttenuation`, `TunerMatch`, `Instrument`, `CwTone`, `DelaySpread` and
  `ComplexMixer` to Groundwave while retaining the original HamRadio class and
  record signatures. `radioSelfTest` passes: `Ham Radio logic checks passed`.
- Added Groundwave's 3.2 `ReceiverNoise.Parts`/legacy/parts model and
  `RfDetail` profile conductivity. HamRadio's `ReceiverNoise` and `RfDetail`
  now delegate to Groundwave; HamRadio `RadioServer.propagationProfile()` also
  mirrors the loaded JSON profile into Groundwave's `PropagationProfile.current`.
- Groundwave packaging is now a standalone Fabric library mod; Skyfield and
  HamRadio declare it as a dependency and no longer nest private copies of
  `dev.groundwave.*`. HamRadio's cross-mod bridge caches the resolved
  reflection methods and uses the shared `RadioBus.BUS_NOISE_SEED` contract.
- `PropagationProfile` — data-driven man-made/noise/atmosphere/ground/ionosphere
  profiles with the 3.2.0 default (3.1.0) values; `SpaceWeather`, `Ionosphere`
  and layer heights now read the profile

Still to adapt from the 3.2.0 source: receiver-noise `Parts`/legacy view,
noise environment sampling, radio-session
and UI integration. The 3.2.0 JAR/source are kept as reference under the
temporary inspection directory; Minecraft source adaptation will be done in a
separate copy of the 3.2.0 source tree.

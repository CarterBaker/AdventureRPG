# Weather Pipeline — Instructions for Claude

Clouds, weathers, seasons, the moving weather pattern, wind, temperature, rain and snow, and the sky's colours.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`WeatherPipeline` creates, in update order: `CloudManager` (archetypes and the baked cloud noise texture),
`WeatherManager` (weathers, the flow and what the weather is at any point), `SeasonManager` (season climates, blended
per frame), `WeatherPatternManager` (each grid's window of weather cells), `WindManager`, `PrecipitationManager` and
`SkyManager` (reads all of them).

## Where everything lives

| Folder | Holds |
|---|---|
| `cloud/`, `cloudmanager/` | `CloudData`, `CloudHandle`; manager, loader, builder |
| `weather/`, `weathermanager/` | `WeatherData`, `WeatherHandle`, `WeatherInstance`, `WeatherWindowStruct`; manager, loader, builder, `WeatherFlowSystem`, `RegionSampleSystem` |
| `season/`, `seasonmanager/` | `SeasonData`, `SeasonHandle`, `SkyPaletteStruct`, `SkyPhaseStruct`; manager, loader, builder, `SeasonBlendSystem` |
| `weatherpatternmanager/` | `WeatherPatternManager`, `TemperatureSystem`, `WeatherMapBufferSystem` (WeatherMapData UBO) |
| `wind/`, `windmanager/` | `WindData`, `WindHandle`, `WindInstance`; `WindManager`, `GlobalWindBranch`, `LocalWindBranch` |
| `precipitation/`, `precipitationmanager/` | `PrecipitationInstance`; manager, `PrecipitationBufferSystem`, `PrecipitationOcclusionBranch` |
| `temperature/` | `TemperatureInstance` |
| `skymanager/` | `SkyManager`, `SkyPaletteBranch`, `SkyColorSystem` (the single source of sky and cloud colour) |
| Per window (`RuntimeContext` creates them) | `skymanager/SkySystem` (the sky pass with sun, moon and stars) and `SquintSystem` (glare), `cloudmanager/WeatherSystem` (the raymarched clouds), `precipitationmanager/PrecipitationSystem`, `windmanager/WindLineSystem` and `FallingLeafSystem` |
| `util/` | `CloudNoiseUtility`, `SkyColorUtility`, `SkyNoiseUtility` (the sky's baked gradient noise), `WeatherFlowUtility`, `WeatherNoiseUtility`, `WeatherScaleUtility` |

## Who owns each operation

- **The weather at a point:** only `WeatherManager.resolveWeatherInSeason`, picking from a cached pool per biome and
  season.
- **The weather image:** `WeatherNoiseUtility.sample`, seamless on both axes; its sampler is the static
  `layeredNoise`, handed through `SeamlessAxisNoiseUtility.sample` with the seed and fixed coordinates so no lambda is
  allocated.
- **Sky colour:** only `SkyColorSystem`; eased ramps use `CurveUtility.smoothstep`, the cloud noise fade
  `CurveUtility.smootherstep`.
- **Sky noise:** `SkyManager.awake()` bakes it once through `SkyNoiseUtility` and keeps it on the GPU: a 256 x 256
  R16F map of a few octaves of the engine's simplex noise over the square the sky's horizontal directions span
  (`SKY_NOISE_SCALE`), and a 256-texel curve the first value and the day's variation run through
  (`SKY_NOISE_CURVE_MIN` to `_MAX`, both tokens). Each is normalised to the mean and spread of the value noise the sky
  pass used to sum per pixel (`SKY_NOISE_MEAN`, `_SPREAD`, `SKY_NOISE_CURVE_MEAN`, `_SPREAD`), so the sky shifts as
  much as before. `SkySystem` binds both (`u_skyNoise`, `u_skyNoiseCurve`); `SkyNoise.glsl` turns the direction with
  the time of day and reads.

## Settings

`WeatherSetting` beside `WeatherPipeline`: the cloud, weather and season builder keys first, then Weather, Cloud
(with the `CLOUD_NOISE_CHANNEL_*` slots), Wind, Precipitation, Temperature, Season, Sky & Atmosphere, and Weather Map
Buffer. The Shipwright section of `EngineSetting` still names `DEFAULT_SEASON_BASE_WIND_SPEED` until batch 9.

## Structs kept

The sky Structs are immutable parts of `SeasonData`; `WeatherWindowStruct` is per-grid scratch.

## Traps

- No static objects in a class: the temperature accents are fields on `SkyColorSystem`.
- Everything that moves with the flow is a closed-form function of the world's game seconds; never integrate it per
  frame.

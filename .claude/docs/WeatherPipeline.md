# Weather Pipeline — Instructions for Claude

Clouds, weathers, seasons, the moving weather pattern, wind, temperature, rain, falling and lying snow, and the sky's
colours. The design of snow and temperature is `Snow.md`.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`WeatherPipeline` creates, in update order: `CloudManager` (archetypes and the baked cloud noise texture),
`WeatherManager` (weathers, the flow and what the weather is at any point), `SeasonManager` (season climates, blended
per frame), `WeatherPatternManager` (each grid's window of weather cells), `WindManager`, `SnowManager` (the snow lying
round each grid), `PrecipitationManager` and `SkyManager` (reads all of them).

## Where everything lives

| Folder | Holds |
|---|---|
| `cloud/`, `cloudmanager/` | `CloudData`, `CloudHandle`; manager, loader, builder |
| `weather/`, `weathermanager/` | `WeatherGasStruct` (the gas a weather fills the air with), `WeatherData`, `WeatherHandle`, `WeatherInstance`, `WeatherWindowStruct`; manager, loader, builder, `WeatherFlowSystem`, `RegionSampleSystem` |
| `season/`, `seasonmanager/` | `SeasonData`, `SeasonHandle`, `SkyPaletteStruct`, `SkyPhaseStruct`; manager, loader, builder, `SeasonBlendSystem` |
| `weatherpatternmanager/` | `WeatherPatternManager`, `TemperatureSystem`, `WeatherMapBufferSystem` (WeatherMapData UBO) |
| `wind/`, `windmanager/` | `WindData`, `WindHandle`, `WindInstance`; `WindManager`, `GlobalWindBranch`, `LocalWindBranch` |
| `precipitation/`, `precipitationmanager/` | `PrecipitationInstance`; manager, `PrecipitationBufferSystem`, `PrecipitationOcclusionBranch` |
| `temperature/` | `TemperatureInstance` |
| `snow/` | `SnowData`, `SnowHandle` (a kind of snow), `SnowInstance` (one grid's window of depths), `SnowPackStruct` (one working-out, handed to a worker and back), `SnowTrailStruct`, `SnowTileStruct` (what has been pressed), `SnowPressStruct`, `SnowPuffRingStruct` |
| `snowmanager/` | `SnowManager`, `SnowLoader`, `SnowBuilder`, `SnowPackBranch` (how deep it lies), `SnowTrailBranch` (presses), `SnowBufferSystem` (SnowData UBO), `SnowTrailBufferSystem` (the trail texture) |
| `skymanager/` | `SkyManager`, `SkyPaletteBranch`, `SkyColorSystem` (the single source of sky and cloud colour) |
| Per window (`RuntimeContext` creates them) | `skymanager/SkySystem` (the sky pass with sun, moon and stars) and `SquintSystem` (glare), `cloudmanager/WeatherSystem` (the raymarched clouds), `precipitationmanager/PrecipitationSystem`, `snowmanager/SnowPuffSystem` (flakes knocked up), `windmanager/WindLineSystem` and `FallingLeafSystem` |
| `util/` | `ClimateUtility` (how air cools with height), `SnowUtility` (one degree-day step), `CloudNoiseUtility`, `SkyColorUtility`, `SkyNoiseUtility` (the sky's baked gradient noise), `WeatherFlowUtility`, `WeatherNoiseUtility`, `WeatherScaleUtility` |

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

- **How deep snow lies:** only `SnowPackBranch`, on the thread pipeline, for the start and end of the quarter day now
  running over 32 by 32 nodes and eight height bands; a depth in between is blended. `SnowManager.getDepthAt` answers
  for code and `SnowPack.glsl` for shaders, from the same packed bytes.
- **Pressing snow:** only `SnowManager.press` with a `SnowPressStruct`; `getStandingAt` answers for what still stands,
  `bare` clears a column just built up or dug down, `puff` throws flakes in every window near enough.
- **Drawing lying snow:** the terrain meshers mark faces open to the sky and how the ground steps beside them;
  `SnowGround.glsl` raises them by the depth, tucks them a quarter block into any wall and sinks them to the trail;
  `SnowSurface.glsl` and `SnowLook.glsl` colour it, `SnowDust.glsl` whitens trees and far ground.
- **The temperature anywhere:** only `WeatherPatternManager.resolveTemperatureAt` (now) and `resolveMeanTemperatureAt`
  (over days gone). The sun's warmth is added by whoever feels it (`LightingPipeline.md`).

## Settings

`WeatherSetting` beside `WeatherPipeline`: the cloud, weather and season builder keys first, then Weather, Cloud
(with the `CLOUD_NOISE_CHANNEL_*` slots), Wind, Precipitation, Temperature, Season, Sky & Atmosphere, and Weather Map
Buffer. The Shipwright section of `EngineSetting` still names `DEFAULT_SEASON_BASE_WIND_SPEED` until batch 9.

## Structs kept

The sky Structs are immutable parts of `SeasonData`; `WeatherWindowStruct` is per-grid scratch.

## Other planets

- A planet's sky takes its color from its own air (`PlanetAtmosphereStruct`): what its particles scatter, how thick it
  is, and how strongly its star shines. A planet with no air has a black sky by day.
- A weather may name a `gas`: colors, thickness and a churn, drawn over the sky, the ground and the clouds by
  `SkyGas.glsl` (the giants stand inside theirs). Clouds, precipitation and wind are a weather's own as before.
- Seasons' temperatures are written as if at Earth's distance; the star's light at the planet scales them.
- On the climb to space `SkyColorSystem` thins the air, then `u_skySpace` fades the ground, the water, the clouds and
  the fog away for the planet's globe (`UniversePipeline.md`).

## Traps

- A snow's file fixes its look in full light; `LightingShader.fsh` and `SNOW_SCATTER` keep it bright under a low sun.
- The snow a planet's climate gives is worked with the star's scaling applied, exactly as its air is; sample the
  climate through `TemperatureSystem.sampleClimate`, never from a season.
- `SnowPack.glsl` and `SnowInstance` read the same nodes; change both together.

- No static objects in a class: the temperature accents are fields on `SkyColorSystem`.
- Everything that moves with the flow is a closed-form function of the world's game seconds; never integrate it per
  frame.

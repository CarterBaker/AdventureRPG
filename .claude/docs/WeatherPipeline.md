# Weather Pipeline — Instructions for Claude

Clouds, weathers, seasons, the moving weather pattern, wind, temperature, rain, falling and lying snow, and the sky's
colours. The design of climate and storms is `Weather.md`, of snow and temperature `Snow.md`.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

`WeatherPipeline` creates, in update order: `CloudManager` (archetypes and the baked cloud noise texture),
`ClimateManager` (each planet's climate, its storms and the air at any place and moment), `WeatherManager` (weathers and
which of them an air brings), `SeasonManager` (season climates, blended
per frame), `WeatherPatternManager` (each grid's window of weather cells), `WindManager`, `SnowManager` (the snow lying
round each grid), `PrecipitationManager` and `SkyManager` (reads all of them).

## Where everything lives

| Folder | Holds |
|---|---|
| `cloud/`, `cloudmanager/` | `CloudData`, `CloudHandle`; manager, loader, builder |
| `climate/` | `ClimateData`, `ClimateHandle` (belts, wetness map, how air is spread over the planet), `StormFieldStruct` (every storm of one planet at one moment), `AirStruct` (the air at one place) |
| `climatemanager/` | `ClimateManager`, `ClimateBuildBranch` (works a climate out off the main thread), `AirAsyncContainer` (each thread's scratch) |
| `weather/`, `weathermanager/` | `WeatherGasStruct` (the gas a weather fills the air with), `WeatherData`, `WeatherHandle`, `WeatherInstance`, `WeatherPoolStruct` (a biome's weathers in a season, in tiers), `WeatherWindowStruct`; manager, loader, builder, `WeatherFlowSystem` |
| `season/`, `seasonmanager/` | `SeasonData`, `SeasonHandle`, `SkyPaletteStruct`, `SkyPhaseStruct`; manager, loader, builder, `SeasonBlendSystem` |
| `weatherpatternmanager/` | `WeatherPatternManager`, `TemperatureSystem`, `WeatherMapBufferSystem` (WeatherMapData UBO) |
| `wind/`, `windmanager/` | `WindData`, `WindHandle`, `WindInstance`; `WindManager`, `GlobalWindBranch`, `LocalWindBranch` |
| `precipitation/`, `precipitationmanager/` | `PrecipitationInstance`; manager, `PrecipitationBufferSystem`, `PrecipitationOcclusionBranch` |
| `temperature/` | `TemperatureInstance` |
| `snow/` | `SnowData`, `SnowHandle` (a kind of snow), `SnowInstance` (one grid's window of depths), `SnowPackStruct` (one working-out, handed to a worker and back), `SnowTrailStruct`, `SnowTileStruct` (what has been pressed), `SnowPressStruct` |
| `snowmanager/` | `SnowManager`, `SnowLoader`, `SnowBuilder`, `SnowPackBranch` (how deep it lies), `SnowTrailBranch` (presses), `SnowBufferSystem` (SnowData UBO), `SnowTrailBufferSystem` (the trail texture) |
| `skymanager/` | `SkyManager`, `SkyPaletteBranch`, `SkyColorSystem` (the single source of sky and cloud colour) |
| Per window (`RuntimeContext` creates them) | `skymanager/SkySystem` (the sky pass with sun, moon and stars) and `SquintSystem` (glare), `cloudmanager/WeatherSystem` (the raymarched clouds), `precipitationmanager/PrecipitationSystem`, `windmanager/WindLineSystem` and `FallingLeafSystem` |
| `util/` | `ClimateUtility` (where a place stands on its planet, how air cools with height), `WindBeltUtility` (belts, their winds and rising air), `StormUtility` (lays storms out and reads the air among them), `SnowUtility` (one degree-day step), `CloudNoiseUtility`, `SkyColorUtility`, `SkyNoiseUtility` (the sky's baked gradient noise), `WeatherNoiseUtility` (local weather), `WeatherScaleUtility` |

## Who owns each operation

- **A planet's climate:** only `ClimateBuildBranch`, once a session on the general pool, and again when a biome or the
  painted map changes (`WorldMapStruct.getRevision`). `ClimateManager.hasClimate` asks for it and for the planet's map;
  `openClimate` waits. It takes about 0.4 s for TerraArcana, most of it reading the land at 192 by 96 places.
- **The air at a place and moment:** only `ClimateManager`. Lay a `StormFieldStruct` for the moment (`layStorms`, about
  0.06 ms), then `sampleAir` as many places as needed (about 1 microsecond each); `resolveAirAt` does both with the
  thread's scratch. Both are pure functions of planet, day and place.
- **How air becomes a weather:** the raw lift of the air is turned into a share of the planet (`severity`, 0 calmest to
  1 most unsettled) through quantiles measured with the climate, and the wind into its share among air as unsettled
  (`breeze`). `WeatherPoolStruct.resolve` picks by both, so every weather keeps the share its biome and season give it.
- **The weather at a point:** only `WeatherManager.resolveWeatherInSeason`, from a cached pool per biome and season.
- **The day the weather runs on:** `WeatherManager.getWeatherDay`, the calendar day unless a recording holds it
  (`holdFlow`). `WeatherFlowSystem` also carries the clouds and weather cells overhead with the player's wind; it is
  the one thing here summed per frame, and moves only where cells stand, never what weather a place has.
- **Wind:** `WindInstance` reads the grid's `AirStruct`, turned from the globe's east and north into the grid's axes
  (`turnAir`). Season files name only wind speed; direction is the climate's.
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

`WeatherSetting` beside `WeatherPipeline`: the cloud, weather and season builder keys first, then Climate, Storms, Air, Weather, Cloud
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
- Air cools with height by its scale height (`ClimateUtility.resolveLapse`), only up to
  `TEMPERATURE_LAPSE_TOP_SCALE_HEIGHTS` as real air does; past it a climb would fall below absolute zero. A world
  without air does not cool with height at all.
- On the climb to space `SkyColorSystem` thins the air, then `u_skySpace` fades the ground, the water, the clouds and
  the fog away for the planet's globe (`UniversePipeline.md`).

## Traps

- Rain and snow start beyond `u_precipitationShelter`, how far the walls or the shield round the camera's rider reach
  (`VehicleRiderSystem.resolveShelterReach`), so nothing falls inside a sealed cabin; a new precipitation shader must
  too.
- A snow's file fixes its look in full light; `LightingShader.fsh` and `SNOW_SCATTER` keep it bright under a low sun.
- The snow a planet's climate gives is worked with the star's scaling applied, exactly as its air is; sample the
  climate through `TemperatureSystem.sampleClimate`, never from a season.
- `SnowPack.glsl` and `SnowInstance` read the same nodes; change both together.

- No static objects in a class: the temperature accents are fields on `SkyColorSystem`.
- Storms, local weather and climate are closed-form functions of the calendar day; never integrate them per frame.
- In a grid's chart at heading 0, z is north and x is **west**.
- Local noise is capped at `WEATHER_NOISE_MAX_CYCLES_AROUND_WORLD`; raising it brings back specks seen from space.
- A planet's `size` is one cube face; its circumference is four (`WorldWrapUtility.getCircumferenceBlocks`).

# OceanPipeline

Code guide to `application.bootstrap.oceanpipeline`: where everything lives, which method owns each operation, the
data it reads and the traps. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The sea: the world's one tide, the weather's turbulence on the water, how exposed each body of water is, and the wave
set every grid draws and samples. `OceanPipeline` is created after the calendar and weather pipelines and creates
`TideManager`, `TurbulenceManager`, `ExposureManager` and `WaveManager`, each reading the one before.

## Where everything lives

| Folder | Holds |
|---|---|
| `tidemanager/` | `TideManager`: every moon of the planet and its star placed by the global clock, two bulges each, the surface published as a height and as quantized liquid levels held a lead above it |
| `turbulencemanager/`, `turbulence/` | `TurbulenceManager` (each grid's sea state from local and nearby weather, the ocean clock); `TurbulenceInstance` |
| `exposuremanager/`, `exposure/` | `ExposureManager` (cached open-water share per world cell, probed nearest first under a budget), `ExposureProbeBranch`; `ExposureInstance` |
| `wavemanager/`, `wave/` | `WaveManager` (wave set, phases, submersion, the CPU sample methods), `WaveBufferSystem` (ocean UBO); `WaveInstance` |
| `util/` | `OceanWaveUtility`, the CPU mirror of `liquid/includes/OceanSurface.glsl`, the sea noise bake and the water detail bakes |

Constants: `OceanSetting` beside `OceanPipeline`, one label to a class in creation order (Tide, Turbulence, Exposure,
Wave, Wave Buffer, Ocean Wave), then the world classes that read ocean values. It is listed in
`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`.

## Who owns each operation

- **Tide:** `TideManager` each frame; the streaming threads read its levels without a lock. `TideUtility` (world
  `util/`) turns heights into liquid levels; `LiquidTideBranch` re-levels loaded water.
- **Sea state:** turbulence, then exposure, then waves, all in `LATE_UPDATE` once each grid's reference chunk is final.
- **Sampling:** `WaveManager.sampleWaterSurface()` (what a swimmer floats on) and `sampleSurfaceMotion()` (how fast the
  surface rises and the water moves) go through `OceanWaveUtility`, formula for formula with the shader.
- **Sea noise:** baked once by `OceanWaveUtility.bakeSeaNoise()` in `WaveManager.create()`: a tiling
  `OCEAN_SEA_NOISE_MAP_SIZE` square (`OCEAN_SEA_NOISE_TILE_CELLS` lattice cells at `OCEAN_SEA_NOISE_TEXELS_PER_CELL`,
  512 x 512 R32F, 1 MB, about 36 ms) of the two PCG gradient octaves with weight and contrast applied (`noise01`).
  `WaveManager.awake()` uploads it (`getSeaNoiseTexture()`, sampler `u_oceanSeaNoise`, set once per material by
  `WorldRenderManager.prepareMaterial`). CPU (`sampleSeaNoiseMultiplier`) and GPU (`sampleOceanSeaNoise`) fetch the
  four nearest texels and blend them the same way, then `mix(min, max)` from `u_oceanNoiseRange`. Each world's noise
  period is a whole number of tiles, so the pattern closes up across the wrap; it repeats every 64 cells (about 12 km).
  The baked multiplier is within 0.8 % of the old computed one on average, 7 % at worst.
- **Water detail:** `WaveManager.awake()` also bakes and uploads two GPU-only maps, keeping no CPU copy. The detail
  noise (`bakeDetailNoise`, `OCEAN_DETAIL_NOISE_TILE_CELLS` cells at `OCEAN_DETAIL_NOISE_TEXELS_PER_CELL`, 512 x 512
  RGB16F, 1.5 MB, about 37 ms) holds the same PCG gradient noise's value and its slope along x and z, filtered by the
  hardware (`u_oceanDetailNoise`, `sampleOceanDetailNoise`): ripples take their slope from two fetches (a broad and a
  drifting fine layer), foam breakup and the running water's falls, churn, rapids and threads read the value, each
  use at its own cell offset. The caustic table (`bakeCausticPhases`, 64 x 64 RGBA16F) holds each cell's two phase
  angles as sines and cosines (`u_oceanCausticPhases`), so a caustic cell turns its point by the time with a fetch
  and four multiplies. Every ripple, foam and caustic scale is a whole multiple of the 64-cell tile against a world
  period that is too, so the detail still closes up across the wrap. `WorldRenderManager.prepareMaterial` sets both
  on the water materials; `WaterSystem` sets the caustic table on the underwater pass.
- **The swell** runs from one fixed direction (`OCEAN_SWELL_DIRECTION_DEGREES`): the wind now turns with every storm,
  and a wave set turned with it would jump. How rough the water is still follows the weather (`TurbulenceManager`).
- **GPU:** `WaveBufferSystem` writes the ocean UBO, every tuning value the CPU sampler reads included, so the shader
  keeps no copy.

## Structs kept

None: the pipeline's state is in its three Instances.

## Traps

- `OceanWaveUtility` and `OceanSurface.glsl` must change together: the sea noise map's tile, texel spacing and blend,
  and the detail noise's channels (value, slope x, slope z) and tile that the ripple, foam and flow reads assume.
- The benchmark holds the sea at its mean level so generated water never depends on the hour.
- A camera inside a vehicle's dry hull is never under the sea (`VehicleManager.isInsideHull`).
- A new water detail field reads the detail noise at a new offset; it never brings back per-fragment noise.

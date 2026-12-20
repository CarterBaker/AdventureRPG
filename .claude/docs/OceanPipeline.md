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
| `tidemanager/` | `TideManager`: moon and sun placed by the global clock, two bulges each, the surface published as a height and as quantized liquid levels held a lead above it |
| `turbulencemanager/`, `turbulence/` | `TurbulenceManager` (each grid's sea state from local and nearby weather, the ocean clock); `TurbulenceInstance` |
| `exposuremanager/`, `exposure/` | `ExposureManager` (cached open-water share per world cell, probed nearest first under a budget), `ExposureProbeBranch`; `ExposureInstance` |
| `wavemanager/`, `wave/` | `WaveManager` (wave set, phases, submersion, the CPU sample methods), `WaveBufferSystem` (ocean UBO); `WaveInstance` |
| `util/` | `OceanWaveUtility`, the CPU mirror of `liquid/includes/OceanSurface.glsl`, and the sea noise bake |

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
- **GPU:** `WaveBufferSystem` writes the ocean UBO, every tuning value the CPU sampler reads included, so the shader
  keeps no copy.

## Structs kept

None: the pipeline's state is in its three Instances.

## Traps

- `OceanWaveUtility` and `OceanSurface.glsl` must change together: the sea noise map's tile, texel spacing and blend,
  and the PCG arithmetic the bake shares with the ripple, foam and caustic noise the shaders still compute.
- The benchmark holds the sea at its mean level so generated water never depends on the hour.
- A camera inside a vehicle's dry hull is never under the sea (`VehicleManager.isInsideHull`).
- Ripples, foam breakup and caustics still compute periodic gradient noise per fragment (GPU only, never read by
  gameplay); they are high-frequency fields on the same lattice and a candidate for baked detail maps.

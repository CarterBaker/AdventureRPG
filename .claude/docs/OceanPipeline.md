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
| `util/` | `OceanWaveUtility`, the CPU mirror of `liquid/includes/OceanSurface.glsl` |

Constants: `OceanSetting` beside `OceanPipeline`, one label to a class in creation order (Tide, Turbulence, Exposure,
Wave, Wave Buffer, Ocean Wave), then the world classes that read ocean values. It is listed in
`ShaderSetting.SHADER_TOKEN_SETTING_CLASSES`.

## Who owns each operation

- **Tide:** `TideManager` each frame; the streaming threads read its levels without a lock. `TideUtility` (world
  `util/`) turns heights into liquid levels; `LiquidTideBranch` re-levels loaded water.
- **Sea state:** turbulence, then exposure, then waves, all in `LATE_UPDATE` once each grid's reference chunk is final.
- **Sampling:** `WaveManager.sampleWaterSurface()` (what a swimmer floats on) and `sampleSurfaceMotion()` (how fast the
  surface rises and the water moves) go through `OceanWaveUtility`, formula for formula with the shader.
- **GPU:** `WaveBufferSystem` writes the ocean UBO, every tuning value the CPU sampler reads included, so the shader
  keeps no copy.

## Structs kept

None: the pipeline's state is in its three Instances.

## Traps

- `OceanWaveUtility` and `OceanSurface.glsl` must change together, including the PCG noise's 32-bit arithmetic.
- The benchmark holds the sea at its mean level so generated water never depends on the hour.
- A camera inside a vehicle's dry hull is never under the sea (`VehicleManager.isInsideHull`).
- The sea-state noise is computed, not baked; it must match the shader bit for bit, so baking it means baking it for
  both sides at once (a candidate for a later pass).

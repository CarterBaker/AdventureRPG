# LightingPipeline

Code guide to `application.bootstrap.lightingpipeline`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The sun, the moon and the stars as each place's sky shows them. `NaturalLightManager` runs once per active grid each
frame, from that grid's own clock, so every window sees the sky for where and when it stands, and pushes the
directional light state to the GPU.

## Where everything lives

| Class | Does |
|---|---|
| `naturallightmanager/NaturalLightManager` | Per grid: asks the three systems below, blends sun and moon, writes the grid's Sun and Moon UBO |
| `naturallightmanager/SunLightSystem` | The true sun turned onto the grid's horizon (`CelestialUtility`), with its colour and intensity |
| `naturallightmanager/MoonLightSystem` | The moon from time of day and its place in its orbit, read live from the clock so it follows world switches |
| `naturallightmanager/StarSphereSystem` | Turns the fixed star sphere by the grid's local sidereal time |
| `directionallight/DirectionalLightStruct` | One light's direction, colour and intensity, one instance each for sun and moon, reused every frame |

Constants: `LightingSetting` beside `LightingPipeline` (Natural Light Uniforms, Moon Light). The celestial values the
calendar pipeline reads live under `EngineSetting`'s `// Calendar \\`; the luminance weights and degrees in a turn are
`EngineSetting`'s shared values.

## Traps

- **Never cache a world's sky across a world switch:** every value is read from the grid's clock each frame.
- **The sun and moon share one struct type and one blend path;** a new light body adds an instance, not a branch.

# LightingPipeline

Code guide to `application.bootstrap.lightingpipeline`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

The sun, the moons, the stars, comets and meteors as each place's sky shows them. `NaturalLightManager` runs once per active grid each
frame, from that grid's own clock, so every window sees the sky for where and when it stands, and pushes the
directional light state to the GPU.

## Where everything lives

| Class | Does |
|---|---|
| `naturallightmanager/NaturalLightManager` | Per grid: asks the three systems below, blends sun and moon, writes the grid's Sun and Moon UBO and `CelestialData` (the star sphere's turn, the pole, the sun, every moon, comet and meteor) |
| `naturallightmanager/SunLightSystem` | The true sun turned onto the grid's horizon (`CelestialUtility`), with its colour and intensity |
| `naturallightmanager/MoonLightSystem` | Every moon of the planet, summed into one light from between them, read live from the clock so it follows a change of planet. Its strength grows with its size in the sky up to `MOON_MAX_SIZE_SHARE` and never passes `MOON_INTENSITY_CEILING`, the one cap: shaders take the light as given |
| `naturallightmanager/SunWarmthSystem` | How much the sun warms a point now (height, cloud, distance from the star, and one ray toward the sun against blocks and trees), and on average over days gone. The one answer to sun or shade for bodies, snow and anything else |
| `naturallightmanager/CometSystem` | Every comet of the star system near enough to the sun to show, from its orbit: head, tail away from the sun, light |
| `naturallightmanager/MeteorSystem` | Meteors in the air: the few that fall any night, and a planet's showers around their peak day, from their radiant |
| `directionallight/DirectionalLightStruct` | One light's direction, colour and intensity, one instance each for the sun and for all the moons, reused every frame |

The star's color and how bright it shines at each planet come from its radius and temperature (`StarSystemStruct`,
`UniversePipeline.md`). The star sphere is fixed to the star system's own axes: the grid's `SpaceFrameStruct` turns it
onto the horizon, on the ground and aboard a ship in space alike. Which stars are on it is `StarManager`'s
(`UniversePipeline.md`, Stars). Far from any star `STAR_MIN_BRIGHTNESS` keeps a faint light on the deck. Planets and rings are drawn by the sky from
`SpaceData`, which the universe pipeline fills.

Constants: `LightingSetting` beside `LightingPipeline` (Natural Light Uniforms, Sun Light, Sun Warmth, Moon Light, Comets, Meteors). The celestial values the
calendar pipeline reads live under `EngineSetting`'s `// Calendar \\`; the luminance weights and degrees in a turn are
`EngineSetting`'s shared values.

## Traps

- **The sky's light falls with the root of the sun's** (`LightingShader.fsh`): under a low sun shade is lit far more than
  the sun's own strength, as real skies are.
- **`resolveWarmth` casts rays.** Ask `resolveOpenWarmth` first when an open sun would change nothing.

- **Never cache a world's sky across a world switch:** every value is read from the grid's clock each frame.
- **The sun and moon share one struct type and one blend path;** a new light body adds an instance, not a branch.

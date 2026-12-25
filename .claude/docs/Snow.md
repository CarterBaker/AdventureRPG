# Snow and Temperature (design)

What the owner asked for and how it is settled: snow that lies by place, season and weather without being simulated,
prints in it, digging and throwing it, cold and heat that threaten a life, clothes and shade that spare it. The code is
in `WeatherPipeline.md`, `LightingPipeline.md`, `PhysicsPipeline.md`, `EntityPipeline.md` and `WorldPipeline.md`.

---

## Snow is worked out, never stored

- How deep snow lies is a pure function of place, height and time, so ground nobody has visited holds what it would
  have gathered and every visit finds the same. No save, no loading, no catching up.
- The year up to a week before is walked a day at a time through each biome's expected weather; the last eight days a
  quarter day at a time through the weather that really passed, fading in over three. A storm seen lies on the ground.
- Each step is the degree-day method snow hydrology uses: cold falls add, lying snow settles, warmth above freezing
  melts. Settling grows with depth, so ground that never thaws keeps a lasting layer and never piles up forever.
- **Lasting snow** is what those rules give where the summer stays below freezing: the arctic biomes, high peaks (air
  cools 55 degrees for every scale height of a planet's air), the poles of Mars and Pluto.
- Deepest ever is one metre, the reach of the ground shader. It lies on the terrain as raised ground, on trees and
  far terrain as white.

## Every planet the same way

A planet names its snow (`"snow"`), and `assets/snows/` holds the kinds: water, dry ice (Mars) and nitrogen (Pluto),
each with its colour, freezing point, fall, settling and melting, the block a shovel lifts and the ball a hand takes.
A new planet needs one name; a new snow needs one file.

## Prints

- A press is a shape laid on a texture of sub-voxel columns that follows the player; the ground shader sinks to it. A
  foot leaves a print, deep snow a trench, a shovel a square. Fresh snow fills them by how much has fallen since.
- Prints and shovelled clearings are kept in memory, the last 16384 blocks of ground pressed in each world, and are
  **not saved**: they are gone when the game closes. Blocks placed or dug are saved as ever.

## Taking it up

- **Shovel:** the snow shovel digs half a block square and half a block deep a stroke; each half block dug gives one
  piece of the Snow block, placed like any other piece.
- **Bare hands** never break snow: a click takes a snowball and another adds to the stack. It is thrown as anything is
  (hold Shift, click) and becomes nothing where it lands, in a puff.

## Melting

A block of snow melts by the warmth where it stands, sun or shade, an octant at a time: about an hour of game time on a
midsummer desert, several times longer under cool trees, never below freezing. One left behind melts by the climate
over the days away, worked out when it is next loaded.

## Temperature

- The air at a place is season, time of day and weather, plus the biome's own warmth, less what its height costs.
- **Full sun warms whatever stands in it by 15 degrees** at the home planet's distance. Cloud dims it; any block, wood
  or leaves between a point and the sun ends it. One question answers bodies, snow and anything added later.
- **A player's body** bears 2 to 52 degrees felt, undressed. Clothes and armor widen it by their `warmth` and `cooling`
  stats. Residents dress for where they live and keep the wide range.
- **Stress** builds over about 40 seconds and leaves in about 12. It starts 12 degrees before a limit, and only past
  the limit does it hurt.
- **The screens:** frost and snowflakes grow in from the edges in cold; sweat runs from the top, then flames rise from
  the bottom, in heat. Each is whole just past the point harm begins. The look is approved by the owner; keep it.

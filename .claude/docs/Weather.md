# Weather and Climate: Design

What the owner approved (2026-12-25) and how it is settled: weather that comes from each planet's climate and from
moving pressure systems, without a fluid simulation. The code is in `WeatherPipeline.md`; snow and temperature in
`Snow.md`.

---

## The rules

- **The weather files stay as they are.** Climate and storms only choose among the weathers a biome offers in a season,
  and each keeps, over the whole planet, the chance it was given.
- **Nothing is simulated or saved.** Any place on any day, past or coming, can be asked for and always answers the same.
- **Every planet works the same way** from its own spin, size, tilt, sun, seas and mountains. No planet has a rule of
  its own.

## The climate of a planet

- **Wind belts.** A faster spin or a larger planet splits its air into more belts: three to each side of the equator on
  TerraArcana, two on Mars, ten on Jupiter, one on Pluto. Air rises at the belt edges nearest the equator and at
  the storm tracks (cloud and rain) and sinks between (clear and dry). Winds blow west along the first belt, east along
  the second, turn about after it.
- **Seasons** move the belts after the sun, by `CLIMATE_SHIFT_SHARE` of its height.
- **Moisture** is taken up over seas, more where it is warm, and carried by the belts' winds. It rains out where air
  rises and where it climbs a mountain, so the side facing the wind is wet and the land behind it dry, and the middle of
  a continent is drier than its coasts. A planet with no sea has no wet or dry side.

## Pressure systems

- **In the second belt** highs and lows alternate and travel east in about nine degrees a day. A low has a warm front
  ahead of it and a cold front trailing toward the equator, and winds up as it ages.
- **In the trade winds** tight spirals with an eye form over wet places, mostly in that side's summer, and drift west.
- **Near the poles** small weak lows drift west.
- Each storm lives five to nine days: it grows, drifts toward its pole and fades. Wind blows round a low one way in the
  north and the other in the south, a little inward; round a high, the reverse. Air is warmer ahead of a low and colder
  behind it.

## From air to weather

- How unsettled the air is chooses between fair, dull and falling weathers. Among falling ones, the more unsettled the
  heavier. Among fair and dull ones the wind chooses: fog and heat in still air, windy days near the lows.
- Snow lying, storm damage to buildings, the World Map and recordings all read this one answer.

## Where it departs from the usual

Games of this kind paint a noise pattern or roll dice; weather models solve the motion of the air. This does neither: it
places storms by the rules real ones follow. It cannot show one storm steering or swallowing another.

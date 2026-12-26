# The dead

What becomes of a body, and of whoever made it one: the settled design (the owner asked for it on 2026-12-26). What
people do about a killing is in `Law.md`; the code is in `EntityPipeline.md` (bodies), `PhysicsPipeline.md` (how they
fall) and `LawPipeline.md` (witnesses, investigations).

---

## Principles

- **Nothing vanishes and nothing bursts.** Whoever dies falls where they stood, in what they wore, and lies there. All
  they had is still on them until somebody takes it.
- **A body is searched as a chest is.** One space, opened with the hands, everything in it an item that can be taken,
  and what is taken off a body is seen to be gone from it.
- **A body is a thing in the world.** It falls and trails by its joints, floats down in water, falls on when the ground
  is dug away, can be dragged by any part and hidden anywhere, and is saved as it lies.
- **It follows the rules of the living.** Only blows cut it, the way of the blow and the weapon decide how, and what
  comes off is the same body in two.

## Coming apart

- **Which blows.** A damage type says how well it `severs`: a slash well, a stab hardly, a blunt blow never. The blow
  that kills counts too, on the part it was aimed at, so a great enough last blow takes a head or an arm off at once.
- **How much.** Each part's `toughness` is the share of the body's health a severing blow must spend on its joint; blows
  add up. The hips and the chest never part.
- **What comes off** is a body of its own on the ground: it falls, can be dragged, opened and cut further (a hand off a
  forearm). What was worn on it goes with it. A piece worn across the cut, a shirt over a severed arm, stays with the
  larger part to be taken; its torn end is only seen.
- **Each part is a container** of the size its race names for it (`Remains.arpg`), even an empty one.
- **Children never come apart.** Their bodies can be searched, dragged and found like any other.

## Held and loose things

- What was in the hands falls beside the body, as anything let go does. So does whatever the body has no room for.

## How long it lies

- A body nobody finds lies for `REMAINS_LIFE_DAYS`. One that was looked into is carried off soon after, once nobody is
  watching; one found and never looked into, after a day. Whatever is still on it goes with it.

## Adding a race

A race lists its `"body"` parts from the root outward: the bone each hangs from, its container, share of the weight, the
balls its flesh is felt as, how far its joint bends, its toughness and the gear boxes that go with it (`ARPG.md`,
schema `Races`). Every race needs one; the first part hangs on nothing.

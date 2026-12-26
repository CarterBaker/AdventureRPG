# Calendar Pipeline — Instructions for Claude

Calendars, the clock, days and seasons, and where the sun and moon stand. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`CalendarPipeline` creates `CalendarManager` (calendars on demand by full name, e.g. `standard/Overworld`) and
`ClockManager` (the clocks; each grid holds its own `ClockInstance` for local time of day).

**One calendar and one clock to a universe (owner's rule).** The universe file names the calendar (days, months, years,
ages, the start date); the save keeps only the moment of real time the clock counts from (`Saves/Universe.arpg`), so
time passes on every planet while no one plays. No planet has a calendar of its own: each names its `seasons` (a
`SeasonCycleStruct` in its `WorldData`: ranges of the year and the season each holds), and its orbit, tilt, moons and
rotation come from its file. All planets share the day and the year's length; `resolveSkyClock(worldHandle)` gives the
clock of any planet, the active one or not, for the sky and for space. A moon with a ground is the one exception to the
shared day: it turns once in its month, keeping one face to its planet, so its day lasts that long
(`CurrentTrackerBranch`; `UniversePipeline.md`, Moons with a ground).

## Where everything lives

| Folder | Holds |
|---|---|
| `calendar/`, `calendarmanager/` | `CalendarData`, `CalendarHandle`, `CalendarTimeStruct`, `CalendarStartStruct`, `SeasonCycleStruct` (a planet's seasons through the year), `SeasonRangeStruct`, `SeasonKeyframeStruct`; manager, loader, builder |
| `clock/` | `ClockData`, `ClockHandle` (global), `ClockInstance` (one place's time of day) |
| `clockmanager/` | `ClockManager`; `CurrentTrackerBranch` (sub-day time from the real clock), `DayTrackerBranch`, `MonthTrackerBranch`, `YearTrackerBranch`, `SolarTrackerBranch`, `LunarTrackerBranch`; `ClockBufferSystem` (TimeData UBO per grid) |
| `util/` | `CelestialUtility` (Kepler orbit, positions, refraction) |

## Who owns each operation

- **Time:** a closed-form function of the universe's epoch; any gap lands on the right date in one step.
- **The sun and moon:** only `SolarTrackerBranch` / `LunarTrackerBranch` through `CelestialUtility`; fractions of a day
  or orbit wrap through `PeriodUtility.wrapFraction`, season keyframes ease through `CurveUtility.smoothstepClamped`.
- **The daily random:** only `DayTrackerBranch.resolveDailyRandom`, blended between today's and tomorrow's seed with
  `CurveUtility.smoothstep`.

## Settings

`CalendarSetting` beside `CalendarPipeline`: the calendar builder keys first, then Time & Clock (`CLOCK_*` shares of a
day, `CALENDAR_DEFAULT_DAY_LENGTH` for a calendar with no seasons), Lighting (the `CELESTIAL_*` orbit, refraction
and `CELESTIAL_ARC_MINUTES_PER_DEGREE`), and Clock Buffer (the TimeData uniform names). `MILLIS_PER_SECOND` is
`EngineSetting`'s: the engine's fixed step and the profiler read it.

## Structs kept

Every Struct here is an immutable part of `CalendarData`.

## Traps

- A full turn is `EngineSetting.FULL_TURN_RADIANS_DOUBLE`; never keep a private `TWO_PI`.
- `ClockManager.update()` runs `SpaceManager.advance()` last, so every place in space is this frame's.
- Out in space a grid's `ClockInstance` takes its sun and moons from the ship (`enterSpace`, `setMoonSight`).
- Time of day is per grid; never read the global clock for a place's daylight.

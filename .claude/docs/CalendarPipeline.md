# Calendar Pipeline — Instructions for Claude

Calendars, the clock, days and seasons, and where the sun and moon stand. `.claude/CLAUDE.md` still applies in full.

---

## What it is

`CalendarPipeline` creates `CalendarManager` (calendars on demand by full name, e.g. `standard/Overworld`) and
`ClockManager` (the active world's clock; each grid holds its own `ClockInstance` for local time of day).

## Where everything lives

| Folder | Holds |
|---|---|
| `calendar/`, `calendarmanager/` | `CalendarData`, `CalendarHandle`, `CalendarTimeStruct`, `CalendarStartStruct`, `CalendarStarStruct`, `CalendarMoonStruct`, `SeasonRangeStruct`, `SeasonKeyframeStruct`; manager, loader, builder |
| `clock/` | `ClockData`, `ClockHandle` (global), `ClockInstance` (one place's time of day) |
| `clockmanager/` | `ClockManager`; `CurrentTrackerBranch` (sub-day time from the real clock), `DayTrackerBranch`, `MonthTrackerBranch`, `YearTrackerBranch`, `SolarTrackerBranch`, `LunarTrackerBranch`; `ClockBufferSystem` (TimeData UBO per grid) |
| `util/` | `CelestialUtility` (Kepler orbit, positions, refraction) |

## Who owns each operation

- **Time:** a closed-form function of the world's epoch; any gap lands on the right date in one step.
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
- Time of day is per grid; never read the global clock for a place's daylight.

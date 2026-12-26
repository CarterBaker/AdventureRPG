package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climate.ClimateHandle;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.extras.RandomUtility;

public final class StormUtility extends EngineUtility {

    /*
     * The highs and lows of a planet, worked out from the day alone. Every
     * wind belt holds a lane of them spaced round the planet and carried along
     * by its wind. A place in a lane lives a few days, grows, winds up, dies,
     * and is born again elsewhere in the lane with new luck, so nothing is
     * ever stored and any day can be asked for. The westerlies carry lows and
     * highs turn about, each low with a cold front trailing toward the
     * equator and a warm front ahead of it; the trade winds breed tight
     * spirals round an eye, only over wet places and mostly in summer; the
     * polar winds small, weak lows. Storm axes run east and toward the pole,
     * so both hemispheres mirror one another. The air of a place is the sum
     * of the belt it stands in, how wet the place is, the storms in reach and
     * the local weather, which also roughens the fronts.
     */

    // Field \\

    public static void layField(
            WorldHandle worldHandle,
            ClimateHandle climateHandle,
            double calendarDay,
            double radiusChunks,
            double declination,
            StormFieldStruct stormFieldStruct) {

        int beltCount = climateHandle.getBeltCount();

        stormFieldStruct.begin(
                worldHandle, climateHandle, calendarDay, radiusChunks, WindBeltUtility.resolveShift(declination));

        for (int belt = 0; belt < beltCount; belt++) {
            layLane(climateHandle, declination, belt, 1, stormFieldStruct);
            layLane(climateHandle, declination, belt, -1, stormFieldStruct);
        }
    }

    private static void layLane(
            ClimateHandle climateHandle,
            double declination,
            int belt,
            int side,
            StormFieldStruct stormFieldStruct) {

        int kind = belt == 0 ? WeatherSetting.STORM_KIND_TROPIC
                : (belt & 1) == 1 ? WeatherSetting.STORM_KIND_WESTERLY : WeatherSetting.STORM_KIND_POLAR;
        double position = (belt + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * side;
        double beltWidth = EngineSetting.QUARTER_TURN_RADIANS_DOUBLE / climateHandle.getBeltCount();
        double lap = EngineSetting.FULL_TURN_RADIANS_DOUBLE * Math.cos(position * beltWidth);
        int size = Math.max(
                WeatherSetting.STORM_LANE_MIN,
                (int) Math.round(lap / (beltWidth * WeatherSetting.STORM_SPACING_BELTS[kind])))
                * WeatherSetting.STORM_LANE_SHARES[kind];
        double reach = WeatherSetting.STORM_SCATTER_BELTS + WeatherSetting.STORM_TRACK_BELTS[kind]
                * EngineSetting.HALF_DOUBLE + WeatherSetting.STORM_RADIUS_BELTS[kind] * WeatherSetting.STORM_REACH;
        double turns = PeriodUtility.wrapFraction(
                stormFieldStruct.getCalendarDay() * WeatherSetting.STORM_DRIFT_TURNS_PER_DAY[kind]);
        double warmth = side * declination / WeatherSetting.STORM_SEASON_DECLINATION_RADIANS;
        float season = kind == WeatherSetting.STORM_KIND_TROPIC
                ? (float) Math.clamp(EngineSetting.HALF_DOUBLE + warmth * EngineSetting.HALF_DOUBLE, 0.0, 1.0) : 1f;
        long laneSeed = RandomUtility.mix64(WeatherSetting.STORM_SEED + (long) belt * WeatherSetting.STORM_HEMISPHERES
                + (side > 0 ? 1L : 0L));
        int first = stormFieldStruct.addLane(position, reach, turns, size, kind);

        for (int slot = 0; slot < size; slot++)
            layStorm(
                    climateHandle, laneSeed, slot, size, kind, position, turns, season, first + slot,
                    stormFieldStruct);
    }

    private static void layStorm(
            ClimateHandle climateHandle,
            long laneSeed,
            int slot,
            int size,
            int kind,
            double position,
            double turns,
            float season,
            int storm,
            StormFieldStruct stormFieldStruct) {

        long slotSeed = RandomUtility.mix64(laneSeed + slot);
        double lives = stormFieldStruct.getCalendarDay() / WeatherSetting.STORM_LIFE_DAYS[kind]
                + RandomUtility.toUnitFloat(slotSeed);
        double life = Math.floor(lives);
        float age = (float) (lives - life);
        long lifeSeed = RandomUtility.mix64(slotSeed + (long) life);
        float luck = RandomUtility.toUnitFloat(lifeSeed);
        float aside = RandomUtility.toUnitFloat(RandomUtility.mix64(lifeSeed + 1L)) - EngineSetting.HALF;
        float along = RandomUtility.toUnitFloat(RandomUtility.mix64(lifeSeed + EngineSetting.HALVES_PER_WHOLE))
                - EngineSetting.HALF;
        double longitude = PeriodUtility.wrapFraction(
                turns + (slot + along * WeatherSetting.STORM_JITTER) / size) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double latitude = WindBeltUtility.resolveLatitude(
                climateHandle.getBeltCount(), stormFieldStruct.getBeltShift(),
                position + Math.signum(position) * (aside * WeatherSetting.STORM_SCATTER_BELTS
                * EngineSetting.HALVES_PER_WHOLE_FLOAT + (age - EngineSetting.HALF)
                * WeatherSetting.STORM_TRACK_BELTS[kind]));
        float share = luck / WeatherSetting.STORM_PRESENCE[kind];
        float strength = share >= 1f ? 0f
                : (1f - share * share * WeatherSetting.STORM_LUCK_SHARE) * season * resolveGrowth(age);
        float radius = (float) (EngineSetting.QUARTER_TURN_RADIANS_DOUBLE / climateHandle.getBeltCount())
                * WeatherSetting.STORM_RADIUS_BELTS[kind];
        boolean high = WeatherSetting.STORM_LANE_SHARES[kind] > 1 && (slot & 1) == 1;

        if (kind == WeatherSetting.STORM_KIND_TROPIC)
            strength *= Math.clamp(
                    WeatherSetting.STORM_WETNESS_FLOOR + climateHandle.sampleWetness(longitude, latitude), 0f, 1f);

        stormFieldStruct.setStorm(
                storm, longitude, latitude, high ? -strength : strength, radius,
                WeatherSetting.STORM_WINDING[kind] + WeatherSetting.STORM_WINDING_GROWTH[kind] * age);
    }

    private static float resolveGrowth(float age) {
        return CurveUtility.smoothstepClamped(age / WeatherSetting.STORM_GROWTH_SHARE)
                * CurveUtility.smoothstepClamped((1f - age) / WeatherSetting.STORM_DECAY_SHARE);
    }

    // Air \\

    public static void sampleAir(StormFieldStruct stormFieldStruct, AirStruct airStruct) {

        ClimateHandle climateHandle = stormFieldStruct.getClimateHandle();
        double x = airStruct.getDirection().x;
        double y = airStruct.getDirection().y;
        double z = airStruct.getDirection().z;
        double latitude = Math.asin(Math.clamp(y, -1.0, 1.0));
        double longitude = PeriodUtility.wrapFraction(Math.atan2(x, z) / EngineSetting.FULL_TURN_RADIANS_DOUBLE)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double position = WindBeltUtility.resolvePosition(
                climateHandle.getBeltCount(), stormFieldStruct.getBeltShift(), latitude);
        double eastward = WindBeltUtility.resolveEastward(position);
        float local = WeatherNoiseUtility.sample(
                x, y, z, stormFieldStruct.getRadiusChunks(), stormFieldStruct.getCalendarDay(),
                eastward * WeatherSetting.WEATHER_NOISE_DRIFT_RADIANS_PER_DAY);

        airStruct.set(
                (float) WindBeltUtility.resolveLift(position) * WeatherSetting.AIR_BELT_LIFT
                + climateHandle.sampleWetness(longitude, latitude) * WeatherSetting.AIR_WETNESS_LIFT
                + local * WeatherSetting.AIR_LOCAL_LIFT,
                0f, (float) eastward * WeatherSetting.AIR_BELT_WIND,
                (float) WindBeltUtility.resolveNorthward(position) * WeatherSetting.AIR_BELT_WIND);

        for (int lane = 0; lane < stormFieldStruct.getLaneCount(); lane++)
            if (Math.abs(position - stormFieldStruct.getLanePosition(lane)) < stormFieldStruct.getLaneReach(lane))
                blowLane(stormFieldStruct, lane, longitude, x, y, z, local, airStruct);
    }

    private static void blowLane(
            StormFieldStruct stormFieldStruct,
            int lane,
            double longitude,
            double x,
            double y,
            double z,
            float local,
            AirStruct airStruct) {

        int size = stormFieldStruct.getLaneSize(lane);
        int first = stormFieldStruct.getLaneFirst(lane);
        int near = (int) Math.floor(PeriodUtility.wrapFraction(
                longitude / EngineSetting.FULL_TURN_RADIANS_DOUBLE - stormFieldStruct.getLaneTurns(lane)) * size);
        int count = Math.min(size, WeatherSetting.STORM_NEIGHBOURS);

        if (Math.abs(y) > WeatherSetting.STORM_POLE_HEIGHT)
            count = size;

        for (int i = 0; i < count; i++) {

            int storm = first + Math.floorMod(near + i - count / EngineSetting.HALVES_PER_WHOLE + 1, size);

            if (stormFieldStruct.getStrength(storm) != 0f)
                blowStorm(
                        stormFieldStruct, storm, stormFieldStruct.getLaneKind(lane),
                        stormFieldStruct.getLanePosition(lane) > 0.0 ? 1f : -1f, x, y, z, local, airStruct);
        }
    }

    private static void blowStorm(
            StormFieldStruct stormFieldStruct,
            int storm,
            int kind,
            float side,
            double x,
            double y,
            double z,
            float local,
            AirStruct airStruct) {

        if (stormFieldStruct.resolveAlong(storm, WeatherSetting.STORM_AXIS_UP, x, y, z) <= 0.0)
            return;

        float scale = 1f / stormFieldStruct.getRadius(storm);
        float east = (float) stormFieldStruct.resolveAlong(storm, WeatherSetting.STORM_AXIS_EAST, x, y, z) * scale;
        float pole = (float) stormFieldStruct.resolveAlong(storm, WeatherSetting.STORM_AXIS_NORTH, x, y, z) * scale
                * side;
        float squared = east * east + pole * pole;

        if (squared >= WeatherSetting.STORM_REACH * WeatherSetting.STORM_REACH)
            return;

        float strength = stormFieldStruct.getStrength(storm);
        float distance = (float) Math.sqrt(squared);
        float edge = CurveUtility.smoothstepClamped(
                (WeatherSetting.STORM_REACH - distance) / WeatherSetting.STORM_EDGE);
        float lift = strength > 0f
                ? resolveStormLift(kind, stormFieldStruct.getWinding(storm), east, pole, distance, local)
                : WeatherSetting.STORM_HIGH_LIFT * (float) Math.exp(-squared);
        float speed = WeatherSetting.STORM_WIND[kind] * strength * edge
                * (float) Math.exp((1f - squared) * EngineSetting.HALF);
        float inflow = WeatherSetting.STORM_INFLOW;

        airStruct.set(
                airStruct.getLift() + lift * strength * edge * WeatherSetting.AIR_STORM_LIFT,
                airStruct.getWarmth() + east * Math.max(strength, 0f) * edge * (float) Math.exp(-squared)
                * WeatherSetting.STORM_WARMTH,
                airStruct.getWindEast() - (pole + east * inflow) * speed,
                airStruct.getWindNorth() + (east - pole * inflow) * speed * side);
    }

    private static float resolveStormLift(
            int kind,
            float winding,
            float east,
            float pole,
            float distance,
            float local) {

        float spiral = (float) Math.atan2(pole, east) + winding
                * (float) Math.log(distance + WeatherSetting.STORM_CORE_SOFTNESS)
                + local * WeatherSetting.STORM_FRONT_ROUGHNESS;
        float cold = wrapTurn(spiral - WeatherSetting.STORM_COLD_ANGLE[kind]) * distance;
        float warm = wrapTurn(spiral - WeatherSetting.STORM_WARM_ANGLE[kind]) * distance;
        float core = distance / WeatherSetting.STORM_CORE_RADIUS;
        float eye = distance / WeatherSetting.STORM_EYE_RADIUS;
        float lift = Math.max(
                (float) Math.exp(-core * core),
                Math.max(
                        resolveFront(
                                cold, WeatherSetting.STORM_COLD_AHEAD[kind], WeatherSetting.STORM_COLD_BEHIND[kind]),
                        resolveFront(
                                warm, WeatherSetting.STORM_WARM_AHEAD[kind], WeatherSetting.STORM_WARM_BEHIND[kind])
                                * WeatherSetting.STORM_WARM_LIFT));

        return lift - WeatherSetting.STORM_CLEARING * (1f - lift)
                - WeatherSetting.STORM_EYE_DEPTH[kind] * (float) Math.exp(-eye * eye);
    }

    private static float resolveFront(float across, float ahead, float behind) {

        float share = across / (across > 0f ? ahead : behind);

        return (float) Math.exp(-share * share);
    }

    private static float wrapTurn(float radians) {
        return radians - EngineSetting.FULL_TURN_RADIANS
                * (float) Math.rint(radians / EngineSetting.FULL_TURN_RADIANS);
    }
}

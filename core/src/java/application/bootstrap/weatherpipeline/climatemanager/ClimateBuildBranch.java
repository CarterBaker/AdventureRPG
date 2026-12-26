package application.bootstrap.weatherpipeline.climatemanager;

import java.util.Arrays;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climate.ClimateData;
import application.bootstrap.weatherpipeline.climate.ClimateHandle;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.weatherpipeline.util.ClimateUtility;
import application.bootstrap.weatherpipeline.util.StormUtility;
import application.bootstrap.weatherpipeline.util.WindBeltUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector2Double;
import engine.util.mathematics.vectors.Vector3Double;

class ClimateBuildBranch extends BranchPackage {

    /*
     * Works a planet's climate out, once, off the main thread. The wind belts
     * follow from the planet's size and spin. Its lands and seas are read on
     * a coarse picture, and the belts' wind carries air across them until it
     * settles: the air drinks over water, the more the warmer the sea, dries
     * slowly over land and quickly where it climbs, so the near side of a
     * range is wet and the land behind it dry, and rains most where the belts
     * make it rise. Last the finished air is measured at many places on many
     * days, so weather can be picked by share.
     */

    // Internal
    private ClockManager clockManager;
    private WorldGenerationManager worldGenerationManager;

    // Internal \\

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Build \\

    void build(WorldHandle worldHandle, ClimateHandle climateHandle, int landRevision) {

        int beltCount = WindBeltUtility.resolveBeltCount(
                worldHandle, WorldWrapUtility.getCircumferenceBlocks(worldHandle));
        float[] heights = new float[WeatherSetting.CLIMATE_CELLS];
        boolean[] seas = new boolean[WeatherSetting.CLIMATE_CELLS];

        readLands(worldHandle, heights, seas);

        byte[] wetness = packWetness(carryMoisture(beltCount, smoothHeights(heights), seas), seas);

        climateHandle.constructor(new ClimateData(
                landRevision, beltCount, wetness, new float[WeatherSetting.CLIMATE_LIFT_QUANTILES],
                new float[WeatherSetting.CLIMATE_BREEZE_BINS * WeatherSetting.CLIMATE_BREEZE_QUANTILES]));
        climateHandle.constructor(measure(worldHandle, climateHandle, wetness));
    }

    // Lands \\

    private void readLands(WorldHandle worldHandle, float[] heights, boolean[] seas) {

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        GlobeTexelStruct globeTexelStruct = new GlobeTexelStruct();
        Vector3Double direction = new Vector3Double();
        Vector2Double place = new Vector2Double();

        for (int cell = 0; cell < heights.length; cell++) {

            double longitude = (cell % WeatherSetting.CLIMATE_COLUMNS + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                    / WeatherSetting.CLIMATE_COLUMNS * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
            double latitude = resolveLatitude(cell / WeatherSetting.CLIMATE_COLUMNS);

            if (worldHandle.isGlobe()) {
                ClimateUtility.setDirection(longitude, latitude, direction);
                GlobeUtility.locateBlock(worldHandle, direction.x, direction.y, direction.z, globeTexelStruct);
                place.set(
                        GlobeUtility.faceOriginX(globeTexelStruct.getFace(), GlobeUtility.getFaceBlocks(worldHandle))
                        + globeTexelStruct.getX(), globeTexelStruct.getY());
            } else
                ClimateUtility.resolveFlatPlace(worldHandle, longitude, latitude, place);

            worldGenerationManager.sampleLand(worldHandle, place.x, place.y, terrainSurfaceSampleStruct);
            seas[cell] = terrainSurfaceSampleStruct.isOpenWater();
            heights[cell] = Math.max(
                    0f, terrainSurfaceSampleStruct.getGroundHeightBlocks() - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS);
        }
    }

    private float[] smoothHeights(float[] heights) {

        float[] smoothed = new float[heights.length];

        for (int cell = 0; cell < heights.length; cell++) {

            double column = cell % WeatherSetting.CLIMATE_COLUMNS;
            double row = cell / WeatherSetting.CLIMATE_COLUMNS;
            double reach = WeatherSetting.CLIMATE_HEIGHT_REACH_CELLS;

            smoothed[cell] = (readCell(heights, column - reach, row - reach)
                    + readCell(heights, column + reach, row - reach)
                    + readCell(heights, column - reach, row + reach)
                    + readCell(heights, column + reach, row + reach)) * EngineSetting.HALF * EngineSetting.HALF;
        }

        return smoothed;
    }

    private double resolveLatitude(int row) {
        return ((row + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) / WeatherSetting.CLIMATE_ROWS
                - EngineSetting.HALF_DOUBLE) * Math.PI;
    }

    // Moisture \\

    private float[] carryMoisture(int beltCount, float[] heights, boolean[] seas) {

        float[] moisture = new float[heights.length];
        float[] carried = new float[heights.length];
        float[] rain = new float[heights.length];

        for (int pass = 0; pass < WeatherSetting.CLIMATE_CARRY_PASSES; pass++) {

            for (int row = 0; row < WeatherSetting.CLIMATE_ROWS; row++)
                carryRow(beltCount, row, heights, seas, moisture, carried, rain);

            float[] settled = moisture;

            moisture = carried;
            carried = settled;
        }

        return rain;
    }

    private void carryRow(
            int beltCount,
            int row,
            float[] heights,
            boolean[] seas,
            float[] moisture,
            float[] carried,
            float[] rain) {

        double latitude = resolveLatitude(row);
        double position = WindBeltUtility.resolvePosition(beltCount, 0.0, latitude);
        double reach = Math.max(Math.cos(latitude), WeatherSetting.CLIMATE_POLE_REACH);
        double upstreamColumns = -WindBeltUtility.resolveEastward(position)
                * WeatherSetting.CLIMATE_CARRY_CELLS / reach;
        double upstreamRows = -WindBeltUtility.resolveNorthward(position) * WeatherSetting.CLIMATE_CARRY_CELLS;
        float rising = (float) (WindBeltUtility.resolveLift(position) + 1.0) * EngineSetting.HALF;
        float raining = WeatherSetting.CLIMATE_LIFT_FLOOR + WeatherSetting.CLIMATE_LIFT_SHARE * rising;
        float drink = WeatherSetting.CLIMATE_SEA_WARMTH_FLOOR
                + (1f - WeatherSetting.CLIMATE_SEA_WARMTH_FLOOR) * (float) Math.cos(latitude);

        for (int column = 0; column < WeatherSetting.CLIMATE_COLUMNS; column++) {

            int cell = row * WeatherSetting.CLIMATE_COLUMNS + column;
            float air = readCell(moisture, column + upstreamColumns, row + upstreamRows);
            float mixed = (readCell(moisture, column, row - 1.0) + readCell(moisture, column, row + 1.0))
                    * EngineSetting.HALF;
            float climb = Math.clamp(
                    (heights[cell] - readCell(heights, column + upstreamColumns, row + upstreamRows))
                    / WeatherSetting.CLIMATE_CLIMB_FULL_BLOCKS, 0f, 1f);

            air += (mixed - air) * WeatherSetting.CLIMATE_MIX_SHARE;

            float shed = air * climb * WeatherSetting.CLIMATE_CLIMB_LOSS;

            rain[cell] = air * raining + shed * WeatherSetting.CLIMATE_CLIMB_WETNESS;
            carried[cell] = seas[cell]
                    ? air + (drink - air) * WeatherSetting.CLIMATE_SEA_GAIN
                    : (air - shed) * (1f - WeatherSetting.CLIMATE_LAND_LOSS);
        }
    }

    private float readCell(float[] values, double column, double row) {

        double held = Math.clamp(row, 0.0, WeatherSetting.CLIMATE_ROWS - 1.0);
        int left = (int) Math.floor(column);
        int lower = (int) held;
        int upper = Math.min(lower + 1, WeatherSetting.CLIMATE_ROWS - 1) * WeatherSetting.CLIMATE_COLUMNS;
        float shareX = (float) (column - left);
        float shareY = (float) (held - lower);
        int near = Math.floorMod(left, WeatherSetting.CLIMATE_COLUMNS);
        int far = Math.floorMod(left + 1, WeatherSetting.CLIMATE_COLUMNS);

        lower *= WeatherSetting.CLIMATE_COLUMNS;

        float below = values[lower + near] + (values[lower + far] - values[lower + near]) * shareX;
        float above = values[upper + near] + (values[upper + far] - values[upper + near]) * shareX;

        return below + (above - below) * shareY;
    }

    private byte[] packWetness(float[] rain, boolean[] seas) {

        double total = 0.0;
        double totalSquares = 0.0;
        double area = 0.0;

        for (int cell = 0; cell < rain.length; cell++) {

            double share = Math.cos(resolveLatitude(cell / WeatherSetting.CLIMATE_COLUMNS))
                    * (seas[cell] ? WeatherSetting.CLIMATE_SEA_SHARE : 1.0);

            total += rain[cell] * share;
            totalSquares += rain[cell] * rain[cell] * share;
            area += share;
        }

        double mean = total / area;
        double spread = Math.sqrt(Math.max(totalSquares / area - mean * mean, 0.0))
                * WeatherSetting.CLIMATE_WETNESS_DEVIATIONS;
        byte[] wetness = new byte[rain.length];

        if (spread < EngineSetting.DIVISION_EPSILON)
            return wetness;

        for (int cell = 0; cell < rain.length; cell++)
            wetness[cell] = (byte) Math.round(Math.clamp((rain[cell] - mean) / spread, -1.0, 1.0) * Byte.MAX_VALUE);

        return wetness;
    }

    // Distribution \\

    private ClimateData measure(WorldHandle worldHandle, ClimateHandle climateHandle, byte[] wetness) {

        int places = WeatherSetting.CLIMATE_MEASURE_PLACES;
        long[] readings = new long[places * WeatherSetting.CLIMATE_MEASURE_DAYS];
        StormFieldStruct stormFieldStruct = new StormFieldStruct();
        AirStruct airStruct = new AirStruct();
        double radiusChunks = ClimateUtility.resolveRadiusChunks(worldHandle);

        for (int day = 0; day < WeatherSetting.CLIMATE_MEASURE_DAYS; day++) {

            double calendarDay = day * WeatherSetting.CLIMATE_MEASURE_SPREAD_DAYS;

            StormUtility.layField(
                    worldHandle, climateHandle, calendarDay, radiusChunks,
                    clockManager.resolveDeclination(worldHandle, calendarDay), stormFieldStruct);

            for (int place = 0; place < places; place++) {

                double height = (place + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) / places
                        * EngineSetting.SIGNED_UNIT_SPAN_DOUBLE - 1.0;

                ClimateUtility.setDirection(
                        (place + day * EngineSetting.HALF_DOUBLE) * WeatherSetting.CLIMATE_MEASURE_TURN_RADIANS,
                        Math.asin(height), airStruct.getDirection());
                StormUtility.sampleAir(stormFieldStruct, airStruct);
                readings[day * places + place] = packReading(airStruct.getLift(), airStruct.getWindSpeed());
            }
        }

        Arrays.sort(readings);

        return new ClimateData(
                climateHandle.getLandRevision(), climateHandle.getBeltCount(), wetness, resolveLifts(readings),
                resolveBreezes(readings));
    }

    private long packReading(float lift, float speed) {
        return (long) Math.round(lift * WeatherSetting.CLIMATE_READING_SCALE) << Integer.SIZE
                | Math.round(speed * WeatherSetting.CLIMATE_READING_SCALE);
    }

    private float[] resolveLifts(long[] readings) {

        float[] liftQuantiles = new float[WeatherSetting.CLIMATE_LIFT_QUANTILES];

        for (int i = 0; i < liftQuantiles.length; i++)
            liftQuantiles[i] = (readings[(int) ((long) i * (readings.length - 1) / (liftQuantiles.length - 1))]
                    >> Integer.SIZE) / WeatherSetting.CLIMATE_READING_SCALE;

        return liftQuantiles;
    }

    private float[] resolveBreezes(long[] readings) {

        int quantiles = WeatherSetting.CLIMATE_BREEZE_QUANTILES;
        float[] breezeQuantiles = new float[WeatherSetting.CLIMATE_BREEZE_BINS * quantiles];
        int[] speeds = new int[readings.length / WeatherSetting.CLIMATE_BREEZE_BINS];

        for (int bin = 0; bin < WeatherSetting.CLIMATE_BREEZE_BINS; bin++) {

            for (int i = 0; i < speeds.length; i++)
                speeds[i] = (int) readings[bin * speeds.length + i];

            Arrays.sort(speeds);

            for (int i = 0; i < quantiles; i++)
                breezeQuantiles[bin * quantiles + i] = speeds[i * (speeds.length - 1) / (quantiles - 1)]
                        / WeatherSetting.CLIMATE_READING_SCALE;
        }

        return breezeQuantiles;
    }
}

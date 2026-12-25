package application.bootstrap.weatherpipeline.snowmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowPressStruct;
import application.bootstrap.weatherpipeline.snow.SnowTileStruct;
import application.bootstrap.weatherpipeline.snow.SnowTrailStruct;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

class SnowTrailBranch extends BranchPackage {

    /*
     * Presses feet, bodies and shovels into the snow of each world and answers
     * how much is left standing under one. A press is a capsule laid on the
     * ground, taken down to what it leaves wherever more still stands; every
     * sub-voxel column it touches remembers the height of the ground it stood
     * on, so the shaders never see a hollow through the edge of a step. A
     * column just built up or dug down is bared, so nothing lies on it until
     * more has fallen. Tiles pressed this frame wait here for
     * SnowTrailBufferSystem.
     */

    // Internal
    private ClockManager clockManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Trails
    private Reference2ObjectOpenHashMap<WorldHandle, SnowTrailStruct> worldHandle2SnowTrailStruct;
    private ObjectArrayList<SnowTileStruct> pressedSnowTileStructs;

    // Internal \\

    @Override
    protected void create() {

        // Trails
        this.worldHandle2SnowTrailStruct = new Reference2ObjectOpenHashMap<>();
        this.pressedSnowTileStructs = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Fall \\

    void advanceFall(GridInstance gridInstance, SnowHandle snowHandle) {
        getTrail(gridInstance.getWorldHandle()).advanceFall(
                clockManager.getCalendarDay(),
                gridInstance.getWeatherInstance().getBlendedPrecipitationIntensity()
                * SnowUtility.resolveSnowShare(snowHandle, gridInstance.getTemperatureInstance().getTemperature())
                * snowHandle.getFallMetersPerDay());
    }

    // Press \\

    void press(WorldHandle worldHandle, long chunkCoordinate, SnowPressStruct snowPressStruct) {

        Vector3 place = snowPressStruct.getPlace();
        float reach = snowPressStruct.getReach();
        int lowX = SubBlockSampleUtility.toSub(place.x - reach);
        int highX = SubBlockSampleUtility.toSub(place.x + reach);
        int lowZ = SubBlockSampleUtility.toSub(place.z - reach);
        int highZ = SubBlockSampleUtility.toSub(place.z + reach);
        int groundY = SubBlockSampleUtility.toSub(place.y + GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF);
        SnowTrailStruct snowTrailStruct = getTrail(worldHandle);

        for (int subZ = lowZ; subZ <= highZ; subZ++)
            for (int subX = lowX; subX <= highX; subX++)
                pressColumn(
                        worldHandle, chunkCoordinate, snowTrailStruct, snowPressStruct, subX, subZ,
                        isGround(chunkCoordinate, subX, groundY, subZ) ? toLevel(groundY)
                        : WeatherSetting.SNOW_TRAIL_LEVEL_OTHER);
    }

    private void pressColumn(
            WorldHandle worldHandle,
            long chunkCoordinate,
            SnowTrailStruct snowTrailStruct,
            SnowPressStruct snowPressStruct,
            int subX,
            int subZ,
            int level) {

        int blockX = Math.floorDiv(subX, EngineSetting.SUB_BLOCK_DIVISIONS);
        int blockZ = Math.floorDiv(subZ, EngineSetting.SUB_BLOCK_DIVISIONS);
        int side = WeatherSetting.SNOW_TRAIL_COLUMN_SIDE;
        int startX = Math.floorMod(subX, EngineSetting.SUB_BLOCK_DIVISIONS) * side;
        int startZ = Math.floorMod(subZ, EngineSetting.SUB_BLOCK_DIVISIONS) * side;
        int fall = snowTrailStruct.getFallUnits();
        SnowTileStruct snowTileStruct = snowTrailStruct.pressTile(
                SnowUtility.resolveBlockCoordinate(worldHandle, chunkCoordinate, blockX, blockZ));

        for (int z = startZ; z < startZ + side; z++)
            for (int x = startX; x < startX + side; x++) {

                int texel = (z * WeatherSetting.SNOW_TRAIL_TILE_SIDE + x) * EngineSetting.COLOR_CHANNEL_COUNT;
                float left = level == WeatherSetting.SNOW_TRAIL_LEVEL_OTHER ? EngineSetting.INDEX_NOT_FOUND
                        : snowPressStruct.resolveLeft(
                        blockX + (x + EngineSetting.HALF) / WeatherSetting.SNOW_TRAIL_TILE_SIDE,
                        blockZ + (z + EngineSetting.HALF) / WeatherSetting.SNOW_TRAIL_TILE_SIDE);

                if (left >= 0f && left < resolveStanding(snowTileStruct, texel, level, fall))
                    snowTileStruct.setTexel(texel, toLeft(left), fall, level);
                else if (snowTileStruct.getLevel(texel) == WeatherSetting.SNOW_TRAIL_LEVEL_NONE)
                    snowTileStruct.setLevel(texel, level);
            }

        if (!pressedSnowTileStructs.contains(snowTileStruct))
            pressedSnowTileStructs.add(snowTileStruct);
    }

    void bare(ChunkInstance chunkInstance, int blockX, int blockZ) {

        SnowTrailStruct snowTrailStruct = getTrail(chunkInstance.getWorldHandle());
        long chunkCoordinate = chunkInstance.getCoordinate();
        SnowTileStruct snowTileStruct = snowTrailStruct.pressTile(SnowUtility.resolveBlockCoordinate(
                chunkInstance.getWorldHandle(), chunkCoordinate, blockX, blockZ));
        int top = ColumnHeightUtility.findColumnTop(chunkInstance, blockManager, blockX, blockZ)
                * EngineSetting.SUB_BLOCK_DIVISIONS;
        int side = WeatherSetting.SNOW_TRAIL_COLUMN_SIDE;

        for (int z = 0; z < WeatherSetting.SNOW_TRAIL_TILE_SIDE; z += side)
            for (int x = 0; x < WeatherSetting.SNOW_TRAIL_TILE_SIDE; x += side) {

                int subX = blockX * EngineSetting.SUB_BLOCK_DIVISIONS + x / side;
                int subZ = blockZ * EngineSetting.SUB_BLOCK_DIVISIONS + z / side;
                int groundY = top;

                while (groundY > 0 && !SubBlockSampleUtility.isSolid(
                        worldStreamManager, blockManager, chunkCoordinate, subX, groundY - 1, subZ))
                    groundY--;

                bareColumn(snowTileStruct, x, z, toLevel(groundY), snowTrailStruct.getFallUnits());
            }

        if (!pressedSnowTileStructs.contains(snowTileStruct))
            pressedSnowTileStructs.add(snowTileStruct);
    }

    private void bareColumn(SnowTileStruct snowTileStruct, int startX, int startZ, int level, int fall) {

        int side = WeatherSetting.SNOW_TRAIL_COLUMN_SIDE;

        for (int z = startZ; z < startZ + side; z++)
            for (int x = startX; x < startX + side; x++)
                snowTileStruct.setTexel(
                        (z * WeatherSetting.SNOW_TRAIL_TILE_SIDE + x) * EngineSetting.COLOR_CHANNEL_COUNT,
                        toLeft(0f), fall, level);
    }

    private boolean isGround(long chunkCoordinate, int subX, int subY, int subZ) {
        return SubBlockSampleUtility.isSolid(
                worldStreamManager, blockManager, chunkCoordinate, subX, subY - 1, subZ)
                && !SubBlockSampleUtility.isSolid(
                worldStreamManager, blockManager, chunkCoordinate, subX, subY, subZ);
    }

    // Standing \\

    float resolveStandingAt(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        SnowTrailStruct snowTrailStruct = getTrail(worldHandle);
        SnowTileStruct snowTileStruct = snowTrailStruct.getTile(
                SnowUtility.resolveBlockCoordinate(worldHandle, chunkCoordinate, blockX, blockZ));

        if (snowTileStruct == null || !snowTileStruct.isPressed() || snowTrailStruct.isFilled(snowTileStruct))
            return Float.MAX_VALUE;

        int texelX = (int) ((x - blockX) * WeatherSetting.SNOW_TRAIL_TILE_SIDE);
        int texelZ = (int) ((z - blockZ) * WeatherSetting.SNOW_TRAIL_TILE_SIDE);

        return resolveStanding(
                snowTileStruct,
                (texelZ * WeatherSetting.SNOW_TRAIL_TILE_SIDE + texelX) * EngineSetting.COLOR_CHANNEL_COUNT,
                toLevel(SubBlockSampleUtility.toSub(y + GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF)),
                snowTrailStruct.getFallUnits());
    }

    private float resolveStanding(SnowTileStruct snowTileStruct, int texel, int level, int fall) {

        int left = snowTileStruct.getLeft(texel);

        if (left == WeatherSetting.SNOW_TRAIL_UNTOUCHED || snowTileStruct.getLevel(texel) != level)
            return Float.MAX_VALUE;

        return (left - 1f) / WeatherSetting.SNOW_TRAIL_LEFT_STEPS * WeatherSetting.SNOW_DEPTH_LIMIT_METERS
                + ((fall - snowTileStruct.getFall(texel)) & WeatherSetting.SNOW_TRAIL_FALL_MASK)
                * WeatherSetting.SNOW_TRAIL_FALL_METERS;
    }

    // Utility \\

    private int toLevel(int groundY) {
        return groundY % WeatherSetting.SNOW_TRAIL_LEVEL_WRAP + 1;
    }

    private int toLeft(float left) {
        return Math.round(Math.min(1f, left / WeatherSetting.SNOW_DEPTH_LIMIT_METERS)
                * WeatherSetting.SNOW_TRAIL_LEFT_STEPS) + 1;
    }

    // Accessible \\

    SnowTrailStruct getTrail(WorldHandle worldHandle) {

        SnowTrailStruct snowTrailStruct = worldHandle2SnowTrailStruct.get(worldHandle);

        if (snowTrailStruct == null) {
            snowTrailStruct = new SnowTrailStruct();
            worldHandle2SnowTrailStruct.put(worldHandle, snowTrailStruct);
        }

        return snowTrailStruct;
    }

    ObjectArrayList<SnowTileStruct> getPressedTiles() {
        return pressedSnowTileStructs;
    }
}

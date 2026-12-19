package application.bootstrap.worldpipeline.rivermanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeRiverStruct;
import application.bootstrap.worldpipeline.river.RiverNetworkStruct;
import application.bootstrap.worldpipeline.river.RiverPathStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.RiverPathUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.TerrainFeatureStruct;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

class RiverPlanBranch extends BranchPackage {

    /*
     * Async — settles one reach against the real land once, on whatever
     * thread first needs it. The river sets out from its cell's heart along
     * the line it arrived on and feels its way toward the next heart over the
     * ground, a few headings at a time, taking the lowest that does not turn
     * it from its goal, a pull that tightens as the goal nears and a corridor
     * it never leaves, so it finds the valleys between. The trace is rounded,
     * then wound in meanders that vanish at both hearts, wide on flat ground
     * and none in steep, their length following the river's width and their
     * swing its biome. Its level falls from one heart's to the next, cutting
     * into whatever rises above it by its biome's cut and never rising, never
     * below the highest tide. Where it meets the sea it ends in a curtain
     * pouring off its lip and a short trench the tide fills, and a reach its
     * biome sends underground runs as a tunnel wherever the land stands high
     * enough over it.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private RiverPlanAsyncContainer riverPlanAsyncContainer;

    // Internal \\

    @Override
    protected void create() {
        this.riverPlanAsyncContainer = create(RiverPlanAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Build \\

    private RiverPathStruct buildPath(
            RiverPlanAsyncContainer scratch,
            RiverNetworkStruct riverNetworkStruct,
            int sourceIndex,
            int targetIndex,
            boolean seaward,
            double originX,
            double originZ,
            int startLevel,
            int endLevel,
            int mouth,
            float underground) {

        int count = scratch.lineX.size();
        int landCount = mouth == EngineSetting.INDEX_NOT_FOUND ? count : mouth;
        double spacing = WorldSetting.RIVER_POINT_SPACING_BLOCKS;

        float[] pointX = new float[count];
        float[] pointZ = new float[count];
        float[] distances = new float[count];
        short[] levels = new short[count];
        float[] halfWidths = new float[count];
        float[] depths = new float[count];
        byte[] zones = new byte[count];
        byte[] biomeIndices = new byte[count];

        int sourceStrength = riverNetworkStruct.getStrength(sourceIndex);
        int targetStrength = seaward ? sourceStrength : riverNetworkStruct.getStrength(targetIndex);
        int running = startLevel;
        float reach = 0f;

        for (int i = 0; i < count; i++) {

            BiomeHandle biomeHandle = scratch.pointBiomes.get(i);
            BiomeRiverStruct biomeRiverStruct = biomeHandle.getRiver();
            float t = count > 1 ? i / (float) (count - 1) : 0f;
            float strength = sourceStrength + (targetStrength - sourceStrength) * t;
            float halfWidth = RiverPathUtility.resolveHalfWidth(strength) * biomeRiverStruct.getWidthScale();

            pointX[i] = (float) scratch.lineX.getDouble(i);
            pointZ[i] = (float) scratch.lineZ.getDouble(i);
            distances[i] = (float) (i * spacing);
            halfWidths[i] = Math.max(WorldSetting.RIVER_MIN_HALF_WIDTH_BLOCKS,
                    Math.min(WorldSetting.RIVER_MAX_HALF_WIDTH_BLOCKS, halfWidth));
            depths[i] = Math.min(WorldSetting.RIVER_MAX_DEPTH_BLOCKS,
                    RiverPathUtility.resolveDepth(strength) * biomeRiverStruct.getDepthScale());
            biomeIndices[i] = resolveBiomeIndex(scratch, biomeHandle);

            if (i < landCount) {

                int lakeLevel = scratch.lakeLevels.getInt(i);
                float surface = lakeLevel != WorldSetting.LAKE_LEVEL_UNDEFINED
                        ? lakeLevel
                        : scratch.ground.getFloat(i);

                running = Math.max(endLevel,
                        Math.min(running, (int) Math.floor(surface) - biomeRiverStruct.getIncisionBlocks()));
                zones[i] = WorldSetting.RIVER_PATH_ZONE_OPEN;
            } else {
                zones[i] = distances[i] - distances[landCount] < WorldSetting.RIVER_CURTAIN_BLOCKS
                        ? WorldSetting.RIVER_PATH_ZONE_CURTAIN
                        : WorldSetting.RIVER_PATH_ZONE_TRENCH;
            }

            levels[i] = (short) running;
            reach = Math.max(reach,
                    halfWidths[i] + biomeRiverStruct.getFloodplainBlocks() + WorldSetting.RIVER_MAX_VALLEY_BLOCKS);
        }

        if (rollsUnderground(riverNetworkStruct, sourceIndex, underground))
            resolveTunnels(scratch, levels, zones, landCount);

        return new RiverPathStruct(
                riverNetworkStruct, sourceIndex, originX, originZ,
                pointX, pointZ, distances, levels, halfWidths, depths, zones, biomeIndices,
                scratch.biomeTable.toArray(new BiomeHandle[0]), reach);
    }

    private void resolveTunnels(RiverPlanAsyncContainer scratch, short[] levels, byte[] zones, int landCount) {

        for (int i = 0; i < landCount; i++) {

            int headroom = scratch.pointBiomes.get(i).getRiver().getTunnelHeadroomBlocks();
            boolean covered = scratch.ground.getFloat(i) - levels[i]
                    >= headroom + WorldSetting.RIVER_TUNNEL_MIN_COVER_BLOCKS;

            if (covered && scratch.lakeLevels.getInt(i) == WorldSetting.LAKE_LEVEL_UNDEFINED)
                zones[i] = WorldSetting.RIVER_PATH_ZONE_TUNNEL;
        }

        int start = 0;

        while (start < landCount) {

            int end = start;

            while (end + 1 < landCount && zones[end + 1] == zones[start])
                end++;

            if (zones[start] == WorldSetting.RIVER_PATH_ZONE_TUNNEL
                    && end - start + 1 < WorldSetting.RIVER_TUNNEL_MIN_POINTS)
                for (int i = start; i <= end; i++)
                    zones[i] = WorldSetting.RIVER_PATH_ZONE_OPEN;

            start = end + 1;
        }
    }

    private boolean rollsUnderground(RiverNetworkStruct riverNetworkStruct, int sourceIndex, float underground) {

        if (underground <= 0f)
            return false;

        long hash = BiomeFieldUtility.hashCell(riverNetworkStruct.getSeed() ^ WorldSetting.RIVER_TUNNEL_SALT,
                riverNetworkStruct.getCellX(sourceIndex), riverNetworkStruct.getCellZ(sourceIndex));

        return BiomeFieldUtility.hash01(hash) < underground;
    }

    private byte resolveBiomeIndex(RiverPlanAsyncContainer scratch, BiomeHandle biomeHandle) {

        int index = scratch.biomeTable.indexOf(biomeHandle);

        if (index == EngineSetting.INDEX_NOT_FOUND) {

            if (scratch.biomeTable.size() > Byte.MAX_VALUE)
                return 0;

            index = scratch.biomeTable.size();
            scratch.biomeTable.add(biomeHandle);
        }

        return (byte) index;
    }

    // Plan \\

    RiverPathStruct plan(RiverNetworkStruct riverNetworkStruct, int sourceIndex) {

        RiverPlanAsyncContainer scratch = riverPlanAsyncContainer.getInstance();

        try {

            WorldHandle worldHandle = riverNetworkStruct.getWorldHandle();
            int targetIndex = riverNetworkStruct.getDownstreamIndex(sourceIndex, scratch.foldGlobeFrameStruct);
            double originX = riverNetworkStruct.getNodeX(sourceIndex);
            double originZ = riverNetworkStruct.getNodeZ(sourceIndex);

            scratch.frameTransformStruct.measure(
                    worldHandle, riverNetworkStruct.getNodeX(targetIndex), riverNetworkStruct.getNodeZ(targetIndex),
                    originX, originZ);

            double endX = scratch.frameTransformStruct.getDeltaX();
            double endZ = scratch.frameTransformStruct.getDeltaZ();
            boolean seaward = !riverNetworkStruct.isRiver(targetIndex);

            int startLevel = riverNetworkStruct.getLevelBlocks(sourceIndex);
            int endLevel = seaward ? OceanSetting.OCEAN_TIDE_BAND_MAX_Y
                    : Math.min(startLevel, riverNetworkStruct.getLevelBlocks(targetIndex));

            sampleLand(scratch, worldHandle, originX, originZ, 0.0, 0.0);

            BiomeRiverStruct sourceBiomeRiverStruct =
                    scratch.terrainSurfaceSampleStruct.getBlend().getDominantLandBiome().getRiver();
            float endFloor = endLevel + sourceBiomeRiverStruct.getIncisionBlocks();

            traceReach(scratch, riverNetworkStruct, worldHandle, sourceIndex, originX, originZ, endX, endZ, endFloor);
            smoothLine(scratch);
            resampleLine(scratch);

            float startHalfWidth = RiverPathUtility.resolveHalfWidth(riverNetworkStruct.getStrength(sourceIndex));

            windLine(scratch, riverNetworkStruct, sourceIndex, sourceBiomeRiverStruct.getMeander(), startHalfWidth);
            resampleLine(scratch);

            for (int i = 0; i < scratch.lineX.size(); i++)
                sampleLandPoint(scratch, worldHandle, originX, originZ, i);

            int mouth = findSea(scratch, 0);

            if (mouth == EngineSetting.INDEX_NOT_FOUND && seaward)
                mouth = extendLine(scratch, worldHandle, originX, originZ, WorldSetting.RIVER_MOUTH_SEARCH_BLOCKS,
                        true);

            if (mouth != EngineSetting.INDEX_NOT_FOUND)
                fitTrench(scratch, worldHandle, originX, originZ, mouth);

            return buildPath(scratch, riverNetworkStruct, sourceIndex, targetIndex, seaward, originX, originZ,
                    startLevel, endLevel, mouth, sourceBiomeRiverStruct.getUnderground());
        } finally {
            scratch.reset();
        }
    }

    // Trace \\

    private void traceReach(
            RiverPlanAsyncContainer scratch,
            RiverNetworkStruct riverNetworkStruct,
            WorldHandle worldHandle,
            int sourceIndex,
            double originX,
            double originZ,
            double endX,
            double endZ,
            float endFloor) {

        double chordLength = Math.sqrt(endX * endX + endZ * endZ);
        double step = WorldSetting.RIVER_TRACE_STEP_BLOCKS;
        double corridor = WorldSetting.RIVER_TRACE_CORRIDOR * riverNetworkStruct.getCellSizeBlocks();
        int headings = WorldSetting.RIVER_TRACE_HEADINGS;
        int maxSteps = (int) Math.ceil(chordLength / step * WorldSetting.RIVER_TRACE_MAX_STEP_FACTOR);

        double headingX = endX / chordLength;
        double headingZ = endZ / chordLength;
        int upstreamIndex = riverNetworkStruct.findMainUpstream(sourceIndex, scratch.foldGlobeFrameStruct);

        if (upstreamIndex != EngineSetting.INDEX_NOT_FOUND) {

            scratch.frameTransformStruct.measure(
                    worldHandle, riverNetworkStruct.getNodeX(upstreamIndex), riverNetworkStruct.getNodeZ(upstreamIndex),
                    originX, originZ);

            double tangentX = endX - scratch.frameTransformStruct.getDeltaX();
            double tangentZ = endZ - scratch.frameTransformStruct.getDeltaZ();
            double tangentLength = Math.sqrt(tangentX * tangentX + tangentZ * tangentZ);

            if (tangentLength > EngineSetting.DIVISION_EPSILON) {
                headingX = tangentX / tangentLength;
                headingZ = tangentZ / tangentLength;
            }
        }

        double x = 0.0;
        double z = 0.0;

        scratch.lineX.add(x);
        scratch.lineZ.add(z);

        for (int stepIndex = 0; stepIndex < maxSteps; stepIndex++) {

            double toX = endX - x;
            double toZ = endZ - z;
            double remaining = Math.sqrt(toX * toX + toZ * toZ);

            if (remaining <= step * WorldSetting.RIVER_PLAN_FINISH_STEPS)
                break;

            toX /= remaining;
            toZ /= remaining;

            double pull = WorldSetting.RIVER_TRACE_PULL_BLOCKS * chordLength / Math.max(remaining, step);
            double bestScore = Double.MAX_VALUE;
            double bestX = toX;
            double bestZ = toZ;
            float lowest = Float.MAX_VALUE;
            float highest = -Float.MAX_VALUE;

            for (int k = 0; k < headings; k++) {

                double angle = (k - (headings - 1) * EngineSetting.HALF_DOUBLE) * WorldSetting.RIVER_TRACE_TURN_RADIANS;
                double candidateX = RoadPathUtility.turnHeadingX(headingX, headingZ, angle);
                double candidateZ = RoadPathUtility.turnHeadingZ(headingX, headingZ, angle);
                double alignment = candidateX * toX + candidateZ * toZ;
                double probeX = x + candidateX * step;
                double probeZ = z + candidateZ * step;

                if (alignment <= 0.0 || Math.abs(endX * probeZ - endZ * probeX) / chordLength > corridor)
                    continue;

                float ground = sampleLand(scratch, worldHandle, originX, originZ, probeX, probeZ);
                double score = Math.max(ground, endFloor) + pull * (1.0 - alignment);

                lowest = Math.min(lowest, ground);
                highest = Math.max(highest, ground);

                if (score < bestScore) {
                    bestScore = score;
                    bestX = candidateX;
                    bestZ = candidateZ;
                }
            }

            if (highest >= lowest) {
                scratch.reliefSum += highest - lowest;
                scratch.reliefCount++;
            }

            headingX = bestX;
            headingZ = bestZ;
            x += headingX * step;
            z += headingZ * step;

            scratch.lineX.add(x);
            scratch.lineZ.add(z);
        }

        scratch.lineX.add(endX);
        scratch.lineZ.add(endZ);
    }

    // Shape \\

    private void smoothLine(RiverPlanAsyncContainer scratch) {
        for (int pass = 0; pass < WorldSetting.RIVER_SMOOTHING_PASSES; pass++) {

            DoubleArrayList lineX = scratch.lineX;
            DoubleArrayList lineZ = scratch.lineZ;
            int count = lineX.size();

            if (count < WorldSetting.RIVER_SMOOTH_MIN_POINTS)
                return;

            scratch.swapX.add(lineX.getDouble(0));
            scratch.swapZ.add(lineZ.getDouble(0));

            for (int i = 0; i < count - 1; i++) {

                double ax = lineX.getDouble(i);
                double az = lineZ.getDouble(i);
                double bx = lineX.getDouble(i + 1);
                double bz = lineZ.getDouble(i + 1);

                if (i > 0) {
                    scratch.swapX.add(ax * WorldSetting.RIVER_CHAIKIN_NEAR_SHARE
                            + bx * WorldSetting.RIVER_CHAIKIN_FAR_SHARE);
                    scratch.swapZ.add(az * WorldSetting.RIVER_CHAIKIN_NEAR_SHARE
                            + bz * WorldSetting.RIVER_CHAIKIN_FAR_SHARE);
                }

                if (i < count - EngineSetting.POINTS_PER_SEGMENT) {
                    scratch.swapX.add(ax * WorldSetting.RIVER_CHAIKIN_FAR_SHARE
                            + bx * WorldSetting.RIVER_CHAIKIN_NEAR_SHARE);
                    scratch.swapZ.add(az * WorldSetting.RIVER_CHAIKIN_FAR_SHARE
                            + bz * WorldSetting.RIVER_CHAIKIN_NEAR_SHARE);
                }
            }

            scratch.swapX.add(lineX.getDouble(count - 1));
            scratch.swapZ.add(lineZ.getDouble(count - 1));
            scratch.swapLine();
        }
    }

    private void resampleLine(RiverPlanAsyncContainer scratch) {

        DoubleArrayList lineX = scratch.lineX;
        DoubleArrayList lineZ = scratch.lineZ;
        double spacing = WorldSetting.RIVER_POINT_SPACING_BLOCKS;
        double carried = 0.0;

        scratch.swapX.add(lineX.getDouble(0));
        scratch.swapZ.add(lineZ.getDouble(0));

        for (int i = 0; i < lineX.size() - 1; i++) {

            double ax = lineX.getDouble(i);
            double az = lineZ.getDouble(i);
            double segmentX = lineX.getDouble(i + 1) - ax;
            double segmentZ = lineZ.getDouble(i + 1) - az;
            double length = Math.sqrt(segmentX * segmentX + segmentZ * segmentZ);
            double along = spacing - carried;

            while (along < length) {
                scratch.swapX.add(ax + segmentX * along / length);
                scratch.swapZ.add(az + segmentZ * along / length);
                along += spacing;
            }

            carried = length - (along - spacing);
        }

        int last = lineX.size() - 1;

        if (carried > spacing * EngineSetting.HALF_DOUBLE || scratch.swapX.size() < EngineSetting.POINTS_PER_SEGMENT) {
            scratch.swapX.add(lineX.getDouble(last));
            scratch.swapZ.add(lineZ.getDouble(last));
        } else {
            scratch.swapX.set(scratch.swapX.size() - 1, lineX.getDouble(last));
            scratch.swapZ.set(scratch.swapZ.size() - 1, lineZ.getDouble(last));
        }

        scratch.swapLine();
    }

    private void windLine(
            RiverPlanAsyncContainer scratch,
            RiverNetworkStruct riverNetworkStruct,
            int sourceIndex,
            float meander,
            float halfWidth) {

        DoubleArrayList lineX = scratch.lineX;
        DoubleArrayList lineZ = scratch.lineZ;
        int count = lineX.size();
        double length = (count - 1) * WorldSetting.RIVER_POINT_SPACING_BLOCKS;
        float relief = scratch.reliefCount > 0 ? scratch.reliefSum / scratch.reliefCount : 0f;
        float flatness = Math.max(0f, 1f - relief / WorldSetting.RIVER_MEANDER_RELIEF_BLOCKS);
        float wavelength = Math.max(WorldSetting.RIVER_MEANDER_MIN_WAVELENGTH_BLOCKS,
                Math.min(WorldSetting.RIVER_MEANDER_MAX_WAVELENGTH_BLOCKS,
                        WorldSetting.RIVER_MEANDER_WAVELENGTH_PER_WIDTH * halfWidth
                        * EngineSetting.HALVES_PER_WHOLE_FLOAT));
        float amplitude = Math.min(
                meander * flatness * WorldSetting.RIVER_MEANDER_MAX_AMPLITUDE_BLOCKS,
                wavelength * WorldSetting.RIVER_MEANDER_MAX_AMPLITUDE_PER_WAVELENGTH);

        if (count < WorldSetting.RIVER_SMOOTH_MIN_POINTS || amplitude <= 0f)
            return;

        long hash = BiomeFieldUtility.hashCell(riverNetworkStruct.getSeed() ^ WorldSetting.RIVER_MEANDER_SALT,
                riverNetworkStruct.getCellX(sourceIndex), riverNetworkStruct.getCellZ(sourceIndex));
        double sign = BiomeFieldUtility.hash01(hash) < EngineSetting.HALF ? -1.0 : 1.0;
        double overtoneSign = BiomeFieldUtility.hash01(hash ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_1)
                < EngineSetting.HALF
                ? -1.0
                : 1.0;
        int halfWaves = Math.max(1, (int) Math.round(EngineSetting.HALVES_PER_WHOLE_DOUBLE * length / wavelength));
        int overtoneWaves = halfWaves * EngineSetting.HALVES_PER_WHOLE + 1;
        double share = WorldSetting.RIVER_MEANDER_OVERTONE_SHARE;

        for (int i = 0; i < count; i++) {

            int previous = Math.max(0, i - 1);
            int next = Math.min(count - 1, i + 1);
            double tangentX = lineX.getDouble(next) - lineX.getDouble(previous);
            double tangentZ = lineZ.getDouble(next) - lineZ.getDouble(previous);
            double tangentLength = Math.max(EngineSetting.DIVISION_EPSILON,
                    Math.sqrt(tangentX * tangentX + tangentZ * tangentZ));
            double phase = Math.PI * i / (count - 1);
            double offset = amplitude * sign
                    * (Math.sin(phase * halfWaves) + share * overtoneSign * Math.sin(phase * overtoneWaves))
                    / (1.0 + share);

            scratch.swapX.add(lineX.getDouble(i) - tangentZ / tangentLength * offset);
            scratch.swapZ.add(lineZ.getDouble(i) + tangentX / tangentLength * offset);
        }

        scratch.swapLine();
    }

    // Land \\

    private float sampleLand(
            RiverPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            double originX,
            double originZ,
            double offsetX,
            double offsetZ) {

        worldGenerationManager.sampleLand(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle, originX + offsetX),
                WorldWrapUtility.wrapBlockZ(worldHandle, originZ + offsetZ),
                scratch.terrainSurfaceSampleStruct);

        return scratch.terrainSurfaceSampleStruct.getGroundHeightBlocks();
    }

    private void sampleLandPoint(
            RiverPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            double originX,
            double originZ,
            int index) {

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;
        float ground = sampleLand(scratch, worldHandle, originX, originZ,
                scratch.lineX.getDouble(index), scratch.lineZ.getDouble(index));

        scratch.ground.add(ground);
        scratch.sea.add(TerrainShapeUtility.isOceanReached(terrainSurfaceSampleStruct.getFeatures()));
        scratch.lakeLevels.add(terrainSurfaceSampleStruct.isLakeWater()
                ? (int) terrainSurfaceSampleStruct.getWaterSurfaceBlocks()
                : WorldSetting.LAKE_LEVEL_UNDEFINED);
        scratch.pointBiomes.add(terrainSurfaceSampleStruct.getBlend().getDominantLandBiome());
    }

    private int findSea(RiverPlanAsyncContainer scratch, int from) {

        for (int i = from; i < scratch.sea.size(); i++)
            if (scratch.sea.getBoolean(i))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int extendLine(
            RiverPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            double originX,
            double originZ,
            double lengthBlocks,
            boolean stopAtSea) {

        DoubleArrayList lineX = scratch.lineX;
        DoubleArrayList lineZ = scratch.lineZ;
        int last = lineX.size() - 1;
        double headingX = lineX.getDouble(last) - lineX.getDouble(last - 1);
        double headingZ = lineZ.getDouble(last) - lineZ.getDouble(last - 1);
        double headingLength = Math.max(EngineSetting.DIVISION_EPSILON,
                Math.sqrt(headingX * headingX + headingZ * headingZ));
        double spacing = WorldSetting.RIVER_POINT_SPACING_BLOCKS;
        int steps = (int) Math.ceil(lengthBlocks / spacing);

        headingX /= headingLength;
        headingZ /= headingLength;

        for (int step = 1; step <= steps; step++) {

            lineX.add(lineX.getDouble(last) + headingX * spacing * step);
            lineZ.add(lineZ.getDouble(last) + headingZ * spacing * step);
            sampleLandPoint(scratch, worldHandle, originX, originZ, lineX.size() - 1);

            if (stopAtSea && scratch.sea.getBoolean(lineX.size() - 1))
                return lineX.size() - 1;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void fitTrench(
            RiverPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            double originX,
            double originZ,
            int mouth) {

        int trenchPoints = (int) Math.ceil(
                WorldSetting.RIVER_MOUTH_TRENCH_BLOCKS / WorldSetting.RIVER_POINT_SPACING_BLOCKS);
        int keep = Math.max(mouth + 1, mouth + trenchPoints);

        if (scratch.lineX.size() > keep) {
            scratch.lineX.size(keep);
            scratch.lineZ.size(keep);
            scratch.ground.size(keep);
            scratch.sea.size(keep);
            scratch.lakeLevels.size(keep);
            scratch.pointBiomes.size(keep);
            return;
        }

        double missing = (keep - scratch.lineX.size()) * WorldSetting.RIVER_POINT_SPACING_BLOCKS;

        if (missing > 0.0 && scratch.lineX.size() >= EngineSetting.POINTS_PER_SEGMENT)
            extendLine(scratch, worldHandle, originX, originZ, missing, false);
    }
}

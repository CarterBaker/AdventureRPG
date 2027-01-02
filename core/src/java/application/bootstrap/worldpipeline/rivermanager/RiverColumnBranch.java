package application.bootstrap.worldpipeline.rivermanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeRiverStruct;
import application.bootstrap.worldpipeline.river.RiverColumnStruct;
import application.bootstrap.worldpipeline.river.RiverGatherStruct;
import application.bootstrap.worldpipeline.river.RiverNetworkStruct;
import application.bootstrap.worldpipeline.river.RiverPathStruct;
import application.bootstrap.worldpipeline.river.RiverQueryStruct;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import application.bootstrap.worldpipeline.util.RiverPathUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class RiverColumnBranch extends BranchPackage {

    /*
     * Async — what the rivers make of a column. The reaches that can touch a
     * span are gathered once from the drainage cells about it, a reach planned
     * only once the hearts it joins show it can reach the span, and each
     * narrowed to the segments that can lie nearest any column of it. A
     * column then takes its shape from the reach
     * whose channel lies nearest: inside the channel the bed dips deepest at
     * the middle and the water stands at the reach's level; beside it a flat
     * bank one block above the water, raised where the land falls short so
     * the water is always held; beyond, the cut's walls rise at the biome's
     * slope and break into a rim where the cut gives out, every nearby
     * open reach cutting its own. Underground, an arched tunnel takes the
     * channel's place, caves kept above its water. At the sea the curtain
     * holds the river's level over the lip and the trench past it is cut
     * below the lowest tide for the sea to fill. Still water keeps its own
     * columns, and its rim is never cut below its level. A sample spaced too
     * widely to show a river's banks reads the drainage directly instead,
     * each river a straight run between its hearts shown only where it is
     * wide enough to matter at that spacing, so maps and distant terrain
     * never plan a reach.
     */

    // Internal
    private RiverNetworkBranch riverNetworkBranch;
    private RiverCacheBranch riverCacheBranch;
    private RiverQueryAsyncContainer riverQueryAsyncContainer;

    // Channels
    private float[] strength2HalfWidth;
    private float[] strength2Depth;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.riverQueryAsyncContainer = create(RiverQueryAsyncContainer.class);

        // Channels
        this.strength2HalfWidth = new float[EngineSetting.UNSIGNED_BYTE_MAX + 1];
        this.strength2Depth = new float[EngineSetting.UNSIGNED_BYTE_MAX + 1];

        for (int strength = 0; strength < strength2HalfWidth.length; strength++) {
            strength2HalfWidth[strength] = RiverPathUtility.resolveHalfWidth(strength);
            strength2Depth[strength] = RiverPathUtility.resolveDepth(strength);
        }
    }

    @Override
    protected void get() {

        this.riverNetworkBranch = get(RiverNetworkBranch.class);
        this.riverCacheBranch = get(RiverCacheBranch.class);
    }

    // Gather \\

    void gather(
            WorldHandle worldHandle,
            double fromX,
            double fromZ,
            double spanBlocks,
            RiverGatherStruct riverGatherStruct) {

        riverGatherStruct.clear(fromX, fromZ);

        RiverQueryAsyncContainer scratch = riverQueryAsyncContainer.getInstance();
        RiverNetworkStruct riverNetworkStruct = riverNetworkBranch.getNetwork(worldHandle);
        int cellX = riverNetworkStruct.toCellX(fromX);
        int cellZ = riverNetworkStruct.toCellZ(fromZ);

        if (!riverNetworkStruct.isNear(riverNetworkStruct.toIndex(cellX, cellZ, scratch.foldGlobeFrameStruct)))
            return;

        int radius = WorldSetting.RIVER_NETWORK_NEAR_RADIUS_CELLS;

        for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {

                int index = riverNetworkStruct.toIndex(cellX + offsetX, cellZ + offsetZ, scratch.foldGlobeFrameStruct);

                if (!riverNetworkStruct.isRiver(index)
                        || !canReach(scratch, riverNetworkStruct, worldHandle, index, fromX, fromZ, spanBlocks))
                    continue;

                RiverPathStruct riverPathStruct = riverCacheBranch.getPath(riverNetworkStruct, index);

                scratch.frameTransformStruct.measure(worldHandle, fromX, fromZ, riverPathStruct.getOriginX(),
                        riverPathStruct.getOriginZ());

                double localFromX = scratch.frameTransformStruct.getDeltaX();
                double localFromZ = scratch.frameTransformStruct.getDeltaZ();
                double localToX = localFromX + spanBlocks;
                double localToZ = localFromZ + spanBlocks;

                if (!riverPathStruct.reaches(localFromX, localFromZ, localToX, localToZ))
                    continue;

                int firstSegment = RiverPathUtility.findFirstSegment(
                        riverPathStruct, localFromX, localFromZ, localToX, localToZ, riverPathStruct.getReachBlocks());

                if (firstSegment == EngineSetting.INDEX_NOT_FOUND)
                    continue;

                int lastSegment = RiverPathUtility.findLastSegment(
                        riverPathStruct, localFromX, localFromZ, localToX, localToZ, riverPathStruct.getReachBlocks());

                addNarrowed(
                        riverPathStruct, localFromX, localFromZ, spanBlocks, firstSegment, lastSegment,
                        riverGatherStruct);
            }
        }
    }

    private boolean canReach(
            RiverQueryAsyncContainer scratch,
            RiverNetworkStruct riverNetworkStruct,
            WorldHandle worldHandle,
            int index,
            double fromX,
            double fromZ,
            double spanBlocks) {

        int target = riverNetworkStruct.getDownstreamIndex(index, scratch.foldGlobeFrameStruct);
        double originX = riverNetworkStruct.getNodeX(index);
        double originZ = riverNetworkStruct.getNodeZ(index);

        scratch.frameTransformStruct.measure(worldHandle, riverNetworkStruct.getNodeX(target),
                riverNetworkStruct.getNodeZ(target), originX, originZ);

        double endX = scratch.frameTransformStruct.getDeltaX();
        double endZ = scratch.frameTransformStruct.getDeltaZ();

        scratch.frameTransformStruct.measure(worldHandle, fromX, fromZ, originX, originZ);

        double localFromX = scratch.frameTransformStruct.getDeltaX();
        double localFromZ = scratch.frameTransformStruct.getDeltaZ();
        double bound = riverNetworkStruct.getCellSizeBlocks() * WorldSetting.RIVER_TRACE_CORRIDOR
                + WorldSetting.RIVER_TRACE_STEP_BLOCKS
                + WorldSetting.RIVER_MEANDER_MAX_AMPLITUDE_BLOCKS
                + WorldSetting.RIVER_MAX_HALF_WIDTH_BLOCKS
                + WorldSetting.RIVER_MAX_FLOODPLAIN_BLOCKS
                + WorldSetting.RIVER_MAX_VALLEY_BLOCKS;

        if (!riverNetworkStruct.isRiver(target))
            bound += WorldSetting.RIVER_MOUTH_SEARCH_BLOCKS + WorldSetting.RIVER_MOUTH_TRENCH_BLOCKS;

        return localFromX + spanBlocks >= Math.min(0.0, endX) - bound
                && localFromX <= Math.max(0.0, endX) + bound
                && localFromZ + spanBlocks >= Math.min(0.0, endZ) - bound
                && localFromZ <= Math.max(0.0, endZ) + bound;
    }

    private void addNarrowed(
            RiverPathStruct riverPathStruct,
            double localFromX,
            double localFromZ,
            double spanBlocks,
            int firstSegment,
            int lastSegment,
            RiverGatherStruct riverGatherStruct) {

        if (spanBlocks <= 0.0) {
            riverGatherStruct.add(riverPathStruct, firstSegment, lastSegment, localFromX, localFromZ);
            return;
        }

        RiverQueryStruct riverQueryStruct =
                riverQueryAsyncContainer.<RiverQueryAsyncContainer>getInstance().riverQueryStruct;
        double centerX = localFromX + spanBlocks * EngineSetting.HALF_DOUBLE;
        double centerZ = localFromZ + spanBlocks * EngineSetting.HALF_DOUBLE;
        double halfDiagonal = (spanBlocks + 1.0) * Math.sqrt(EngineSetting.HALF_DOUBLE);
        double limit =
                RiverPathUtility.locate(riverPathStruct, centerX, centerZ, firstSegment, lastSegment, riverQueryStruct)
                + halfDiagonal * EngineSetting.HALVES_PER_WHOLE_DOUBLE;

        riverGatherStruct.add(riverPathStruct,
                RiverPathUtility.findFirstSegmentWithin(riverPathStruct, centerX, centerZ, firstSegment, lastSegment,
                limit),
                RiverPathUtility.findLastSegmentWithin(riverPathStruct, centerX, centerZ, firstSegment, lastSegment,
                limit),
                localFromX, localFromZ);
    }

    RiverGatherStruct gatherPoint(WorldHandle worldHandle, double worldX, double worldZ) {

        RiverGatherStruct pointRiverGatherStruct =
                riverQueryAsyncContainer.<RiverQueryAsyncContainer>getInstance().pointRiverGatherStruct;

        gather(worldHandle, worldX, worldZ, 0.0, pointRiverGatherStruct);

        return pointRiverGatherStruct;
    }

    // Column \\

    void resolveColumn(
            RiverGatherStruct riverGatherStruct,
            double worldX,
            double worldZ,
            int groundHeight,
            boolean oceanWater,
            boolean lakeWater,
            int lakeRimLevel,
            RiverColumnStruct riverColumnStruct) {

        riverColumnStruct.reset(groundHeight);

        if (riverGatherStruct.isEmpty() || lakeWater)
            return;

        RiverQueryStruct riverQueryStruct =
                riverQueryAsyncContainer.<RiverQueryAsyncContainer>getInstance().riverQueryStruct;

        double nearestEdge = Double.MAX_VALUE;
        double distance = 0.0;
        int level = 0;
        float halfWidth = 0f;
        float depth = 0f;
        byte zone = WorldSetting.RIVER_PATH_ZONE_OPEN;
        BiomeHandle biomeHandle = null;
        int carveTop = Integer.MAX_VALUE;
        float flowX = 0f;
        float flowZ = 0f;

        for (int i = 0; i < riverGatherStruct.size(); i++) {

            RiverPathStruct riverPathStruct = riverGatherStruct.getPath(i);
            double localX = riverGatherStruct.toLocalX(i, worldX);
            double localZ = riverGatherStruct.toLocalZ(i, worldZ);
            double pathDistance = RiverPathUtility.locate(
                    riverPathStruct, localX, localZ, riverGatherStruct.getFirstSegment(i),
                    riverGatherStruct.getLastSegment(i), riverQueryStruct);

            if (pathDistance > riverPathStruct.getReachBlocks())
                continue;

            if (riverQueryStruct.getZone() == WorldSetting.RIVER_PATH_ZONE_OPEN)
                carveTop = Math.min(carveTop, resolveCarveTop(riverQueryStruct, pathDistance));

            double edge = pathDistance - riverQueryStruct.getHalfWidthBlocks();

            if (edge >= nearestEdge)
                continue;

            nearestEdge = edge;
            distance = pathDistance;
            level = riverQueryStruct.getLevelBlocks();
            halfWidth = riverQueryStruct.getHalfWidthBlocks();
            depth = riverQueryStruct.getDepthBlocks();
            zone = riverQueryStruct.getZone();
            biomeHandle = riverQueryStruct.getBiome();
            flowX = riverQueryStruct.getFlowX();
            flowZ = riverQueryStruct.getFlowZ();
        }

        if (biomeHandle == null)
            return;

        int ground = groundHeight;
        byte columnZone = WorldSetting.RIVER_COLUMN_ZONE_NONE;

        if (carveTop < ground) {
            ground = carveTop;
            columnZone = WorldSetting.RIVER_COLUMN_ZONE_WALL;
        }

        BiomeRiverStruct biomeRiverStruct = biomeHandle.getRiver();
        boolean inChannel = distance < halfWidth;
        int bed = level - resolveDepthAt(distance, halfWidth, depth);
        int water = WorldSetting.RIVER_LEVEL_NONE;

        switch (zone) {

            case WorldSetting.RIVER_PATH_ZONE_OPEN -> {

                if (inChannel) {
                    ground = Math.min(ground, bed);
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_CHANNEL;
                    water = oceanWater ? WorldSetting.RIVER_LEVEL_NONE : level;
                } else if (distance < halfWidth + resolveBankBlocks(biomeRiverStruct)) {
                    ground = oceanWater ? Math.min(ground, level + 1) : level + 1;
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_BANK;
                }

                if (distance < halfWidth + resolveBankBlocks(biomeRiverStruct) + WorldSetting.RIVER_CAVE_GUARD_BLOCKS)
                    riverColumnStruct.setCaveCeilingMaxY(
                    level - Math.round(depth) - WorldSetting.RIVER_CAVE_GUARD_DEPTH_BLOCKS);
            }

            case WorldSetting.RIVER_PATH_ZONE_TUNNEL -> {

                if (inChannel && ground <= level) {
                    ground = Math.min(ground, bed);
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_CHANNEL;
                    water = level;
                } else if (inChannel) {
                    int ceiling = level + Math.max(1, Math.round(biomeRiverStruct.getTunnelHeadroomBlocks()
                            * (float) Math.sqrt(1.0 - (distance / halfWidth) * (distance / halfWidth))));

                    riverColumnStruct.setTunnel(bed + 1, Math.min(ceiling, ground), level);
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_TUNNEL;
                }

                if (distance < halfWidth + WorldSetting.RIVER_CAVE_GUARD_BLOCKS)
                    riverColumnStruct.setCaveFloorMinY(level + 1);
            }

            case WorldSetting.RIVER_PATH_ZONE_CURTAIN -> {

                if (inChannel) {
                    ground = Math.min(ground, bed);
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_CURTAIN;
                    water = level;
                }
            }

            default -> {

                if (inChannel && oceanWater) {
                    ground = Math.min(ground,
                            OceanSetting.OCEAN_TIDE_BAND_MIN_Y - resolveDepthAt(distance, halfWidth, depth));
                    columnZone = WorldSetting.RIVER_COLUMN_ZONE_TRENCH;
                }
            }
        }

        if (lakeRimLevel != WorldSetting.RIVER_LEVEL_NONE && ground < lakeRimLevel) {
            ground = lakeRimLevel;
            columnZone = columnZone == WorldSetting.RIVER_COLUMN_ZONE_NONE ? WorldSetting.RIVER_COLUMN_ZONE_WALL
                    : columnZone;
        }

        if (water != WorldSetting.RIVER_LEVEL_NONE && water > ground) {
            riverColumnStruct.setWaterLevel(water);
            riverColumnStruct.setFlow(LiquidFlowUtility.toCode(flowX, flowZ));
        }

        if (columnZone != WorldSetting.RIVER_COLUMN_ZONE_NONE || ground != groundHeight)
            riverColumnStruct.setGround(ground, columnZone, biomeHandle);
    }

    // Coarse \\

    void resolveCoarse(
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            double spacingBlocks,
            int groundHeight,
            boolean oceanWater,
            boolean lakeWater,
            RiverColumnStruct riverColumnStruct) {

        riverColumnStruct.reset(groundHeight);

        if (oceanWater || lakeWater)
            return;

        RiverQueryAsyncContainer scratch = riverQueryAsyncContainer.getInstance();
        RiverNetworkStruct riverNetworkStruct = riverNetworkBranch.getNetwork(worldHandle);
        int cellX = riverNetworkStruct.toCellX(worldX);
        int cellZ = riverNetworkStruct.toCellZ(worldZ);

        if (!riverNetworkStruct.isNear(riverNetworkStruct.toIndex(cellX, cellZ, scratch.foldGlobeFrameStruct)))
            return;

        int radius = WorldSetting.RIVER_NETWORK_NEAR_RADIUS_CELLS;
        double nearestEdge = Double.MAX_VALUE;
        int level = WorldSetting.RIVER_LEVEL_NONE;
        float depth = 0f;

        for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {

                int index = riverNetworkStruct.toIndex(cellX + offsetX, cellZ + offsetZ, scratch.foldGlobeFrameStruct);

                if (!riverNetworkStruct.isRiver(index))
                    continue;

                int strength = riverNetworkStruct.getStrength(index);
                float halfWidth = strength2HalfWidth[strength];

                if (halfWidth * EngineSetting.HALVES_PER_WHOLE_FLOAT * WorldSetting.RIVER_COARSE_WIDTH_GAIN
                        < spacingBlocks)
                    continue;

                int target = riverNetworkStruct.getDownstreamIndex(index, scratch.foldGlobeFrameStruct);
                double originX = riverNetworkStruct.getNodeX(index);
                double originZ = riverNetworkStruct.getNodeZ(index);

                scratch.frameTransformStruct.measure(
                        worldHandle, riverNetworkStruct.getNodeX(target), riverNetworkStruct.getNodeZ(target), originX,
                        originZ);

                double endX = scratch.frameTransformStruct.getDeltaX();
                double endZ = scratch.frameTransformStruct.getDeltaZ();

                scratch.frameTransformStruct.measure(worldHandle, worldX, worldZ, originX, originZ);

                double localX = scratch.frameTransformStruct.getDeltaX();
                double localZ = scratch.frameTransformStruct.getDeltaZ();
                double distance = RiverPathUtility.distanceToSegment(localX, localZ, 0.0, 0.0, endX, endZ);
                double edge = distance - Math.max(halfWidth, spacingBlocks * EngineSetting.HALF_DOUBLE);

                if (edge >= 0.0 || edge >= nearestEdge)
                    continue;

                double lengthSq = endX * endX + endZ * endZ;
                double t = Math.max(0.0, Math.min(1.0, (localX * endX + localZ * endZ) / lengthSq));
                int startLevel = riverNetworkStruct.getLevelBlocks(index);
                int endLevel = riverNetworkStruct.isRiver(target) ? riverNetworkStruct.getLevelBlocks(target)
                        : OceanSetting.OCEAN_TIDE_BAND_MAX_Y;

                nearestEdge = edge;
                level = (int) Math.round(startLevel + (endLevel - startLevel) * t);
                depth = strength2Depth[strength];
            }
        }

        if (level == WorldSetting.RIVER_LEVEL_NONE)
            return;

        int ground = Math.min(groundHeight, level - Math.max(1, Math.round(depth)));

        riverColumnStruct.setWaterLevel(level);
        riverColumnStruct.setGround(ground, WorldSetting.RIVER_COLUMN_ZONE_CHANNEL, null);
    }

    // Shape \\

    private int resolveBankBlocks(BiomeRiverStruct biomeRiverStruct) {
        return Math.max(WorldSetting.RIVER_MIN_BANK_BLOCKS, biomeRiverStruct.getFloodplainBlocks());
    }

    private int resolveDepthAt(double distance, float halfWidth, float depth) {

        double across = Math.min(1.0, distance / halfWidth);

        return Math.max(1, (int) Math.round(depth * (1.0 - across * across)));
    }

    private int resolveCarveTop(RiverQueryStruct riverQueryStruct, double distance) {

        BiomeRiverStruct biomeRiverStruct = riverQueryStruct.getBiome().getRiver();
        double wallStart = riverQueryStruct.getHalfWidthBlocks() + resolveBankBlocks(biomeRiverStruct);
        double outward = distance - wallStart;
        double valley = WorldSetting.RIVER_MAX_VALLEY_BLOCKS;

        if (outward > valley)
            return Integer.MAX_VALUE;

        if (outward <= 0.0)
            return riverQueryStruct.getLevelBlocks() + 1;

        double rimStart = valley - WorldSetting.RIVER_RIM_WIDTH_BLOCKS;
        double rise = outward * biomeRiverStruct.getWallSlope()
                + Math.max(0.0, outward - rimStart) * WorldSetting.RIVER_RIM_SLOPE;

        return riverQueryStruct.getLevelBlocks() + 1 + (int) Math.floor(rise);
    }
}

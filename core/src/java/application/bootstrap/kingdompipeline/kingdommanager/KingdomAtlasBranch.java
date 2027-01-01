package application.bootstrap.kingdompipeline.kingdommanager;

import java.util.Arrays;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.LandMeasure;
import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class KingdomAtlasBranch extends BranchPackage {

    /*
     * Any thread — reads off a globe's painted map, once, all that kingdoms are fought over. Every province is worth
     * what its heart's biome lets people live on, how level the ground about it is and how much of it is land, strayed
     * by the world's seed, so a good island is worth having and a bare rock is not. The same look measures what people
     * there could live by. A province of the sea is out of every seat's reach. The globe is laid with a coarse net, and
     * the province worth most in each of its cells is a seat a kingdom can rise from, so there is one wherever people
     * build and none on a dead world. The way from a seat to a province is measured straight across the ball in steps,
     * and the sea and rough ground along it cost a claim more than an open plain; a seat too far to matter is left out.
     * The atlas is kept until the map, a biome or the world changes. The first thread that needs one makes it while the
     * others wait.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;
    private PlaceManager placeManager;

    // Atlases
    private volatile KingdomAtlasStruct latestKingdomAtlasStruct;
    private ObjectArrayList<KingdomAtlasStruct> atlases;

    // Internal \\

    @Override
    protected void create() {
        this.atlases = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.placeManager = get(PlaceManager.class);
    }

    // Atlas \\

    KingdomAtlasStruct getAtlas(WorldHandle worldHandle) {

        KingdomAtlasStruct kingdomAtlasStruct = latestKingdomAtlasStruct;
        long revision = Coordinate2Long.pack(worldManager.getGenerationRevision(), biomeManager.getRevision());

        return isCurrent(kingdomAtlasStruct, worldHandle, revision)
                ? kingdomAtlasStruct
                : findAtlas(worldHandle, revision);
    }

    private KingdomAtlasStruct findAtlas(WorldHandle worldHandle, long revision) {
        synchronized (atlases) {

            KingdomAtlasStruct kingdomAtlasStruct = null;

            for (int i = atlases.size() - 1; i >= 0; i--)
                if (isCurrent(atlases.get(i), worldHandle, revision))
                    kingdomAtlasStruct = atlases.get(i);
                else if (atlases.get(i).getRevision() != revision)
                    atlases.remove(i);

            if (kingdomAtlasStruct == null) {

                kingdomAtlasStruct = build(worldHandle, revision);
                atlases.add(kingdomAtlasStruct);

                if (atlases.size() > KingdomSetting.KINGDOM_ATLAS_CAPACITY)
                    atlases.remove(0);
            }

            this.latestKingdomAtlasStruct = kingdomAtlasStruct;
            return kingdomAtlasStruct;
        }
    }

    private boolean isCurrent(KingdomAtlasStruct kingdomAtlasStruct, WorldHandle worldHandle, long revision) {
        return kingdomAtlasStruct != null && kingdomAtlasStruct.getWorldHandle() == worldHandle
                && kingdomAtlasStruct.getRevision() == revision;
    }

    // Provinces \\

    private KingdomAtlasStruct build(WorldHandle worldHandle, long revision) {

        int provincesPerFace = placeManager.countProvincesPerFace(worldHandle);
        int provincesPerRow = provincesPerFace * WorldSetting.GLOBE_FACE_COUNT;
        int provinceCount = provincesPerRow * provincesPerFace;
        Vector3Double[] hearts = new Vector3Double[provinceCount];
        float[] worths = new float[provinceCount];
        float[] measures = new float[provinceCount * LandMeasure.VALUES.length];
        boolean[] seas = new boolean[provinceCount];
        boolean[] builts = new boolean[provinceCount];
        int[] provinceSeats = new int[provinceCount];
        int[] wayStarts = new int[provinceCount + 1];
        IntArrayList seatProvinces = new IntArrayList();
        ShortArrayList waySeats = new ShortArrayList();
        FloatArrayList wayCosts = new FloatArrayList();

        weighProvinces(worldHandle, provincesPerRow, hearts, worths, measures, seas, builts);
        pickSeats(worldHandle, provincesPerFace, provincesPerRow, worths, builts, seatProvinces);
        Arrays.fill(provinceSeats, KingdomSetting.KINGDOM_SEAT_NONE);

        for (int seat = 0; seat < seatProvinces.size(); seat++)
            provinceSeats[seatProvinces.getInt(seat)] = seat;

        for (int province = 0; province < provinceCount; province++) {

            if (!seas[province])
                measureWays(worldHandle, hearts, province, seatProvinces, waySeats, wayCosts);

            wayStarts[province + 1] = waySeats.size();
        }

        return new KingdomAtlasStruct(
                worldHandle, revision, provincesPerFace, provincesPerRow, worths, measures,
                seatProvinces.toIntArray(), provinceSeats, wayStarts, waySeats.toShortArray(), wayCosts.toFloatArray());
    }

    // Worth \\

    private void weighProvinces(
            WorldHandle worldHandle,
            int provincesPerRow,
            Vector3Double[] hearts,
            float[] worths,
            float[] measures,
            boolean[] seas,
            boolean[] builts) {

        PlaceHeartStruct placeHeartStruct = new PlaceHeartStruct();
        GlobeTexelStruct globeTexelStruct = new GlobeTexelStruct();
        long seed = worldHandle.getSeed() ^ KingdomSetting.KINGDOM_WORTH_SALT;

        for (int province = 0; province < worths.length; province++) {

            int cellX = province % provincesPerRow;
            int cellZ = province / provincesPerRow;

            placeManager.locateProvinceHeart(worldHandle, Coordinate2Long.pack(cellX, cellZ), placeHeartStruct);
            hearts[province] = new Vector3Double(placeHeartStruct.getDirection());
            seas[province] = placeHeartStruct.getBiome().hasOceanWater();
            builts[province] = !placeHeartStruct.getBiome().getArchitectureNames().isEmpty();

            if (seas[province])
                continue;

            int first = province * LandMeasure.VALUES.length;
            float levelness = measureLevelness(worldHandle, placeHeartStruct, globeTexelStruct);
            float land = measureLand(worldHandle, placeHeartStruct, globeTexelStruct);

            worths[province] = placeHeartStruct.getBiome().getHabitability() * levelness
                    * Math.min(1f, land / KingdomSetting.KINGDOM_LAND_SHARE_FULL)
                    * Math.max(KingdomSetting.KINGDOM_WORTH_FLOOR,
                            BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, cellX, cellZ)));
            measures[first + LandMeasure.FERTILE.ordinal()] = placeHeartStruct.getBiome().getHabitability();
            measures[first + LandMeasure.ROUGH.ordinal()] = 1f - levelness;
            measures[first + LandMeasure.WOODED.ordinal()] = measureWoods(placeHeartStruct.getBiome());
            measures[first + LandMeasure.COASTAL.ordinal()] = 1f - land;
            measures[first + LandMeasure.COVETED.ordinal()] = worths[province];
        }
    }

    private float measureLevelness(
            WorldHandle worldHandle,
            PlaceHeartStruct placeHeartStruct,
            GlobeTexelStruct globeTexelStruct) {

        Pixmap heightLayer = worldHandle.getHeightLayer();
        int faceTexels = heightLayer.getHeight();
        int reach = KingdomSetting.KINGDOM_ROUGH_STEP_TEXELS;

        GlobeUtility.locateTexel(
                placeHeartStruct.getDirection().x, placeHeartStruct.getDirection().y,
                placeHeartStruct.getDirection().z, faceTexels, globeTexelStruct);

        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;

        for (int offsetZ = -reach; offsetZ <= reach; offsetZ += reach)
            for (int offsetX = -reach; offsetX <= reach; offsetX += reach) {

                int level = readLevel(heightLayer, faceTexels, globeTexelStruct, offsetX, offsetZ);

                lowest = Math.min(lowest, level);
                highest = Math.max(highest, level);
            }

        return KingdomSetting.KINGDOM_ROUGH_LEVELS / (KingdomSetting.KINGDOM_ROUGH_LEVELS + highest - lowest);
    }

    private float measureWoods(BiomeHandle biomeHandle) {

        ObjectArrayList<BiomeTreeStruct> trees = biomeHandle.getTrees();
        double density = 0.0;

        for (int i = 0; i < trees.size(); i++) {

            BiomeTreeStruct biomeTreeStruct = trees.get(i);
            double spots = biomeTreeStruct.getChance()
                    / ((double) biomeTreeStruct.getSpacingBlocks() * biomeTreeStruct.getSpacingBlocks());

            density += switch (biomeTreeStruct.getDistribution()) {
                case SCATTERED -> spots;
                case FIELD -> spots * biomeTreeStruct.getPatchCoverage();
                case CLUSTERED -> spots * (biomeTreeStruct.getMinClusterTrees() + biomeTreeStruct.getMaxClusterTrees())
                        * EngineSetting.HALF;
            };
        }

        return (float) Math.min(1.0, density / KingdomSetting.KINGDOM_WOODS_DENSITY_FULL);
    }

    private float measureLand(
            WorldHandle worldHandle,
            PlaceHeartStruct placeHeartStruct,
            GlobeTexelStruct globeTexelStruct) {

        Pixmap map = worldHandle.getWorld();
        int faceTexels = map.getHeight();
        double stepTexels = KingdomSetting.KINGDOM_LAND_STEP_BLOCKS * faceTexels
                / GlobeUtility.getFaceBlocks(worldHandle);
        int land = 0;
        int spots = 0;

        GlobeUtility.locateTexel(
                placeHeartStruct.getDirection().x, placeHeartStruct.getDirection().y,
                placeHeartStruct.getDirection().z, faceTexels, globeTexelStruct);

        for (int stepZ = -KingdomSetting.KINGDOM_LAND_STEPS; stepZ <= KingdomSetting.KINGDOM_LAND_STEPS; stepZ++)
            for (int stepX = -KingdomSetting.KINGDOM_LAND_STEPS; stepX <= KingdomSetting.KINGDOM_LAND_STEPS; stepX++) {

                spots++;

                if (!isSea(worldHandle, map, globeTexelStruct, stepX * stepTexels, stepZ * stepTexels))
                    land++;
            }

        return (float) land / spots;
    }

    private boolean isSea(
            WorldHandle worldHandle,
            Pixmap map,
            GlobeTexelStruct globeTexelStruct,
            double offsetX,
            double offsetZ) {

        int faceTexels = map.getHeight();

        return biomeManager.getPaintedBiome(
                worldHandle,
                globeTexelStruct.getFace() * faceTexels
                        + Math.clamp((int) (globeTexelStruct.getX() + offsetX), 0, faceTexels - 1),
                Math.clamp((int) (globeTexelStruct.getY() + offsetZ), 0, faceTexels - 1)).hasOceanWater();
    }

    private int readLevel(
            Pixmap heightLayer,
            int faceTexels,
            GlobeTexelStruct globeTexelStruct,
            int offsetX,
            int offsetZ) {
        return WorldElevationUtility.toLevel(heightLayer.getPixel(
                globeTexelStruct.getFace() * faceTexels
                        + Math.clamp((int) globeTexelStruct.getX() + offsetX, 0, faceTexels - 1),
                Math.clamp((int) globeTexelStruct.getY() + offsetZ, 0, faceTexels - 1)));
    }

    // Seats \\

    private void pickSeats(
            WorldHandle worldHandle,
            int provincesPerFace,
            int provincesPerRow,
            float[] worths,
            boolean[] builts,
            IntArrayList seatProvinces) {

        int cellsPerFace = Math.clamp(
                Math.round(GlobeUtility.getFaceBlocks(worldHandle) / KingdomSetting.KINGDOM_SEAT_CELL_BLOCKS),
                1, provincesPerFace);

        for (int face = 0; face < WorldSetting.GLOBE_FACE_COUNT; face++)
            for (int cellZ = 0; cellZ < cellsPerFace; cellZ++)
                for (int cellX = 0; cellX < cellsPerFace; cellX++) {

                    int province = pickSeat(
                            face * provincesPerFace, cellX, cellZ, cellsPerFace, provincesPerFace, provincesPerRow,
                            worths, builts);

                    if (province != EngineSetting.INDEX_NOT_FOUND)
                        seatProvinces.add(province);
                }
    }

    private int pickSeat(
            int originX,
            int cellX,
            int cellZ,
            int cellsPerFace,
            int provincesPerFace,
            int provincesPerRow,
            float[] worths,
            boolean[] builts) {

        int best = EngineSetting.INDEX_NOT_FOUND;
        float bestWorth = 0f;

        for (int z = cellZ * provincesPerFace / cellsPerFace; z < (cellZ + 1) * provincesPerFace / cellsPerFace; z++)
            for (int x = cellX * provincesPerFace / cellsPerFace; x < (cellX + 1) * provincesPerFace / cellsPerFace;
                    x++) {

                int province = z * provincesPerRow + originX + x;

                if (!builts[province] || worths[province] <= bestWorth)
                    continue;

                best = province;
                bestWorth = worths[province];
            }

        return best;
    }

    // Ways \\

    private void measureWays(
            WorldHandle worldHandle,
            Vector3Double[] hearts,
            int province,
            IntArrayList seatProvinces,
            ShortArrayList waySeats,
            FloatArrayList wayCosts) {

        double radiusBlocks = GlobeUtility.getRadiusBlocks(worldHandle);

        for (int seat = 0; seat < seatProvinces.size(); seat++) {

            Vector3Double seatHeart = hearts[seatProvinces.getInt(seat)];
            double blocks = hearts[province].distance(seatHeart) * radiusBlocks;

            if (blocks > KingdomSetting.KINGDOM_WAY_REACH_BLOCKS)
                continue;

            float cost = measureWay(worldHandle, hearts[province], seatHeart, blocks);

            if (cost > KingdomSetting.KINGDOM_WAY_COST_MAX)
                continue;

            waySeats.add((short) seat);
            wayCosts.add(cost);
        }
    }

    private float measureWay(WorldHandle worldHandle, Vector3Double from, Vector3Double to, double blocks) {

        Pixmap heightLayer = worldHandle.getHeightLayer();
        Pixmap map = worldHandle.getWorld();
        GlobeTexelStruct globeTexelStruct = new GlobeTexelStruct();
        int steps = (int) (blocks / KingdomSetting.KINGDOM_WAY_STEP_BLOCKS) + 1;
        int seaSteps = 0;
        int roughLevels = 0;
        int lastLevel = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i <= steps; i++) {

            double share = (double) i / steps;
            double x = from.x + (to.x - from.x) * share;
            double y = from.y + (to.y - from.y) * share;
            double z = from.z + (to.z - from.z) * share;

            GlobeUtility.locateTexel(x, y, z, map.getHeight(), globeTexelStruct);

            if (isSea(worldHandle, map, globeTexelStruct, 0.0, 0.0)) {
                seaSteps++;
                continue;
            }

            GlobeUtility.locateTexel(x, y, z, heightLayer.getHeight(), globeTexelStruct);

            int level = readLevel(heightLayer, heightLayer.getHeight(), globeTexelStruct, 0, 0);

            if (lastLevel != EngineSetting.INDEX_NOT_FOUND)
                roughLevels += Math.abs(level - lastLevel);

            lastLevel = level;
        }

        return (float) ((blocks * (1.0 + KingdomSetting.KINGDOM_WAY_SEA_COST * seaSteps / (steps + 1))
                + roughLevels * KingdomSetting.KINGDOM_WAY_ROUGH_BLOCKS) / KingdomSetting.KINGDOM_WAY_UNIT_BLOCKS);
    }
}

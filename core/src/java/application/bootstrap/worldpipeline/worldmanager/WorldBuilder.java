package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.universepipeline.planet.MeteorShowerStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.universepipeline.util.PlanetArpgUtility;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.util.WorldMapPageUtility;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.world.WorldData;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldMapStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldShape;
import engine.assets.image.Pixmap;
import engine.assets.image.PngHeaderStruct;
import engine.assets.image.PngUtility;
import engine.assets.image.TilePixmap;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldBuilder extends BuilderPackage {

    /*
     * Parses a planet's ARPG file into a WorldHandle. All fields are resolved
     * before WorldData construction — the handle is never mutated after
     * constructor() is called. The images it is painted on lie in the folder
     * of the planet's own name, numbered: six square cube faces for a globe,
     * one image for any other shape, and a height image beside each or none at
     * all, which leaves the ground neutral. Only their size is read here, and
     * the overview; the images themselves are read once the planet is visited.
     * The planet's size in metres is laid over however many pixels they hold,
     * so their resolution says only how finely the planet is painted. A moon
     * with a ground of its own names the planet it circles in place of an
     * orbit: that planet is loaded first and its moon of the same name says
     * how the two move and how large the moon is. The file is also the durable
     * home for the planet's generation seed: once assigned, it is written back
     * to disk immediately so every future load reproduces the same terrain.
     * The universe's world seed is mixed into it, so another universe has
     * other ground under the same painted maps. The bloodlines of the planet's
     * people are drawn from the engine's own seed and the planet's name alone,
     * so they run the same in every universe, and their natures and doings
     * from the universe's personality seed. A virtual world is built over an
     * image held in memory instead, for the editor's previews: it has no
     * files, a neutral height layer, every default, a seed taken from its name
     * so it generates the same each time, nothing placed or grown on it, no
     * air, moon or ring, time held at noon so it is always seen in daylight,
     * and biome borders running straight along its pixel edges, so the areas
     * painted on it keep their shape; it is always a torus.
     */

    // Internal
    private WorldManager worldManager;
    private ParticleManager particleManager;
    private UniverseManager universeManager;

    // Internal \\

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.particleManager = get(ParticleManager.class);
        this.universeManager = get(UniverseManager.class);
    }

    // Build \\

    WorldHandle build(File file, String worldName) {

        int worldID = worldManager.registerWorldName(worldName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        WorldShape worldShape =
                ArpgUtility.getEnum(arpg, WorldSetting.WORLD_KEY_SHAPE, WorldShape.class, WorldShape.GLOBE);
        WorldMapStruct worldMapStruct = buildMap(file, worldShape);
        Pixmap pixmap = worldMapStruct.getWorld();
        double blocksPerPixel = resolveBlocksPerPixel(arpg, file, pixmap);
        Vector3 gravityDirection = new Vector3(
                WorldSetting.DEFAULT_GRAVITY_X,
                WorldSetting.DEFAULT_GRAVITY_Y,
                WorldSetting.DEFAULT_GRAVITY_Z);

        if (arpg.has(WorldSetting.WORLD_KEY_GRAVITY_DIRECTION)) {
            ArpgArrayStruct gravityArpg = ArpgUtility.validateArray(
                    arpg, WorldSetting.WORLD_KEY_GRAVITY_DIRECTION, EngineSetting.AXIS_COUNT);

            gravityDirection.set(
                    gravityArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                    gravityArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                    gravityArpg.get(EngineSetting.AXIS_Z).getAsFloat());
        }

        float gravityMultiplier = ArpgUtility.getFloat(
                arpg, WorldSetting.WORLD_KEY_GRAVITY_MULTIPLIER, WorldSetting.DEFAULT_GRAVITY_MULTIPLIER);
        float rotationSpeed = ArpgUtility.getFloat(
                arpg, WorldSetting.WORLD_KEY_ROTATION, WorldSetting.DEFAULT_WORLD_ROTATION_SPEED);
        float axialTilt = ArpgUtility.getFloat(
                arpg, WorldSetting.WORLD_KEY_AXIAL_TILT, WorldSetting.DEFAULT_AXIAL_TILT_DEGREES);
        float planetaryOffset = PeriodUtility.wrapFraction(ArpgUtility.getFloat(
                arpg, WorldSetting.WORLD_KEY_PLANETARY_OFFSET, WorldSetting.DEFAULT_PLANETARY_OFFSET));

        ObjectArrayList<WorldPlacementStruct> placements = WorldPlacementArpgUtility.parsePlacements(
                arpg, worldName);
        boolean naturalSettlements = ArpgUtility.getBoolean(
                arpg, WorldSetting.WORLD_KEY_NATURAL_SETTLEMENTS, WorldSetting.DEFAULT_NATURAL_SETTLEMENTS);
        boolean tickTime =
                ArpgUtility.getBoolean(arpg, WorldSetting.WORLD_KEY_TICK_TIME, WorldSetting.DEFAULT_TICK_TIME);
        String awayLifeName =
                ArpgUtility.getString(arpg, WorldSetting.WORLD_KEY_AWAY_LIFE, WorldSetting.DEFAULT_AWAY_LIFE_NAME);
        String snowName = ArpgUtility.getString(arpg, WorldSetting.WORLD_KEY_SNOW, WeatherSetting.SNOW_NONE);

        long seed = resolveWorldSeed(arpg, file) ^ RandomUtility.mix64(universeManager.getWorldSeed());

        Vector3 cubeRotation = resolveCubeRotation(arpg, worldName);

        WorldHandle parentWorldHandle = resolveParent(arpg);
        int parentMoonIndex = PlanetArpgUtility.resolveParentMoon(
                parentWorldHandle, worldName, pixmap.getHeight() * blocksPerPixel);

        WorldData worldData = new WorldData(
                worldName,
                worldID,
                file,
                worldMapStruct,
                calculateWorldScale(pixmap, blocksPerPixel),
                blocksPerPixel,
                worldShape,
                cubeRotation,
                resolveGlobeFromCube(cubeRotation),
                gravityMultiplier,
                gravityDirection,
                tickTime,
                awayLifeName,
                snowName,
                rotationSpeed,
                axialTilt,
                planetaryOffset,
                parentWorldHandle,
                parentMoonIndex,
                parentWorldHandle == null ? PlanetArpgUtility.parseOrbit(arpg, worldName)
                        : parentWorldHandle.getOrbit(),
                parentWorldHandle == null ? PlanetArpgUtility.parseMoons(arpg, worldName)
                        : PlanetArpgUtility.createParentMoons(parentWorldHandle, parentMoonIndex),
                PlanetArpgUtility.parseRings(arpg, worldName),
                PlanetArpgUtility.parseMeteorShowers(arpg, worldName),
                PlanetArpgUtility.parseAtmosphere(arpg, worldName, gravityMultiplier, particleManager),
                PlanetArpgUtility.parseSeasons(arpg, worldName),
                seed,
                resolveBloodlineSeed(worldName),
                RandomUtility.mix64(universeManager.getPersonalitySeed()),
                placements,
                naturalSettlements,
                true);

        WorldHandle worldHandle = create(WorldHandle.class);

        worldHandle.constructor(worldData);

        return worldHandle;
    }

    WorldHandle buildVirtual(String worldName, Pixmap pixmap) {

        WorldData worldData = new WorldData(
                worldName,
                worldManager.registerWorldName(worldName),
                null,
                new WorldMapStruct(
                        pixmap, WorldElevationUtility.createNeutralLayer(pixmap.getWidth(), pixmap.getHeight())),
                calculateWorldScale(pixmap, WorldSetting.VIRTUAL_WORLD_BLOCKS_PER_PIXEL),
                WorldSetting.VIRTUAL_WORLD_BLOCKS_PER_PIXEL,
                WorldShape.TORUS,
                new Vector3(),
                resolveGlobeFromCube(new Vector3()),
                WorldSetting.DEFAULT_GRAVITY_MULTIPLIER,
                new Vector3(
                        WorldSetting.DEFAULT_GRAVITY_X,
                        WorldSetting.DEFAULT_GRAVITY_Y,
                        WorldSetting.DEFAULT_GRAVITY_Z),
                false,
                WorldSetting.DEFAULT_AWAY_LIFE_NAME,
                WeatherSetting.SNOW_NONE,
                WorldSetting.DEFAULT_WORLD_ROTATION_SPEED,
                WorldSetting.DEFAULT_AXIAL_TILT_DEGREES,
                WorldSetting.DEFAULT_PLANETARY_OFFSET,
                null,
                UniverseSetting.MOON_NONE,
                new PlanetOrbitStruct(
                        1f,
                        UniverseSetting.DEFAULT_ORBIT_ECCENTRICITY,
                        UniverseSetting.DEFAULT_ORBIT_PERIHELION,
                        UniverseSetting.DEFAULT_ORBIT_EQUINOX,
                        UniverseSetting.DEFAULT_ORBIT_LONGITUDE),
                new PlanetMoonStruct[0],
                new PlanetRingStruct[0],
                new MeteorShowerStruct[0],
                PlanetArpgUtility.createVacuum(),
                new ObjectArrayList<>(),
                RegistryUtility.toNameSeed(worldName),
                resolveBloodlineSeed(worldName),
                RandomUtility.mix64(universeManager.getPersonalitySeed()),
                new ObjectArrayList<>(),
                false,
                false);

        WorldHandle worldHandle = create(WorldHandle.class);

        worldHandle.constructor(worldData);

        return worldHandle;
    }

    // Parent \\

    private WorldHandle resolveParent(ArpgObjectStruct arpg) {
        return arpg.has(UniverseSetting.PLANET_KEY_CIRCLES)
                ? worldManager.getWorldHandleFromWorldName(
                ArpgUtility.validateString(arpg, UniverseSetting.PLANET_KEY_CIRCLES))
                : null;
    }

    // Shape \\

    private Vector3 resolveCubeRotation(ArpgObjectStruct arpg, String worldName) {

        Vector3 cubeRotation = new Vector3();

        if (!arpg.has(WorldSetting.WORLD_KEY_CUBE_ROTATION))
            return cubeRotation;

        ArpgArrayStruct degreesArpg = ArpgUtility.validateArray(
                arpg, WorldSetting.WORLD_KEY_CUBE_ROTATION, EngineSetting.AXIS_COUNT);

        cubeRotation.set(
                degreesArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                degreesArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                degreesArpg.get(EngineSetting.AXIS_Z).getAsFloat());

        float limit = WorldSetting.GLOBE_CUBE_ROTATION_MAX_DEGREES;

        if (Math.abs(cubeRotation.x) > limit || Math.abs(cubeRotation.y) > limit || Math.abs(cubeRotation.z) > limit)
            throwException("World \"" + worldName + "\" has a cube_rotation beyond " + limit
                    + " degrees about an axis — each of its three angles lies within -" + limit + " and " + limit
                    + ".");

        return cubeRotation;
    }

    private Matrix3Double resolveGlobeFromCube(Vector3 cubeRotation) {

        Matrix3Double globeFromCube = new Matrix3Double();

        GlobeUtility.resolveGlobeFromCube(cubeRotation, globeFromCube);

        return globeFromCube;
    }

    // Map \\

    private WorldMapStruct buildMap(File file, WorldShape worldShape) {

        File folder = resolveFolder(file);
        int faceCount = worldShape == WorldShape.GLOBE ? WorldSetting.GLOBE_FACE_COUNT : 1;
        File[] mapFiles = resolveFaceFiles(folder, WorldSetting.WORLD_MAP_FILE_PREFIX, faceCount);
        File[] heightFiles = resolveFaceFiles(folder, WorldSetting.WORLD_HEIGHT_FILE_PREFIX, faceCount);
        Vector2Int size = readSize(mapFiles[0]);

        if (faceCount > 1 && size.x != size.y)
            throwException("Planet image \"" + mapFiles[0].getPath() + "\" is " + size.x + "x" + size.y
                    + " — a globe's faces are square.");

        validateSizes(mapFiles, size);

        if (heightFiles[0].exists())
            validateSizes(heightFiles, size);

        return new WorldMapStruct(
                mapFiles,
                heightFiles,
                resolveImageFile(folder, WorldSetting.WORLD_OVERVIEW_FILE_NAME),
                new TilePixmap(size.x * faceCount, size.y, 0),
                WorldElevationUtility.createNeutralLayer(size.x * faceCount, size.y),
                resolveOverview(folder, faceCount, size));
    }

    File resolveFolder(File file) {
        return new File(file.getParentFile(), FileUtility.getFileName(file));
    }

    File[] resolveFaceFiles(File folder, String prefix, int faceCount) {

        File[] files = new File[faceCount];

        for (int face = 0; face < faceCount; face++)
            files[face] = resolveImageFile(folder, prefix + (face + 1));

        return files;
    }

    private File resolveImageFile(File folder, String name) {
        return new File(folder, name + EngineSetting.EXTENSION_SEPARATOR + ImageSetting.IMAGE_FORMAT);
    }

    private void validateSizes(File[] files, Vector2Int size) {
        for (File file : files) {

            Vector2Int fileSize = readSize(file);

            if (fileSize.x != size.x || fileSize.y != size.y)
                throwException("Planet image \"" + file.getPath() + "\" is " + fileSize.x + "x" + fileSize.y
                        + " but its first map image is " + size.x + "x" + size.y
                        + " — every image of a planet, its heights included, is the same size.");
        }
    }

    private Vector2Int readSize(File file) {
        try {

            PngHeaderStruct pngHeaderStruct = PngUtility.readHeader(file);

            return new Vector2Int(pngHeaderStruct.getWidth(), pngHeaderStruct.getHeight());
        } catch (IOException e) {
            return throwException("Planet image \"" + file.getPath() + "\" could not be read — " + e.getMessage(), e);
        }
    }

    private Pixmap resolveOverview(File folder, int faceCount, Vector2Int size) {

        File file = resolveImageFile(folder, WorldSetting.WORLD_OVERVIEW_FILE_NAME);
        int side = WorldMapPageUtility.getLevelTexels(size.y, WorldMapPageUtility.getTopLevel(size.y));

        if (file.exists()) {

            Pixmap overview = new Pixmap(file);

            if (overview.getWidth() == side * faceCount && overview.getHeight() == side)
                return overview;
        }

        return new Pixmap(side * faceCount, side, Pixmap.Format.RGBA8888);
    }

    // Seed \\

    private long resolveWorldSeed(ArpgObjectStruct arpg, File file) {

        if (arpg.has(WorldSetting.WORLD_KEY_SEED))
            return arpg.get(WorldSetting.WORLD_KEY_SEED).getAsLong();

        long seed = ThreadLocalRandom.current().nextLong();

        arpg.addProperty(WorldSetting.WORLD_KEY_SEED, seed);
        ArpgUtility.writeObject(file, arpg);

        return seed;
    }

    private static long resolveBloodlineSeed(String worldName) {
        return RandomUtility.mix64(EntitySetting.NPC_BLOODLINE_SEED ^ RegistryUtility.toNameSeed(worldName));
    }

    // Scale \\

    private double resolveBlocksPerPixel(ArpgObjectStruct arpg, File file, Pixmap pixmap) {

        int sizeBlocks = ArpgUtility.validateInt(arpg, WorldSetting.WORLD_KEY_SIZE);
        double blocksPerPixel = (double) sizeBlocks / pixmap.getHeight();
        double widthBlocks = pixmap.getWidth() * blocksPerPixel;

        if (sizeBlocks <= 0
                || sizeBlocks % WorldSetting.WORLD_PERIOD_BLOCKS != 0
                || widthBlocks % WorldSetting.WORLD_PERIOD_BLOCKS != 0.0)
            throwException("Planet image \"" + file.getPath() + "\" is laid over " + widthBlocks + " by "
                    + sizeBlocks + " metres — its size down the image, and what that makes its width, must both be "
                    + "whole multiples of " + WorldSetting.WORLD_PERIOD_BLOCKS + " metres.");

        return blocksPerPixel;
    }

    private Vector2Int calculateWorldScale(Pixmap pixmap, double blocksPerPixel) {
        return new Vector2Int(
                (int) Math.round(pixmap.getWidth() * blocksPerPixel),
                (int) Math.round(pixmap.getHeight() * blocksPerPixel));
    }
}

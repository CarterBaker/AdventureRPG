package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;
import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldElevationUtility;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.world.WorldData;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldShape;
import engine.assets.image.Pixmap;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldBuilder extends BuilderPackage {

    /*
     * Parses a world PNG map and optional companion ARPG file into a WorldHandle. All fields are resolved before
     * WorldData construction — the handle is never mutated after constructor() is called. Bootstrap-only. The companion
     * file is also the durable home for the world's generation seed: once assigned, it is written back to disk
     * immediately so every future load reproduces the same terrain. Its hand-picked settlement and construct
     * placements, whether settlements also grow on their own, and whether its time ticks, are read from it too. The
     * height layer beside the world image is read with it and must match its size; a world without one gets a neutral
     * layer, written to disk only once the editor saves what is painted on it. A virtual world is built over an image
     * held in memory instead, for the editor's previews: it has no files, a neutral height layer, every default, a seed
     * taken from its name so it generates the same each time, nothing placed or grown on it, time held at noon so it is
     * always seen in daylight, and biome borders running straight along its pixel edges, so the areas painted on it
     * keep their shape. The shape says whether the world wraps as a torus or is a globe, whose image must hold its six
     * cube faces side by side, and a globe's cube rotation turns its block grid's cube inside the globe; a virtual
     * world is always a torus.
     */

    // Internal
    private WorldManager worldManager;

    // Internal \\

    @Override
    protected void get() {
        this.worldManager = get(WorldManager.class);
    }

    // Build \\

    WorldHandle build(File file, File root, String worldName) {

        int worldID = worldManager.registerWorldName(worldName);
        Pixmap pixmap = new Pixmap(file);
        Vector2Int worldScale = calculateWorldScale(pixmap);
        File heightFile = WorldElevationUtility.resolveHeightLayerFile(file);
        Pixmap heightLayer = resolveHeightLayer(heightFile, pixmap);

        float gravityMultiplier = WorldSetting.DEFAULT_GRAVITY_MULTIPLIER;
        Vector3 gravityDirection = new Vector3(
                WorldSetting.DEFAULT_GRAVITY_X,
                WorldSetting.DEFAULT_GRAVITY_Y,
                WorldSetting.DEFAULT_GRAVITY_Z);
        String calendarName = WorldSetting.DEFAULT_CALENDAR_NAME;
        float rotationSpeed = WorldSetting.DEFAULT_WORLD_ROTATION_SPEED;
        float axialTilt = WorldSetting.DEFAULT_AXIAL_TILT_DEGREES;
        float planetaryOffset = WorldSetting.DEFAULT_PLANETARY_OFFSET;
        float atmosphereScaleHeight = WorldSetting.DEFAULT_ATMOSPHERE_SCALE_HEIGHT_BLOCKS;

        File arpgFile = ArpgUtility.resolveCompanionFile(file);
        boolean arpgExisted = arpgFile.exists();
        ArpgObjectStruct arpg = arpgExisted ? ArpgUtility.loadObject(arpgFile) : new ArpgObjectStruct();

        if (arpgExisted) {

            gravityMultiplier =
                    ArpgUtility.getFloat(arpg, WorldSetting.WORLD_KEY_GRAVITY_MULTIPLIER, gravityMultiplier);

            if (arpg.has(WorldSetting.WORLD_KEY_GRAVITY_DIRECTION)) {
                ArpgArrayStruct gravityArpg = ArpgUtility.validateArray(
                        arpg, WorldSetting.WORLD_KEY_GRAVITY_DIRECTION, EngineSetting.AXIS_COUNT);

                gravityDirection.set(
                        gravityArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                        gravityArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                        gravityArpg.get(EngineSetting.AXIS_Z).getAsFloat());
            }

            calendarName = ArpgUtility.getString(arpg, WorldSetting.WORLD_KEY_CALENDAR, calendarName);
            rotationSpeed = ArpgUtility.getFloat(arpg, WorldSetting.WORLD_KEY_ROTATION, rotationSpeed);
            axialTilt = ArpgUtility.getFloat(arpg, WorldSetting.WORLD_KEY_AXIAL_TILT, axialTilt);
            planetaryOffset = wrapUnitFraction(
                    ArpgUtility.getFloat(arpg, WorldSetting.WORLD_KEY_PLANETARY_OFFSET, planetaryOffset));
            atmosphereScaleHeight = ArpgUtility.getFloat(
                    arpg, WorldSetting.WORLD_KEY_ATMOSPHERE_SCALE_HEIGHT, atmosphereScaleHeight);
        }

        if (atmosphereScaleHeight <= 0f)
            throwException("World \"" + worldName + "\" atmosphere_scale_height " + atmosphereScaleHeight
                    + " is out of range — must be greater than 0.0");

        ObjectArrayList<WorldPlacementStruct> placements = WorldPlacementArpgUtility.parsePlacements(
                arpg, worldName);
        boolean naturalSettlements = ArpgUtility.getBoolean(
                arpg, WorldSetting.WORLD_KEY_NATURAL_SETTLEMENTS, WorldSetting.DEFAULT_NATURAL_SETTLEMENTS);
        boolean tickTime =
                ArpgUtility.getBoolean(arpg, WorldSetting.WORLD_KEY_TICK_TIME, WorldSetting.DEFAULT_TICK_TIME);
        String awayLifeName =
                ArpgUtility.getString(arpg, WorldSetting.WORLD_KEY_AWAY_LIFE, WorldSetting.DEFAULT_AWAY_LIFE_NAME);

        long seed = resolveWorldSeed(arpg, arpgFile);

        WorldShape worldShape =
                ArpgUtility.getEnum(arpg, WorldSetting.WORLD_KEY_SHAPE, WorldShape.class, WorldShape.TORUS);
        Vector3 cubeRotation = resolveCubeRotation(arpg, worldName);

        if (worldShape == WorldShape.GLOBE)
            validateGlobeImage(file, pixmap);

        WorldData worldData = new WorldData(
                worldName,
                worldID,
                file,
                pixmap,
                worldScale,
                worldShape,
                cubeRotation,
                resolveGlobeFromCube(cubeRotation),
                heightFile,
                heightLayer,
                gravityMultiplier,
                gravityDirection,
                calendarName,
                tickTime,
                awayLifeName,
                rotationSpeed,
                axialTilt,
                planetaryOffset,
                atmosphereScaleHeight,
                seed,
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
                pixmap,
                calculateWorldScale(pixmap),
                WorldShape.TORUS,
                new Vector3(),
                resolveGlobeFromCube(new Vector3()),
                null,
                WorldElevationUtility.createNeutralLayer(pixmap.getWidth(), pixmap.getHeight()),
                WorldSetting.DEFAULT_GRAVITY_MULTIPLIER,
                new Vector3(
                        WorldSetting.DEFAULT_GRAVITY_X,
                        WorldSetting.DEFAULT_GRAVITY_Y,
                        WorldSetting.DEFAULT_GRAVITY_Z),
                WorldSetting.DEFAULT_CALENDAR_NAME,
                false,
                WorldSetting.DEFAULT_AWAY_LIFE_NAME,
                WorldSetting.DEFAULT_WORLD_ROTATION_SPEED,
                WorldSetting.DEFAULT_AXIAL_TILT_DEGREES,
                WorldSetting.DEFAULT_PLANETARY_OFFSET,
                WorldSetting.DEFAULT_ATMOSPHERE_SCALE_HEIGHT_BLOCKS,
                RegistryUtility.toNameSeed(worldName),
                new ObjectArrayList<>(),
                false,
                false);

        WorldHandle worldHandle = create(WorldHandle.class);

        worldHandle.constructor(worldData);

        return worldHandle;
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

    private void validateGlobeImage(File file, Pixmap pixmap) {
        if (pixmap.getWidth() != pixmap.getHeight() * WorldSetting.GLOBE_FACE_COUNT)
            throwException("Globe world image \"" + file.getPath() + "\" is " + pixmap.getWidth() + "x"
                    + pixmap.getHeight() + " — a globe's image holds its " + WorldSetting.GLOBE_FACE_COUNT
                    + " square cube faces side by side, so it is " + WorldSetting.GLOBE_FACE_COUNT
                    + " times as wide as it is tall.");
    }

    // Height \\

    private Pixmap resolveHeightLayer(File heightFile, Pixmap world) {

        if (!heightFile.exists())
            return WorldElevationUtility.createNeutralLayer(world.getWidth(), world.getHeight());

        Pixmap heightLayer = new Pixmap(heightFile);

        if (heightLayer.getWidth() != world.getWidth() || heightLayer.getHeight() != world.getHeight())
            throwException("Height layer \"" + heightFile.getPath() + "\" is " + heightLayer.getWidth() + "x"
                    + heightLayer.getHeight() + " but its world image is " + world.getWidth() + "x"
                    + world.getHeight() + " — a height layer holds one level per world pixel and must match "
                    + "its world image's size exactly.");

        return heightLayer;
    }

    // Seed \\

    private long resolveWorldSeed(ArpgObjectStruct arpg, File arpgFile) {

        if (arpg.has(WorldSetting.WORLD_KEY_SEED))
            return arpg.get(WorldSetting.WORLD_KEY_SEED).getAsLong();

        long seed = ThreadLocalRandom.current().nextLong();

        arpg.addProperty(WorldSetting.WORLD_KEY_SEED, seed);
        ArpgUtility.writeObject(arpgFile, arpg);

        return seed;
    }

    // Utility \\

    private Vector2Int calculateWorldScale(Pixmap pixmap) {

        int worldWidth = pixmap.getWidth() * EngineSetting.CHUNKS_PER_PIXEL * EngineSetting.CHUNK_SIZE;
        int worldHeight = pixmap.getHeight() * EngineSetting.CHUNKS_PER_PIXEL * EngineSetting.CHUNK_SIZE;

        return new Vector2Int(worldWidth, worldHeight);
    }

    private float wrapUnitFraction(float value) {

        float wrapped = value % 1.0f;

        if (wrapped < 0f)
            wrapped += 1.0f;

        return wrapped;
    }
}
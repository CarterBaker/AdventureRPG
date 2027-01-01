package application.bootstrap.worldpipeline.world;

import java.io.File;

import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import application.bootstrap.universepipeline.planet.MeteorShowerStruct;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import engine.assets.image.Pixmap;
import engine.root.DataPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldData extends DataPackage {

    /*
     * Immutable definition of a planet's world loaded from a PNG map and its
     * companion ARPG. Holds identity, pixel map, scale, gravity, rotation,
     * tilt, the planetary offset used to phase the day/night gradient across
     * the world's Y axis, the seed its ground is generated from, and the two
     * its people are drawn from, one for their bloodlines and one for their
     * natures and doings. The blocks a map pixel spans follow from the
     * planet's own size and the map's, so any planet can be painted at any
     * resolution. tickTime says whether its days pass at all; a world without
     * it stands at noon. The orbit says how it circles its star, or, for a
     * moon with a ground of its own, how the planet it circles does, the
     * parent and the moon of the parent's it is saying which; the moons and
     * rings are what circles it, or for a moon the parent alone, as it stands
     * in the moon's sky, the atmosphere what its air is mixed from and how it
     * presses, and the seasons when each of its climates comes in the
     * calendar's year. The world file is the image the pixel map was read
     * from, for tools that edit and save it, and the height layer the grey
     * image beside it that raises and lowers the ground the biomes shape, read
     * from its own file or neutral everywhere until one is painted. The
     * placements are the settlements and constructs picked by hand for this
     * world as it was loaded, and naturalSettlements whether settlements also
     * grow on their own wherever its biomes allow. warpedBorders lets the
     * borders between its biomes wander off the map's pixel edges, as a real
     * world's do; a world without it keeps every border straight along those
     * edges. The shape says how its ground joins up, as a wrapping torus or a
     * globe; a globe's cube rotation, in degrees about X, Y and Z, turns its
     * block grid's cube inside the globe its images paint, held also as the
     * matrix taking a direction on the cube into the globe's own frame.
     * awayLifeName names the away life a player who stays away from the game
     * lives wherever a biome names none of its own.
     */

    // Identity
    private final String worldName;
    private final int worldID;
    private final File worldFile;
    private final WorldMapStruct worldMapStruct;
    private final Vector2Int worldScale;
    private final double blocksPerPixel;

    // Shape
    private final WorldShape worldShape;
    private final Vector3 cubeRotation;
    private final Matrix3Double globeFromCube;

    // Gravity
    private final float gravityMultiplier;
    private final Vector3 gravityDirection;

    // Time
    private final boolean tickTime;

    // Away Life
    private final String awayLifeName;

    // Snow
    private final String snowName;

    // Rotation
    private final float rotationSpeed;

    // Tilt
    private final float axialTilt;

    // Planetary Offset
    private final float planetaryOffset;

    // Orbit
    private final WorldHandle parentWorldHandle;
    private final int parentMoonIndex;
    private final PlanetOrbitStruct planetOrbitStruct;
    private final PlanetMoonStruct[] planetMoonStructs;
    private final PlanetRingStruct[] planetRingStructs;
    private final MeteorShowerStruct[] meteorShowerStructs;

    // Atmosphere
    private final PlanetAtmosphereStruct planetAtmosphereStruct;
    private final ObjectArrayList<SeasonRangeStruct> seasons;

    // Generation
    private final long seed;
    private final long bloodlineSeed;
    private final long personalitySeed;

    // Placement
    private final ObjectArrayList<WorldPlacementStruct> placements;
    private final boolean naturalSettlements;

    // Biomes
    private final boolean warpedBorders;

    // Constructor \\

    public WorldData(
            String worldName,
            int worldID,
            File worldFile,
            WorldMapStruct worldMapStruct,
            Vector2Int worldScale,
            double blocksPerPixel,
            WorldShape worldShape,
            Vector3 cubeRotation,
            Matrix3Double globeFromCube,
            float gravityMultiplier,
            Vector3 gravityDirection,
            boolean tickTime,
            String awayLifeName,
            String snowName,
            float rotationSpeed,
            float axialTilt,
            float planetaryOffset,
            WorldHandle parentWorldHandle,
            int parentMoonIndex,
            PlanetOrbitStruct planetOrbitStruct,
            PlanetMoonStruct[] planetMoonStructs,
            PlanetRingStruct[] planetRingStructs,
            MeteorShowerStruct[] meteorShowerStructs,
            PlanetAtmosphereStruct planetAtmosphereStruct,
            ObjectArrayList<SeasonRangeStruct> seasons,
            long seed,
            long bloodlineSeed,
            long personalitySeed,
            ObjectArrayList<WorldPlacementStruct> placements,
            boolean naturalSettlements,
            boolean warpedBorders) {

        // Identity
        this.worldName = worldName;
        this.worldID = worldID;
        this.worldFile = worldFile;
        this.worldMapStruct = worldMapStruct;
        this.worldScale = worldScale;
        this.blocksPerPixel = blocksPerPixel;

        // Shape
        this.worldShape = worldShape;
        this.cubeRotation = cubeRotation;
        this.globeFromCube = globeFromCube;

        // Gravity
        this.gravityMultiplier = gravityMultiplier;
        this.gravityDirection = gravityDirection;

        // Time
        this.tickTime = tickTime;

        // Away Life
        this.awayLifeName = awayLifeName;

        // Snow
        this.snowName = snowName;

        // Rotation
        this.rotationSpeed = rotationSpeed;

        // Tilt
        this.axialTilt = axialTilt;

        // Planetary Offset
        this.planetaryOffset = planetaryOffset;

        // Orbit
        this.parentWorldHandle = parentWorldHandle;
        this.parentMoonIndex = parentMoonIndex;
        this.planetOrbitStruct = planetOrbitStruct;
        this.planetMoonStructs = planetMoonStructs;
        this.planetRingStructs = planetRingStructs;
        this.meteorShowerStructs = meteorShowerStructs;

        // Atmosphere
        this.planetAtmosphereStruct = planetAtmosphereStruct;
        this.seasons = seasons;

        // Generation
        this.seed = seed;
        this.bloodlineSeed = bloodlineSeed;
        this.personalitySeed = personalitySeed;

        // Placement
        this.placements = placements;
        this.naturalSettlements = naturalSettlements;

        // Biomes
        this.warpedBorders = warpedBorders;
    }

    // Accessible \\

    public String getWorldName() {
        return worldName;
    }

    public int getWorldID() {
        return worldID;
    }

    public File getWorldFile() {
        return worldFile;
    }

    public WorldMapStruct getMap() {
        return worldMapStruct;
    }

    public Pixmap getWorld() {
        return worldMapStruct.getWorld();
    }

    public Vector2Int getWorldScale() {
        return worldScale;
    }

    public double getBlocksPerPixel() {
        return blocksPerPixel;
    }

    public WorldShape getShape() {
        return worldShape;
    }

    public Vector3 getCubeRotation() {
        return cubeRotation;
    }

    public Matrix3Double getGlobeFromCube() {
        return globeFromCube;
    }

    public Pixmap getHeightLayer() {
        return worldMapStruct.getHeightLayer();
    }

    public float getGravityMultiplier() {
        return gravityMultiplier;
    }

    public Vector3 getGravityDirection() {
        return gravityDirection;
    }

    public ObjectArrayList<SeasonRangeStruct> getSeasons() {
        return seasons;
    }

    public String getAwayLifeName() {
        return awayLifeName;
    }

    public String getSnowName() {
        return snowName;
    }

    public boolean isTickTime() {
        return tickTime;
    }

    public float getRotationSpeed() {
        return rotationSpeed;
    }

    public float getAxialTilt() {
        return axialTilt;
    }

    public float getPlanetaryOffset() {
        return planetaryOffset;
    }

    public WorldHandle getParent() {
        return parentWorldHandle;
    }

    public int getParentMoonIndex() {
        return parentMoonIndex;
    }

    public PlanetOrbitStruct getOrbit() {
        return planetOrbitStruct;
    }

    public PlanetMoonStruct[] getMoons() {
        return planetMoonStructs;
    }

    public PlanetRingStruct[] getRings() {
        return planetRingStructs;
    }

    public MeteorShowerStruct[] getMeteorShowers() {
        return meteorShowerStructs;
    }

    public PlanetAtmosphereStruct getAtmosphere() {
        return planetAtmosphereStruct;
    }

    public long getSeed() {
        return seed;
    }

    public long getBloodlineSeed() {
        return bloodlineSeed;
    }

    public long getPersonalitySeed() {
        return personalitySeed;
    }

    public ObjectArrayList<WorldPlacementStruct> getPlacements() {
        return placements;
    }

    public boolean hasNaturalSettlements() {
        return naturalSettlements;
    }

    public boolean hasWarpedBorders() {
        return warpedBorders;
    }
}

package application.bootstrap.worldpipeline.world;

import java.io.File;

import application.bootstrap.calendarpipeline.calendar.SeasonRangeStruct;
import application.bootstrap.universepipeline.planet.MeteorShowerStruct;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import engine.assets.image.Pixmap;
import engine.root.HandlePackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldHandle extends HandlePackage {

    /*
     * Persistent world definition owned by WorldManager for the engine
     * lifetime. Wraps WorldData and delegates all access through it.
     */

    // Internal
    private WorldData worldData;

    // Constructor \\

    public void constructor(WorldData worldData) {
        this.worldData = worldData;
    }

    // Accessible \\

    public String getWorldName() {
        return worldData.getWorldName();
    }

    public int getWorldID() {
        return worldData.getWorldID();
    }

    public File getWorldFile() {
        return worldData.getWorldFile();
    }

    public WorldMapStruct getMap() {
        return worldData.getMap();
    }

    public Pixmap getWorld() {
        return worldData.getWorld();
    }

    public Vector2Int getWorldScale() {
        return worldData.getWorldScale();
    }

    public double getBlocksPerPixel() {
        return worldData.getBlocksPerPixel();
    }

    public WorldShape getShape() {
        return worldData.getShape();
    }

    public boolean isGlobe() {
        return worldData.getShape() == WorldShape.GLOBE;
    }

    public Vector3 getCubeRotation() {
        return worldData.getCubeRotation();
    }

    public Matrix3Double getGlobeFromCube() {
        return worldData.getGlobeFromCube();
    }

    public Pixmap getHeightLayer() {
        return worldData.getHeightLayer();
    }

    public float getGravityMultiplier() {
        return worldData.getGravityMultiplier();
    }

    public Vector3 getGravityDirection() {
        return worldData.getGravityDirection();
    }

    public ObjectArrayList<SeasonRangeStruct> getSeasons() {
        return worldData.getSeasons();
    }

    public String getAwayLifeName() {
        return worldData.getAwayLifeName();
    }

    public String getSnowName() {
        return worldData.getSnowName();
    }

    public boolean isTickTime() {
        return worldData.isTickTime();
    }

    public float getRotationSpeed() {
        return worldData.getRotationSpeed();
    }

    public float getAxialTilt() {
        return worldData.getAxialTilt();
    }

    public float getPlanetaryOffset() {
        return worldData.getPlanetaryOffset();
    }

    public boolean isMoon() {
        return worldData.getParent() != null;
    }

    public WorldHandle getParent() {
        return worldData.getParent();
    }

    public int getParentMoonIndex() {
        return worldData.getParentMoonIndex();
    }

    public PlanetOrbitStruct getOrbit() {
        return worldData.getOrbit();
    }

    public PlanetMoonStruct[] getMoons() {
        return worldData.getMoons();
    }

    public PlanetRingStruct[] getRings() {
        return worldData.getRings();
    }

    public MeteorShowerStruct[] getMeteorShowers() {
        return worldData.getMeteorShowers();
    }

    public PlanetAtmosphereStruct getAtmosphere() {
        return worldData.getAtmosphere();
    }

    public long getSeed() {
        return worldData.getSeed();
    }

    public long getBloodlineSeed() {
        return worldData.getBloodlineSeed();
    }

    public long getPersonalitySeed() {
        return worldData.getPersonalitySeed();
    }

    public ObjectArrayList<WorldPlacementStruct> getPlacements() {
        return worldData.getPlacements();
    }

    public boolean hasNaturalSettlements() {
        return worldData.hasNaturalSettlements();
    }

    public boolean hasWarpedBorders() {
        return worldData.hasWarpedBorders();
    }
}

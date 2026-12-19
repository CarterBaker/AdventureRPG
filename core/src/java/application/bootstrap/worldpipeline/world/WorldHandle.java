package application.bootstrap.worldpipeline.world;

import java.io.File;

import engine.assets.image.Pixmap;
import engine.root.HandlePackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldHandle extends HandlePackage {

    /*
     * Persistent world definition owned by WorldManager for the engine lifetime.
     * Wraps WorldData and delegates all access through it.
     */

    // Internal
    private WorldData worldData;

    // Constructor \\

    public void constructor(WorldData worldData) {
        this.worldData = worldData;
    }

    // Accessible \\

    public WorldData getWorldData() {
        return worldData;
    }

    public String getWorldName() {
        return worldData.getWorldName();
    }

    public int getWorldID() {
        return worldData.getWorldID();
    }

    public File getWorldFile() {
        return worldData.getWorldFile();
    }

    public Pixmap getWorld() {
        return worldData.getWorld();
    }

    public Vector2Int getWorldScale() {
        return worldData.getWorldScale();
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

    public File getHeightFile() {
        return worldData.getHeightFile();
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

    public String getCalendarName() {
        return worldData.getCalendarName();
    }

    public String getAwayLifeName() {
        return worldData.getAwayLifeName();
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

    public float getAtmosphereScaleHeight() {
        return worldData.getAtmosphereScaleHeight();
    }

    public long getSeed() {
        return worldData.getSeed();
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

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
    private WorldData data;

    // Constructor \\

    public void constructor(WorldData data) {
        this.data = data;
    }

    // Accessible \\

    public WorldData getWorldData() {
        return data;
    }

    public String getWorldName() {
        return data.getWorldName();
    }

    public int getWorldID() {
        return data.getWorldID();
    }

    public File getWorldFile() {
        return data.getWorldFile();
    }

    public Pixmap getWorld() {
        return data.getWorld();
    }

    public Vector2Int getWorldScale() {
        return data.getWorldScale();
    }

    public WorldShape getShape() {
        return data.getShape();
    }

    public boolean isGlobe() {
        return data.getShape() == WorldShape.GLOBE;
    }

    public Vector3 getCubeRotation() {
        return data.getCubeRotation();
    }

    public Matrix3Double getGlobeFromCube() {
        return data.getGlobeFromCube();
    }

    public File getHeightFile() {
        return data.getHeightFile();
    }

    public Pixmap getHeightLayer() {
        return data.getHeightLayer();
    }

    public float getGravityMultiplier() {
        return data.getGravityMultiplier();
    }

    public Vector3 getGravityDirection() {
        return data.getGravityDirection();
    }

    public String getCalendarName() {
        return data.getCalendarName();
    }

    public String getAwayLifeName() {
        return data.getAwayLifeName();
    }

    public boolean isTickTime() {
        return data.isTickTime();
    }

    public float getRotationSpeed() {
        return data.getRotationSpeed();
    }

    public float getAxialTilt() {
        return data.getAxialTilt();
    }

    public float getPlanetaryOffset() {
        return data.getPlanetaryOffset();
    }

    // The height in blocks over which the world's air thins by a factor of e
    public float getAtmosphereScaleHeight() {
        return data.getAtmosphereScaleHeight();
    }

    public long getSeed() {
        return data.getSeed();
    }

    public ObjectArrayList<WorldPlacementStruct> getPlacements() {
        return data.getPlacements();
    }

    public boolean hasNaturalSettlements() {
        return data.hasNaturalSettlements();
    }

    public boolean hasWarpedBorders() {
        return data.hasWarpedBorders();
    }
}

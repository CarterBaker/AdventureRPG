package application.bootstrap.worldpipeline.river;

import application.bootstrap.worldpipeline.biome.BiomeHandle;
import engine.root.StructPackage;

public class RiverQueryStruct extends StructPackage {

    /*
     * Where one point stands against a reach's centreline, written in place
     * by RiverPathUtility.locate(): its distance from the line, how far along
     * the reach the nearest place on it lies, the way the reach runs there
     * downstream as a unit vector in x and z, the channel's half width and
     * depth there interpolated between its points, and the level, zone and
     * biome of the nearer point. Reused per worker, never allocated per
     * query.
     */

    // Line
    private double distance;
    private float along;
    private float flowX;
    private float flowZ;

    // Channel
    private int levelBlocks;
    private float halfWidthBlocks;
    private float depthBlocks;
    private byte zone;
    private BiomeHandle biomeHandle;

    // Management \\

    public void set(
            double distance,
            float along,
            float flowX,
            float flowZ,
            int levelBlocks,
            float halfWidthBlocks,
            float depthBlocks,
            byte zone,
            BiomeHandle biomeHandle) {

        // Line
        this.distance = distance;
        this.along = along;
        this.flowX = flowX;
        this.flowZ = flowZ;

        // Channel
        this.levelBlocks = levelBlocks;
        this.halfWidthBlocks = halfWidthBlocks;
        this.depthBlocks = depthBlocks;
        this.zone = zone;
        this.biomeHandle = biomeHandle;
    }

    // Accessible \\

    public double getDistance() {
        return distance;
    }

    public float getAlong() {
        return along;
    }

    public float getFlowX() {
        return flowX;
    }

    public float getFlowZ() {
        return flowZ;
    }

    public int getLevelBlocks() {
        return levelBlocks;
    }

    public float getHalfWidthBlocks() {
        return halfWidthBlocks;
    }

    public float getDepthBlocks() {
        return depthBlocks;
    }

    public byte getZone() {
        return zone;
    }

    public BiomeHandle getBiome() {
        return biomeHandle;
    }
}

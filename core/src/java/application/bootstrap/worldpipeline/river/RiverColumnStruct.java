package application.bootstrap.worldpipeline.river;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import engine.root.StructPackage;

public class RiverColumnStruct extends StructPackage {

    /*
     * What the rivers make of one block column, written in place by
     * RiverManager: the ground they leave it, the water they stand over it
     * and the way it runs, the part of the river it lies in — channel, bank, the wall of
     * the cut, a tunnel, the curtain pouring into the sea or the trench past
     * it — the band a tunnel hollows through it with the level of its water,
     * how high caves may reach under a river and how low beside a tunnel, and
     * the biome whose river blocks dress it. Untouched columns keep their
     * ground and report no zone.
     */

    // Ground
    private int groundHeightBlocks;
    private int waterLevelBlocks;
    private byte flow;
    private byte zone;
    private BiomeHandle biomeHandle;

    // Tunnel
    private int tunnelFloorY;
    private int tunnelCeilingY;
    private int tunnelLevelY;

    // Caves
    private int caveFloorMinY;
    private int caveCeilingMaxY;

    // Management \\

    public void reset(int groundHeightBlocks) {

        this.groundHeightBlocks = groundHeightBlocks;
        this.waterLevelBlocks = WorldSetting.RIVER_LEVEL_NONE;
        this.flow = WorldSetting.LIQUID_FLOW_STILL;
        this.zone = WorldSetting.RIVER_COLUMN_ZONE_NONE;
        this.biomeHandle = null;
        this.tunnelFloorY = WorldSetting.RIVER_LEVEL_NONE;
        this.tunnelCeilingY = WorldSetting.RIVER_LEVEL_NONE;
        this.tunnelLevelY = WorldSetting.RIVER_LEVEL_NONE;
        this.caveFloorMinY = WorldSetting.RIVER_COLUMN_CAVE_FLOOR_FREE;
        this.caveCeilingMaxY = WorldSetting.RIVER_COLUMN_CAVE_CEILING_FREE;
    }

    public void setGround(int groundHeightBlocks, byte zone, BiomeHandle biomeHandle) {

        this.groundHeightBlocks = groundHeightBlocks;
        this.zone = zone;
        this.biomeHandle = biomeHandle;
    }

    public void setWaterLevel(int waterLevelBlocks) {
        this.waterLevelBlocks = waterLevelBlocks;
    }

    public void setFlow(byte flow) {
        this.flow = flow;
    }

    public void setTunnel(int floorY, int ceilingY, int levelY) {

        this.tunnelFloorY = floorY;
        this.tunnelCeilingY = ceilingY;
        this.tunnelLevelY = levelY;
    }

    public void setCaveFloorMinY(int caveFloorMinY) {
        this.caveFloorMinY = caveFloorMinY;
    }

    public void setCaveCeilingMaxY(int caveCeilingMaxY) {
        this.caveCeilingMaxY = caveCeilingMaxY;
    }

    // Accessible \\

    public boolean isAffected() {
        return zone != WorldSetting.RIVER_COLUMN_ZONE_NONE || caveFloorMinY != WorldSetting.RIVER_COLUMN_CAVE_FLOOR_FREE
                || caveCeilingMaxY != WorldSetting.RIVER_COLUMN_CAVE_CEILING_FREE;
    }

    public int getGroundHeightBlocks() {
        return groundHeightBlocks;
    }

    public boolean hasWater() {
        return waterLevelBlocks != WorldSetting.RIVER_LEVEL_NONE;
    }

    public int getWaterLevelBlocks() {
        return waterLevelBlocks;
    }

    public byte getFlow() {
        return flow;
    }

    public byte getZone() {
        return zone;
    }

    public BiomeHandle getBiome() {
        return biomeHandle;
    }

    public boolean hasTunnel() {
        return tunnelFloorY != WorldSetting.RIVER_LEVEL_NONE;
    }

    public int getTunnelFloorY() {
        return tunnelFloorY;
    }

    public int getTunnelCeilingY() {
        return tunnelCeilingY;
    }

    public int getTunnelLevelY() {
        return tunnelLevelY;
    }

    public int getCaveFloorMinY() {
        return caveFloorMinY;
    }

    public int getCaveCeilingMaxY() {
        return caveCeilingMaxY;
    }
}

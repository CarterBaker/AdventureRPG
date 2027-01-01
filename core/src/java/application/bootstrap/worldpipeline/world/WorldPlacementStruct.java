package application.bootstrap.worldpipeline.world;

import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.StructPackage;

public class WorldPlacementStruct extends StructPackage {

    /*
     * One hand-picked thing a world stands up at an exact block column,
     * persisted by name in the world's companion file: a settlement or a
     * construct, the architecture a settlement is built in, empty to take the
     * one its biome picks, the numbered layout a settlement is planned from,
     * 0 to take the one its cell would grow, and the clockwise quarter turns
     * a construct takes. A camera is named only to tell it apart, and
     * carries its view instead: how many blocks above the ground of its
     * column it looks out from, and its yaw and pitch in degrees, yaw turning
     * from +z toward +x and pitch raising the view. A construct a player
     * placed also keeps the block its anchor stands at, so one stood inside
     * another rests on the floor it was set on, and one still going up what
     * has been put into it so far; every other construct stands on the
     * ground of its column. A hand-placed settlement
     * replaces whatever would have grown in its cell, and ignores every rule
     * a grown one keeps.
     */

    // Identity
    private final WorldPlacementKind worldPlacementKind;
    private final String name;
    private final String architectureName;
    private final int layout;

    // Position
    private final long worldX;
    private final long worldZ;
    private final int quarterTurns;
    private final int anchorY;

    // View
    private final float height;
    private final float yaw;
    private final float pitch;

    // Build
    private final BuildStoreStruct buildStoreStruct;

    // Constructor \\

    public WorldPlacementStruct(
            WorldPlacementKind worldPlacementKind,
            String name,
            String architectureName,
            int layout,
            long worldX,
            long worldZ,
            int quarterTurns) {
        this(worldPlacementKind, name, architectureName, layout, worldX, worldZ, quarterTurns, 0f, 0f, 0f);
    }

    public WorldPlacementStruct(
            WorldPlacementKind worldPlacementKind,
            String name,
            String architectureName,
            int layout,
            long worldX,
            long worldZ,
            int quarterTurns,
            float height,
            float yaw,
            float pitch) {
        this(worldPlacementKind, name, architectureName, layout, worldX, worldZ, quarterTurns,
                WorldSetting.WORLD_PLACEMENT_ANCHOR_Y_GROUND, height, yaw, pitch, null);
    }

    public WorldPlacementStruct(
            WorldPlacementKind worldPlacementKind,
            String name,
            String architectureName,
            int layout,
            long worldX,
            long worldZ,
            int quarterTurns,
            int anchorY,
            float height,
            float yaw,
            float pitch,
            BuildStoreStruct buildStoreStruct) {

        // Identity
        this.worldPlacementKind = worldPlacementKind;
        this.name = name;
        this.architectureName = architectureName;
        this.layout = layout;

        // Position
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.quarterTurns = quarterTurns;
        this.anchorY = anchorY;

        // View
        this.height = height;
        this.yaw = yaw;
        this.pitch = pitch;

        // Build
        this.buildStoreStruct = buildStoreStruct;
    }

    // Copy \\

    public WorldPlacementStruct moveTo(long movedX, long movedZ) {
        return new WorldPlacementStruct(
                worldPlacementKind, name, architectureName, layout, movedX, movedZ, quarterTurns, anchorY, height, yaw,
                pitch, buildStoreStruct);
    }

    public WorldPlacementStruct withBuildStore(BuildStoreStruct buildStoreStruct) {
        return new WorldPlacementStruct(
                worldPlacementKind, name, architectureName, layout, worldX, worldZ, quarterTurns, anchorY, height, yaw,
                pitch, buildStoreStruct);
    }

    // Accessible \\

    public WorldPlacementKind getKind() {
        return worldPlacementKind;
    }

    public String getName() {
        return name;
    }

    public String getArchitectureName() {
        return architectureName;
    }

    public boolean hasArchitecture() {
        return !architectureName.isEmpty();
    }

    public int getLayout() {
        return layout;
    }

    public boolean hasLayout() {
        return layout != WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL;
    }

    public long getWorldX() {
        return worldX;
    }

    public long getWorldZ() {
        return worldZ;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }

    public int getAnchorY() {
        return anchorY;
    }

    public boolean hasAnchorY() {
        return anchorY != WorldSetting.WORLD_PLACEMENT_ANCHOR_Y_GROUND;
    }

    public float getHeight() {
        return height;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isBuilding() {
        return buildStoreStruct != null;
    }

    public BuildStoreStruct getBuildStore() {
        return buildStoreStruct;
    }
}

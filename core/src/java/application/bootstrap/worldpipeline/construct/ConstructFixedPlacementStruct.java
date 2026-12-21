package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;

public class ConstructFixedPlacementStruct extends StructPackage {

    /*
     * One hand-placed copy at an exact world column. Without a Y the origin
     * snaps onto the ground plus the construct's Y offset. Rules are ignored
     * unless enforceRules is set.
     */

    // World
    private final long worldX;
    private final long worldZ;
    private final int worldY;
    private final boolean hasWorldY;
    private final int quarterTurns;
    private final boolean enforceRules;

    // Constructor \\

    public ConstructFixedPlacementStruct(
            long worldX,
            long worldZ,
            int worldY,
            boolean hasWorldY,
            int quarterTurns,
            boolean enforceRules) {

        this.worldX = worldX;
        this.worldZ = worldZ;
        this.worldY = worldY;
        this.hasWorldY = hasWorldY;
        this.quarterTurns = quarterTurns;
        this.enforceRules = enforceRules;
    }

    // Accessible \\

    public long getWorldX() {
        return worldX;
    }

    public long getWorldZ() {
        return worldZ;
    }

    public int getWorldY() {
        return worldY;
    }

    public boolean hasWorldY() {
        return hasWorldY;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }

    public boolean isEnforceRules() {
        return enforceRules;
    }
}

package application.bootstrap.worldpipeline.worldspawn;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;

public class WorldSpawnStruct extends StructPackage {

    /*
     * Persistent record of one place in a subchunk NPCs live at, the
     * chunk-local block it stands in, its height in the world, and the NPC
     * that comes into the world there whenever the chunk's items do. A spot
     * set by hand holds one being. A home holds a household of its NPC: it is
     * recorded at its first floor cell, and keeps the construct it stands as,
     * the architecture it was built in (null for its own blocks), which the
     * things its household keeps are drawn in, its quarter turns, its anchor
     * in the chunk's own blocks, which may lie outside the chunk, and its
     * anchor as a wrapped world block, which the home is known by wherever it
     * is asked about.
     */

    // Position
    private final int blockX;
    private final int blockY;
    private final int blockZ;

    // NPC
    private final short npcID;

    // Home — the construct a household lives in, null for a spot set by hand
    private final ConstructHandle home;
    private final ArchitectureHandle architecture;
    private final int quarterTurns;
    private final int originX;
    private final int originZ;
    private final long anchorX;
    private final long anchorZ;
    private final int anchorY;

    // Constructor \\

    // A spot set by hand, holding one being
    public WorldSpawnStruct(int blockX, int blockY, int blockZ, short npcID) {
        this(blockX, blockY, blockZ, npcID, null, null, 0, 0, 0, 0L, 0L, 0);
    }

    // A home, holding a household
    public WorldSpawnStruct(
            int blockX,
            int blockY,
            int blockZ,
            short npcID,
            ConstructHandle home,
            ArchitectureHandle architecture,
            int quarterTurns,
            int originX,
            int originZ,
            long anchorX,
            long anchorZ,
            int anchorY) {

        // Position
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;

        // NPC
        this.npcID = npcID;

        // Home
        this.home = home;
        this.architecture = architecture;
        this.quarterTurns = quarterTurns;
        this.originX = originX;
        this.originZ = originZ;
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.anchorY = anchorY;
    }

    // Accessible \\

    public int getBlockX() {
        return blockX;
    }

    public int getBlockY() {
        return blockY;
    }

    public int getBlockZ() {
        return blockZ;
    }

    public short getNpcID() {
        return npcID;
    }

    public boolean isHome() {
        return home != null;
    }

    public ConstructHandle getHome() {
        return home;
    }

    // The architecture the home was built in, null for its own blocks
    public ArchitectureHandle getArchitecture() {
        return architecture;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }

    public int getOriginX() {
        return originX;
    }

    public int getOriginZ() {
        return originZ;
    }

    public long getAnchorX() {
        return anchorX;
    }

    public long getAnchorZ() {
        return anchorZ;
    }

    public int getAnchorY() {
        return anchorY;
    }
}

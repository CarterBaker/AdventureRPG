package application.bootstrap.worldpipeline.worldspawn;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;

public class WorldSpawnStruct extends StructPackage {

    /*
     * Persistent record of one place in a subchunk NPCs live at, the
     * chunk-local block it stands in, its height in the world, and the NPC
     * that comes into the world there whenever the chunk's items do. A spot
     * set by hand holds one being and keeps its number among the construct's
     * spots. A home holds a household of its NPC and is recorded at its
     * dwelling's first floor cell. Both keep the construct they belong to, the
     * dwelling in it, the architecture it
     * was built in (null for its own blocks), which the things a household
     * keeps are drawn in, its quarter turns, its anchor in the chunk's own
     * blocks, which may lie outside the chunk, and its anchor as a wrapped
     * world block, which the place is known by wherever it is asked about.
     */

    // Position
    private final int blockX;
    private final int blockY;
    private final int blockZ;

    // NPC
    private final short npcID;
    private final int spawnIndex;

    // Construct
    private final ConstructHandle constructHandle;
    private final ConstructDwellingStruct constructDwellingStruct;
    private final ArchitectureHandle architectureHandle;
    private final int quarterTurns;
    private final int originX;
    private final int originZ;
    private final long anchorX;
    private final long anchorZ;
    private final int anchorY;

    // Constructor \\

    public WorldSpawnStruct(
            int blockX,
            int blockY,
            int blockZ,
            short npcID,
            int spawnIndex,
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct,
            ArchitectureHandle architectureHandle,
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
        this.spawnIndex = spawnIndex;

        // Construct
        this.constructHandle = constructHandle;
        this.constructDwellingStruct = constructDwellingStruct;
        this.architectureHandle = architectureHandle;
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

    public int getSpawnIndex() {
        return spawnIndex;
    }

    public boolean isHome() {
        return spawnIndex == WorldSetting.WORLD_SPAWN_HOME;
    }

    public ConstructHandle getConstruct() {
        return constructHandle;
    }

    public ConstructDwellingStruct getDwelling() {
        return constructDwellingStruct;
    }

    public ArchitectureHandle getArchitecture() {
        return architectureHandle;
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

package application.bootstrap.entitypipeline.npc;

import engine.root.StructPackage;

public class NpcBondStruct extends StructPackage {

    /*
     * Immutable rule of an NPC definition binding its residents to those of
     * another: the NPC it names, what a resident of that NPC is to one of
     * this — its child, its mate, its fellow at work — how many blocks
     * apart the two may live and still be bound, and the chance any two
     * living that near are, drawn once for the pair.
     */

    // Bond
    private final short npcID;
    private final short relationID;
    private final float blocks;
    private final float chance;

    // Constructor \\

    public NpcBondStruct(short npcID, short relationID, float blocks, float chance) {

        // Bond
        this.npcID = npcID;
        this.relationID = relationID;
        this.blocks = blocks;
        this.chance = chance;
    }

    // Accessible \\

    public short getNpcID() {
        return npcID;
    }

    public short getRelationID() {
        return relationID;
    }

    public float getBlocks() {
        return blocks;
    }

    public float getChance() {
        return chance;
    }
}

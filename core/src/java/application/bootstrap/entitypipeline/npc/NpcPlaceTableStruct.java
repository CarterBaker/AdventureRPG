package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public class NpcPlaceTableStruct extends StructPackage {

    /*
     * Every place people live at that NpcManager has come to know of, as
     * packed component arrays, an index to each: its identity, the identity
     * of the line of people who hold it, what kind it is, the construct it
     * stands as and its dwelling there, its anchor as a wrapped world block and its clockwise quarter
     * turns, the NPC whose household lives there (the reserved ID for none),
     * the rooms it lets, and the cell of the town whose plan stands it, if
     * one does. Places are only added, and all are let go together when the
     * world they stand in is.
     */

    // Places
    private int count;
    private long[] identities;
    private long[] lineIdentities;
    private byte[] kinds;
    private ConstructHandle[] constructs;
    private ConstructDwellingStruct[] dwellings;
    private long[] anchorX;
    private int[] anchorY;
    private long[] anchorZ;
    private int[] turns;
    private short[] npcIDs;
    private int[] rooms;
    private long[] townCells;
    private Long2IntOpenHashMap identity2Index;

    // Constructor \\

    public NpcPlaceTableStruct() {

        // Places
        this.identity2Index = new Long2IntOpenHashMap();
        this.identity2Index.defaultReturnValue(EntitySetting.NPC_PLACE_TABLE_INDEX_NONE);

        allocate(EntitySetting.NPC_TABLE_CAPACITY);
    }

    private void allocate(int capacity) {

        this.identities = identities == null ? new long[capacity] : Arrays.copyOf(identities, capacity);
        this.lineIdentities = lineIdentities == null
                ? new long[capacity]
                : Arrays.copyOf(lineIdentities, capacity);
        this.kinds = kinds == null ? new byte[capacity] : Arrays.copyOf(kinds, capacity);
        this.constructs = constructs == null
                ? new ConstructHandle[capacity]
                : Arrays.copyOf(constructs, capacity);
        this.dwellings = dwellings == null
                ? new ConstructDwellingStruct[capacity]
                : Arrays.copyOf(dwellings, capacity);
        this.anchorX = anchorX == null ? new long[capacity] : Arrays.copyOf(anchorX, capacity);
        this.anchorY = anchorY == null ? new int[capacity] : Arrays.copyOf(anchorY, capacity);
        this.anchorZ = anchorZ == null ? new long[capacity] : Arrays.copyOf(anchorZ, capacity);
        this.turns = turns == null ? new int[capacity] : Arrays.copyOf(turns, capacity);
        this.npcIDs = npcIDs == null ? new short[capacity] : Arrays.copyOf(npcIDs, capacity);
        this.rooms = rooms == null ? new int[capacity] : Arrays.copyOf(rooms, capacity);
        this.townCells = townCells == null ? new long[capacity] : Arrays.copyOf(townCells, capacity);
    }

    // Management \\

    public int add(
            long identity,
            long lineIdentity,
            NpcPlaceKind kind,
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct,
            long x,
            int y,
            long z,
            int quarterTurns,
            long townCell) {

        int known = identity2Index.get(identity);

        if (known != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return known;

        if (count == identities.length)
            allocate(identities.length * EntitySetting.NPC_TABLE_GROWTH_FACTOR);

        int index = count++;

        identities[index] = identity;
        lineIdentities[index] = lineIdentity;
        kinds[index] = (byte) kind.ordinal();
        constructs[index] = constructHandle;
        dwellings[index] = constructDwellingStruct;
        anchorX[index] = x;
        anchorY[index] = y;
        anchorZ[index] = z;
        turns[index] = quarterTurns;
        npcIDs[index] = constructDwellingStruct.getNpcID();
        rooms[index] = constructDwellingStruct.isMain()
                ? constructHandle.getLodgingRooms() : constructDwellingStruct.getStudents();
        townCells[index] = townCell;
        identity2Index.put(identity, index);

        return index;
    }

    public void clear() {

        Arrays.fill(constructs, 0, count, null);
        Arrays.fill(dwellings, 0, count, null);
        identity2Index.clear();
        this.count = 0;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public int find(long identity) {
        return identity2Index.get(identity);
    }

    public long getIdentity(int index) {
        return identities[index];
    }

    public long getLineIdentity(int index) {
        return lineIdentities[index];
    }

    public NpcPlaceKind getKind(int index) {
        return NpcPlaceKind.VALUES[kinds[index]];
    }

    public ConstructHandle getConstruct(int index) {
        return constructs[index];
    }

    public ConstructDwellingStruct getDwelling(int index) {
        return dwellings[index];
    }

    public long getAnchorX(int index) {
        return anchorX[index];
    }

    public int getAnchorY(int index) {
        return anchorY[index];
    }

    public long getAnchorZ(int index) {
        return anchorZ[index];
    }

    public int getTurns(int index) {
        return turns[index];
    }

    public short getNpcID(int index) {
        return npcIDs[index];
    }

    public int getRooms(int index) {
        return rooms[index];
    }

    public long getTownCell(int index) {
        return townCells[index];
    }
}

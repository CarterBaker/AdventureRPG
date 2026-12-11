package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public class NpcPlaceTableStruct extends StructPackage {

    /*
     * Every place people live at that NpcManager has come to know of, as
     * packed component arrays, an index to each: its identity, what kind it
     * is, the construct it stands as, its anchor as a wrapped world block and
     * its clockwise quarter turns,
     * the NPC whose household lives there (the reserved ID for none), the
     * rooms it lets, and whether a settlement's plan stands it, which every
     * place another looks about it for must, so the places found about any
     * place are the same whatever came into the world first. Places are only
     * added, and all are let go together when the world they stand in is.
     */

    // Sentinel
    public static final int NONE = -1;

    // Places
    private int count;
    private long[] identities;
    private byte[] kinds;
    private ConstructHandle[] constructs;
    private long[] anchorX;
    private int[] anchorY;
    private long[] anchorZ;
    private int[] turns;
    private short[] npcIDs;
    private int[] rooms;
    private boolean[] planned;
    private Long2IntOpenHashMap identity2Index;

    // Constructor \\

    public NpcPlaceTableStruct() {

        // Places
        this.identity2Index = new Long2IntOpenHashMap();
        this.identity2Index.defaultReturnValue(NONE);

        allocate(EngineSetting.NPC_TABLE_CAPACITY);
    }

    private void allocate(int capacity) {
        this.identities = identities == null ? new long[capacity] : Arrays.copyOf(identities, capacity);
        this.kinds = kinds == null ? new byte[capacity] : Arrays.copyOf(kinds, capacity);
        this.constructs = constructs == null
                ? new ConstructHandle[capacity]
                : Arrays.copyOf(constructs, capacity);
        this.anchorX = anchorX == null ? new long[capacity] : Arrays.copyOf(anchorX, capacity);
        this.anchorY = anchorY == null ? new int[capacity] : Arrays.copyOf(anchorY, capacity);
        this.anchorZ = anchorZ == null ? new long[capacity] : Arrays.copyOf(anchorZ, capacity);
        this.turns = turns == null ? new int[capacity] : Arrays.copyOf(turns, capacity);
        this.npcIDs = npcIDs == null ? new short[capacity] : Arrays.copyOf(npcIDs, capacity);
        this.rooms = rooms == null ? new int[capacity] : Arrays.copyOf(rooms, capacity);
        this.planned = planned == null ? new boolean[capacity] : Arrays.copyOf(planned, capacity);
    }

    // Management \\

    // A place taken in, returned by its index; one already known keeps its index
    public int add(
            long identity,
            NpcPlaceKind kind,
            ConstructHandle construct,
            long x,
            int y,
            long z,
            int quarterTurns,
            boolean isPlanned) {

        int known = identity2Index.get(identity);

        if (known != NONE)
            return known;

        if (count == identities.length)
            allocate(identities.length * 2);

        int index = count++;

        identities[index] = identity;
        kinds[index] = (byte) kind.ordinal();
        constructs[index] = construct;
        anchorX[index] = x;
        anchorY[index] = y;
        anchorZ[index] = z;
        turns[index] = quarterTurns;
        npcIDs[index] = construct.getHouseholdNpcID();
        rooms[index] = construct.getLodgingRooms();
        planned[index] = isPlanned;
        identity2Index.put(identity, index);

        return index;
    }

    // Every place let go
    public void clear() {
        Arrays.fill(constructs, 0, count, null);
        identity2Index.clear();
        this.count = 0;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    // The index of the place of an identity, NONE when it is not known
    public int find(long identity) {
        return identity2Index.get(identity);
    }

    public long getIdentity(int index) {
        return identities[index];
    }

    public NpcPlaceKind getKind(int index) {
        return NpcPlaceKind.VALUES[kinds[index]];
    }

    public ConstructHandle getConstruct(int index) {
        return constructs[index];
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

    public boolean isPlanned(int index) {
        return planned[index];
    }
}

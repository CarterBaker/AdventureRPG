package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

public class NpcTableStruct extends StructPackage {

    /*
     * Every NPC living in the world as packed component arrays, one slot to
     * each, swept by NpcManager and its branches rather than held as one
     * object apiece: what it is and the body it walks as, its home (the chunk,
     * the world spawn it came from and the point it keeps to, and for one of a
     * household the home's identity and its place in the family, and for one
     * who roams the living it roams, the stream of it, the point it starts
     * from and the day its span there ends), how it
     * wanders and keeps its day and what of its household's it holds in its
     * hand, the two who bore it and its mate, its mind,
     * foe and provocation, who it talks with and the chat it shares, when it
     * may next greet and cry out, the cell it mends, the way it walks and the
     * fight it is in, and whether it has fallen and to what. A slot stays the
     * resident's for as long as it lives, so a chat may name its two by slot;
     * the live slots are kept packed for sweeping, a removed one swapped out
     * by the last, and freed slots are taken again before the arrays grow,
     * each slot's path and fight reused by whoever takes it next. Outside the
     * pipeline a resident is known by its body, found again through find().
     * NONE marks no resident.
     */

    // Sentinel
    public static final int NONE = -1;

    // Slots
    private int capacity;
    private int[] live;
    private int[] liveIndices;
    private int liveCount;
    private int[] free;
    private int freeCount;
    private Reference2IntOpenHashMap<EntityInstance> entity2Slot;

    // Internal
    private NpcHandle[] npcHandles;
    private EntityInstance[] entities;

    // Home
    private long[] homeChunkCoordinates;
    private WorldSpawnPaletteHandle[] spawnPalettes;
    private WorldSpawnStruct[] spawns;
    private float[] homeX;
    private float[] homeY;
    private float[] homeZ;

    // Household
    private long[] homeIdentities;
    private byte[] roles;
    private boolean[] young;

    // Roam — the living roamed, the reserved ID for none, its stream, the point of the spread it starts from and the
    // day its span there ends
    private short[] roamLivingIDs;
    private byte[] roamStreams;
    private double[] roamPointX;
    private double[] roamPointZ;
    private double[] roamEnds;

    // Family — the two who bore it and its mate, by identity, none for each it lacks, wherever each lives
    private long[] parentIdentities;
    private long[] otherParentIdentities;
    private long[] mateIdentities;

    // Wander — the point walked to, whether still walking there, how long, and the window of time it was drawn in
    private float[] targetX;
    private float[] targetZ;
    private boolean[] walking;
    private float[] walkSeconds;
    private long[] wanderWindows;

    // Day — the activity kept now, the reserved ID for none, the clip its stance is held with, none while not, and
    // the entry of its household's ledger it holds in its hand, NONE for none
    private short[] activityIDs;
    private AnimationClipHandle[] heldClips;
    private int[] heldEntries;

    // Mind
    private byte[] minds;
    private EntityInstance[] foes;
    private EntityInstance[] provokers;
    private float[] provokedSeconds;
    private float[] perceptionSeconds;
    private boolean[] frightened;

    // Talk
    private EntityInstance[] talkers;
    private NpcChatStruct[] chats;

    // Speech
    private float[] barkSeconds;
    private float[] crySeconds;

    // Repair — the cell it mends, packed through ChunkEditCellUtility in its chunk's axes, and the time worked
    private long[] repairChunkCoordinates;
    private int[] repairCells;
    private float[] repairSeconds;
    private float[] seekSeconds;

    // Way
    private PathStruct[] paths;
    private NpcCombatStruct[] combats;

    // State
    private boolean[] fallen;
    private EntityInstance[] killers;

    // Constructor \\

    public NpcTableStruct() {

        // Slots
        this.entity2Slot = new Reference2IntOpenHashMap<>();
        this.entity2Slot.defaultReturnValue(NONE);

        allocate(EngineSetting.NPC_TABLE_CAPACITY);
    }

    // Every array made at a capacity, keeping what the slots below the old one held
    private void allocate(int newCapacity) {

        int oldCapacity = capacity;

        // Slots
        this.live = grow(live, newCapacity);
        this.liveIndices = grow(liveIndices, newCapacity);
        this.free = grow(free, newCapacity);

        // Internal
        this.npcHandles = grow(npcHandles, new NpcHandle[newCapacity]);
        this.entities = grow(entities, new EntityInstance[newCapacity]);

        // Home
        this.homeChunkCoordinates = grow(homeChunkCoordinates, newCapacity);
        this.spawnPalettes = grow(spawnPalettes, new WorldSpawnPaletteHandle[newCapacity]);
        this.spawns = grow(spawns, new WorldSpawnStruct[newCapacity]);
        this.homeX = grow(homeX, newCapacity);
        this.homeY = grow(homeY, newCapacity);
        this.homeZ = grow(homeZ, newCapacity);

        // Household
        this.homeIdentities = grow(homeIdentities, newCapacity);
        this.roles = grow(roles, newCapacity);
        this.young = grow(young, newCapacity);

        // Roam
        this.roamLivingIDs = grow(roamLivingIDs, newCapacity);
        this.roamStreams = grow(roamStreams, newCapacity);
        this.roamPointX = grow(roamPointX, newCapacity);
        this.roamPointZ = grow(roamPointZ, newCapacity);
        this.roamEnds = grow(roamEnds, newCapacity);

        // Family
        this.parentIdentities = grow(parentIdentities, newCapacity);
        this.otherParentIdentities = grow(otherParentIdentities, newCapacity);
        this.mateIdentities = grow(mateIdentities, newCapacity);

        // Wander
        this.targetX = grow(targetX, newCapacity);
        this.targetZ = grow(targetZ, newCapacity);
        this.walking = grow(walking, newCapacity);
        this.walkSeconds = grow(walkSeconds, newCapacity);
        this.wanderWindows = grow(wanderWindows, newCapacity);

        // Day
        this.activityIDs = grow(activityIDs, newCapacity);
        this.heldClips = grow(heldClips, new AnimationClipHandle[newCapacity]);
        this.heldEntries = grow(heldEntries, newCapacity);

        // Mind
        this.minds = grow(minds, newCapacity);
        this.foes = grow(foes, new EntityInstance[newCapacity]);
        this.provokers = grow(provokers, new EntityInstance[newCapacity]);
        this.provokedSeconds = grow(provokedSeconds, newCapacity);
        this.perceptionSeconds = grow(perceptionSeconds, newCapacity);
        this.frightened = grow(frightened, newCapacity);

        // Talk
        this.talkers = grow(talkers, new EntityInstance[newCapacity]);
        this.chats = grow(chats, new NpcChatStruct[newCapacity]);

        // Speech
        this.barkSeconds = grow(barkSeconds, newCapacity);
        this.crySeconds = grow(crySeconds, newCapacity);

        // Repair
        this.repairChunkCoordinates = grow(repairChunkCoordinates, newCapacity);
        this.repairCells = grow(repairCells, newCapacity);
        this.repairSeconds = grow(repairSeconds, newCapacity);
        this.seekSeconds = grow(seekSeconds, newCapacity);

        // Way
        this.paths = grow(paths, new PathStruct[newCapacity]);
        this.combats = grow(combats, new NpcCombatStruct[newCapacity]);

        // State
        this.fallen = grow(fallen, newCapacity);
        this.killers = grow(killers, new EntityInstance[newCapacity]);

        for (int slot = newCapacity - 1; slot >= oldCapacity; slot--) {
            paths[slot] = new PathStruct();
            combats[slot] = new NpcCombatStruct();
            free[freeCount++] = slot;
        }

        this.capacity = newCapacity;
    }

    private static int[] grow(int[] array, int capacity) {
        return array == null ? new int[capacity] : Arrays.copyOf(array, capacity);
    }

    private static long[] grow(long[] array, int capacity) {
        return array == null ? new long[capacity] : Arrays.copyOf(array, capacity);
    }

    private static float[] grow(float[] array, int capacity) {
        return array == null ? new float[capacity] : Arrays.copyOf(array, capacity);
    }

    private static short[] grow(short[] array, int capacity) {
        return array == null ? new short[capacity] : Arrays.copyOf(array, capacity);
    }

    private static byte[] grow(byte[] array, int capacity) {
        return array == null ? new byte[capacity] : Arrays.copyOf(array, capacity);
    }

    private static double[] grow(double[] array, int capacity) {
        return array == null ? new double[capacity] : Arrays.copyOf(array, capacity);
    }

    private static boolean[] grow(boolean[] array, int capacity) {
        return array == null ? new boolean[capacity] : Arrays.copyOf(array, capacity);
    }

    private static <T> T[] grow(T[] array, T[] fresh) {

        if (array != null)
            System.arraycopy(array, 0, fresh, 0, array.length);

        return fresh;
    }

    // Slots \\

    // A resident taken into a free slot, at home where it stands, calm and idle, returned by its slot
    public int add(
            NpcHandle npcHandle,
            EntityInstance entity,
            long homeChunkCoordinate,
            WorldSpawnPaletteHandle spawnPalette,
            WorldSpawnStruct spawn,
            float x,
            float y,
            float z) {

        if (freeCount == 0)
            allocate(capacity * 2);

        int slot = free[--freeCount];

        live[liveCount] = slot;
        liveIndices[slot] = liveCount;
        liveCount++;
        entity2Slot.put(entity, slot);

        // Internal
        npcHandles[slot] = npcHandle;
        entities[slot] = entity;

        // Home
        homeChunkCoordinates[slot] = homeChunkCoordinate;
        spawnPalettes[slot] = spawnPalette;
        spawns[slot] = spawn;
        homeX[slot] = x;
        homeY[slot] = y;
        homeZ[slot] = z;

        // Household
        homeIdentities[slot] = EngineSetting.IDENTITY_NONE;
        roles[slot] = (byte) NpcHouseholdRole.HOLDER.ordinal();
        young[slot] = false;

        // Roam
        roamLivingIDs[slot] = EngineSetting.REGISTRY_RESERVED_ID;

        // Family
        parentIdentities[slot] = EngineSetting.IDENTITY_NONE;
        otherParentIdentities[slot] = EngineSetting.IDENTITY_NONE;
        mateIdentities[slot] = EngineSetting.IDENTITY_NONE;

        // Wander
        targetX[slot] = x;
        targetZ[slot] = z;
        walking[slot] = false;
        walkSeconds[slot] = 0f;
        wanderWindows[slot] = Long.MIN_VALUE;

        // Day
        activityIDs[slot] = EngineSetting.REGISTRY_RESERVED_ID;
        heldClips[slot] = null;
        heldEntries[slot] = NpcLedgerStruct.NONE;

        // Mind
        minds[slot] = (byte) NpcMind.CALM.ordinal();
        foes[slot] = null;
        provokers[slot] = null;
        provokedSeconds[slot] = 0f;
        perceptionSeconds[slot] = 0f;
        frightened[slot] = false;

        // Talk
        talkers[slot] = null;
        chats[slot] = null;

        // Speech
        barkSeconds[slot] = 0f;
        crySeconds[slot] = 0f;

        // Repair
        repairChunkCoordinates[slot] = 0L;
        repairCells[slot] = 0;
        repairSeconds[slot] = 0f;
        seekSeconds[slot] = 0f;

        // Way
        paths[slot].clear();
        combats[slot].reset();

        // State
        fallen[slot] = false;
        killers[slot] = null;

        return slot;
    }

    // A resident gone from the world: its slot freed, the last live slot moved into its place, and every being it
    // held let go
    public void remove(int slot) {

        int index = liveIndices[slot];
        int last = live[--liveCount];

        live[index] = last;
        liveIndices[last] = index;
        free[freeCount++] = slot;
        entity2Slot.removeInt(entities[slot]);

        npcHandles[slot] = null;
        entities[slot] = null;
        spawnPalettes[slot] = null;
        spawns[slot] = null;
        foes[slot] = null;
        provokers[slot] = null;
        talkers[slot] = null;
        chats[slot] = null;
        killers[slot] = null;
        heldClips[slot] = null;
    }

    // How many residents live in the world
    public int getCount() {
        return liveCount;
    }

    // The slot of the resident at a place among the living, 0 up to the count
    public int get(int index) {
        return live[index];
    }

    // The slot of the resident an entity is, NONE when it is no resident
    public int find(EntityInstance entity) {
        return entity2Slot.getInt(entity);
    }

    // Household \\

    public void join(int slot, long homeIdentity, NpcHouseholdRole role, boolean isYoung) {
        homeIdentities[slot] = homeIdentity;
        roles[slot] = (byte) role.ordinal();
        young[slot] = isYoung;
    }

    // One who roams: the living roamed, its stream, the point of the spread it starts from and the day its span there
    // ends
    public void roam(int slot, short livingID, int stream, double pointX, double pointZ, double end) {
        homeIdentities[slot] = EngineSetting.IDENTITY_NONE;
        roles[slot] = (byte) NpcHouseholdRole.ROAMER.ordinal();
        young[slot] = false;
        roamLivingIDs[slot] = livingID;
        roamStreams[slot] = (byte) stream;
        roamPointX[slot] = pointX;
        roamPointZ[slot] = pointZ;
        roamEnds[slot] = end;
    }

    // Home taken up afresh where one who roams stands, the point it keeps to in that chunk's frame, its walk ended
    public void rehome(int slot, long chunkCoordinate, float x, float y, float z) {
        homeChunkCoordinates[slot] = chunkCoordinate;
        homeX[slot] = x;
        homeY[slot] = y;
        homeZ[slot] = z;
        walking[slot] = false;
    }

    public void setRole(int slot, NpcHouseholdRole role) {
        roles[slot] = (byte) role.ordinal();
    }

    public void setYoung(int slot, boolean isYoung) {
        young[slot] = isYoung;
    }

    // Family \\

    // The two who bore it and its mate, as its line gives them
    public void relate(int slot, long parentIdentity, long otherParentIdentity, long mateIdentity) {
        parentIdentities[slot] = parentIdentity;
        otherParentIdentities[slot] = otherParentIdentity;
        mateIdentities[slot] = mateIdentity;
    }

    public long getMateIdentity(int slot) {
        return mateIdentities[slot];
    }

    public long getParentIdentity(int slot) {
        return parentIdentities[slot];
    }

    // True when the being of an identity bore it
    public boolean isChildOf(int slot, long identity) {
        return identity != EngineSetting.IDENTITY_NONE
                && (parentIdentities[slot] == identity || otherParentIdentities[slot] == identity);
    }

    // True when two residents share a parent
    public boolean isSiblingOf(int slot, int other) {
        return isChildOf(other, parentIdentities[slot]) || isChildOf(other, otherParentIdentities[slot]);
    }

    // Wander \\

    // A walk toward a target, its clock started afresh and the way to it still to be found
    public void beginWalk(int slot, float x, float z) {
        targetX[slot] = x;
        targetZ[slot] = z;
        walking[slot] = true;
        walkSeconds[slot] = 0f;
        paths[slot].clear();
    }

    // A walk ended, the being standing where it is
    public void endWalk(int slot) {
        walking[slot] = false;
    }

    public void advanceWalk(int slot, float deltaTime) {
        walkSeconds[slot] += deltaTime;
    }

    public void setWanderWindow(int slot, long window) {
        wanderWindows[slot] = window;
    }

    public long getWanderWindow(int slot) {
        return wanderWindows[slot];
    }

    // Day \\

    public void setActivityID(int slot, short activityID) {
        activityIDs[slot] = activityID;
    }

    public short getActivityID(int slot) {
        return activityIDs[slot];
    }

    // The clip the activity's stance is held with, none while it holds none
    public void setHeldClip(int slot, AnimationClipHandle clip) {
        heldClips[slot] = clip;
    }

    public AnimationClipHandle getHeldClip(int slot) {
        return heldClips[slot];
    }

    // The entry of its household's ledger it holds in its hand, NONE for none
    public void setHeldEntry(int slot, int entry) {
        heldEntries[slot] = entry;
    }

    public int getHeldEntry(int slot) {
        return heldEntries[slot];
    }

    // Repair \\

    // A cell to mend, walked to afresh and not yet worked at — set once the mind is REPAIR, which starts the walk
    public void beginRepair(int slot, long chunkCoordinate, int cell) {
        repairChunkCoordinates[slot] = chunkCoordinate;
        repairCells[slot] = cell;
        repairSeconds[slot] = 0f;
    }

    public void advanceRepair(int slot, float deltaTime) {
        repairSeconds[slot] += deltaTime;
    }

    public void advanceSeek(int slot, float deltaTime) {
        seekSeconds[slot] -= deltaTime;
    }

    public void setSeekSeconds(int slot, float seconds) {
        seekSeconds[slot] = seconds;
    }

    // Mind \\

    // A change of mind ends any walk, its clock started afresh, and forgets the way and the fight it was in
    public void setMind(int slot, NpcMind mind) {

        if (minds[slot] == mind.ordinal())
            return;

        minds[slot] = (byte) mind.ordinal();
        walking[slot] = false;
        walkSeconds[slot] = 0f;
        paths[slot].clear();
        combats[slot].reset();
    }

    // A new foe, or none, forgets the way it was walking, the fight it was in and any fright of the last
    public void setFoe(int slot, EntityInstance foe) {

        if (foes[slot] == foe)
            return;

        foes[slot] = foe;
        frightened[slot] = false;
        paths[slot].clear();
        combats[slot].reset();
    }

    // Cause to fight a being, lasting some seconds
    public void provoke(int slot, EntityInstance provoker, float seconds) {
        provokers[slot] = provoker;
        provokedSeconds[slot] = seconds;
    }

    public void forgetProvocation(int slot) {
        provokers[slot] = null;
        provokedSeconds[slot] = 0f;
    }

    public void advanceSenses(int slot, float deltaTime) {

        perceptionSeconds[slot] -= deltaTime;

        if (provokers[slot] == null)
            return;

        provokedSeconds[slot] -= deltaTime;

        if (provokedSeconds[slot] <= 0f)
            forgetProvocation(slot);
    }

    public void restPerception(int slot, float seconds) {
        perceptionSeconds[slot] = seconds;
    }

    // Speech \\

    public void advanceSpeech(int slot, float deltaTime) {
        barkSeconds[slot] -= deltaTime;
        crySeconds[slot] -= deltaTime;
    }

    // Accessible \\

    public NpcHandle getNpcHandle(int slot) {
        return npcHandles[slot];
    }

    public EntityInstance getEntityInstance(int slot) {
        return entities[slot];
    }

    public long getHomeChunkCoordinate(int slot) {
        return homeChunkCoordinates[slot];
    }

    public WorldSpawnPaletteHandle getWorldSpawnPaletteHandle(int slot) {
        return spawnPalettes[slot];
    }

    public WorldSpawnStruct getWorldSpawnStruct(int slot) {
        return spawns[slot];
    }

    public float getHomeX(int slot) {
        return homeX[slot];
    }

    public float getHomeY(int slot) {
        return homeY[slot];
    }

    public float getHomeZ(int slot) {
        return homeZ[slot];
    }

    // True for one who roams the world, keeping to no place
    public boolean isRoaming(int slot) {
        return roles[slot] == (byte) NpcHouseholdRole.ROAMER.ordinal();
    }

    public short getRoamLivingID(int slot) {
        return roamLivingIDs[slot];
    }

    public int getRoamStream(int slot) {
        return roamStreams[slot];
    }

    public double getRoamPointX(int slot) {
        return roamPointX[slot];
    }

    public double getRoamPointZ(int slot) {
        return roamPointZ[slot];
    }

    public double getRoamEnd(int slot) {
        return roamEnds[slot];
    }

    public long getHomeIdentity(int slot) {
        return homeIdentities[slot];
    }

    public NpcHouseholdRole getRole(int slot) {
        return NpcHouseholdRole.VALUES[roles[slot]];
    }

    public boolean isYoung(int slot) {
        return young[slot];
    }

    public float getTargetX(int slot) {
        return targetX[slot];
    }

    public float getTargetZ(int slot) {
        return targetZ[slot];
    }

    public boolean isWalking(int slot) {
        return walking[slot];
    }

    public float getWalkSeconds(int slot) {
        return walkSeconds[slot];
    }

    public NpcMind getMind(int slot) {
        return NpcMind.VALUES[minds[slot]];
    }

    public EntityInstance getFoe(int slot) {
        return foes[slot];
    }

    public boolean hasFoe(int slot) {
        return foes[slot] != null;
    }

    // True while the being given still gives it cause to fight
    public boolean isProvokedBy(int slot, EntityInstance entity) {
        return provokers[slot] != null && provokers[slot] == entity;
    }

    public boolean isPerceptionDue(int slot) {
        return perceptionSeconds[slot] <= 0f;
    }

    public boolean isFrightened(int slot) {
        return frightened[slot];
    }

    public void setFrightened(int slot, boolean isFrightened) {
        frightened[slot] = isFrightened;
    }

    public EntityInstance getTalker(int slot) {
        return talkers[slot];
    }

    public void setTalker(int slot, EntityInstance talker) {
        talkers[slot] = talker;
    }

    public boolean isTalking(int slot) {
        return talkers[slot] != null;
    }

    public NpcChatStruct getChat(int slot) {
        return chats[slot];
    }

    public void setChat(int slot, NpcChatStruct chat) {
        chats[slot] = chat;
    }

    public boolean isBarkDue(int slot) {
        return barkSeconds[slot] <= 0f;
    }

    public void setBarkSeconds(int slot, float seconds) {
        barkSeconds[slot] = seconds;
    }

    public boolean isCryDue(int slot) {
        return crySeconds[slot] <= 0f;
    }

    public void setCrySeconds(int slot, float seconds) {
        crySeconds[slot] = seconds;
    }

    public long getRepairChunkCoordinate(int slot) {
        return repairChunkCoordinates[slot];
    }

    public int getRepairCell(int slot) {
        return repairCells[slot];
    }

    public float getRepairSeconds(int slot) {
        return repairSeconds[slot];
    }

    public float getSeekSeconds(int slot) {
        return seekSeconds[slot];
    }

    public PathStruct getPathStruct(int slot) {
        return paths[slot];
    }

    public NpcCombatStruct getNpcCombatStruct(int slot) {
        return combats[slot];
    }

    public boolean isFallen(int slot) {
        return fallen[slot];
    }

    public void setFallen(int slot, boolean isFallen) {
        fallen[slot] = isFallen;
    }

    public EntityInstance getKiller(int slot) {
        return killers[slot];
    }

    public void setKiller(int slot, EntityInstance killer) {
        killers[slot] = killer;
    }
}

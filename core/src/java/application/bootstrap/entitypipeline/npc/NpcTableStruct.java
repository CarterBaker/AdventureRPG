package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

public class NpcTableStruct extends StructPackage {

    /*
     * Every NPC living in the world as packed component arrays, one slot to each, swept by NpcManager and its branches
     * rather than held as one object apiece: what it is and the body it walks as, its home (the chunk, the world spawn
     * it came from and the point it keeps to, and for one of a household the home's identity and its place in the
     * family, and for one who roams the living it roams, the stream of it, the point it starts from and the day its
     * span there ends, and for one on a trip the trip and whether it is on the road), its journey through its day and
     * which of its household's things it holds in its hand, the two who bore it and its mate, its mind, foe and
     * provocation, who it talks with and the chat it shares, when it may next greet and cry out, the cell it mends, the
     * way it walks and the fight it is in, and whether it has fallen and to what. A slot stays the resident's for as
     * long as it lives, so a chat may name its two by slot; the live slots are kept packed for sweeping, a removed one
     * swapped out by the last, and freed slots are taken again before the arrays grow, each slot's path and fight
     * reused by whoever takes it next. Outside the pipeline a resident is known by its body, found again through
     * find().
     */

    // Slots
    private int capacity;
    private int[] live;
    private int[] liveIndices;
    private int liveCount;
    private int[] free;
    private int freeCount;
    private Reference2IntOpenHashMap<EntityInstance> entity2Slot;
    private Long2IntOpenHashMap identity2Slot;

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
    private NpcTripStruct[] trips;

    // Roam
    private short[] roamLivingIDs;
    private byte[] roamStreams;
    private double[] roamPointX;
    private double[] roamPointZ;
    private double[] roamEnds;

    // Roof
    private long[] blockChunkCoordinates;
    private long[] blocks;
    private boolean[] roofed;

    // Family
    private long[] parentIdentities;
    private long[] otherParentIdentities;
    private long[] mateIdentities;

    // Day
    private NpcJourneyStruct[] journeys;
    private float[] animationSeconds;
    private boolean[] seen;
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

    // Law
    private EntityInstance[] suspects;
    private EntityInstance[] wrongers;
    private NpcMind[] errands;
    private float[] wardSeconds;
    private boolean[] warded;

    // Repair
    private long[] repairChunkCoordinates;
    private int[] repairCells;
    private float[] repairSeconds;
    private float[] seekSeconds;

    // Way
    private float[] walkSeconds;
    private PathStruct[] paths;
    private NpcCombatStruct[] combats;

    // State
    private boolean[] fallen;
    private EntityInstance[] killers;
    private Vector3[] blows;
    private float[] severings;

    // Constructor \\

    public NpcTableStruct() {

        // Slots
        this.entity2Slot = new Reference2IntOpenHashMap<>();
        this.entity2Slot.defaultReturnValue(EntitySetting.NPC_TABLE_SLOT_NONE);
        this.identity2Slot = new Long2IntOpenHashMap();
        this.identity2Slot.defaultReturnValue(EntitySetting.NPC_TABLE_SLOT_NONE);

        allocate(EntitySetting.NPC_TABLE_CAPACITY);
    }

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
        this.trips = grow(trips, new NpcTripStruct[newCapacity]);

        // Roam
        this.roamLivingIDs = grow(roamLivingIDs, newCapacity);
        this.roamStreams = grow(roamStreams, newCapacity);
        this.roamPointX = grow(roamPointX, newCapacity);
        this.roamPointZ = grow(roamPointZ, newCapacity);
        this.roamEnds = grow(roamEnds, newCapacity);

        // Roof
        this.blockChunkCoordinates = grow(blockChunkCoordinates, newCapacity);
        this.blocks = grow(blocks, newCapacity);
        this.roofed = grow(roofed, newCapacity);

        // Family
        this.parentIdentities = grow(parentIdentities, newCapacity);
        this.otherParentIdentities = grow(otherParentIdentities, newCapacity);
        this.mateIdentities = grow(mateIdentities, newCapacity);

        // Day
        this.journeys = grow(journeys, new NpcJourneyStruct[newCapacity]);
        this.animationSeconds = grow(animationSeconds, newCapacity);
        this.seen = grow(seen, newCapacity);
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

        // Law
        this.suspects = grow(suspects, new EntityInstance[newCapacity]);
        this.wrongers = grow(wrongers, new EntityInstance[newCapacity]);
        this.errands = grow(errands, new NpcMind[newCapacity]);
        this.wardSeconds = grow(wardSeconds, newCapacity);
        this.warded = grow(warded, newCapacity);

        // Repair
        this.repairChunkCoordinates = grow(repairChunkCoordinates, newCapacity);
        this.repairCells = grow(repairCells, newCapacity);
        this.repairSeconds = grow(repairSeconds, newCapacity);
        this.seekSeconds = grow(seekSeconds, newCapacity);

        // Way
        this.walkSeconds = grow(walkSeconds, newCapacity);
        this.paths = grow(paths, new PathStruct[newCapacity]);
        this.combats = grow(combats, new NpcCombatStruct[newCapacity]);

        // State
        this.fallen = grow(fallen, newCapacity);
        this.killers = grow(killers, new EntityInstance[newCapacity]);
        this.blows = grow(blows, new Vector3[newCapacity]);
        this.severings = grow(severings, newCapacity);

        for (int slot = newCapacity - 1; slot >= oldCapacity; slot--) {
            journeys[slot] = new NpcJourneyStruct();
            paths[slot] = new PathStruct();
            combats[slot] = new NpcCombatStruct();
            blows[slot] = new Vector3();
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

    public int add(
            NpcHandle npcHandle,
            EntityInstance entityInstance,
            long homeChunkCoordinate,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct,
            float x,
            float y,
            float z) {

        if (freeCount == 0)
            allocate(capacity * EntitySetting.NPC_TABLE_GROWTH_FACTOR);

        int slot = free[--freeCount];

        live[liveCount] = slot;
        liveIndices[slot] = liveCount;
        liveCount++;
        entity2Slot.put(entityInstance, slot);
        identity2Slot.put(entityInstance.getConductHandle().getIdentity(), slot);

        // Internal
        npcHandles[slot] = npcHandle;
        entities[slot] = entityInstance;

        // Home
        homeChunkCoordinates[slot] = homeChunkCoordinate;
        spawnPalettes[slot] = worldSpawnPaletteHandle;
        spawns[slot] = worldSpawnStruct;
        homeX[slot] = x;
        homeY[slot] = y;
        homeZ[slot] = z;

        // Household
        homeIdentities[slot] = ProgressionSetting.IDENTITY_NONE;
        roles[slot] = (byte) NpcHouseholdRole.HOLDER.ordinal();
        young[slot] = false;
        trips[slot] = null;

        // Roam
        roamLivingIDs[slot] = EngineSetting.REGISTRY_RESERVED_ID;

        // Roof
        blockChunkCoordinates[slot] = EntitySetting.NPC_BLOCK_CHUNK_NONE;

        // Family
        parentIdentities[slot] = ProgressionSetting.IDENTITY_NONE;
        otherParentIdentities[slot] = ProgressionSetting.IDENTITY_NONE;
        mateIdentities[slot] = ProgressionSetting.IDENTITY_NONE;

        // Day
        journeys[slot].clear();
        animationSeconds[slot] = 0f;
        seen[slot] = false;
        activityIDs[slot] = EngineSetting.REGISTRY_RESERVED_ID;
        heldClips[slot] = null;
        heldEntries[slot] = EntitySetting.NPC_LEDGER_HOLDER_NONE;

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

        // Law
        suspects[slot] = null;
        wrongers[slot] = null;
        errands[slot] = null;
        wardSeconds[slot] = 0f;
        warded[slot] = false;

        // Repair
        repairChunkCoordinates[slot] = 0L;
        repairCells[slot] = 0;
        repairSeconds[slot] = 0f;
        seekSeconds[slot] = 0f;

        // Way
        walkSeconds[slot] = 0f;
        paths[slot].clear();
        combats[slot].reset();

        // State
        fallen[slot] = false;
        killers[slot] = null;

        return slot;
    }

    public void remove(int slot) {

        int index = liveIndices[slot];
        int last = live[--liveCount];

        live[index] = last;
        liveIndices[last] = index;
        free[freeCount++] = slot;
        entity2Slot.removeInt(entities[slot]);
        identity2Slot.remove(entities[slot].getConductHandle().getIdentity(), slot);

        npcHandles[slot] = null;
        entities[slot] = null;
        spawnPalettes[slot] = null;
        spawns[slot] = null;
        trips[slot] = null;
        foes[slot] = null;
        provokers[slot] = null;
        talkers[slot] = null;
        chats[slot] = null;
        killers[slot] = null;
        heldClips[slot] = null;
        suspects[slot] = null;
        wrongers[slot] = null;
    }

    public int getCount() {
        return liveCount;
    }

    public int get(int index) {
        return live[index];
    }

    public int find(EntityInstance entityInstance) {
        return entity2Slot.getInt(entityInstance);
    }

    public int find(long identity) {
        return identity2Slot.get(identity);
    }

    // Household \\

    public void join(int slot, long homeIdentity, NpcHouseholdRole role, boolean isYoung) {

        homeIdentities[slot] = homeIdentity;
        roles[slot] = (byte) role.ordinal();
        young[slot] = isYoung;
    }

    public void roam(int slot, short livingID, int stream, double pointX, double pointZ, double end) {

        homeIdentities[slot] = ProgressionSetting.IDENTITY_NONE;
        roles[slot] = (byte) NpcHouseholdRole.ROAMER.ordinal();
        young[slot] = false;
        roamLivingIDs[slot] = livingID;
        roamStreams[slot] = (byte) stream;
        roamPointX[slot] = pointX;
        roamPointZ[slot] = pointZ;
        roamEnds[slot] = end;
    }

    public void travel(int slot, NpcTripStruct npcTripStruct) {

        roam(slot, EngineSetting.REGISTRY_RESERVED_ID, 0, 0.0, 0.0, Double.POSITIVE_INFINITY);
        trips[slot] = npcTripStruct;
        spawnPalettes[slot] = null;
        spawns[slot] = null;
    }

    public void settle(
            int slot,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        spawnPalettes[slot] = worldSpawnPaletteHandle;
        spawns[slot] = worldSpawnStruct;
        roamLivingIDs[slot] = EngineSetting.REGISTRY_RESERVED_ID;
    }

    public void setTrip(int slot, NpcTripStruct npcTripStruct) {
        trips[slot] = npcTripStruct;
    }

    public void rehome(int slot, long chunkCoordinate, float x, float y, float z) {

        homeChunkCoordinates[slot] = chunkCoordinate;
        homeX[slot] = x;
        homeY[slot] = y;
        homeZ[slot] = z;
    }

    public void setRole(int slot, NpcHouseholdRole role) {
        roles[slot] = (byte) role.ordinal();
    }

    // Family \\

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

    public boolean isChildOf(int slot, long identity) {
        return identity != ProgressionSetting.IDENTITY_NONE
                && (parentIdentities[slot] == identity || otherParentIdentities[slot] == identity);
    }

    public boolean isSiblingOf(int slot, int other) {
        return isChildOf(other, parentIdentities[slot]) || isChildOf(other, otherParentIdentities[slot]);
    }

    // Day \\

    public void setActivityID(int slot, short activityID) {
        activityIDs[slot] = activityID;
    }

    public short getActivityID(int slot) {
        return activityIDs[slot];
    }

    public void setHeldClip(int slot, AnimationClipHandle animationClipHandle) {
        heldClips[slot] = animationClipHandle;
    }

    public AnimationClipHandle getHeldClip(int slot) {
        return heldClips[slot];
    }

    public void setHeldEntry(int slot, int entry) {
        heldEntries[slot] = entry;
    }

    public int getHeldEntry(int slot) {
        return heldEntries[slot];
    }

    // Walk \\

    public void advanceAnimation(int slot, float deltaTime) {
        animationSeconds[slot] += deltaTime;
    }

    public void restAnimation(int slot) {
        animationSeconds[slot] = 0f;
    }

    public void see(int slot) {
        seen[slot] = true;
    }

    public boolean takeSeen(int slot) {

        boolean taken = seen[slot];

        seen[slot] = false;

        return taken;
    }

    public void stepTo(int slot, long chunkCoordinate, long block, boolean roofedThere) {

        blockChunkCoordinates[slot] = chunkCoordinate;
        blocks[slot] = block;
        roofed[slot] = roofedThere;
    }

    public boolean isStandingAt(int slot, long chunkCoordinate, long block) {
        return blockChunkCoordinates[slot] == chunkCoordinate && blocks[slot] == block;
    }

    public boolean isRoofed(int slot) {
        return roofed[slot];
    }

    public float getAnimationSeconds(int slot) {
        return animationSeconds[slot];
    }

    public void advanceWalk(int slot, float deltaTime) {
        walkSeconds[slot] += deltaTime;
    }

    // Repair \\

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

    public void setMind(int slot, NpcMind mind) {

        if (minds[slot] == mind.ordinal())
            return;

        minds[slot] = (byte) mind.ordinal();
        walkSeconds[slot] = 0f;
        paths[slot].clear();
        combats[slot].reset();
    }

    public void setFoe(int slot, EntityInstance entityInstance) {

        if (foes[slot] == entityInstance)
            return;

        foes[slot] = entityInstance;
        frightened[slot] = false;
        paths[slot].clear();
        combats[slot].reset();
    }

    public void provoke(int slot, EntityInstance entityInstance, float seconds) {

        provokers[slot] = entityInstance;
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

    // Law \\

    public void ward(int slot, EntityInstance entityInstance, float seconds) {

        suspects[slot] = entityInstance;
        wardSeconds[slot] = seconds;
        warded[slot] = false;
    }

    public void warn(int slot, float seconds) {

        wardSeconds[slot] = seconds;
        warded[slot] = true;
    }

    public void advanceWard(int slot, float deltaTime) {
        wardSeconds[slot] -= deltaTime;
    }

    public void setWronger(int slot, EntityInstance entityInstance) {
        wrongers[slot] = entityInstance;
    }

    public void setErrand(int slot, NpcMind mind) {
        errands[slot] = mind;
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

    public boolean isRoaming(int slot) {
        return roles[slot] == (byte) NpcHouseholdRole.ROAMER.ordinal();
    }

    public NpcTripStruct getTrip(int slot) {
        return trips[slot];
    }

    public boolean isTravelling(int slot) {
        return isRoaming(slot) && trips[slot] != null;
    }

    public boolean isWalkingOut(int slot, long window) {
        return trips[slot] != null && trips[slot].isWalking(window);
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

    public NpcJourneyStruct getJourney(int slot) {
        return journeys[slot];
    }

    public boolean isPlaced(int slot) {
        return journeys[slot].isPlaced();
    }

    public boolean isWalking(int slot) {
        return !journeys[slot].isArrived();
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

    public boolean isProvokedBy(int slot, EntityInstance entityInstance) {
        return provokers[slot] != null && provokers[slot] == entityInstance;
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

    public void setTalker(int slot, EntityInstance entityInstance) {
        talkers[slot] = entityInstance;
    }

    public boolean isTalking(int slot) {
        return talkers[slot] != null;
    }

    public NpcChatStruct getChat(int slot) {
        return chats[slot];
    }

    public void setChat(int slot, NpcChatStruct npcChatStruct) {
        chats[slot] = npcChatStruct;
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

    public void fall(int slot, EntityInstance killerEntityInstance, Vector3 blow, float severing) {

        fallen[slot] = true;
        killers[slot] = killerEntityInstance;
        blows[slot].set(blow);
        severings[slot] = severing;
    }

    public EntityInstance getKiller(int slot) {
        return killers[slot];
    }

    public Vector3 getBlow(int slot) {
        return blows[slot];
    }

    public float getSevering(int slot) {
        return severings[slot];
    }

    public EntityInstance getSuspect(int slot) {
        return suspects[slot];
    }

    public EntityInstance getWronger(int slot) {
        return wrongers[slot];
    }

    public boolean hasErrand(int slot) {
        return errands[slot] != null;
    }

    public NpcMind getErrand(int slot) {
        return errands[slot];
    }

    public boolean isWardOver(int slot) {
        return wardSeconds[slot] <= 0f;
    }

    public boolean isWarded(int slot) {
        return warded[slot];
    }
}

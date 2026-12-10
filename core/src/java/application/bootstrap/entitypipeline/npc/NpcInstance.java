package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;

public class NpcInstance extends InstancePackage {

    /*
     * One NPC living in the world, spawned by NpcManager: its definition, the
     * entity it walks as, the chunk it lives in and the world spawn it came
     * from, which its fall takes out of that spawn's palette so the spot stays
     * empty. Home is the middle of the block its spot names, local to its home
     * chunk. It walks to targets about home, measured in the same frame, idles
     * between walks, and counts how long a walk has gone on so one it cannot
     * finish is given up. Its mind is what it is set on doing, its foe the
     * being it fights or flees, and its provoker whatever last gave it cause
     * to fight, for as long as that cause lasts; it looks about whenever its
     * perception comes due. It walks every way it goes by its path, and keeps
     * the fight in progress in its combat struct; a new mind or a new foe
     * starts both afresh. While a being talks with it, it stands and attends
     * to that talker, and a foe it has been frightened of is fled rather than
     * fought for as long as it stays its foe. A resident chatting with another
     * points at the chat they share, and it counts down to when it may next
     * greet a passer-by and next cry out when struck. A resident set on mending its
     * village keeps the cell it mends, by its chunk and place, and how long it
     * has worked at it, and counts down to when it next looks for damage. A
     * fallen NPC remembers what felled it, whose luck its loot is drawn by.
     */

    // Internal
    private NpcHandle npcHandle;
    private EntityInstance entityInstance;

    // Home
    private long homeChunkCoordinate;
    private WorldSpawnPaletteHandle worldSpawnPaletteHandle;
    private WorldSpawnStruct worldSpawnStruct;
    private Vector3 homePosition;

    // Wander
    private Vector3 wanderTarget;
    private boolean walking;
    private float idleSeconds;
    private float walkSeconds;

    // Mind
    private NpcMind mind;
    private EntityInstance foe;
    private EntityInstance provoker;
    private float provokedSeconds;
    private float perceptionSeconds;
    private boolean frightened;

    // Talk
    private EntityInstance talker;
    private NpcChatStruct chat;

    // Speech
    private float barkSeconds;
    private float crySeconds;

    // Repair — the cell it mends, packed through ChunkEditCellUtility in its chunk's axes, and the time worked
    private long repairChunkCoordinate;
    private int repairCell;
    private float repairSeconds;
    private float seekSeconds;

    // Way
    private PathStruct pathStruct;
    private NpcCombatStruct npcCombatStruct;

    // State
    private boolean fallen;
    private EntityInstance killer;

    // Internal \\

    @Override
    protected void create() {

        // Home
        this.homePosition = new Vector3();

        // Wander
        this.wanderTarget = new Vector3();

        // Way
        this.pathStruct = new PathStruct();
        this.npcCombatStruct = new NpcCombatStruct();
    }

    // Constructor \\

    public void constructor(
            NpcHandle npcHandle,
            EntityInstance entityInstance,
            long homeChunkCoordinate,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        // Internal
        this.npcHandle = npcHandle;
        this.entityInstance = entityInstance;

        // Home
        this.homeChunkCoordinate = homeChunkCoordinate;
        this.worldSpawnPaletteHandle = worldSpawnPaletteHandle;
        this.worldSpawnStruct = worldSpawnStruct;
        this.homePosition.set(
                worldSpawnStruct.getBlockX() + 0.5f,
                worldSpawnStruct.getBlockY(),
                worldSpawnStruct.getBlockZ() + 0.5f);

        // Wander
        this.wanderTarget.set(homePosition);
        this.walking = false;
        this.idleSeconds = 0f;
        this.walkSeconds = 0f;

        // Mind
        this.mind = NpcMind.CALM;
        this.foe = null;
        this.provoker = null;
        this.provokedSeconds = 0f;
        this.perceptionSeconds = 0f;
        this.frightened = false;

        // Talk
        this.talker = null;
        this.chat = null;

        // Speech
        this.barkSeconds = 0f;
        this.crySeconds = 0f;

        // Repair
        this.repairChunkCoordinate = 0L;
        this.repairCell = 0;
        this.repairSeconds = 0f;
        this.seekSeconds = 0f;

        // Way
        this.pathStruct.clear();
        this.npcCombatStruct.reset();

        // State
        this.fallen = false;
    }

    // Wander \\

    // A walk toward a target, its clock started afresh and the way to it still to be found
    public void beginWalk(float targetX, float targetZ) {

        wanderTarget.set(targetX, homePosition.y, targetZ);
        walking = true;
        walkSeconds = 0f;
        pathStruct.clear();
    }

    // A walk ended, and the time to stand before the next
    public void beginIdle(float seconds) {

        walking = false;
        idleSeconds = seconds;
    }

    public void advanceWalk(float deltaTime) {
        walkSeconds += deltaTime;
    }

    public void advanceIdle(float deltaTime) {
        idleSeconds -= deltaTime;
    }

    // Repair \\

    // A cell to mend, walked to afresh and not yet worked at — set once the mind is REPAIR, which starts the walk
    public void beginRepair(long chunkCoordinate, int cell) {
        this.repairChunkCoordinate = chunkCoordinate;
        this.repairCell = cell;
        this.repairSeconds = 0f;
    }

    public void advanceRepair(float deltaTime) {
        repairSeconds += deltaTime;
    }

    public void advanceSeek(float deltaTime) {
        seekSeconds -= deltaTime;
    }

    public void setSeekSeconds(float seekSeconds) {
        this.seekSeconds = seekSeconds;
    }

    // Mind \\

    // A change of mind ends any walk, its clock started afresh, and forgets the way and the fight it was in
    public void setMind(NpcMind mind) {

        if (this.mind == mind)
            return;

        this.mind = mind;
        walking = false;
        walkSeconds = 0f;
        pathStruct.clear();
        npcCombatStruct.reset();
    }

    // A new foe, or none, forgets the way it was walking, the fight it was in and any fright of the last
    public void setFoe(EntityInstance foe) {

        if (this.foe == foe)
            return;

        this.foe = foe;
        frightened = false;
        pathStruct.clear();
        npcCombatStruct.reset();
    }

    // Cause to fight a being, lasting some seconds
    public void provoke(EntityInstance provoker, float seconds) {
        this.provoker = provoker;
        this.provokedSeconds = seconds;
    }

    public void forgetProvocation() {
        provoker = null;
        provokedSeconds = 0f;
    }

    public void advanceSenses(float deltaTime) {

        perceptionSeconds -= deltaTime;

        if (provoker == null)
            return;

        provokedSeconds -= deltaTime;

        if (provokedSeconds <= 0f)
            forgetProvocation();
    }

    public void restPerception(float seconds) {
        perceptionSeconds = seconds;
    }

    // Accessible \\

    public NpcHandle getNpcHandle() {
        return npcHandle;
    }

    public EntityInstance getEntityInstance() {
        return entityInstance;
    }

    public long getHomeChunkCoordinate() {
        return homeChunkCoordinate;
    }

    public WorldSpawnPaletteHandle getWorldSpawnPaletteHandle() {
        return worldSpawnPaletteHandle;
    }

    public WorldSpawnStruct getWorldSpawnStruct() {
        return worldSpawnStruct;
    }

    public Vector3 getHomePosition() {
        return homePosition;
    }

    public Vector3 getWanderTarget() {
        return wanderTarget;
    }

    public boolean isWalking() {
        return walking;
    }

    public float getIdleSeconds() {
        return idleSeconds;
    }

    public float getWalkSeconds() {
        return walkSeconds;
    }

    public NpcMind getMind() {
        return mind;
    }

    public EntityInstance getFoe() {
        return foe;
    }

    public boolean hasFoe() {
        return foe != null;
    }

    // True while the being given still gives it cause to fight
    public boolean isProvokedBy(EntityInstance entity) {
        return provoker != null && provoker == entity;
    }

    public boolean isPerceptionDue() {
        return perceptionSeconds <= 0f;
    }

    public boolean isFrightened() {
        return frightened;
    }

    public void setFrightened(boolean frightened) {
        this.frightened = frightened;
    }

    public EntityInstance getTalker() {
        return talker;
    }

    public void setTalker(EntityInstance talker) {
        this.talker = talker;
    }

    public NpcChatStruct getChat() {
        return chat;
    }

    public void setChat(NpcChatStruct chat) {
        this.chat = chat;
    }

    public void advanceSpeech(float deltaTime) {
        this.barkSeconds -= deltaTime;
        this.crySeconds -= deltaTime;
    }

    public boolean isBarkDue() {
        return barkSeconds <= 0f;
    }

    public void setBarkSeconds(float barkSeconds) {
        this.barkSeconds = barkSeconds;
    }

    public boolean isCryDue() {
        return crySeconds <= 0f;
    }

    public void setCrySeconds(float crySeconds) {
        this.crySeconds = crySeconds;
    }

    public boolean isTalking() {
        return talker != null;
    }

    public long getRepairChunkCoordinate() {
        return repairChunkCoordinate;
    }

    public int getRepairCell() {
        return repairCell;
    }

    public float getRepairSeconds() {
        return repairSeconds;
    }

    public float getSeekSeconds() {
        return seekSeconds;
    }

    public PathStruct getPathStruct() {
        return pathStruct;
    }

    public NpcCombatStruct getNpcCombatStruct() {
        return npcCombatStruct;
    }

    public boolean isFallen() {
        return fallen;
    }

    public EntityInstance getKiller() {
        return killer;
    }

    public void setKiller(EntityInstance killer) {
        this.killer = killer;
    }

    public void setFallen(boolean fallen) {
        this.fallen = fallen;
    }
}

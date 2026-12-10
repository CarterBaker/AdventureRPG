package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.util.DialogueAction;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcManager extends ManagerPackage {

    /*
     * Owns the NPC palette and every NPC living in the world; spawnResidents()
     * and despawnResidents() are the one way residents enter and leave it, as
     * the items of the chunk they live in come into and go out of the world. A
     * resident comes in standing in the block its spot names, as an entity of
     * its template, known by an identity drawn from its spot, its level drawn
     * from its definition's range and its gender from its race's, both by that
     * identity so it is the same each time it returns; it is raised to that
     * level in its profession through ProgressionManager, given its traits,
     * name and resting moods through DialogueManager, bound to every resident
     * already in the world that its definition or theirs binds it to, its
     * skin and hair drawn from its race's palettes, and dressed and armed from its gear
     * tables at its own level and luck, anything drawn that no free slot is
     * made for left behind. Each frame every resident whose chunk has
     * generated takes stock of the beings about it through
     * NpcPerceptionBranch, which settles its mind, and that mind writes what
     * it wants into its input exactly as the player's keys and mouse would: a
     * calm one wanders through NpcWanderBranch, or mends its village through
     * NpcRepairBranch when a building of it is broken, a fighting or fleeing
     * one fights or runs through NpcCombatBranch, and one whose fight is over
     * walks home, every way walked through NpcSteerBranch along the paths
     * PathfindingManager finds. It then moves, animates and fights exactly as
     * the player does, through MovementManager and CombatManager.control().
     * alarm() hears every blow that lands from a source, provoking the struck
     * resident and any near enough that defends the struck, and overhear()
     * hears every word that moves a resident's regard for whoever spoke it,
     * moving the regard of those in earshot who think well of that resident.
     * A resident a being talks with, between beginTalk() and endTalk(),
     * stands and attends to it while calm; confront() turns it on that being
     * and frighten() sets it running from it, as its own reply decides;
     * act() is the one way any reply's action is carried out, whoever spoke.
     * Residents also talk among themselves through NpcChatBranch, each line
     * held as the player's talk is, and call out through NpcSpeechBranch —
     * greeting a player they see, crying out when struck — every such line
     * hung over the speaker's head for a while, read through getSpeeches().
     * A resident brought
     * to no health falls through defeat(): at the end of the frame it scatters
     * everything it carried and one draw of its loot table at its level and by
     * the luck of whatever felled it, and leaves the world, its spot left
     * empty for as long as the chunk keeps its items. Every NPC is resolved in
     * awake(), before any chunk generates. NPC IDs are assigned in
     * registration order. While held — a recording plays back in their
     * stead — residents still come and go with their chunks but neither think
     * nor move, and are not drawn. While the game is paused they wait where
     * they stand, drawn as they were.
     */

    // Internal
    private EntityManager entityManager;
    private LootTableManager lootTableManager;
    private MovementManager movementManager;
    private CombatManager combatManager;
    private ProjectileManager projectileManager;
    private WorldStreamManager worldStreamManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;

    // Branches
    private NpcSteerBranch npcSteerBranch;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcWanderBranch npcWanderBranch;
    private NpcCombatBranch npcCombatBranch;
    private NpcRepairBranch npcRepairBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcChatBranch npcChatBranch;

    // Palette
    private Object2IntOpenHashMap<String> npcName2NpcID;
    private ObjectArrayList<NpcHandle> npcID2NpcHandle;

    // Residents
    private ObjectArrayList<NpcInstance> residents;
    private boolean held;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;
    private Vector3 positionScratch;
    private Vector3 velocityScratch;
    private Vector3 spinScratch;
    private Quaternion orientationScratch;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.npcName2NpcID = RegistryUtility.createNameIndex();
        this.npcID2NpcHandle = RegistryUtility.createPalette();
        create(NpcLoader.class);

        // Branches
        this.npcSteerBranch = create(NpcSteerBranch.class);
        this.npcPerceptionBranch = create(NpcPerceptionBranch.class);
        this.npcWanderBranch = create(NpcWanderBranch.class);
        this.npcCombatBranch = create(NpcCombatBranch.class);
        this.npcRepairBranch = create(NpcRepairBranch.class);
        this.npcSpeechBranch = create(NpcSpeechBranch.class);
        this.npcChatBranch = create(NpcChatBranch.class);

        // Systems
        create(NpcRenderSystem.class);

        // Residents
        this.residents = new ObjectArrayList<>();

        // Scratch
        this.itemScratch = new ObjectArrayList<>();
        this.positionScratch = new Vector3();
        this.velocityScratch = new Vector3();
        this.spinScratch = new Vector3();
        this.orientationScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.movementManager = get(MovementManager.class);
        this.combatManager = get(CombatManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Update \\

    @Override
    protected void update() {

        if (held || clockManager.isPaused())
            return;

        float deltaTime = internal.getDeltaTime();

        for (int i = residents.size() - 1; i >= 0; i--) {

            NpcInstance resident = residents.get(i);

            if (resident.isFallen()) {
                fall(resident);
                residents.remove(i);
                continue;
            }

            if (isGenerated(resident.getEntityInstance()))
                step(resident, deltaTime);
        }

        npcSpeechBranch.advance(deltaTime);
        npcChatBranch.advance(deltaTime);
    }

    // The resident's mind writes its input, and its body moves, animates and fights by it exactly as the player's does
    private void step(NpcInstance resident, float deltaTime) {

        EntityInstance entity = resident.getEntityInstance();
        EntityInputHandle input = entity.getEntityInputHandle();

        npcPerceptionBranch.perceive(resident, deltaTime);
        input.clear();
        think(resident, deltaTime);

        movementManager.writeMovementState(entity, combatManager.isSlowed(entity), combatManager.isAttacking(entity));
        movementManager.move(entity);
        entity.updateAnimation(deltaTime);
        combatManager.control(entity);
    }

    private void think(NpcInstance resident, float deltaTime) {
        switch (resident.getMind()) {
            case CALM -> rest(resident, deltaTime);
            case FIGHT -> npcCombatBranch.fight(resident, deltaTime);
            case FLEE -> npcCombatBranch.flee(resident, deltaTime);
            case RETURN -> npcWanderBranch.returnHome(resident, deltaTime);
            case REPAIR -> npcRepairBranch.repair(resident, deltaTime);
        }
    }

    // A calm resident attends to whoever talks with it, takes up any mending its village needs, and wanders otherwise
    private void rest(NpcInstance resident, float deltaTime) {

        if (resident.isTalking()) {
            npcWanderBranch.attend(resident);
            return;
        }

        if (npcRepairBranch.seek(resident, deltaTime))
            return;

        npcWanderBranch.wander(resident, deltaTime);
    }

    // True while the chunk the entity stands in has generated, so it has ground to walk on
    private boolean isGenerated(EntityInstance entity) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(
                entity.getWorldPositionStruct().getChunkCoordinate());

        return chunk != null && chunk.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA);
    }

    // Management \\

    short registerNpcName(String npcName) {
        return (short) RegistryUtility.registerID(
                npcName2NpcID, npcID2NpcHandle, npcName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addNpcHandle(NpcHandle npcHandle) {

        short npcID = npcHandle.getNpcID();

        if (npcID2NpcHandle.get(npcID) != null)
            throwException("Duplicate NPC name: '" + npcHandle.getNpcName() + "' was registered more than once");

        npcID2NpcHandle.set(npcID, npcHandle);
    }

    // On-Demand \\

    public void request(String npcName) {
        ((NpcLoader) internalLoader).request(npcName);
    }

    // Residents \\

    // Main thread — every spot recorded in a chunk whose items just came into the world gets its NPC
    public void spawnResidents(ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < EngineSetting.WORLD_HEIGHT; i++) {

            if (!subChunks[i].hasWorldSpawns())
                continue;

            WorldSpawnPaletteHandle palette = subChunks[i].getWorldSpawnPaletteHandle();
            ObjectArrayList<WorldSpawnStruct> spawns = palette.getSpawns();

            for (int j = 0; j < spawns.size(); j++)
                spawnResident(chunkInstance, palette, spawns.get(j));
        }
    }

    // Main thread — every NPC living in a chunk whose items just left the world leaves with them; one that fell
    // first leaves its spot empty as it goes
    public void despawnResidents(long chunkCoordinate) {

        for (int i = residents.size() - 1; i >= 0; i--) {

            NpcInstance resident = residents.get(i);

            if (resident.getHomeChunkCoordinate() != chunkCoordinate)
                continue;

            if (resident.isFallen())
                resident.getWorldSpawnPaletteHandle().removeSpawn(resident.getWorldSpawnStruct());

            leave(resident);
            entityManager.despawnEntity(resident.getEntityInstance());
            residents.remove(i);
        }
    }

    // The NPC stands in the middle of its spot's block, varied in look and dressed from its gear
    private void spawnResident(ChunkInstance chunkInstance, WorldSpawnPaletteHandle palette, WorldSpawnStruct spawn) {

        NpcHandle npcHandle = getNpcHandleFromNpcID(spawn.getNpcID());

        positionScratch.set(spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ());

        EntityInstance entity = entityManager.spawnEntity(
                entityManager.getEntityHandleFromTemplateID(npcHandle.getEntityTemplateID()),
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                positionScratch);
        Vector3 size = entity.getSize();

        entity.getWorldPositionStruct().getPosition().add(0.5f - size.x * 0.5f, 0f, 0.5f - size.z * 0.5f);
        WorldPositionUtility.settleChunk(entity.getWorldHandle(), entity.getWorldPositionStruct());

        raise(entity, npcHandle, IdentityUtility.fromSpawn(
                chunkInstance.getCoordinate(), spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ()));
        varyAppearance(entity);
        dress(entity, npcHandle);

        NpcInstance resident = create(NpcInstance.class);
        resident.constructor(npcHandle, entity, chunkInstance.getCoordinate(), palette, spawn);

        for (int i = 0; i < residents.size(); i++)
            npcPerceptionBranch.bond(resident, residents.get(i));

        residents.add(resident);
    }

    // Known by its spawn's identity, its gender and level drawn by that identity, raised in its profession and
    // given its nature
    private void raise(EntityInstance entity, NpcHandle npcHandle, long identity) {

        RaceData raceData = entity.getRaceData();
        int levelSpan = npcHandle.getLevelMax() - npcHandle.getLevelMin() + 1;
        int level = npcHandle.getLevelMin()
                + Math.min(levelSpan - 1, (int) (BiomeFieldUtility.hash01(identity ^ EngineSetting.NPC_LEVEL_SALT)
                        * levelSpan));
        int genderIndex = Math.min(
                raceData.getGenderCount() - 1,
                (int) (BiomeFieldUtility.hash01(identity ^ EngineSetting.NPC_GENDER_SALT)
                        * raceData.getGenderCount()));

        progressionManager.identify(entity, identity);
        entity.setGenderID(raceData.getGenderID(genderIndex));
        progressionManager.raiseBeing(entity, level, npcHandle.getProfessionID());
        dialogueManager.disposeBeing(
                entity, npcHandle.getTraitIDs(), npcHandle.getTraitPoolIDs(), npcHandle.getTraitDraws(), identity);
    }

    // Every color drawn from the race's palettes and every shape nudged off its gender's start, so no two residents look
    // quite alike
    private void varyAppearance(EntityInstance entity) {

        if (!entity.hasAppearance())
            return;

        AppearanceData appearanceData = entity.getRaceData().getAppearanceData();
        AppearanceHandle appearanceHandle = entity.getAppearanceHandle();

        for (SkinnedColor skinnedColor : SkinnedColor.VALUES) {
            Color color = drawColor(appearanceData.getPalette(skinnedColor));
            appearanceHandle.setColor(skinnedColor, color.r, color.g, color.b);
        }

        for (int i = 0; i < appearanceData.getShapeCount(); i++) {

            if (!appearanceData.getShape(i).isShownToPlayer())
                continue;

            float min = appearanceData.getShapeMin(entity.getGenderID(), i);
            float max = appearanceData.getShapeMax(entity.getGenderID(), i);
            float spread = (max - min) * EngineSetting.NPC_SHAPE_VARIATION;
            float offset = (ThreadLocalRandom.current().nextFloat() * 2f - 1f) * spread;

            appearanceHandle.setShapeValue(i, Math.clamp(appearanceHandle.getShapeValue(i) + offset, min, max));
        }
    }

    private Color drawColor(Color[] palette) {
        return palette[ThreadLocalRandom.current().nextInt(palette.length)];
    }

    // Every gear table drawn once at the resident's level and luck, and every item drawn put on where it is worn
    private void dress(EntityInstance entity, NpcHandle npcHandle) {

        short[] gearTableIDs = npcHandle.getGearTableIDs();
        InventoryHandle inventoryHandle = entity.getInventoryHandle();
        float luck = entity.getStat(statManager.getLuckStatID());

        for (int i = 0; i < gearTableIDs.length; i++) {

            itemScratch.clear();
            lootTableManager.drawLoot(
                    gearTableIDs[i], ThreadLocalRandom.current().nextLong(), entity.getLevel(), luck, itemScratch);

            for (int j = 0; j < itemScratch.size(); j++)
                inventoryHandle.wear(itemScratch.get(j));
        }

        itemScratch.clear();
    }

    // Defeat \\

    // True when the entity is a resident, which falls at the end of the frame remembering what felled it, if
    // anything — anything else is left to its own context
    public boolean defeat(EntityInstance entityInstance, EntityInstance killer) {

        NpcInstance resident = findResident(entityInstance);

        if (resident == null)
            return false;

        resident.setFallen(true);
        resident.setKiller(killer);

        return true;
    }

    // Everything the resident carried and one draw of its loot table are thrown clear of it, its spot is left empty
    // and it leaves the world
    private void fall(NpcInstance resident) {

        EntityInstance entity = resident.getEntityInstance();
        NpcHandle npcHandle = resident.getNpcHandle();

        itemScratch.clear();
        collectCarried(entity.getInventoryHandle());

        if (npcHandle.hasLoot())
            lootTableManager.drawLoot(
                    npcHandle.getLootTableID(),
                    ThreadLocalRandom.current().nextLong(),
                    entity.getLevel(),
                    resolveKillerLuck(resident),
                    itemScratch);

        for (int i = 0; i < itemScratch.size(); i++)
            throwDrop(entity, itemScratch.get(i), i, itemScratch.size());

        itemScratch.clear();

        resident.getWorldSpawnPaletteHandle().removeSpawn(resident.getWorldSpawnStruct());
        leave(resident);
        entityManager.despawnEntity(entity);
    }

    // A resident leaving the world ends any chat it was in and stops saying whatever it was saying
    private void leave(NpcInstance resident) {

        if (resident.getChat() != null)
            npcChatBranch.end(resident.getChat());

        npcSpeechBranch.silence(resident.getEntityInstance());
    }

    // The luck of whatever felled the resident, none when nothing did or it has since left the world
    private float resolveKillerLuck(NpcInstance resident) {

        EntityInstance killer = resident.getKiller();

        return killer != null ? killer.getStat(statManager.getLuckStatID()) : 0f;
    }

    private void collectCarried(InventoryHandle inventoryHandle) {

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES)
            if (inventoryHandle.hasItem(equipmentSlot))
                itemScratch.add(inventoryHandle.unequip(equipmentSlot));
    }

    // One item thrown up and out from the resident's middle, each drop at its own share of a full turn
    private void throwDrop(EntityInstance entity, ItemInstance itemInstance, int index, int count) {

        Vector3 position = entity.getWorldPositionStruct().getPosition();
        Vector3 size = entity.getSize();
        float angle = (float) (index * Math.PI * 2.0 / count);
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);

        positionScratch.set(
                position.x + size.x * 0.5f,
                position.y + EngineSetting.NPC_DROP_LIFT_BLOCKS,
                position.z + size.z * 0.5f);
        velocityScratch.set(
                cos * EngineSetting.NPC_DROP_SPREAD_SPEED,
                EngineSetting.NPC_DROP_LIFT_SPEED,
                sin * EngineSetting.NPC_DROP_SPREAD_SPEED);
        spinScratch.set(sin, 0f, cos);
        orientationScratch.set(1f, 0f, 0f, 0f);

        projectileManager.drop(
                entity,
                itemInstance,
                entity.getWorldPositionStruct().getChunkCoordinate(),
                positionScratch,
                velocityScratch,
                spinScratch,
                EngineSetting.NPC_DROP_SPIN_RATE,
                orientationScratch);
    }

    // Alarm \\

    // A blow landed by a source on a target, the share of the target's health it took — the struck resident is
    // provoked by it, and every other resident that defends may take the struck one's side
    public void alarm(EntityInstance source, EntityInstance target, float share) {

        if (source == target)
            return;

        NpcInstance struck = findResident(target);

        if (struck != null && !struck.isFallen()) {
            npcPerceptionBranch.provoke(struck, source, findResident(source));
            npcSpeechBranch.cry(struck, source);
        }

        for (int i = 0; i < residents.size(); i++) {

            NpcInstance resident = residents.get(i);

            if (resident != struck && !resident.isFallen())
                npcPerceptionBranch.defend(resident, source, target, share);
        }
    }

    // Talk \\

    public void beginTalk(NpcInstance resident, EntityInstance talker) {
        resident.setTalker(talker);
    }

    public void endTalk(NpcInstance resident) {
        resident.setTalker(null);
    }

    // What a resident's reply does besides being said, toward the being it answered — true when it ends the talk
    public boolean act(NpcInstance resident, EntityInstance other, DialogueAction action) {
        return switch (action) {
            case NONE -> false;
            case LEAVE -> true;
            case ATTACK -> {
                confront(resident, other);
                yield true;
            }
            case FLEE -> {
                frighten(resident, other);
                yield true;
            }
        };
    }

    // A chat between residents broken off, as when a player butts in
    public void endChat(NpcChatStruct chat) {
        npcChatBranch.end(chat);
    }

    // Every line hanging over a being's head, free slots among them
    public NpcSpeechStruct[] getSpeeches() {
        return npcSpeechBranch.getSpeeches();
    }

    // The resident turns on the being it was talking with
    public void confront(NpcInstance resident, EntityInstance talker) {
        npcPerceptionBranch.confront(resident, talker);
    }

    // The resident runs from the being it was talking with
    public void frighten(NpcInstance resident, EntityInstance talker) {
        npcPerceptionBranch.frighten(resident, talker);
    }

    // Something said by a speaker to a listener that moved the listener's regard for the speaker by an amount —
    // every other resident in earshot that thinks well of the listener is moved the same way, by less
    public void overhear(EntityInstance speaker, EntityInstance listener, float amount) {

        if (amount == 0f)
            return;

        for (int i = 0; i < residents.size(); i++)
            if (!residents.get(i).isFallen())
                npcPerceptionBranch.overhear(residents.get(i), speaker, listener, amount);
    }

    // The resident an entity is, none when it is no resident
    public NpcInstance findResident(EntityInstance entityInstance) {

        for (int i = 0; i < residents.size(); i++)
            if (residents.get(i).getEntityInstance() == entityInstance)
                return residents.get(i);

        return null;
    }

    // The resident nearest a being in its world that stands at peace, of whatever kind, none when there is none
    public NpcInstance findNearestResident(EntityInstance entityInstance) {

        NpcInstance nearest = null;
        float nearestDistance = Float.POSITIVE_INFINITY;

        for (int i = 0; i < residents.size(); i++) {

            NpcInstance resident = residents.get(i);

            if (resident.isFallen() || !resident.getMind().isPeaceful()
                    || resident.getEntityInstance().getWorldHandle() != entityInstance.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(resident, entityInstance);

            if (distance >= nearestDistance)
                continue;

            nearest = resident;
            nearestDistance = distance;
        }

        return nearest;
    }

    // Hold \\

    public void setHeld(boolean held) {
        this.held = held;
    }

    public boolean isHeld() {
        return held;
    }

    // Accessible \\

    public ObjectArrayList<NpcInstance> getResidents() {
        return residents;
    }

    public boolean hasNpc(String npcName) {
        return RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName) != null;
    }

    public NpcHandle getNpcHandleFromNpcName(String npcName) {

        NpcHandle handle = RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName);

        if (handle == null) {
            request(npcName);
            handle = RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName);
        }

        if (handle == null)
            throwException("NPC \"" + npcName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the NPC directory.");

        return handle;
    }

    public short getNpcIDFromNpcName(String npcName) {
        return getNpcHandleFromNpcName(npcName).getNpcID();
    }

    public NpcHandle getNpcHandleFromNpcID(short npcID) {

        NpcHandle handle = RegistryUtility.getHandle(npcID2NpcHandle, npcID);

        if (handle == null)
            throwException("No handle registered for NPC ID: " + npcID);

        return handle;
    }
}

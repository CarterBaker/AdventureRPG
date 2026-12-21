package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcManager extends ManagerPackage {

    /*
     * Owns the NPC palette and every NPC living in the world, held as packed
     * component arrays in one NpcTableStruct, a slot to each, which the
     * branches sweep; spawnResidents() and despawnResidents() are the one way
     * residents enter and leave it, as the items of the chunk they live in
     * come into and go out of the world. A spot set by hand in a construct
     * brings in whoever holds it now, worked out through NpcLifeBranch from
     * the spot's identity and the day; a home brings in its household, the
     * family living there today as NpcHouseholdBranch works it out from the
     * home's identity and the day,
     * each member standing in a floor cell of the home drawn by its identity,
     * every two of them bound as the family makes them (mates, parent and
     * child, brothers and sisters), and the things its household keeps
     * standing about it as NpcPossessionBranch derives them, a member taking
     * up a held one in its hand while an activity asks for it and setting it
     * back down as it leaves; takePossession() hears every such thing a
     * player takes. Every being comes in known by its
     * identity, living its life in its gender, its level drawn from its
     * definition's range by that identity (a child at the least), raised in
     * its profession through ProgressionManager, given its traits, name and
     * resting moods through DialogueManager, bound to every resident already
     * in the world that its definition or theirs binds it to, its colors and
     * shapes set as its line drew them, its size and build drawn by its
     * identity and grown as it ages, a child standing its race's child scale
     * of its grown height and weighing its race's age shape by its youth, and
     * dressed and armed from its gear tables by its identity at its own level
     * and luck, anything drawn that no free slot is made for left behind, and
     * what the players last left it at laid back over it through SaveManager
     * — its regard for them and the names it calls them by — kept again as it
     * leaves.
     * Every NPC_LIFE_CHECK_SECONDS a spot's holder that no longer holds it
     * (dead, or its tenure passed on) and may pass unseen leaves the world and
     * the spot's holder now comes in, and every home in the world is traced
     * again: a member no longer
     * living there (dead, grown and gone) leaves unseen, one newly come (born,
     * wed, arrived) comes in unseen, and those still there take up the place
     * they now hold and grow, its things coming and going as its ledger
     * says. Beings who roam the world keep to no place: every check,
     * everyone whose way NpcRoamBranch puts near a player comes in where none
     * sees it, on dry ground, and walks after its way, leaving unseen once its
     * span or life is over or no player is near. Loaded, every resident lives
     * its formula as any game's NPC lives a schedule, walking smoothly to what
     * its day asks and never placed by it while anyone could see; every check,
     * whoever no player sees (NpcPerceptionBranch.isWatched: not near, not
     * drawn or looked toward, or hidden behind blocks) and has strayed from
     * where its formula has it now is stood there again, with whatever the
     * players left it at already laid over it. Each frame every resident
     * whose chunk has generated takes stock of the beings about it through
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
     * act() is the one way any reply's action is carried out, whoever spoke,
     * a resident agreeing to call whoever spoke by the name it gave among them.
     * Residents also talk among themselves through NpcChatBranch, each line
     * held as the player's talk is, and call out through NpcSpeechBranch —
     * greeting a player they see, crying out when struck — every such line
     * hung over the speaker's head for a while, read through getSpeeches().
     * A resident brought to no health falls through defeat(): at the end of
     * the frame it scatters everything it carried and one draw of its loot
     * table, by its identity, at its level and by the luck of whatever felled
     * it, and leaves the world. A fall no trace of its life holds can only
     * come of what a player set going, so the day it fell is kept in the
     * world's saves and every trace of its life ends it then: a member of a
     * household is gone from its home for good, and a spot it held passes to
     * its next holder, who comes in unseen. Every NPC is resolved in awake(),
     * before any chunk generates. NPC IDs are assigned in registration order. While
     * held — a recording plays back in their stead — residents still come and
     * go with their chunks but neither think nor move, and are not drawn.
     * While the game is paused they wait where they stand, drawn as they
     * were. Outside the pipeline a resident is its slot in getResidents(),
     * found from its body through findResident().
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
    private RelationManager relationManager;
    private SaveManager saveManager;
    private BlockManager blockManager;

    // Branches
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcWanderBranch npcWanderBranch;
    private NpcCombatBranch npcCombatBranch;
    private NpcRepairBranch npcRepairBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcChatBranch npcChatBranch;
    private NpcLifeBranch npcLifeBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoamBranch npcRoamBranch;

    // Palette
    private Object2IntOpenHashMap<String> npcName2NpcID;
    private ObjectArrayList<NpcHandle> npcID2NpcHandle;

    // Residents
    private NpcTableStruct npcTableStruct;
    private boolean held;

    // Places
    private ObjectArrayList<WorldSpawnStruct> places;
    private ObjectArrayList<WorldSpawnPaletteHandle> placePalettes;
    private LongArrayList placeChunkCoordinates;
    private LongArrayList placeIdentities;

    // Vacancies
    private ObjectArrayList<WorldSpawnStruct> vacancies;
    private ObjectArrayList<WorldSpawnPaletteHandle> vacancyPalettes;
    private LongArrayList vacancyChunkCoordinates;

    // Relations
    private short mateRelationID;
    private short parentRelationID;
    private short siblingRelationID;

    // Roamers
    private NpcRoamStruct npcRoamStruct;
    private NpcLineageStruct roamNpcLineageStruct;
    private ObjectArrayList<EntityInstance> playerScratch;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;
    private Vector3 positionScratch;
    private Vector3 velocityScratch;
    private Vector3 spinScratch;
    private Quaternion orientationScratch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.npcName2NpcID = RegistryUtility.createNameIndex();
        this.npcID2NpcHandle = RegistryUtility.createPalette();
        create(NpcLoader.class);

        // Residents
        this.npcTableStruct = new NpcTableStruct();

        // Branches
        create(NpcSteerBranch.class);
        this.npcPerceptionBranch = create(NpcPerceptionBranch.class);
        this.npcWanderBranch = create(NpcWanderBranch.class);
        this.npcCombatBranch = create(NpcCombatBranch.class);
        this.npcRepairBranch = create(NpcRepairBranch.class);
        this.npcSpeechBranch = create(NpcSpeechBranch.class);
        this.npcChatBranch = create(NpcChatBranch.class);
        this.npcLifeBranch = create(NpcLifeBranch.class);
        this.npcPlaceBranch = create(NpcPlaceBranch.class);
        create(NpcStayBranch.class);
        this.npcHouseholdBranch = create(NpcHouseholdBranch.class);
        this.npcPossessionBranch = create(NpcPossessionBranch.class);
        this.npcRoutineBranch = create(NpcRoutineBranch.class);
        this.npcRoamBranch = create(NpcRoamBranch.class);

        // Systems
        create(NpcRenderSystem.class);

        // Places
        this.places = new ObjectArrayList<>();
        this.placePalettes = new ObjectArrayList<>();
        this.placeChunkCoordinates = new LongArrayList();
        this.placeIdentities = new LongArrayList();

        // Vacancies
        this.vacancies = new ObjectArrayList<>();
        this.vacancyPalettes = new ObjectArrayList<>();
        this.vacancyChunkCoordinates = new LongArrayList();

        // Roamers
        this.npcRoamStruct = new NpcRoamStruct();
        this.roamNpcLineageStruct = new NpcLineageStruct();
        this.playerScratch = new ObjectArrayList<>();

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
        this.relationManager = get(RelationManager.class);
        this.saveManager = get(SaveManager.class);
        this.blockManager = get(BlockManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Relations
        this.mateRelationID = relationManager.getRelationIDFromRelationName(EntitySetting.NPC_RELATION_MATE);
        this.parentRelationID = relationManager.getRelationIDFromRelationName(EntitySetting.NPC_RELATION_PARENT);
        this.siblingRelationID = relationManager.getRelationIDFromRelationName(EntitySetting.NPC_RELATION_SIBLING);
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

    // Update \\

    @Override
    protected void update() {

        if (held || clockManager.isPaused())
            return;

        float deltaTime = internal.getDeltaTime();

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident)) {
                fall(resident);
                continue;
            }

            if (isGenerated(npcTableStruct.getEntityInstance(resident)))
                step(resident, deltaTime);
        }

        npcSpeechBranch.advance(deltaTime);
        npcChatBranch.advance(deltaTime);
        renew(deltaTime);
    }

    private void step(int resident, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        npcPerceptionBranch.perceive(resident, deltaTime);
        entityInputHandle.clear();
        think(resident, deltaTime);

        movementManager.writeMovementState(entityInstance, combatManager.isSlowed(entityInstance),
                combatManager.isAttacking(entityInstance));
        movementManager.move(entityInstance);
        entityInstance.updateAnimation(deltaTime);
        combatManager.control(entityInstance);
    }

    private void think(int resident, float deltaTime) {

        if (npcTableStruct.getMind(resident) != NpcMind.CALM)
            npcRoutineBranch.release(resident);

        switch (npcTableStruct.getMind(resident)) {
            case CALM -> rest(resident, deltaTime);
            case FIGHT -> npcCombatBranch.fight(resident, deltaTime);
            case FLEE -> npcCombatBranch.flee(resident, deltaTime);
            case RETURN -> npcWanderBranch.returnHome(resident, deltaTime);
            case REPAIR -> npcRepairBranch.repair(resident, deltaTime);
        }
    }

    private void rest(int resident, float deltaTime) {

        if (npcTableStruct.isTalking(resident)) {
            npcRoutineBranch.release(resident);
            npcWanderBranch.attend(resident);
            return;
        }

        if (npcTableStruct.isRoaming(resident)) {
            npcRoamBranch.roam(resident, deltaTime);
            return;
        }

        if (npcRepairBranch.seek(resident, deltaTime)) {
            npcRoutineBranch.release(resident);
            return;
        }

        npcRoutineBranch.keep(resident, deltaTime);
    }

    private boolean isGenerated(EntityInstance entityInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        return chunkInstance != null && chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA);
    }

    // Renew \\

    private void renew(float deltaTime) {

        if (!npcLifeBranch.isCheckDue(deltaTime))
            return;

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident) || npcTableStruct.isRoaming(resident)
                    || npcTableStruct.getHomeIdentity(resident) != ProgressionSetting.IDENTITY_NONE)
                continue;

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                    npcTableStruct.getHomeChunkCoordinate(resident));

            if (chunkInstance == null || !isSucceeded(resident, chunkInstance))
                continue;

            WorldSpawnPaletteHandle worldSpawnPaletteHandle = npcTableStruct.getWorldSpawnPaletteHandle(resident);
            WorldSpawnStruct worldSpawnStruct = npcTableStruct.getWorldSpawnStruct(resident);

            remove(resident);
            spawnResident(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct);
        }

        for (int i = vacancies.size() - 1; i >= 0; i--)
            fillVacancy(i);

        for (int i = 0; i < places.size(); i++)
            renewPlace(i);

        resync();
        renewRoamers();
    }

    private void resync() {
        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident) || !npcLifeBranch.isUnseen(resident))
                continue;

            if (!npcTableStruct.isRoaming(resident))
                npcRoutineBranch.resync(resident);
            else if (npcRoamBranch.isAstray(resident))
                remove(resident);
        }
    }

    // Roamers \\

    private void renewRoamers() {

        double day = clockManager.getCalendarDay();

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (!npcTableStruct.isRoaming(resident) || npcTableStruct.isFallen(resident))
                continue;

            if (npcRoamBranch.isGone(resident, day) && npcLifeBranch.isUnseen(resident))
                remove(resident);
            else
                rehome(resident);
        }

        npcPerceptionBranch.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++) {

            EntityInstance entityInstance = playerScratch.get(i);
            WorldHandle worldHandle = entityInstance.getWorldHandle();
            long chunk = entityInstance.getWorldPositionStruct().getChunkCoordinate();
            Vector3 position = entityInstance.getWorldPositionStruct().getPosition();

            npcRoamBranch.collect(
                    worldHandle,
                    (double) Coordinate2Long.unpackX(chunk) * EngineSetting.CHUNK_SIZE + position.x,
                    (double) Coordinate2Long.unpackY(chunk) * EngineSetting.CHUNK_SIZE + position.z,
                    EntitySetting.NPC_ROAM_SPAWN_BLOCKS,
                    day,
                    npcRoamStruct);

            for (int found = 0; found < npcRoamStruct.getCount(); found++)
                if (isAbsent(npcRoamStruct.getIdentity(found)))
                    spawnRoamer(worldHandle, found);
        }
    }

    private void rehome(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        npcTableStruct.rehome(resident, entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF, position.y, position.z + size.z * EngineSetting.HALF);
    }

    private void spawnRoamer(WorldHandle worldHandle, int found) {

        int worldX = (int) Math.floor(npcRoamStruct.getPositionX(found));
        int worldZ = (int) Math.floor(npcRoamStruct.getPositionZ(found));
        long chunkCoordinate = ColumnHeightUtility.resolveColumnChunk(worldHandle, worldX, worldZ);
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return;

        int blockX = Math.floorMod(worldX, EngineSetting.CHUNK_SIZE);
        int blockZ = Math.floorMod(worldZ, EngineSetting.CHUNK_SIZE);
        int blockY = WorldPositionUtility.findSafeSpawnHeight(chunkInstance, blockManager, blockX,
                EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE, blockZ);

        if (npcPerceptionBranch.isWatchedAt(worldHandle, chunkCoordinate,
                (float) (blockX + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY + EntitySetting.NPC_SEEN_EYE_BLOCKS,
                (float) (blockZ + WorldSetting.BLOCK_CENTER_OFFSET)))
            return;

        if (LiquidColumnUtility.isLiquid(
                LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, blockY - 1, blockZ)))
            return;

        short livingID = npcRoamStruct.getLivingID(found);
        NpcHandle npcHandle = npcRoamBranch.resolveNpc(livingID);

        npcLifeBranch.describe(
                roamNpcLineageStruct,
                npcRoamStruct.getIdentity(found),
                npcRoamStruct.getTenure(found),
                npcRoamStruct.getBirthDay(found),
                npcRoamStruct.getDeathDay(found),
                ProgressionSetting.IDENTITY_NONE,
                ProgressionSetting.IDENTITY_NONE,
                null,
                null,
                npcHandle,
                resolveRaceData(npcHandle));
        roamNpcLineageStruct.comeFromElsewhere();

        int resident = enter(chunkInstance, null, null, npcHandle, roamNpcLineageStruct, blockX, blockY, blockZ);

        npcTableStruct.roam(resident, livingID, npcRoamStruct.getStream(found), npcRoamStruct.getPointX(found),
                npcRoamStruct.getPointZ(found), npcRoamStruct.getEnd(found));
    }

    private boolean isSucceeded(int resident, ChunkInstance chunkInstance) {

        WorldSpawnStruct worldSpawnStruct = npcTableStruct.getWorldSpawnStruct(resident);
        long holder = npcLifeBranch.resolveHolder(
                IdentityUtility.fromSpawn(
                        chunkInstance.getCoordinate(), worldSpawnStruct.getBlockX(), worldSpawnStruct.getBlockY(),
                        worldSpawnStruct.getBlockZ()),
                chunkInstance.getWorldHandle(),
                resolveRaceData(npcTableStruct.getNpcHandle(resident)));

        return holder != npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                && npcLifeBranch.isUnseen(resident);
    }

    private void fillVacancy(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(vacancyChunkCoordinates.getLong(index));
        WorldSpawnStruct worldSpawnStruct = vacancies.get(index);

        if (chunkInstance == null || npcPerceptionBranch.isWatchedAt(
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                (float) (worldSpawnStruct.getBlockX() + WorldSetting.BLOCK_CENTER_OFFSET),
                worldSpawnStruct.getBlockY() + EntitySetting.NPC_SEEN_EYE_BLOCKS,
                (float) (worldSpawnStruct.getBlockZ() + WorldSetting.BLOCK_CENTER_OFFSET)))
            return;

        WorldSpawnPaletteHandle worldSpawnPaletteHandle = vacancyPalettes.get(index);

        vacancies.remove(index);
        vacancyPalettes.remove(index);
        vacancyChunkCoordinates.removeLong(index);
        spawnResident(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct);
    }

    private void renewPlace(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(index));

        if (chunkInstance == null)
            return;

        long placeIdentity = placeIdentities.getLong(index);
        WorldSpawnStruct worldSpawnStruct = places.get(index);
        int place = resolvePlace(chunkInstance, worldSpawnStruct);

        npcPossessionBranch.stand(place, chunkInstance, worldSpawnStruct);

        NpcHouseholdStruct npcHouseholdStruct = npcHouseholdBranch.gatherPlace(place, clockManager.getCalendarDay());

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getHomeIdentity(resident) != placeIdentity || npcTableStruct.isFallen(resident))
                continue;

            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
            NpcLineageStruct memberNpcLineageStruct =
                    npcHouseholdStruct.find(entityInstance.getConductHandle().getIdentity());

            if (memberNpcLineageStruct == null) {

                if (npcLifeBranch.isUnseen(resident))
                    remove(resident);

                continue;
            }

            npcTableStruct.setRole(resident, memberNpcLineageStruct.getRole());
            npcTableStruct.setYoung(resident, grow(entityInstance));
        }

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++) {

            NpcLineageStruct memberNpcLineageStruct = npcHouseholdStruct.get(i);

            if (isAbsent(memberNpcLineageStruct.getIdentity())
                    && !isWatched(chunkInstance, worldSpawnStruct, memberNpcLineageStruct))
                spawnMember(chunkInstance, placePalettes.get(index), worldSpawnStruct, placeIdentity,
                memberNpcLineageStruct);
        }
    }

    private boolean isAbsent(long identity) {

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getEntityInstance(npcTableStruct.get(i)).getConductHandle().getIdentity() == identity)
                return false;

        return true;
    }

    private boolean isWatched(
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            NpcLineageStruct npcLineageStruct) {

        resolveSpot(
                chunkInstance, worldSpawnStruct, npcLineageStruct.getIdentity(), EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT,
                positionScratch);

        return npcPerceptionBranch.isWatchedAt(
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                (float) (positionScratch.x + WorldSetting.BLOCK_CENTER_OFFSET),
                positionScratch.y + EntitySetting.NPC_SEEN_EYE_BLOCKS,
                (float) (positionScratch.z + WorldSetting.BLOCK_CENTER_OFFSET));
    }

    // Residents \\

    public void spawnResidents(ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < EngineSetting.WORLD_HEIGHT; i++) {

            if (!subChunks[i].hasWorldSpawns())
                continue;

            WorldSpawnPaletteHandle worldSpawnPaletteHandle = subChunks[i].getWorldSpawnPaletteHandle();
            ObjectArrayList<WorldSpawnStruct> spawns = worldSpawnPaletteHandle.getSpawns();

            for (int j = 0; j < spawns.size(); j++) {

                WorldSpawnStruct worldSpawnStruct = spawns.get(j);

                if (worldSpawnStruct.isHome())
                    spawnPlace(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct);
                else
                    spawnResident(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct);
            }
        }

        standWaiting();
    }

    private void standWaiting() {
        for (int i = 0; i < places.size(); i++) {

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(i));
            int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(i));

            if (chunkInstance != null && place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                    && !npcPossessionBranch.isStood(place))
                npcPossessionBranch.stand(place, chunkInstance, places.get(i));
        }
    }

    public void despawnResidents(long chunkCoordinate) {

        for (int i = 0; i < places.size(); i++) {

            int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(i));

            if (placeChunkCoordinates.getLong(i) == chunkCoordinate
                    && place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                npcPossessionBranch.leave(place);
        }

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getHomeChunkCoordinate(resident) != chunkCoordinate)
                continue;

            if (npcTableStruct.isFallen(resident))
                forget(resident);

            remove(resident);
        }

        for (int i = vacancies.size() - 1; i >= 0; i--) {

            if (vacancyChunkCoordinates.getLong(i) != chunkCoordinate)
                continue;

            vacancies.remove(i);
            vacancyPalettes.remove(i);
            vacancyChunkCoordinates.removeLong(i);
        }

        for (int i = places.size() - 1; i >= 0; i--) {

            if (placeChunkCoordinates.getLong(i) != chunkCoordinate)
                continue;

            places.remove(i);
            placePalettes.remove(i);
            placeChunkCoordinates.removeLong(i);
            placeIdentities.removeLong(i);
        }
    }

    private void spawnResident(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        NpcHandle npcHandle = getNpcHandleFromNpcID(worldSpawnStruct.getNpcID());
        NpcLineageStruct npcLineageStruct = npcLifeBranch.trace(
                IdentityUtility.fromSpawn(
                        chunkInstance.getCoordinate(), worldSpawnStruct.getBlockX(), worldSpawnStruct.getBlockY(),
                        worldSpawnStruct.getBlockZ()),
                chunkInstance.getWorldHandle(),
                npcHandle,
                resolveRaceData(npcHandle));

        enter(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct, npcHandle, npcLineageStruct,
                worldSpawnStruct.getBlockX(), worldSpawnStruct.getBlockY(),
                worldSpawnStruct.getBlockZ());
    }

    private void spawnPlace(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        long placeIdentity = IdentityUtility.fromHome(worldSpawnStruct.getAnchorX(), worldSpawnStruct.getAnchorY(),
                worldSpawnStruct.getAnchorZ());
        int place = resolvePlace(chunkInstance, worldSpawnStruct);

        npcPossessionBranch.stand(place, chunkInstance, worldSpawnStruct);

        NpcHouseholdStruct npcHouseholdStruct = npcHouseholdBranch.gatherPlace(place, clockManager.getCalendarDay());

        places.add(worldSpawnStruct);
        placePalettes.add(worldSpawnPaletteHandle);
        placeChunkCoordinates.add(chunkInstance.getCoordinate());
        placeIdentities.add(placeIdentity);

        for (int i = 0; i < npcHouseholdStruct.getCount(); i++)
            if (isAbsent(npcHouseholdStruct.get(i).getIdentity()))
                spawnMember(chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct, placeIdentity,
                        npcHouseholdStruct.get(i));
    }

    private int resolvePlace(ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();

        npcHouseholdBranch.prepare(worldHandle);

        return npcPlaceBranch.resolve(
                worldHandle,
                worldSpawnStruct.getHome(),
                worldSpawnStruct.getAnchorX(),
                worldSpawnStruct.getAnchorY(),
                worldSpawnStruct.getAnchorZ(),
                worldSpawnStruct.getQuarterTurns());
    }

    private void spawnMember(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct,
            long placeIdentity,
            NpcLineageStruct npcLineageStruct) {

        resolveSpot(
                chunkInstance, worldSpawnStruct, npcLineageStruct.getIdentity(), EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT,
                positionScratch);

        int resident = enter(
                chunkInstance,
                worldSpawnPaletteHandle,
                worldSpawnStruct,
                getNpcHandleFromNpcID(npcLineageStruct.getNpcID()),
                npcLineageStruct,
                (int) positionScratch.x,
                (int) positionScratch.y,
                (int) positionScratch.z);

        npcTableStruct.join(resident, placeIdentity, npcLineageStruct.getRole(),
                npcTableStruct.getEntityInstance(resident)
                .getLifeHandle().resolveAgeYears(clockManager.getCalendarDay(), clockManager.getDaysPerYear())
                < resolveRaceData(npcTableStruct.getNpcHandle(resident)).getAdultYears());
        npcRoutineBranch.arrive(resident);
    }

    Vector3 resolveSpot(
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            long identity,
            long salt,
            Vector3 out) {

        ConstructHandle constructHandle = worldSpawnStruct.getHome();
        int count = constructHandle.getFloorCellCount();
        int turns = worldSpawnStruct.getQuarterTurns();

        if (count == 0)
            return resolveCommonsSpot(chunkInstance, worldSpawnStruct, identity, out);

        int cell = Math.min(count - 1, (int) (BiomeFieldUtility.hash01(identity ^ salt) * count));
        int cellX = constructHandle.getFloorCellX(cell);
        int cellZ = constructHandle.getFloorCellZ(cell);

        return out.set(
                worldSpawnStruct.getOriginX() + ConstructPlacementUtility.rotateX(cellX, cellZ, turns),
                worldSpawnStruct.getAnchorY() + constructHandle.getFloorCellY(cell),
                worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns));
    }

    private Vector3 resolveCommonsSpot(
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            long identity,
            Vector3 out) {

        ConstructHandle constructHandle = worldSpawnStruct.getHome();
        int turns = worldSpawnStruct.getQuarterTurns();
        int reach = Math.max(
                Math.max(Math.abs(ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns)),
                        ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns)),
                Math.max(Math.abs(ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns)),
                        ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns))) + 1;
        double angle = BiomeFieldUtility.hash01(identity ^ EntitySetting.NPC_COMMONS_SPOT_SALT)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        int radius = reach + (int) (BiomeFieldUtility.hash01(identity ^ EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT)
                * EntitySetting.NPC_COMMONS_SPREAD_BLOCKS);
        int blockX = Math.clamp(worldSpawnStruct.getOriginX() + Math.round((float) Math.cos(angle) * radius),
                0, EngineSetting.CHUNK_SIZE - 1);
        int blockZ = Math.clamp(worldSpawnStruct.getOriginZ() + Math.round((float) Math.sin(angle) * radius),
                0, EngineSetting.CHUNK_SIZE - 1);

        return out.set(blockX, WorldPositionUtility.findSafeSpawnHeight(
                chunkInstance, blockManager, blockX, worldSpawnStruct.getAnchorY(), blockZ), blockZ);
    }

    private int enter(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct,
            NpcHandle npcHandle,
            NpcLineageStruct npcLineageStruct,
            int blockX,
            int blockY,
            int blockZ) {

        positionScratch.set(blockX, blockY, blockZ);

        EntityInstance entityInstance = entityManager.spawnEntity(
                entityManager.getEntityHandleFromTemplateID(npcHandle.getEntityTemplateID()),
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                positionScratch);

        raise(entityInstance, npcHandle, npcLineageStruct);
        saveManager.recallBeing(entityInstance);
        varyAppearance(entityInstance, npcLineageStruct);
        grow(entityInstance);
        build(entityInstance);

        Vector3 size = entityInstance.getSize();

        entityInstance.getWorldPositionStruct().getPosition().add(
                EngineSetting.CELL_CENTER_OFFSET - size.x * EngineSetting.HALF,
                0f,
                EngineSetting.CELL_CENTER_OFFSET - size.z * EngineSetting.HALF);
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
        dress(entityInstance, npcHandle);

        int resident = npcTableStruct.add(
                npcHandle,
                entityInstance,
                chunkInstance.getCoordinate(),
                worldSpawnPaletteHandle,
                worldSpawnStruct,
                (float) (blockX + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (blockZ + WorldSetting.BLOCK_CENTER_OFFSET));

        npcTableStruct.relate(
                resident, npcLineageStruct.getParentIdentity(), npcLineageStruct.getOtherParentIdentity(),
                npcLineageStruct.getMateIdentity());

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int other = npcTableStruct.get(i);

            if (other == resident)
                continue;

            npcPerceptionBranch.bond(resident, other);
            relateFamily(resident, other);
        }

        return resident;
    }

    private void raise(EntityInstance entityInstance, NpcHandle npcHandle, NpcLineageStruct npcLineageStruct) {

        RaceData raceData = entityInstance.getRaceData();
        long identity = npcLineageStruct.getIdentity();
        int levelSpan = npcHandle.getLevelMax() - npcHandle.getLevelMin() + 1;
        boolean young = (clockManager.getCalendarDay() - npcLineageStruct.getBirthDay()) / clockManager.getDaysPerYear()
                < raceData.getAdultYears();
        int level = young
                ? npcHandle.getLevelMin()
                : npcHandle.getLevelMin() + Math.min(levelSpan - 1,
                        (int) (BiomeFieldUtility.hash01(identity ^ EntitySetting.NPC_LEVEL_SALT) * levelSpan));

        progressionManager.identify(entityInstance, identity);
        entityInstance.setGenderID(raceData.getGenderID(npcLineageStruct.getGenderIndex()));
        entityInstance.getLifeHandle().live(
                npcLineageStruct.getBirthDay(),
                npcLineageStruct.getDeathDay(),
                npcLineageStruct.getGeneration(),
                npcLineageStruct.isFromElsewhere() ? ProgressionSetting.IDENTITY_NONE
                : npcLineageStruct.getParentIdentity());
        progressionManager.raiseBeing(entityInstance, level, npcHandle.getProfessionID());
        dialogueManager.disposeBeing(entityInstance, npcLineageStruct.getTraitIDs(), npcLineageStruct.getTraitCount(),
                identity);
    }

    private void varyAppearance(EntityInstance entityInstance, NpcLineageStruct npcLineageStruct) {

        if (!entityInstance.hasAppearance())
            return;

        AppearanceData appearanceData = entityInstance.getRaceData().getAppearanceData();
        AppearanceHandle appearanceHandle = entityInstance.getAppearanceHandle();

        for (int i = 0; i < GeometrySetting.SKINNED_COLOR_COUNT; i++) {
            Color color = appearanceData.getPalette(SkinnedColor.VALUES[i])[npcLineageStruct.getColorIndex(i)];

            appearanceHandle.setColor(SkinnedColor.VALUES[i], color.r, color.g, color.b);
        }

        for (int i = 0; i < appearanceData.getShapeCount(); i++) {

            if (!appearanceData.getShape(i).isShownToPlayer())
                continue;

            float min = appearanceData.getShapeMin(entityInstance.getGenderID(), i);
            float max = appearanceData.getShapeMax(entityInstance.getGenderID(), i);
            float spread = (max - min) * EntitySetting.NPC_SHAPE_VARIATION;

            appearanceHandle.setShapeValue(i, Math.clamp(
                    appearanceHandle.getShapeValue(i) + npcLineageStruct.getShapeOffset(i) * spread, min, max));
        }
    }

    private void build(EntityInstance entityInstance) {

        EntityData entityData = entityInstance.getEntityData();
        float draw = drawBody(entityInstance, EntitySetting.NPC_WEIGHT_SALT);

        entityInstance.setWeight(entityData.getWeightMin() + draw
                * (entityData.getWeightMax() - entityData.getWeightMin()));
    }

    private boolean grow(EntityInstance entityInstance) {

        EntityData entityData = entityInstance.getEntityData();
        RaceData raceData = entityInstance.getRaceData();
        Vector3 min = entityData.getSizeMin();
        Vector3 max = entityData.getSizeMax();
        float adultYears = raceData.getAdultYears();
        float ageYears = (float) ((clockManager.getCalendarDay() - entityInstance.getLifeHandle().getBirthDay())
                / clockManager.getDaysPerYear());
        float grown = adultYears > 0f ? Math.clamp(ageYears / adultYears, 0f, 1f) : 1f;
        float scale = raceData.getChildScale() + (1f - raceData.getChildScale()) * grown;

        entityInstance.getSize().set(
                (min.x + drawBody(entityInstance, EntitySetting.NPC_SIZE_SALT + EngineSetting.AXIS_X) * (max.x - min.x))
                * scale,
                (min.y + drawBody(entityInstance, EntitySetting.NPC_SIZE_SALT + EngineSetting.AXIS_Y) * (max.y - min.y))
                * scale,
                (min.z + drawBody(entityInstance, EntitySetting.NPC_SIZE_SALT + EngineSetting.AXIS_Z) * (max.z - min.z))
                * scale);

        if (raceData.hasAgeShape() && entityInstance.hasAppearance()) {

            int shapeIndex = raceData.getAgeShapeIndex();
            AppearanceData appearanceData = raceData.getAppearanceData();
            float shapeMin = appearanceData.getShapeMin(entityInstance.getGenderID(), shapeIndex);
            float shapeMax = appearanceData.getShapeMax(entityInstance.getGenderID(), shapeIndex);

            entityInstance.getAppearanceHandle().setShapeValue(shapeIndex, shapeMin + (shapeMax - shapeMin)
                    * (1f - grown));
        }

        return grown < 1f;
    }

    private float drawBody(EntityInstance entityInstance, long salt) {
        return BiomeFieldUtility.hash01(entityInstance.getConductHandle().getIdentity() ^ salt);
    }

    private void dress(EntityInstance entityInstance, NpcHandle npcHandle) {

        short[] gearTableIDs = npcHandle.getGearTableIDs();
        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        float luck = entityInstance.getStat(statManager.getLuckStatID());
        long identity = entityInstance.getConductHandle().getIdentity();

        for (int i = 0; i < gearTableIDs.length; i++) {

            itemScratch.clear();
            lootTableManager.drawLoot(
                    gearTableIDs[i], identity ^ (EntitySetting.NPC_GEAR_SALT + i), entityInstance.getLevel(), luck,
                    itemScratch);

            for (int j = 0; j < itemScratch.size(); j++)
                inventoryHandle.wear(itemScratch.get(j));
        }

        itemScratch.clear();
    }

    private void relateFamily(int resident, int other) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInstance otherEntityInstance = npcTableStruct.getEntityInstance(other);
        long identity = entityInstance.getConductHandle().getIdentity();
        long otherIdentity = otherEntityInstance.getConductHandle().getIdentity();

        if (npcTableStruct.getMateIdentity(resident) == otherIdentity)
            dialogueManager.relateBeings(entityInstance, otherEntityInstance, mateRelationID);
        else if (npcTableStruct.isChildOf(resident, otherIdentity))
            dialogueManager.relateBeings(entityInstance, otherEntityInstance, parentRelationID);
        else if (npcTableStruct.isChildOf(other, identity))
            dialogueManager.relateBeings(otherEntityInstance, entityInstance, parentRelationID);
        else if (npcTableStruct.isSiblingOf(resident, other))
            dialogueManager.relateBeings(entityInstance, otherEntityInstance, siblingRelationID);
    }

    RaceData resolveRaceData(NpcHandle npcHandle) {
        return entityManager.getEntityHandleFromTemplateID(npcHandle.getEntityTemplateID())
                .getEntityData().getRaceData();
    }

    private void remove(int resident) {

        leave(resident);
        saveManager.keepBeing(npcTableStruct.getEntityInstance(resident));
        entityManager.despawnEntity(npcTableStruct.getEntityInstance(resident));
        npcTableStruct.remove(resident);
    }

    public void keepResidents() {
        for (int i = 0; i < npcTableStruct.getCount(); i++)
            saveManager.keepBeing(npcTableStruct.getEntityInstance(npcTableStruct.get(i)));
    }

    // Possessions \\

    public boolean takePossession(WorldItemInstance worldItemInstance) {
        return npcPossessionBranch.take(worldItemInstance);
    }

    public int countPossessions(int resident) {
        return npcPossessionBranch.countKept(resident);
    }

    public int countLacking(int resident) {
        return npcPossessionBranch.countShort(resident);
    }

    // Defeat \\

    public boolean defeat(EntityInstance entityInstance, EntityInstance killerEntityInstance) {

        int resident = npcTableStruct.find(entityInstance);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return false;

        npcTableStruct.setFallen(resident, true);
        npcTableStruct.setKiller(resident, killerEntityInstance);

        return true;
    }

    private void fall(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        npcPossessionBranch.putDown(resident);
        itemScratch.clear();
        collectCarried(entityInstance.getInventoryHandle());

        if (npcHandle.hasLoot())
            lootTableManager.drawLoot(
                    npcHandle.getLootTableID(),
                    entityInstance.getConductHandle().getIdentity() ^ EntitySetting.NPC_LOOT_SALT,
                    entityInstance.getLevel(),
                    resolveKillerLuck(resident),
                    itemScratch);

        for (int i = 0; i < itemScratch.size(); i++)
            throwDrop(entityInstance, itemScratch.get(i), i, itemScratch.size());

        itemScratch.clear();

        forget(resident);
        remove(resident);
    }

    private void forget(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        saveManager.recordFallen(
                entityInstance.getWorldHandle(), entityInstance.getConductHandle().getIdentity(),
                clockManager.getCalendarDay());
        npcHouseholdBranch.forget();
        standWaiting();

        if (npcTableStruct.getHomeIdentity(resident) != ProgressionSetting.IDENTITY_NONE
                || npcTableStruct.isRoaming(resident))
            return;

        vacancies.add(npcTableStruct.getWorldSpawnStruct(resident));
        vacancyPalettes.add(npcTableStruct.getWorldSpawnPaletteHandle(resident));
        vacancyChunkCoordinates.add(npcTableStruct.getHomeChunkCoordinate(resident));
    }

    private void leave(int resident) {

        npcPossessionBranch.putDown(resident);

        if (npcTableStruct.getChat(resident) != null)
            npcChatBranch.end(npcTableStruct.getChat(resident));

        npcSpeechBranch.silence(npcTableStruct.getEntityInstance(resident));
    }

    private float resolveKillerLuck(int resident) {

        EntityInstance entityInstance = npcTableStruct.getKiller(resident);

        return entityInstance != null ? entityInstance.getStat(statManager.getLuckStatID()) : 0f;
    }

    private void collectCarried(InventoryHandle inventoryHandle) {
        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES)
            if (inventoryHandle.hasItem(equipmentSlot))
                itemScratch.add(inventoryHandle.unequip(equipmentSlot));
    }

    private void throwDrop(EntityInstance entityInstance, ItemInstance itemInstance, int index, int count) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        float angle = (float) (index * EngineSetting.FULL_TURN_RADIANS_DOUBLE / count);
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);

        positionScratch.set(
                position.x + size.x * EngineSetting.HALF,
                position.y + EntitySetting.NPC_DROP_LIFT_BLOCKS,
                position.z + size.z * EngineSetting.HALF);
        velocityScratch.set(
                cos * EntitySetting.NPC_DROP_SPREAD_SPEED,
                EntitySetting.NPC_DROP_LIFT_SPEED,
                sin * EntitySetting.NPC_DROP_SPREAD_SPEED);
        spinScratch.set(sin, 0f, cos);
        orientationScratch.set(1f, 0f, 0f, 0f);

        projectileManager.drop(
                entityInstance,
                itemInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                positionScratch,
                velocityScratch,
                spinScratch,
                EntitySetting.NPC_DROP_SPIN_RATE,
                orientationScratch);
    }

    // Alarm \\

    public void alarm(EntityInstance sourceEntityInstance, EntityInstance targetEntityInstance, float share) {

        if (sourceEntityInstance == targetEntityInstance)
            return;

        int struck = npcTableStruct.find(targetEntityInstance);

        if (struck != EntitySetting.NPC_TABLE_SLOT_NONE && !npcTableStruct.isFallen(struck)) {
            npcPerceptionBranch.provoke(struck, sourceEntityInstance, npcTableStruct.find(sourceEntityInstance));
            npcSpeechBranch.cry(struck, sourceEntityInstance);
        }

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (resident != struck && !npcTableStruct.isFallen(resident))
                npcPerceptionBranch.defend(resident, sourceEntityInstance, targetEntityInstance, share);
        }
    }

    // Talk \\

    public void beginTalk(int resident, EntityInstance entityInstance) {
        npcTableStruct.setTalker(resident, entityInstance);
    }

    public void endTalk(int resident) {
        npcTableStruct.setTalker(resident, null);
    }

    public boolean act(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {
        return switch (dialogueExchangeInstance.getAction()) {
            case NONE -> false;
            case LEAVE -> true;
            case RENAME -> {
                dialogueManager.callBeing(npcTableStruct.getEntityInstance(resident), entityInstance,
                        dialogueExchangeInstance.getGiven());

                yield false;
            }
            case ATTACK -> {
                confront(resident, entityInstance);

                yield true;
            }
            case FLEE -> {
                frighten(resident, entityInstance);

                yield true;
            }
        };
    }

    public void endChat(NpcChatStruct npcChatStruct) {
        npcChatBranch.end(npcChatStruct);
    }

    public NpcSpeechStruct[] getSpeeches() {
        return npcSpeechBranch.getSpeeches();
    }

    public void confront(int resident, EntityInstance entityInstance) {
        npcPerceptionBranch.confront(resident, entityInstance);
    }

    public void frighten(int resident, EntityInstance entityInstance) {
        npcPerceptionBranch.frighten(resident, entityInstance);
    }

    public void overhear(EntityInstance speakerEntityInstance, EntityInstance listenerEntityInstance, float amount) {

        if (amount == 0f)
            return;

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (!npcTableStruct.isFallen(npcTableStruct.get(i)))
                npcPerceptionBranch.overhear(npcTableStruct.get(i), speakerEntityInstance, listenerEntityInstance,
                        amount);
    }

    public int findResident(EntityInstance entityInstance) {
        return npcTableStruct.find(entityInstance);
    }

    public int findNearestResident(EntityInstance entityInstance) {

        int nearest = EntitySetting.NPC_TABLE_SLOT_NONE;
        float nearestDistance = Float.POSITIVE_INFINITY;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident) || !npcTableStruct.getMind(resident).isPeaceful()
                    || npcTableStruct.getEntityInstance(resident).getWorldHandle() != entityInstance.getWorldHandle())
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

    public NpcTableStruct getResidents() {
        return npcTableStruct;
    }

    public boolean hasNpc(String npcName) {
        return RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName) != null;
    }

    public NpcHandle getNpcHandleFromNpcName(String npcName) {

        NpcHandle npcHandle = RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName);

        if (npcHandle == null) {
            request(npcName);
            npcHandle = RegistryUtility.getHandle(npcName2NpcID, npcID2NpcHandle, npcName);
        }

        if (npcHandle == null)
            throwException("NPC \"" + npcName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the NPC directory.");

        return npcHandle;
    }

    public short getNpcIDFromNpcName(String npcName) {
        return getNpcHandleFromNpcName(npcName).getNpcID();
    }

    public NpcHandle getNpcHandleFromNpcID(short npcID) {

        NpcHandle npcHandle = RegistryUtility.getHandle(npcID2NpcHandle, npcID);

        if (npcHandle == null)
            throwException("No handle registered for NPC ID: " + npcID);

        return npcHandle;
    }
}

package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.util.DialogueExchangeStruct;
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
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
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
    private NpcSteerBranch npcSteerBranch;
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
    private NpcTableStruct residents;
    private boolean held;

    // Places — every place people live at whose people are in the world, its chunk and identity beside it
    private ObjectArrayList<WorldSpawnStruct> places;
    private ObjectArrayList<WorldSpawnPaletteHandle> placePalettes;
    private LongArrayList placeChunkCoordinates;
    private LongArrayList placeIdentities;

    // Vacancies — every spot set by hand whose holder fell, waiting for its next holder to come in unseen
    private ObjectArrayList<WorldSpawnStruct> vacancies;
    private ObjectArrayList<WorldSpawnPaletteHandle> vacancyPalettes;
    private LongArrayList vacancyChunkCoordinates;

    // Relations — the bonds a family makes
    private short mateRelationID;
    private short parentRelationID;
    private short siblingRelationID;

    // Roamers — those found about each player, the lineage one coming in is described into, and the players
    private NpcRoamStruct roamFound;
    private NpcLineageStruct roamLineage;
    private ObjectArrayList<EntityInstance> playerScratch;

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

        // Residents
        this.residents = new NpcTableStruct();

        // Branches
        this.npcSteerBranch = create(NpcSteerBranch.class);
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
        this.roamFound = new NpcRoamStruct();
        this.roamLineage = new NpcLineageStruct();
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
        this.mateRelationID = relationManager.getRelationIDFromRelationName(EngineSetting.NPC_RELATION_MATE);
        this.parentRelationID = relationManager.getRelationIDFromRelationName(EngineSetting.NPC_RELATION_PARENT);
        this.siblingRelationID = relationManager.getRelationIDFromRelationName(EngineSetting.NPC_RELATION_SIBLING);
    }

    // Update \\

    @Override
    protected void update() {

        if (held || clockManager.isPaused())
            return;

        float deltaTime = internal.getDeltaTime();

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (residents.isFallen(resident)) {
                fall(resident);
                continue;
            }

            if (isGenerated(residents.getEntityInstance(resident)))
                step(resident, deltaTime);
        }

        npcSpeechBranch.advance(deltaTime);
        npcChatBranch.advance(deltaTime);
        renew(deltaTime);
    }

    // The resident's mind writes its input, and its body moves, animates and fights by it exactly as the player's does
    private void step(int resident, float deltaTime) {

        EntityInstance entity = residents.getEntityInstance(resident);
        EntityInputHandle input = entity.getEntityInputHandle();

        npcPerceptionBranch.perceive(resident, deltaTime);
        input.clear();
        think(resident, deltaTime);

        movementManager.writeMovementState(entity, combatManager.isSlowed(entity), combatManager.isAttacking(entity));
        movementManager.move(entity);
        entity.updateAnimation(deltaTime);
        combatManager.control(entity);
    }

    private void think(int resident, float deltaTime) {

        if (residents.getMind(resident) != NpcMind.CALM)
            npcRoutineBranch.release(resident);

        switch (residents.getMind(resident)) {
            case CALM -> rest(resident, deltaTime);
            case FIGHT -> npcCombatBranch.fight(resident, deltaTime);
            case FLEE -> npcCombatBranch.flee(resident, deltaTime);
            case RETURN -> npcWanderBranch.returnHome(resident, deltaTime);
            case REPAIR -> npcRepairBranch.repair(resident, deltaTime);
        }
    }

    // A calm resident attends to whoever talks with it, takes up any mending its village needs, and keeps its day
    // otherwise
    private void rest(int resident, float deltaTime) {

        if (residents.isTalking(resident)) {
            npcRoutineBranch.release(resident);
            npcWanderBranch.attend(resident);
            return;
        }

        if (residents.isRoaming(resident)) {
            npcRoamBranch.roam(resident, deltaTime);
            return;
        }

        if (npcRepairBranch.seek(resident, deltaTime)) {
            npcRoutineBranch.release(resident);
            return;
        }

        npcRoutineBranch.keep(resident, deltaTime);
    }

    // True while the chunk the entity stands in has generated, so it has ground to walk on
    private boolean isGenerated(EntityInstance entity) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(
                entity.getWorldPositionStruct().getChunkCoordinate());

        return chunk != null && chunk.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA);
    }

    // Renew \\

    // Every spot whose tenure has passed to another holder, its holder no longer there and may pass unseen, takes
    // its next holder, every spot whose holder fell takes its next holder where none sees it come, every home's
    // household is traced again as time has left it, and whoever strayed from its formula unseen meets it again
    private void renew(float deltaTime) {

        if (!npcLifeBranch.isCheckDue(deltaTime))
            return;

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (residents.isFallen(resident) || residents.isRoaming(resident)
                    || residents.getHomeIdentity(resident) != EngineSetting.IDENTITY_NONE)
                continue;

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                    residents.getHomeChunkCoordinate(resident));

            if (chunkInstance == null || !isSucceeded(resident, chunkInstance))
                continue;

            WorldSpawnPaletteHandle palette = residents.getWorldSpawnPaletteHandle(resident);
            WorldSpawnStruct spawn = residents.getWorldSpawnStruct(resident);

            remove(resident);
            spawnResident(chunkInstance, palette, spawn);
        }

        for (int i = vacancies.size() - 1; i >= 0; i--)
            fillVacancy(i);

        for (int i = 0; i < places.size(); i++)
            renewPlace(i);

        resync();
        renewRoamers();
    }

    // Every calm resident no player sees that has strayed from where its formula has it now meets it again unseen:
    // one keeping a day is stood where its day has it, one who roams goes, to come in again where its way puts it
    private void resync() {

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (residents.isFallen(resident) || !npcLifeBranch.isUnseen(resident))
                continue;

            if (!residents.isRoaming(resident))
                npcRoutineBranch.resync(resident);
            else if (npcRoamBranch.isAstray(resident))
                remove(resident);
        }
    }

    // Roamers \\

    // Every being who roams the world and may leave does, unseen; every one still about takes up its home where it
    // stands; and every one whose way now puts it near a player, unseen, on generated dry ground, comes in
    private void renewRoamers() {

        double day = clockManager.getCalendarDay();

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (!residents.isRoaming(resident) || residents.isFallen(resident))
                continue;

            if (npcRoamBranch.isGone(resident, day) && npcLifeBranch.isUnseen(resident))
                remove(resident);
            else
                rehome(resident);
        }

        npcPerceptionBranch.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++) {

            EntityInstance player = playerScratch.get(i);
            WorldHandle worldHandle = player.getWorldHandle();
            long chunk = player.getWorldPositionStruct().getChunkCoordinate();
            Vector3 position = player.getWorldPositionStruct().getPosition();

            npcRoamBranch.collect(
                    worldHandle,
                    (double) Coordinate2Long.unpackX(chunk) * EngineSetting.CHUNK_SIZE + position.x,
                    (double) Coordinate2Long.unpackY(chunk) * EngineSetting.CHUNK_SIZE + position.z,
                    EngineSetting.NPC_ROAM_SPAWN_BLOCKS,
                    day,
                    roamFound);

            for (int found = 0; found < roamFound.getCount(); found++)
                if (isAbsent(roamFound.getIdentity(found)))
                    spawnRoamer(worldHandle, found);
        }
    }

    // A roamer's home taken up afresh in the chunk it stands in, at the point it stands on
    private void rehome(int resident) {

        EntityInstance entity = residents.getEntityInstance(resident);
        Vector3 position = entity.getWorldPositionStruct().getPosition();
        Vector3 size = entity.getSize();

        residents.rehome(resident, entity.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * 0.5f, position.y, position.z + size.z * 0.5f);
    }

    // One found roaming comes in where its way puts it, made as the NPC its living roams as, once its chunk has
    // generated, no player stands near enough to see it come and the ground there is dry
    private void spawnRoamer(WorldHandle worldHandle, int found) {

        int worldX = (int) Math.floor(roamFound.getPositionX(found));
        int worldZ = (int) Math.floor(roamFound.getPositionZ(found));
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
                blockY + EngineSetting.NPC_SEEN_EYE_BLOCKS,
                (float) (blockZ + WorldSetting.BLOCK_CENTER_OFFSET)))
            return;

        if (LiquidColumnUtility.isLiquid(
                LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, blockY - 1, blockZ)))
            return;

        short livingID = roamFound.getLivingID(found);
        NpcHandle npcHandle = npcRoamBranch.resolveNpc(livingID);

        npcLifeBranch.describe(
                roamLineage,
                roamFound.getIdentity(found),
                roamFound.getTenure(found),
                roamFound.getBirthDay(found),
                roamFound.getDeathDay(found),
                EngineSetting.IDENTITY_NONE,
                EngineSetting.IDENTITY_NONE,
                null,
                null,
                npcHandle,
                resolveRaceData(npcHandle));
        roamLineage.comeFromElsewhere();

        int resident = enter(chunkInstance, null, null, npcHandle, roamLineage, blockX, blockY, blockZ);

        residents.roam(resident, livingID, roamFound.getStream(found), roamFound.getPointX(found),
                roamFound.getPointZ(found), roamFound.getEnd(found));
    }

    // True when a spot set by hand is held by another than the resident now, dead or its tenure passed on, and the
    // resident may pass on unseen
    private boolean isSucceeded(int resident, ChunkInstance chunkInstance) {

        WorldSpawnStruct spawn = residents.getWorldSpawnStruct(resident);
        long holder = npcLifeBranch.resolveHolder(
                IdentityUtility.fromSpawn(
                        chunkInstance.getCoordinate(), spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ()),
                chunkInstance.getWorldHandle(),
                resolveRaceData(residents.getNpcHandle(resident)));

        return holder != residents.getEntityInstance(resident).getConductHandle().getIdentity()
                && npcLifeBranch.isUnseen(resident);
    }

    // A spot whose holder fell takes its next holder, once no player stands near enough to see it come
    private void fillVacancy(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(vacancyChunkCoordinates.getLong(index));
        WorldSpawnStruct spawn = vacancies.get(index);

        if (chunkInstance == null || npcPerceptionBranch.isWatchedAt(
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                (float) (spawn.getBlockX() + WorldSetting.BLOCK_CENTER_OFFSET),
                spawn.getBlockY() + EngineSetting.NPC_SEEN_EYE_BLOCKS,
                (float) (spawn.getBlockZ() + WorldSetting.BLOCK_CENTER_OFFSET)))
            return;

        WorldSpawnPaletteHandle palette = vacancyPalettes.get(index);

        vacancies.remove(index);
        vacancyPalettes.remove(index);
        vacancyChunkCoordinates.removeLong(index);
        spawnResident(chunkInstance, palette, spawn);
    }

    // A place's people and things as they stand today: whoever no longer lives there leaves unseen, whoever has come
    // since comes in unseen, those still there hold their place now and grow, and its household's things come and go
    // as its ledger says
    private void renewPlace(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(index));

        if (chunkInstance == null)
            return;

        long placeIdentity = placeIdentities.getLong(index);
        WorldSpawnStruct spawn = places.get(index);
        int place = resolvePlace(chunkInstance, spawn);

        npcPossessionBranch.stand(place, chunkInstance, spawn);

        NpcHouseholdStruct household = npcHouseholdBranch.gatherPlace(place, clockManager.getCalendarDay());

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (residents.getHomeIdentity(resident) != placeIdentity || residents.isFallen(resident))
                continue;

            EntityInstance entity = residents.getEntityInstance(resident);
            NpcLineageStruct member = household.find(entity.getConductHandle().getIdentity());

            if (member == null) {

                if (npcLifeBranch.isUnseen(resident))
                    remove(resident);

                continue;
            }

            residents.setRole(resident, member.getRole());
            residents.setYoung(resident, grow(entity));
        }

        for (int i = 0; i < household.getCount(); i++) {

            NpcLineageStruct member = household.get(i);

            if (isAbsent(member.getIdentity()) && !isWatched(chunkInstance, spawn, member))
                spawnMember(chunkInstance, placePalettes.get(index), spawn, placeIdentity, member);
        }
    }

    // True when a being is nowhere in the world, so one moving between two places never stands in both
    private boolean isAbsent(long identity) {

        for (int i = 0; i < residents.getCount(); i++)
            if (residents.getEntityInstance(residents.get(i)).getConductHandle().getIdentity() == identity)
                return false;

        return true;
    }

    // True when a player could see the spot a member would come in at
    private boolean isWatched(ChunkInstance chunkInstance, WorldSpawnStruct spawn, NpcLineageStruct member) {

        resolveSpot(
                chunkInstance, spawn, member.getIdentity(), EngineSetting.NPC_HOUSEHOLD_FLOOR_SALT, positionScratch);

        return npcPerceptionBranch.isWatchedAt(
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                (float) (positionScratch.x + WorldSetting.BLOCK_CENTER_OFFSET),
                positionScratch.y + EngineSetting.NPC_SEEN_EYE_BLOCKS,
                (float) (positionScratch.z + WorldSetting.BLOCK_CENTER_OFFSET));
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

    // Main thread — every spot and home recorded in a chunk whose items just came into the world brings in its NPCs
    public void spawnResidents(ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < EngineSetting.WORLD_HEIGHT; i++) {

            if (!subChunks[i].hasWorldSpawns())
                continue;

            WorldSpawnPaletteHandle palette = subChunks[i].getWorldSpawnPaletteHandle();
            ObjectArrayList<WorldSpawnStruct> spawns = palette.getSpawns();

            for (int j = 0; j < spawns.size(); j++) {

                WorldSpawnStruct spawn = spawns.get(j);

                if (spawn.isHome())
                    spawnPlace(chunkInstance, palette, spawn);
                else
                    spawnResident(chunkInstance, palette, spawn);
            }
        }

        standWaiting();
    }

    // Every home in the world whose things could not yet stand, as the chunks about it were still coming, stood once
    // they can
    private void standWaiting() {

        for (int i = 0; i < places.size(); i++) {

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(i));
            int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(i));

            if (chunkInstance != null && place != NpcPlaceTableStruct.NONE && !npcPossessionBranch.isStood(place))
                npcPossessionBranch.stand(place, chunkInstance, places.get(i));
        }
    }

    // Main thread — every NPC living in a chunk whose items just left the world leaves with them, and its places with
    // them, everything their households keep taken down first; a spot's holder that fell first leaves its spot empty
    // as it goes
    public void despawnResidents(long chunkCoordinate) {

        for (int i = 0; i < places.size(); i++) {

            int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(i));

            if (placeChunkCoordinates.getLong(i) == chunkCoordinate && place != NpcPlaceTableStruct.NONE)
                npcPossessionBranch.leave(place);
        }

        for (int i = residents.getCount() - 1; i >= 0; i--) {

            int resident = residents.get(i);

            if (residents.getHomeChunkCoordinate(resident) != chunkCoordinate)
                continue;

            if (residents.isFallen(resident))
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

    // Whoever holds a spot set by hand now stands in the middle of its block
    private void spawnResident(ChunkInstance chunkInstance, WorldSpawnPaletteHandle palette, WorldSpawnStruct spawn) {

        NpcHandle npcHandle = getNpcHandleFromNpcID(spawn.getNpcID());
        NpcLineageStruct lineage = npcLifeBranch.trace(
                IdentityUtility.fromSpawn(
                        chunkInstance.getCoordinate(), spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ()),
                chunkInstance.getWorldHandle(),
                npcHandle,
                resolveRaceData(npcHandle));

        enter(chunkInstance, palette, spawn, npcHandle, lineage, spawn.getBlockX(), spawn.getBlockY(),
                spawn.getBlockZ());
    }

    // Everyone living at a place today comes in, each at its spot of the place: a home's family and those it takes
    // in, an inn's guests, those sleeping rough at a commons — a home's things standing first, so each comes in where
    // its day has it, in its own bed at night
    private void spawnPlace(ChunkInstance chunkInstance, WorldSpawnPaletteHandle palette, WorldSpawnStruct spawn) {

        long placeIdentity = IdentityUtility.fromHome(spawn.getAnchorX(), spawn.getAnchorY(), spawn.getAnchorZ());
        int place = resolvePlace(chunkInstance, spawn);

        npcPossessionBranch.stand(place, chunkInstance, spawn);

        NpcHouseholdStruct household = npcHouseholdBranch.gatherPlace(place, clockManager.getCalendarDay());

        places.add(spawn);
        placePalettes.add(palette);
        placeChunkCoordinates.add(chunkInstance.getCoordinate());
        placeIdentities.add(placeIdentity);

        for (int i = 0; i < household.getCount(); i++)
            if (isAbsent(household.get(i).getIdentity()))
                spawnMember(chunkInstance, palette, spawn, placeIdentity, household.get(i));
    }

    // The place a world spawn records, known to the household walk of its world
    private int resolvePlace(ChunkInstance chunkInstance, WorldSpawnStruct spawn) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();

        npcHouseholdBranch.prepare(worldHandle);

        return npcPlaceBranch.resolve(
                worldHandle,
                spawn.getHome(),
                spawn.getAnchorX(),
                spawn.getAnchorY(),
                spawn.getAnchorZ(),
                spawn.getQuarterTurns());
    }

    // One living at a place standing at the spot of it its identity draws, made as the NPC its lineage was
    private void spawnMember(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle palette,
            WorldSpawnStruct spawn,
            long placeIdentity,
            NpcLineageStruct member) {

        resolveSpot(
                chunkInstance, spawn, member.getIdentity(), EngineSetting.NPC_HOUSEHOLD_FLOOR_SALT, positionScratch);

        int resident = enter(
                chunkInstance,
                palette,
                spawn,
                getNpcHandleFromNpcID(member.getNpcID()),
                member,
                (int) positionScratch.x,
                (int) positionScratch.y,
                (int) positionScratch.z);

        residents.join(resident, placeIdentity, member.getRole(), residents.getEntityInstance(resident)
                .getLifeHandle().resolveAgeYears(clockManager.getCalendarDay(), clockManager.getDaysPerYear())
                < resolveRaceData(residents.getNpcHandle(resident)).getAdultYears());
        npcRoutineBranch.arrive(resident);
    }

    // The spot of a place an identity draws with a salt, as a block of the place's chunk, written to out: a floor cell
    // of it, or for a place with none — a commons — a block on the ground beside it
    Vector3 resolveSpot(ChunkInstance chunkInstance, WorldSpawnStruct spawn, long identity, long salt, Vector3 out) {

        ConstructHandle place = spawn.getHome();
        int count = place.getFloorCellCount();
        int turns = spawn.getQuarterTurns();

        if (count == 0)
            return resolveCommonsSpot(chunkInstance, spawn, identity, out);

        int cell = Math.min(count - 1, (int) (BiomeFieldUtility.hash01(identity ^ salt) * count));
        int cellX = place.getFloorCellX(cell);
        int cellZ = place.getFloorCellZ(cell);

        return out.set(
                spawn.getOriginX() + ConstructPlacementUtility.rotateX(cellX, cellZ, turns),
                spawn.getAnchorY() + place.getFloorCellY(cell),
                spawn.getOriginZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns));
    }

    // A block of the ground about a commons, round its footprint at a turn and a little way out its identity draws,
    // kept within its chunk and standing on the highest ground there
    private Vector3 resolveCommonsSpot(
            ChunkInstance chunkInstance,
            WorldSpawnStruct spawn,
            long identity,
            Vector3 out) {

        ConstructHandle place = spawn.getHome();
        int turns = spawn.getQuarterTurns();
        int reach = Math.max(
                Math.max(Math.abs(ConstructPlacementUtility.resolveTurnedMinX(place, turns)),
                        ConstructPlacementUtility.resolveTurnedMaxX(place, turns)),
                Math.max(Math.abs(ConstructPlacementUtility.resolveTurnedMinZ(place, turns)),
                        ConstructPlacementUtility.resolveTurnedMaxZ(place, turns))) + 1;
        double angle = BiomeFieldUtility.hash01(identity ^ EngineSetting.NPC_COMMONS_SPOT_SALT) * Math.PI * 2.0;
        int radius = reach + (int) (BiomeFieldUtility.hash01(identity ^ EngineSetting.NPC_HOUSEHOLD_FLOOR_SALT)
                * EngineSetting.NPC_COMMONS_SPREAD_BLOCKS);
        int blockX = Math.clamp(spawn.getOriginX() + Math.round((float) Math.cos(angle) * radius),
                0, EngineSetting.CHUNK_SIZE - 1);
        int blockZ = Math.clamp(spawn.getOriginZ() + Math.round((float) Math.sin(angle) * radius),
                0, EngineSetting.CHUNK_SIZE - 1);

        return out.set(blockX, WorldPositionUtility.findSafeSpawnHeight(
                chunkInstance, blockManager, blockX, spawn.getAnchorY(), blockZ), blockZ);
    }

    // A being comes into the world in the middle of a block of the chunk, known by its lineage, raised, looking and
    // grown as it was drawn and dressed from its gear, and bound to everyone already there; returned by its slot
    private int enter(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle palette,
            WorldSpawnStruct spawn,
            NpcHandle npcHandle,
            NpcLineageStruct lineage,
            int blockX,
            int blockY,
            int blockZ) {

        positionScratch.set(blockX, blockY, blockZ);

        EntityInstance entity = entityManager.spawnEntity(
                entityManager.getEntityHandleFromTemplateID(npcHandle.getEntityTemplateID()),
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                positionScratch);

        raise(entity, npcHandle, lineage);
        saveManager.recallBeing(entity);
        varyAppearance(entity, lineage);
        grow(entity);
        build(entity);

        Vector3 size = entity.getSize();

        entity.getWorldPositionStruct().getPosition().add(0.5f - size.x * 0.5f, 0f, 0.5f - size.z * 0.5f);
        WorldPositionUtility.settleChunk(entity.getWorldHandle(), entity.getWorldPositionStruct());
        dress(entity, npcHandle);

        int resident = residents.add(
                npcHandle,
                entity,
                chunkInstance.getCoordinate(),
                palette,
                spawn,
                (float) (blockX + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (blockZ + WorldSetting.BLOCK_CENTER_OFFSET));

        residents.relate(
                resident, lineage.getParentIdentity(), lineage.getOtherParentIdentity(), lineage.getMateIdentity());

        for (int i = 0; i < residents.getCount(); i++) {

            int other = residents.get(i);

            if (other == resident)
                continue;

            npcPerceptionBranch.bond(resident, other);
            relateFamily(resident, other);
        }

        return resident;
    }

    // Known by the holder's identity, living its life in its gender, born to the place it lives only when it did not
    // come from elsewhere, its level drawn by that identity — a child's the least its definition allows — raised in
    // its profession and given the nature its line drew
    private void raise(EntityInstance entity, NpcHandle npcHandle, NpcLineageStruct lineage) {

        RaceData raceData = entity.getRaceData();
        long identity = lineage.getIdentity();
        int levelSpan = npcHandle.getLevelMax() - npcHandle.getLevelMin() + 1;
        boolean young = (clockManager.getCalendarDay() - lineage.getBirthDay()) / clockManager.getDaysPerYear()
                < raceData.getAdultYears();
        int level = young
                ? npcHandle.getLevelMin()
                : npcHandle.getLevelMin() + Math.min(levelSpan - 1,
                        (int) (BiomeFieldUtility.hash01(identity ^ EngineSetting.NPC_LEVEL_SALT) * levelSpan));

        progressionManager.identify(entity, identity);
        entity.setGenderID(raceData.getGenderID(lineage.getGenderIndex()));
        entity.getLifeHandle().live(
                lineage.getBirthDay(),
                lineage.getDeathDay(),
                lineage.getGeneration(),
                lineage.isFromElsewhere() ? EngineSetting.IDENTITY_NONE : lineage.getParentIdentity());
        progressionManager.raiseBeing(entity, level, npcHandle.getProfessionID());
        dialogueManager.disposeBeing(entity, lineage.getTraitIDs(), lineage.getTraitCount(), identity);
    }

    // Every color the palette entry its line drew and every shape nudged off its gender's start as far as its line
    // drew, so no two residents look quite alike and a child takes after its parents
    private void varyAppearance(EntityInstance entity, NpcLineageStruct lineage) {

        if (!entity.hasAppearance())
            return;

        AppearanceData appearanceData = entity.getRaceData().getAppearanceData();
        AppearanceHandle appearanceHandle = entity.getAppearanceHandle();

        for (int i = 0; i < SkinnedColor.VALUES.length; i++) {
            Color color = appearanceData.getPalette(SkinnedColor.VALUES[i])[lineage.getColorIndex(i)];
            appearanceHandle.setColor(SkinnedColor.VALUES[i], color.r, color.g, color.b);
        }

        for (int i = 0; i < appearanceData.getShapeCount(); i++) {

            if (!appearanceData.getShape(i).isShownToPlayer())
                continue;

            float min = appearanceData.getShapeMin(entity.getGenderID(), i);
            float max = appearanceData.getShapeMax(entity.getGenderID(), i);
            float spread = (max - min) * EngineSetting.NPC_SHAPE_VARIATION;

            appearanceHandle.setShapeValue(i, Math.clamp(
                    appearanceHandle.getShapeValue(i) + lineage.getShapeOffset(i) * spread, min, max));
        }
    }

    // Its weight drawn by its identity across its template's range, so it is built the same each time it comes in
    private void build(EntityInstance entity) {

        EntityData entityData = entity.getEntityData();
        float draw = drawBody(entity, EngineSetting.NPC_WEIGHT_SALT);

        entity.setWeight(entityData.getWeightMin() + draw * (entityData.getWeightMax() - entityData.getWeightMin()));
    }

    // Its grown size drawn by its identity across its template's range, a child standing its race's child scale of it
    // at birth and growing toward it as it comes of age, its youth weighed on the race's age shape — true while young
    private boolean grow(EntityInstance entity) {

        EntityData entityData = entity.getEntityData();
        RaceData raceData = entity.getRaceData();
        Vector3 min = entityData.getSizeMin();
        Vector3 max = entityData.getSizeMax();
        float adultYears = raceData.getAdultYears();
        float ageYears = (float) ((clockManager.getCalendarDay() - entity.getLifeHandle().getBirthDay())
                / clockManager.getDaysPerYear());
        float grown = adultYears > 0f ? Math.clamp(ageYears / adultYears, 0f, 1f) : 1f;
        float scale = raceData.getChildScale() + (1f - raceData.getChildScale()) * grown;

        entity.getSize().set(
                (min.x + drawBody(entity, EngineSetting.NPC_SIZE_SALT) * (max.x - min.x)) * scale,
                (min.y + drawBody(entity, EngineSetting.NPC_SIZE_SALT + 1) * (max.y - min.y)) * scale,
                (min.z + drawBody(entity, EngineSetting.NPC_SIZE_SALT + 2) * (max.z - min.z)) * scale);

        if (raceData.hasAgeShape() && entity.hasAppearance()) {

            int shapeIndex = raceData.getAgeShapeIndex();
            AppearanceData appearanceData = raceData.getAppearanceData();
            float shapeMin = appearanceData.getShapeMin(entity.getGenderID(), shapeIndex);
            float shapeMax = appearanceData.getShapeMax(entity.getGenderID(), shapeIndex);

            entity.getAppearanceHandle().setShapeValue(shapeIndex, shapeMin + (shapeMax - shapeMin) * (1f - grown));
        }

        return grown < 1f;
    }

    // A draw of a being's body, by its identity alone
    private float drawBody(EntityInstance entity, long salt) {
        return BiomeFieldUtility.hash01(entity.getConductHandle().getIdentity() ^ salt);
    }

    // Every gear table drawn once by the resident's identity at its level and luck, so it wears the same each time it
    // comes into the world, and every item drawn put on where it is worn
    private void dress(EntityInstance entity, NpcHandle npcHandle) {

        short[] gearTableIDs = npcHandle.getGearTableIDs();
        InventoryHandle inventoryHandle = entity.getInventoryHandle();
        float luck = entity.getStat(statManager.getLuckStatID());
        long identity = entity.getConductHandle().getIdentity();

        for (int i = 0; i < gearTableIDs.length; i++) {

            itemScratch.clear();
            lootTableManager.drawLoot(
                    gearTableIDs[i], identity ^ (EngineSetting.NPC_GEAR_SALT + i), entity.getLevel(), luck,
                    itemScratch);

            for (int j = 0; j < itemScratch.size(); j++)
                inventoryHandle.wear(itemScratch.get(j));
        }

        itemScratch.clear();
    }

    // Two residents bound as their lines make them, wherever each lives: mates, a parent and its child, and children
    // of the same parent
    private void relateFamily(int resident, int other) {

        EntityInstance entity = residents.getEntityInstance(resident);
        EntityInstance otherEntity = residents.getEntityInstance(other);
        long identity = entity.getConductHandle().getIdentity();
        long otherIdentity = otherEntity.getConductHandle().getIdentity();

        if (residents.getMateIdentity(resident) == otherIdentity)
            dialogueManager.relateBeings(entity, otherEntity, mateRelationID);
        else if (residents.isChildOf(resident, otherIdentity))
            dialogueManager.relateBeings(entity, otherEntity, parentRelationID);
        else if (residents.isChildOf(other, identity))
            dialogueManager.relateBeings(otherEntity, entity, parentRelationID);
        else if (residents.isSiblingOf(resident, other))
            dialogueManager.relateBeings(entity, otherEntity, siblingRelationID);
    }

    // The race a definition's beings are of, by its entity template
    RaceData resolveRaceData(NpcHandle npcHandle) {
        return entityManager.getEntityHandleFromTemplateID(npcHandle.getEntityTemplateID())
                .getEntityData().getRaceData();
    }

    // A resident leaving the world: it stops whatever it was doing, what the players left it at is kept, its body
    // goes and its slot is freed
    private void remove(int resident) {
        leave(resident);
        saveManager.keepBeing(residents.getEntityInstance(resident));
        entityManager.despawnEntity(residents.getEntityInstance(resident));
        residents.remove(resident);
    }

    // What the players have left every resident in the world at kept, as the world's saves are written
    public void keepResidents() {
        for (int i = 0; i < residents.getCount(); i++)
            saveManager.keepBeing(residents.getEntityInstance(residents.get(i)));
    }

    // Possessions \\

    // True when an item a being took up stood as a thing a household keeps, its taking kept in the world's saves
    public boolean takePossession(WorldItemInstance item) {
        return npcPossessionBranch.take(item);
    }

    // How many things a resident's household keeps today, standing or not
    public int countPossessions(int resident) {
        return npcPossessionBranch.countKept(resident);
    }

    // How many more things a resident's household needs today than it keeps
    public int countLacking(int resident) {
        return npcPossessionBranch.countShort(resident);
    }

    // Defeat \\

    // True when the entity is a resident, which falls at the end of the frame remembering what felled it, if
    // anything — anything else is left to its own context
    public boolean defeat(EntityInstance entityInstance, EntityInstance killer) {

        int resident = residents.find(entityInstance);

        if (resident == NpcTableStruct.NONE)
            return false;

        residents.setFallen(resident, true);
        residents.setKiller(resident, killer);

        return true;
    }

    // What of its household's the resident held is set down, everything else it carried and one draw of its loot
    // table are thrown clear of it, it is forgotten where it lived and it leaves the world
    private void fall(int resident) {

        EntityInstance entity = residents.getEntityInstance(resident);
        NpcHandle npcHandle = residents.getNpcHandle(resident);

        npcPossessionBranch.putDown(resident);
        itemScratch.clear();
        collectCarried(entity.getInventoryHandle());

        if (npcHandle.hasLoot())
            lootTableManager.drawLoot(
                    npcHandle.getLootTableID(),
                    entity.getConductHandle().getIdentity() ^ EngineSetting.NPC_LOOT_SALT,
                    entity.getLevel(),
                    resolveKillerLuck(resident),
                    itemScratch);

        for (int i = 0; i < itemScratch.size(); i++)
            throwDrop(entity, itemScratch.get(i), i, itemScratch.size());

        itemScratch.clear();

        forget(resident);
        remove(resident);
    }

    // The day a resident fell kept in the world's saves, ending every trace of its life then, every home's things
    // stood again at once as its tenures worked out anew give them, and a spot set by hand it held left waiting for
    // its next holder
    private void forget(int resident) {

        EntityInstance entity = residents.getEntityInstance(resident);

        saveManager.recordFallen(
                entity.getWorldHandle(), entity.getConductHandle().getIdentity(), clockManager.getCalendarDay());
        npcHouseholdBranch.forget();
        standWaiting();

        if (residents.getHomeIdentity(resident) != EngineSetting.IDENTITY_NONE || residents.isRoaming(resident))
            return;

        vacancies.add(residents.getWorldSpawnStruct(resident));
        vacancyPalettes.add(residents.getWorldSpawnPaletteHandle(resident));
        vacancyChunkCoordinates.add(residents.getHomeChunkCoordinate(resident));
    }

    // A resident leaving the world sets down what of its household's it holds, ends any chat it was in and stops saying
    // whatever it was saying
    private void leave(int resident) {

        npcPossessionBranch.putDown(resident);

        if (residents.getChat(resident) != null)
            npcChatBranch.end(residents.getChat(resident));

        npcSpeechBranch.silence(residents.getEntityInstance(resident));
    }

    // The luck of whatever felled the resident, none when nothing did or it has since left the world
    private float resolveKillerLuck(int resident) {

        EntityInstance killer = residents.getKiller(resident);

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

        int struck = residents.find(target);

        if (struck != NpcTableStruct.NONE && !residents.isFallen(struck)) {
            npcPerceptionBranch.provoke(struck, source, residents.find(source));
            npcSpeechBranch.cry(struck, source);
        }

        for (int i = 0; i < residents.getCount(); i++) {

            int resident = residents.get(i);

            if (resident != struck && !residents.isFallen(resident))
                npcPerceptionBranch.defend(resident, source, target, share);
        }
    }

    // Talk \\

    public void beginTalk(int resident, EntityInstance talker) {
        residents.setTalker(resident, talker);
    }

    public void endTalk(int resident) {
        residents.setTalker(resident, null);
    }

    // What a resident's reply in an exchange does besides being said, toward the being it answered — true when it
    // ends the talk
    public boolean act(int resident, EntityInstance other, DialogueExchangeStruct exchange) {
        return switch (exchange.getAction()) {
            case NONE -> false;
            case LEAVE -> true;
            case RENAME -> {
                dialogueManager.callBeing(residents.getEntityInstance(resident), other, exchange.getGiven());
                yield false;
            }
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
    public void confront(int resident, EntityInstance talker) {
        npcPerceptionBranch.confront(resident, talker);
    }

    // The resident runs from the being it was talking with
    public void frighten(int resident, EntityInstance talker) {
        npcPerceptionBranch.frighten(resident, talker);
    }

    // Something said by a speaker to a listener that moved the listener's regard for the speaker by an amount —
    // every other resident in earshot that thinks well of the listener is moved the same way, by less
    public void overhear(EntityInstance speaker, EntityInstance listener, float amount) {

        if (amount == 0f)
            return;

        for (int i = 0; i < residents.getCount(); i++)
            if (!residents.isFallen(residents.get(i)))
                npcPerceptionBranch.overhear(residents.get(i), speaker, listener, amount);
    }

    // The resident an entity is, by its slot, NpcTableStruct.NONE when it is no resident
    public int findResident(EntityInstance entityInstance) {
        return residents.find(entityInstance);
    }

    // The resident nearest a being in its world that stands at peace, of whatever kind, NpcTableStruct.NONE when
    // there is none
    public int findNearestResident(EntityInstance entityInstance) {

        int nearest = NpcTableStruct.NONE;
        float nearestDistance = Float.POSITIVE_INFINITY;

        for (int i = 0; i < residents.getCount(); i++) {

            int resident = residents.get(i);

            if (residents.isFallen(resident) || !residents.getMind(resident).isPeaceful()
                    || residents.getEntityInstance(resident).getWorldHandle() != entityInstance.getWorldHandle())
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

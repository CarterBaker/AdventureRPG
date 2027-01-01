package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.encounterpipeline.encountermanager.EncounterManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcChatStruct;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTripStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.loremanager.LoreManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.rankpipeline.holding.LandVerdict;
import application.bootstrap.reputepipeline.repute.PortraitStruct;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnPaletteHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcManager extends ManagerPackage {

    /*
     * Owns the NPC palette and every NPC living in the world, held as packed component arrays in one NpcTableStruct, a
     * slot to each, which the branches sweep; spawnResidents() and despawnResidents() are the one way residents enter
     * and leave it, as the items of the chunk they live in come into and go out of the world. A spot set by hand in a
     * construct brings in whoever holds it now, worked out through NpcLifeBranch from the spot's identity and the day;
     * a home brings in its household, the family living there today as NpcHouseholdBranch works it out from the home's
     * identity and the day, each member standing in a floor cell of the home drawn by its identity, every two of them
     * bound as the family makes them (mates, parent and child, brothers and sisters), and the things its household
     * keeps standing about it as NpcPossessionBranch derives them, a member taking up a held one in its hand while an
     * activity asks for it and setting it back down as it leaves; takePossession() hears every such thing a player
     * takes. Every being comes in known by its identity, living its life in its gender, its level drawn from its
     * definition's range by that identity (a child at the least), raised in its profession through ProgressionManager,
     * given its traits, name and resting moods through DialogueManager, bound to every resident already in the world
     * that its definition or theirs binds it to, its colors and shapes set as its line drew them, its size and build
     * drawn by its identity and grown as it ages, a child standing its race's child scale of its grown height and
     * weighing its race's age shape by its youth, and dressed and armed from its gear tables by its identity at its own
     * level and luck, anything drawn that no free slot is made for left behind, and what the players last left it at
     * laid back over it through SaveManager — its regard for them and the names it calls them by — kept again as it
     * leaves. Every NPC_LIFE_CHECK_SECONDS a spot's holder that no longer holds it (dead, or its tenure passed on) and
     * may pass unseen leaves the world and the spot's holder now comes in. Homes are peopled a few a frame as they come
     * into the world, and in the same time every one is traced again, its share of them each frame:
     * a member no longer living there (dead, grown and gone) leaves unseen, one newly come (born, wed, arrived) comes
     * in unseen, and those still there take up the place they now hold and grow, its things coming and going as its
     * ledger says. Beings who roam the world keep to no place: every check, everyone whose way NpcRoamBranch puts near
     * a player comes in where none sees it, on dry ground, leaving unseen once its span or life is over or no player is
     * near. Nobody travels either: NpcTripBranch says who of a home is away from it on any day, so the home comes in
     * without them, the place they stay at brings them in as its visitors, and whoever is on the road between comes in
     * where the road has them near a player; one watched setting out or arriving passes from the one to the other where
     * it stands. NpcMendBranch says whose day has them mend what storms and age brought down of their town. A resident
     * is never simulated: NpcRoutineBranch answers what its day has it do at any moment, NpcSpotBranch where among the
     * others there, and NpcJourneyBranch carries it along that day, so one just come into the world stands and does
     * what it would had it been here all along, and goes on doing so on screen. Only what a player does takes one off
     * its day. Each frame every resident whose chunk has generated takes stock of the beings about it through
     * NpcPerceptionBranch, which settles its mind: a calm one keeps to its day, one whose village a player broke mends
     * it through NpcRepairBranch, a fighting or fleeing one fights or runs through NpcCombatBranch, walking through
     * NpcSteerBranch along the paths PathfindingManager finds, and one whose fight is over walks back to where its day
     * has it now, or is stood there by a check once nobody can see it. One off its day writes what it wants into its
     * input exactly as the player's keys and mouse would, and moves and fights exactly as the player does, through
     * MovementManager and CombatManager.control(). alarm() hears every blow that lands from a source, provoking the
     * struck resident and any near enough that defends the struck, and overhear() hears every word that moves a
     * resident's regard for whoever spoke it, moving the regard of those in earshot who think well of that resident. A
     * resident a being talks with, between beginTalk() and endTalk(), stands and attends to it while calm; confront()
     * turns it on that being and frighten() sets it running from it, as its own reply decides; act() is the one way any
     * reply's action is carried out, whoever spoke, a resident agreeing to call whoever spoke by the name it gave or
     * giving its own among them, resolveCalled() being what it is called until it has, one keeping a shop, through
     * NpcKeeperBranch, trading with whoever spoke, one that keeps the peace, through NpcWardenBranch, settling what
     * they are charged with, one in need, through NpcNeedBranch, asking and being helped, one of standing, through
     * NpcRankBranch, raising whoever spoke, and one who keeps a shop or rules a seat, through NpcHoldingBranch, selling
     * it and handing over its takings, and one who teaches, through NpcClassBranch, taking whoever spoke into its
     * class; brief() writes what stands between the two and, through NpcMomentBranch, the
     * moment itself into a talk first. Residents also talk among themselves through NpcChatBranch, each line held as
     * the player's talk is, and call out through NpcSpeechBranch — greeting a player they see, crying out when struck —
     * every such line hung over the speaker's head for a while, read through getSpeeches(). A resident brought to no
     * health falls through defeat(): at the end of the frame its body is left lying to RemainsManager, still wearing
     * and carrying what it had and one draw of its loot table, by its identity, at its level and by the luck of
     * whatever felled it, and it is a resident no more. Whoever saw a player do it runs to tell of it through
     * NpcWitnessBranch, and whoever comes upon the body has it looked into through NpcInquestBranch. A fall no trace of
     * its life holds can only come of what a player set going, so the day it fell is kept in the world's saves and
     * every trace of its life ends it then: a member of a household is gone from its home for good, and a spot it held
     * passes to its next holder, who comes in unseen. Every NPC is resolved in awake(), before any chunk generates. NPC
     * IDs are assigned in registration order. While held — a recording plays back in their stead — residents still come
     * and go with their chunks but neither think nor move, and are not drawn. While the game is paused they wait where
     * they stand, drawn as they were. Outside the pipeline a resident is its slot in getResidents(), found from its
     * body through findResident().
     */

    // Internal
    private EntityManager entityManager;
    private LootTableManager lootTableManager;
    private MovementManager movementManager;
    private CombatManager combatManager;
    private RemainsManager remainsManager;
    private WorldStreamManager worldStreamManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private LoreManager loreManager;
    private EncounterManager encounterManager;
    private ReputeManager reputeManager;
    private RelationManager relationManager;
    private SaveManager saveManager;
    private BlockManager blockManager;

    // Branches
    private NpcDoorBranch npcDoorBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcCombatBranch npcCombatBranch;
    private NpcRepairBranch npcRepairBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcChatBranch npcChatBranch;
    private NpcLifeBranch npcLifeBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcGuestBranch npcGuestBranch;
    private NpcTripBranch npcTripBranch;
    private NpcMendBranch npcMendBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcJourneyBranch npcJourneyBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcRoamBranch npcRoamBranch;
    private NpcOutlawBranch npcOutlawBranch;
    private NpcKeeperBranch npcKeeperBranch;
    private NpcWardenBranch npcWardenBranch;
    private NpcEncounterBranch npcEncounterBranch;
    private NpcWitnessBranch npcWitnessBranch;
    private NpcInquestBranch npcInquestBranch;
    private NpcNeedBranch npcNeedBranch;
    private NpcSeatBranch npcSeatBranch;
    private NpcRankBranch npcRankBranch;
    private NpcLandBranch npcLandBranch;
    private NpcDressBranch npcDressBranch;
    private NpcMomentBranch npcMomentBranch;
    private NpcSituationBranch npcSituationBranch;
    private NpcHoldingBranch npcHoldingBranch;
    private NpcClassBranch npcClassBranch;

    // Palette
    private Object2IntOpenHashMap<String> npcName2NpcID;
    private ObjectArrayList<NpcHandle> npcID2NpcHandle;

    // Residents
    private NpcTableStruct npcTableStruct;
    private boolean held;
    private float animationsWanted;
    private float animationStretch;

    // Places
    private ObjectArrayList<WorldSpawnStruct> places;
    private ObjectArrayList<WorldSpawnPaletteHandle> placePalettes;
    private LongArrayList placeChunkCoordinates;
    private LongArrayList placeIdentities;
    private BooleanArrayList placesPeopled;
    private int stoodPlace;
    private int peopledPlace;
    private int renewedPlace;
    private float placesDue;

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
    private ObjectArrayList<NpcTripStruct> travellers;
    private ObjectArrayList<EntityInstance> playerScratch;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;
    private Vector3 positionScratch;
    private LoreHearerStruct loreHearerStruct;
    private Vector3 blowScratch;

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
        this.npcDoorBranch = create(NpcDoorBranch.class);
        this.npcSteerBranch = create(NpcSteerBranch.class);
        this.npcPerceptionBranch = create(NpcPerceptionBranch.class);
        this.npcCombatBranch = create(NpcCombatBranch.class);
        this.npcRepairBranch = create(NpcRepairBranch.class);
        this.npcSpeechBranch = create(NpcSpeechBranch.class);
        this.npcChatBranch = create(NpcChatBranch.class);
        this.npcLifeBranch = create(NpcLifeBranch.class);
        this.npcFrameBranch = create(NpcFrameBranch.class);
        this.npcPlaceBranch = create(NpcPlaceBranch.class);
        create(NpcStayBranch.class);
        this.npcGuestBranch = create(NpcGuestBranch.class);
        create(NpcRouteBranch.class);
        this.npcTripBranch = create(NpcTripBranch.class);
        this.npcMendBranch = create(NpcMendBranch.class);
        this.npcHouseholdBranch = create(NpcHouseholdBranch.class);
        this.npcPossessionBranch = create(NpcPossessionBranch.class);
        this.npcRoutineBranch = create(NpcRoutineBranch.class);
        create(NpcSpotBranch.class);
        create(NpcSightBranch.class);
        this.npcJourneyBranch = create(NpcJourneyBranch.class);
        this.npcRoamBranch = create(NpcRoamBranch.class);
        this.npcOutlawBranch = create(NpcOutlawBranch.class);
        this.npcKeeperBranch = create(NpcKeeperBranch.class);
        this.npcWardenBranch = create(NpcWardenBranch.class);
        this.npcEncounterBranch = create(NpcEncounterBranch.class);
        this.npcWitnessBranch = create(NpcWitnessBranch.class);
        this.npcInquestBranch = create(NpcInquestBranch.class);
        create(NpcWayBranch.class);
        this.npcNeedBranch = create(NpcNeedBranch.class);
        this.npcSeatBranch = create(NpcSeatBranch.class);
        this.npcRankBranch = create(NpcRankBranch.class);
        this.npcLandBranch = create(NpcLandBranch.class);
        this.npcDressBranch = create(NpcDressBranch.class);
        this.npcMomentBranch = create(NpcMomentBranch.class);
        this.npcSituationBranch = create(NpcSituationBranch.class);
        this.npcHoldingBranch = create(NpcHoldingBranch.class);
        this.npcClassBranch = create(NpcClassBranch.class);

        // Systems
        create(NpcRenderSystem.class);

        // Places
        this.places = new ObjectArrayList<>();
        this.placePalettes = new ObjectArrayList<>();
        this.placeChunkCoordinates = new LongArrayList();
        this.placeIdentities = new LongArrayList();
        this.placesPeopled = new BooleanArrayList();

        // Vacancies
        this.vacancies = new ObjectArrayList<>();
        this.vacancyPalettes = new ObjectArrayList<>();
        this.vacancyChunkCoordinates = new LongArrayList();

        // Roamers
        this.npcRoamStruct = new NpcRoamStruct();
        this.roamNpcLineageStruct = new NpcLineageStruct();
        this.travellers = new ObjectArrayList<>();
        this.playerScratch = new ObjectArrayList<>();

        // Scratch
        this.itemScratch = new ObjectArrayList<>();
        this.positionScratch = new Vector3();
        this.loreHearerStruct = new LoreHearerStruct();
        this.blowScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.movementManager = get(MovementManager.class);
        this.combatManager = get(CombatManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.loreManager = get(LoreManager.class);
        this.encounterManager = get(EncounterManager.class);
        this.reputeManager = get(ReputeManager.class);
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

        npcPerceptionBranch.collectPlayers(playerScratch);
        npcJourneyBranch.readClock(playerScratch);
        this.animationStretch = Math.max(1f, animationsWanted / EntitySetting.NPC_ANIMATIONS_PER_FRAME);
        this.animationsWanted = 0f;

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident)) {
                fall(resident);
                continue;
            }

            if (isGenerated(npcTableStruct.getEntityInstance(resident)))
                step(resident, deltaTime);
        }

        npcDoorBranch.advance(playerScratch, deltaTime);
        npcSpeechBranch.advance(deltaTime);
        npcChatBranch.advance(deltaTime);
        npcInquestBranch.advance(deltaTime);
        npcClassBranch.advance(playerScratch, deltaTime);
        npcEncounterBranch.advance(playerScratch);

        npcTripBranch.advance();
        npcGuestBranch.advance(clockManager.getCalendarDay());
        npcMendBranch.advance();
        standPlaces();
        peoplePlaces();
        renewPlaces(deltaTime);
        renew(deltaTime);
    }

    private void step(int resident, float deltaTime) {

        if (!npcTableStruct.isPlaced(resident)) {
            npcJourneyBranch.keep(resident, deltaTime);
            return;
        }

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (npcPerceptionBranch.perceive(resident, deltaTime))
            npcInquestBranch.look(resident);

        entityInstance.getEntityInputHandle().clear();
        think(resident, deltaTime);

        if (!npcTableStruct.getJourney(resident).isFollowed()) {
            movementManager.writeMovementState(entityInstance, combatManager.isSlowed(entityInstance),
                    combatManager.isAttacking(entityInstance));
            movementManager.move(entityInstance);
        }

        animate(resident, entityInstance, deltaTime);
        combatManager.control(entityInstance);
    }

    private void animate(int resident, EntityInstance entityInstance, float deltaTime) {

        npcTableStruct.advanceAnimation(resident, deltaTime);

        if (npcTableStruct.getMind(resident) == NpcMind.CALM && !isAnimationDue(resident, deltaTime))
            return;

        entityInstance.updateAnimation(Math.min(
                npcTableStruct.getAnimationSeconds(resident), EntitySetting.NPC_ANIMATION_SECONDS_MAX));
        npcTableStruct.restAnimation(resident);
    }

    private boolean isAnimationDue(int resident, float deltaTime) {

        if (!npcTableStruct.takeSeen(resident))
            return false;

        float seconds = npcPerceptionBranch.resolveAnimationSeconds(resident, playerScratch);

        if (seconds > deltaTime)
            this.animationsWanted += deltaTime / seconds;
        else if (seconds > 0f)
            this.animationsWanted++;

        return npcTableStruct.getAnimationSeconds(resident) >= seconds * animationStretch;
    }

    private void think(int resident, float deltaTime) {

        if (npcTableStruct.getMind(resident) != NpcMind.CALM && npcTableStruct.getMind(resident) != NpcMind.RETURN)
            npcRoutineBranch.release(resident);

        switch (npcTableStruct.getMind(resident)) {
            case CALM -> rest(resident, deltaTime);
            case FIGHT -> npcCombatBranch.fight(resident, deltaTime);
            case FLEE -> npcCombatBranch.flee(resident, npcTableStruct.getFoe(resident), deltaTime);
            case RETURN -> regain(resident, deltaTime);
            case REPAIR -> npcRepairBranch.repair(resident, deltaTime);
            case REPORT -> npcWitnessBranch.report(resident, deltaTime);
            case INSPECT -> npcInquestBranch.inspect(resident, deltaTime);
        }
    }

    private void rest(int resident, float deltaTime) {

        if (npcTableStruct.isTalking(resident)) {
            npcRoutineBranch.pause(resident);
            npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), npcTableStruct.getTalker(resident));
            return;
        }

        if (npcWardenBranch.ward(resident, deltaTime) || npcEncounterBranch.attend(resident, deltaTime)
                || npcKeeperBranch.keep(resident, deltaTime))
            return;

        if (!npcTableStruct.isRoaming(resident) && npcRepairBranch.seek(resident, deltaTime)) {
            npcRoutineBranch.release(resident);
            return;
        }

        npcJourneyBranch.keep(resident, deltaTime);
    }

    private void regain(int resident, float deltaTime) {
        if (npcTableStruct.isTalking(resident))
            npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), npcTableStruct.getTalker(resident));
        else
            npcJourneyBranch.regain(resident, deltaTime);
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

        resync();
        renewRoamers();
    }

    private void resync() {
        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (!npcTableStruct.isFallen(npcTableStruct.get(i)))
                npcJourneyBranch.resync(npcTableStruct.get(i));
    }

    // Roamers \\

    private void renewRoamers() {

        double day = clockManager.getCalendarDay();

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (!npcTableStruct.isRoaming(resident) || npcTableStruct.isFallen(resident))
                continue;

            if ((npcRoamBranch.isGone(resident, day)
                    || npcTableStruct.isTravelling(resident) && !npcTripBranch.isOnRoad(resident, day))
                    && npcLifeBranch.isUnseen(resident))
                remove(resident);
            else
                rehome(resident);
        }

        for (int i = 0; i < playerScratch.size(); i++) {

            EntityInstance entityInstance = playerScratch.get(i);

            npcFrameBranch.locate(entityInstance);
            npcRoamBranch.collect(
                    entityInstance.getWorldHandle(), npcFrameBranch.getLocatedX(), npcFrameBranch.getLocatedZ(),
                    EntitySetting.NPC_ROAM_SPAWN_BLOCKS, day, npcRoamStruct);

            for (int found = 0; found < npcRoamStruct.getCount(); found++)
                if (npcTableStruct.find(npcRoamStruct.getIdentity(found)) == EntitySetting.NPC_TABLE_SLOT_NONE)
                    spawnRoamer(entityInstance, found);

            npcTripBranch.collectTravellers(entityInstance, day, travellers);

            for (int found = 0; found < travellers.size(); found++)
                if (npcTableStruct.find(travellers.get(found).getIdentity()) == EntitySetting.NPC_TABLE_SLOT_NONE)
                    spawnTraveller(entityInstance, travellers.get(found), day);
        }
    }

    private void rehome(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        npcTableStruct.rehome(resident, entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF, position.y, position.z + size.z * EngineSetting.HALF);
    }

    private void spawnRoamer(EntityInstance playerEntityInstance, int found) {

        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long playerChunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(npcFrameBranch.settleChunk(
                worldHandle, playerChunkCoordinate, npcFrameBranch.toFrame(
                        worldHandle, playerChunkCoordinate, npcRoamStruct.getPositionX(found), 0f,
                        npcRoamStruct.getPositionZ(found), positionScratch)));

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return;

        int blockX = (int) positionScratch.x;
        int blockZ = (int) positionScratch.z;
        int blockY = WorldPositionUtility.findSafeSpawnHeight(chunkInstance, blockManager, blockX,
                EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE, blockZ);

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
        npcTableStruct.getJourney(resident).setWary();
        npcKeeperBranch.arrive(resident);
    }

    private void spawnTraveller(EntityInstance playerEntityInstance, NpcTripStruct npcTripStruct, double day) {

        if (!npcTripBranch.resolveStand(playerEntityInstance, npcTripStruct, day, positionScratch))
            return;

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(npcFrameBranch.settleChunk(
                playerEntityInstance.getWorldHandle(),
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(), positionScratch));
        NpcLineageStruct npcLineageStruct = npcTripStruct.getLineage();
        int resident = enter(
                chunkInstance, null, null, getNpcHandleFromNpcID(npcLineageStruct.getNpcID()), npcLineageStruct,
                (int) positionScratch.x, (int) positionScratch.y, (int) positionScratch.z);

        npcTableStruct.travel(resident, npcTripStruct);
        npcKeeperBranch.arrive(resident);
    }

    private void setOut(int resident) {

        npcPossessionBranch.putDown(resident);
        npcKeeperBranch.stepDown(resident);
        npcTableStruct.travel(resident, npcTableStruct.getTrip(resident));
        rehome(resident);
        npcTableStruct.getJourney(resident).moveHouse();
        npcKeeperBranch.arrive(resident);
    }

    private boolean isSucceeded(int resident, ChunkInstance chunkInstance) {

        WorldSpawnStruct worldSpawnStruct = npcTableStruct.getWorldSpawnStruct(resident);
        long holder = npcLifeBranch.resolveHolder(
                resolveSpotIdentity(chunkInstance, worldSpawnStruct),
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

    private void renewPlaces(float deltaTime) {

        placesDue = Math.min(
                places.size(), placesDue + places.size() * deltaTime / EntitySetting.NPC_LIFE_CHECK_SECONDS);

        while (placesDue >= 1f) {
            placesDue--;
            renewedPlace = (renewedPlace + 1) % places.size();
            renewPlace(renewedPlace);
        }
    }

    private void renewPlace(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(index));

        if (chunkInstance == null)
            return;

        long placeIdentity = placeIdentities.getLong(index);
        WorldSpawnStruct worldSpawnStruct = places.get(index);
        int place = resolvePlace(chunkInstance, worldSpawnStruct);

        npcPossessionBranch.stand(place, chunkInstance, worldSpawnStruct);

        if (!placesPeopled.getBoolean(index) || !npcHouseholdBranch.isReady(place))
            return;

        double day = clockManager.getCalendarDay();
        NpcHouseholdStruct npcHouseholdStruct = npcHouseholdBranch.gatherPlace(place, day);

        npcKeeperBranch.stand(
                place, placeIdentity, chunkInstance, worldSpawnStruct,
                npcHouseholdStruct.getCount() > 0 || npcHouseholdBranch.isHeld(place, day));

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getHomeIdentity(resident) != placeIdentity || npcTableStruct.isFallen(resident))
                continue;

            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
            int member = npcHouseholdStruct.find(entityInstance.getConductHandle().getIdentity());

            if (member != EngineSetting.INDEX_NOT_FOUND) {
                npcTableStruct.join(resident, placeIdentity, npcHouseholdStruct.get(member).getRole(),
                        grow(entityInstance));
                npcTableStruct.setTrip(resident, npcHouseholdStruct.getTrip(member));
            }
            else if (npcTripBranch.isOnRoad(resident, day))
                setOut(resident);
            else if (npcLifeBranch.isUnseen(resident))
                remove(resident);
        }

        bringIn(index, chunkInstance, npcHouseholdStruct, true);
    }

    private void standPlaces() {

        int lookedAt = Math.min(places.size(), EntitySetting.NPC_PLACES_LOOKED_AT_PER_FRAME);
        int stood = 0;

        for (int i = 0; i < lookedAt && stood < EntitySetting.NPC_PLACES_STOOD_PER_FRAME; i++) {

            stoodPlace = (stoodPlace + 1) % places.size();

            if (standPlace(stoodPlace))
                stood++;
        }
    }

    private boolean standPlace(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(index));
        int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(index));

        if (chunkInstance == null || place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                || npcPossessionBranch.isStood(place))
            return false;

        npcPossessionBranch.stand(place, chunkInstance, places.get(index));
        npcKeeperBranch.stand(
                place, placeIdentities.getLong(index), chunkInstance, places.get(index),
                npcHouseholdBranch.isHeld(place, clockManager.getCalendarDay()));

        return npcPossessionBranch.isStood(place);
    }

    private void peoplePlaces() {

        int lookedAt = Math.min(places.size(), EntitySetting.NPC_PLACES_LOOKED_AT_PER_FRAME);
        int peopled = 0;

        for (int i = 0; i < lookedAt && peopled < EntitySetting.NPC_PLACES_PEOPLED_PER_FRAME; i++) {

            peopledPlace = (peopledPlace + 1) % places.size();

            if (!placesPeopled.getBoolean(peopledPlace) && peoplePlace(peopledPlace))
                peopled++;
        }
    }

    private boolean peoplePlace(int index) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(index));

        if (chunkInstance == null)
            return false;

        int place = resolvePlace(chunkInstance, places.get(index));

        if (!npcHouseholdBranch.isReady(place))
            return false;

        placesPeopled.set(index, true);
        bringIn(index, chunkInstance,
                npcHouseholdBranch.gatherPlace(place, clockManager.getCalendarDay()), false);

        return true;
    }

    private void bringIn(
            int index,
            ChunkInstance chunkInstance,
            NpcHouseholdStruct npcHouseholdStruct,
            boolean wary) {
        for (int i = 0; i < npcHouseholdStruct.getCount(); i++) {

            int resident = npcTableStruct.find(npcHouseholdStruct.get(i).getIdentity());

            if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
                spawnMember(index, chunkInstance, npcHouseholdStruct, i, wary);
            else if (!npcTableStruct.isFallen(resident)
                    && npcTableStruct.getHomeIdentity(resident) != placeIdentities.getLong(index))
                moveIn(resident, index, chunkInstance, npcHouseholdStruct, i);
        }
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
    }

    boolean isAwaited(WorldHandle worldHandle, long nearChunkCoordinate, int place) {

        int index = placeIdentities.indexOf(npcPlaceBranch.getPlaces().getIdentity(place));

        if (npcPossessionBranch.isStood(place))
            return index != EngineSetting.INDEX_NOT_FOUND && !placesPeopled.getBoolean(index);

        if (index != EngineSetting.INDEX_NOT_FOUND)
            return true;

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                npcPlaceBranch.resolveChunk(worldHandle, nearChunkCoordinate, place));

        return chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.ITEM_STAND_DATA);
    }

    public void despawnResidents(long chunkCoordinate) {

        for (int i = 0; i < places.size(); i++) {

            if (placeChunkCoordinates.getLong(i) != chunkCoordinate)
                continue;

            int place = npcPlaceBranch.getPlaces().find(placeIdentities.getLong(i));

            npcKeeperBranch.close(placeIdentities.getLong(i));

            if (place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                npcPossessionBranch.leave(place);
        }

        for (int i = npcTableStruct.getCount() - 1; i >= 0; i--) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getHomeChunkCoordinate(resident) != chunkCoordinate)
                continue;

            if (npcTableStruct.isFallen(resident))
                fall(resident);
            else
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
            placesPeopled.removeBoolean(i);
        }
    }

    private void spawnResident(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        NpcHandle npcHandle = npcSeatBranch.resolveHolder(
                chunkInstance.getWorldHandle(),
                resolvePlace(chunkInstance, worldSpawnStruct),
                getNpcHandleFromNpcID(worldSpawnStruct.getNpcID()));
        NpcLineageStruct npcLineageStruct = npcLifeBranch.trace(
                resolveSpotIdentity(chunkInstance, worldSpawnStruct),
                chunkInstance.getWorldHandle(),
                npcHandle,
                resolveRaceData(npcHandle));

        npcKeeperBranch.arrive(enter(
                chunkInstance, worldSpawnPaletteHandle, worldSpawnStruct, npcHandle, npcLineageStruct,
                worldSpawnStruct.getBlockX(), worldSpawnStruct.getBlockY(), worldSpawnStruct.getBlockZ()));
    }

    private void spawnPlace(
            ChunkInstance chunkInstance,
            WorldSpawnPaletteHandle worldSpawnPaletteHandle,
            WorldSpawnStruct worldSpawnStruct) {

        int place = resolvePlace(chunkInstance, worldSpawnStruct);
        long placeIdentity = npcPlaceBranch.getPlaces().getIdentity(place);

        places.add(worldSpawnStruct);
        placePalettes.add(worldSpawnPaletteHandle);
        placeChunkCoordinates.add(chunkInstance.getCoordinate());
        placeIdentities.add(placeIdentity);
        placesPeopled.add(false);
        npcKeeperBranch.stand(
                place, placeIdentity, chunkInstance, worldSpawnStruct,
                npcHouseholdBranch.isHeld(place, clockManager.getCalendarDay()));
    }

    private long resolveSpotIdentity(ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {
        return IdentityUtility.fromSpawn(
                npcPlaceBranch.getPlaces().getLineIdentity(resolvePlace(chunkInstance, worldSpawnStruct)),
                worldSpawnStruct.getSpawnIndex());
    }

    private int resolvePlace(ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();

        npcHouseholdBranch.prepare(worldHandle);

        return npcPlaceBranch.resolve(
                worldHandle,
                worldSpawnStruct.getConstruct(),
                worldSpawnStruct.getDwelling(),
                worldSpawnStruct.getAnchorX(),
                worldSpawnStruct.getAnchorY(),
                worldSpawnStruct.getAnchorZ(),
                worldSpawnStruct.getQuarterTurns());
    }

    private void spawnMember(
            int index,
            ChunkInstance chunkInstance,
            NpcHouseholdStruct npcHouseholdStruct,
            int member,
            boolean wary) {

        NpcLineageStruct npcLineageStruct = npcHouseholdStruct.get(member);

        resolveSpot(
                chunkInstance, places.get(index), npcLineageStruct.getIdentity(),
                EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT, positionScratch);

        int resident = enter(
                chunkInstance,
                placePalettes.get(index),
                places.get(index),
                getNpcHandleFromNpcID(npcLineageStruct.getNpcID()),
                npcLineageStruct,
                (int) positionScratch.x,
                (int) positionScratch.y,
                (int) positionScratch.z);

        join(resident, index, npcHouseholdStruct, member);

        if (wary)
            npcTableStruct.getJourney(resident).setWary();
    }

    private void moveIn(
            int resident,
            int index,
            ChunkInstance chunkInstance,
            NpcHouseholdStruct npcHouseholdStruct,
            int member) {

        npcPossessionBranch.putDown(resident);
        npcKeeperBranch.stepDown(resident);
        npcTableStruct.settle(resident, placePalettes.get(index), places.get(index));
        lodge(resident, chunkInstance, places.get(index));
        npcTableStruct.getJourney(resident).moveHouse();
        join(resident, index, npcHouseholdStruct, member);
    }

    private void join(int resident, int index, NpcHouseholdStruct npcHouseholdStruct, int member) {

        npcTableStruct.join(resident, placeIdentities.getLong(index), npcHouseholdStruct.get(member).getRole(),
                npcTableStruct.getEntityInstance(resident)
                .getLifeHandle().resolveAgeYears(clockManager.getCalendarDay(), clockManager.getDaysPerYear())
                < resolveRaceData(npcTableStruct.getNpcHandle(resident)).getAdultYears());
        npcTableStruct.setTrip(resident, npcHouseholdStruct.getTrip(member));
        npcKeeperBranch.arrive(resident);
    }

    private void lodge(int resident, ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {

        resolveSpot(
                chunkInstance, worldSpawnStruct,
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity(),
                EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT, positionScratch);
        npcTableStruct.rehome(
                resident, chunkInstance.getCoordinate(),
                (float) (positionScratch.x + WorldSetting.BLOCK_CENTER_OFFSET), positionScratch.y,
                (float) (positionScratch.z + WorldSetting.BLOCK_CENTER_OFFSET));
    }

    Vector3 resolveSpot(
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            long identity,
            long salt,
            Vector3 out) {

        ConstructDwellingStruct constructDwellingStruct = worldSpawnStruct.getDwelling();
        int count = constructDwellingStruct.getFloorCellCount();

        if (count == 0)
            return resolveCommonsSpot(chunkInstance, worldSpawnStruct, identity, out);

        return resolveCellSpot(
                worldSpawnStruct, constructDwellingStruct.getFirstFloorCell() + drawFloorCell(identity, salt, count),
                out);
    }

    private static int drawFloorCell(long identity, long salt, int count) {
        return Math.min(count - 1, (int) (BiomeFieldUtility.hash01(identity ^ salt) * count));
    }

    private static Vector3 resolveCellSpot(WorldSpawnStruct worldSpawnStruct, int cell, Vector3 out) {

        ConstructHandle constructHandle = worldSpawnStruct.getConstruct();
        int turns = worldSpawnStruct.getQuarterTurns();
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

        ConstructHandle constructHandle = worldSpawnStruct.getConstruct();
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
        reputeManager.disguise(
                entityInstance, npcHandle.getNpcName(),
                npcLifeBranch.resolveNature(entityInstance.getConductHandle().getIdentity()));
        npcDressBranch.dress(entityInstance, npcHandle, chunkInstance);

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

        npcJourneyBranch.hide(resident);

        return resident;
    }

    private void raise(EntityInstance entityInstance, NpcHandle npcHandle, NpcLineageStruct npcLineageStruct) {

        RaceData raceData = entityInstance.getRaceData();
        long identity = npcLineageStruct.getIdentity();
        boolean young = (clockManager.getCalendarDay() - npcLineageStruct.getBirthDay()) / clockManager.getDaysPerYear()
                < raceData.getAdultYears();
        int level = young ? npcHandle.getLevelMin() : drawLevel(npcHandle, identity);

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
                young, identity);
    }

    int drawLevel(NpcHandle npcHandle, long identity) {

        int levelSpan = npcHandle.getLevelMax() - npcHandle.getLevelMin() + 1;

        return npcHandle.getLevelMin() + Math.min(levelSpan - 1,
                (int) (npcLifeBranch.draw(identity, EntitySetting.NPC_LEVEL_SALT) * levelSpan));
    }

    private void varyAppearance(EntityInstance entityInstance, NpcLineageStruct npcLineageStruct) {

        if (!entityInstance.hasAppearance())
            return;

        AppearanceData appearanceData = entityInstance.getRaceData().getAppearanceData();
        AppearanceHandle appearanceHandle = entityInstance.getAppearanceHandle();

        for (int i = 0; i < Math.min(appearanceData.getColorCount(), npcLineageStruct.getColorCount()); i++) {
            Color color = appearanceData.getPalette(i)[npcLineageStruct.getColorIndex(i)];

            appearanceHandle.setColor(i, color.r, color.g, color.b);
        }

        for (int i = 0; i < appearanceData.getShapeCount(); i++) {

            if (!appearanceData.getShape(i).isShownToPlayer())
                continue;

            float min = appearanceData.getShapeMin(entityInstance.getGenderID(), i);
            float max = appearanceData.getShapeMax(entityInstance.getGenderID(), i);
            float spread = (max - min) * EntitySetting.NPC_SHAPE_VARIATION;

            appearanceHandle.stageShapeValue(i, Math.clamp(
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
        entityInstance.setSize(entityInstance.getSize());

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

    public boolean defeat(
            EntityInstance entityInstance,
            EntityInstance killerEntityInstance,
            Vector3 blow,
            float severing) {

        int resident = npcTableStruct.find(entityInstance);

        if (resident == EntitySetting.NPC_TABLE_SLOT_NONE)
            return false;

        npcTableStruct.fall(resident, killerEntityInstance, blow, severing);

        return true;
    }

    private void fall(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        npcWardenBranch.hearFall(resident);
        npcWitnessBranch.hearFall(resident);
        npcRankBranch.hearFall(resident);
        npcOutlawBranch.hearFall(resident);
        npcPossessionBranch.putDown(resident);
        itemScratch.clear();
        npcNeedBranch.hearFall(resident, itemScratch);

        if (npcHandle.hasLoot())
            lootTableManager.drawLoot(
                    npcHandle.getLootTableID(),
                    entityInstance.getConductHandle().getIdentity() ^ EntitySetting.NPC_LOOT_SALT,
                    entityInstance.getLevel(),
                    resolveKillerLuck(resident),
                    itemScratch);

        lay(resident, entityInstance, npcHandle.getTemperament().isLawless());
        itemScratch.clear();
    }

    private void lay(int resident, EntityInstance entityInstance, boolean lawless) {

        EntityInstance killerEntityInstance = npcTableStruct.getKiller(resident);
        long killerIdentity = killerEntityInstance != null ? killerEntityInstance.getConductHandle().getIdentity()
                : ProgressionSetting.IDENTITY_NONE;
        boolean young = npcTableStruct.isYoung(resident);
        float health = entityInstance.getStat(statManager.getHealthStatID());
        float severing = npcTableStruct.getSevering(resident);

        blowScratch.set(npcTableStruct.getBlow(resident));

        if (!lawless)
            ownCarried(entityInstance);

        forget(resident);
        remove(resident);
        remainsManager.finish(
                remainsManager.lay(entityInstance, killerIdentity, !lawless, !young, health, itemScratch),
                killerEntityInstance, blowScratch, severing);
    }

    private void ownCarried(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        long identity = entityInstance.getConductHandle().getIdentity();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (inventoryHandle.hasItem(equipmentBoxStruct))
                own(inventoryHandle.getItem(equipmentBoxStruct), identity);

        for (int i = 0; i < itemScratch.size(); i++)
            own(itemScratch.get(i), identity);
    }

    private void forget(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        saveManager.recordFallen(
                entityInstance.getWorldHandle(), entityInstance.getConductHandle().getIdentity(),
                clockManager.getCalendarDay());
        npcHouseholdBranch.forget();
        npcTripBranch.hearFall(entityInstance.getConductHandle().getIdentity());
        npcMendBranch.forget();
        npcSeatBranch.forget();
        npcPossessionBranch.forget(npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident)));

        if (npcTableStruct.getHomeIdentity(resident) != ProgressionSetting.IDENTITY_NONE
                || npcTableStruct.isRoaming(resident))
            return;

        vacancies.add(npcTableStruct.getWorldSpawnStruct(resident));
        vacancyPalettes.add(npcTableStruct.getWorldSpawnPaletteHandle(resident));
        vacancyChunkCoordinates.add(npcTableStruct.getHomeChunkCoordinate(resident));
    }

    private void leave(int resident) {

        npcPossessionBranch.putDown(resident);
        npcKeeperBranch.leave(resident);
        npcWitnessBranch.leave(resident);
        npcInquestBranch.leave(resident);
        encounterManager.drop(npcTableStruct.getEntityInstance(resident));

        if (npcTableStruct.getChat(resident) != null)
            npcChatBranch.end(npcTableStruct.getChat(resident));

        npcSpeechBranch.silence(npcTableStruct.getEntityInstance(resident));
    }

    private float resolveKillerLuck(int resident) {

        EntityInstance entityInstance = npcTableStruct.getKiller(resident);

        return entityInstance != null ? entityInstance.getStat(statManager.getLuckStatID()) : 0f;
    }

    // Alarm \\

    public void alarm(EntityInstance sourceEntityInstance, EntityInstance targetEntityInstance, float share) {

        if (sourceEntityInstance == targetEntityInstance)
            return;

        int struck = npcTableStruct.find(targetEntityInstance);

        if (struck != EntitySetting.NPC_TABLE_SLOT_NONE && !npcTableStruct.isFallen(struck)) {
            npcWardenBranch.hearBlow(struck, sourceEntityInstance);
            npcPerceptionBranch.provoke(struck, sourceEntityInstance, npcTableStruct.find(sourceEntityInstance));
            npcSpeechBranch.cry(struck, sourceEntityInstance);
        }

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (resident != struck && !npcTableStruct.isFallen(resident))
                npcPerceptionBranch.defend(resident, sourceEntityInstance, targetEntityInstance, share);
        }
    }

    // Law \\

    public void collectPlayers(ObjectArrayList<EntityInstance> out) {
        npcPerceptionBranch.collectPlayers(out);
    }

    public int findNoticing(EntityInstance entityInstance) {
        return npcPerceptionBranch.findNoticing(entityInstance);
    }

    public boolean isSomeoneAbout(EntityInstance entityInstance) {
        return npcPerceptionBranch.isSomeoneAbout(entityInstance);
    }

    public void catchTaking(int resident, EntityInstance entityInstance) {
        npcWardenBranch.catchTaking(resident, entityInstance);
    }

    public void witnessButchery(EntityInstance offenderEntityInstance, RemainsInstance remainsInstance) {
        npcInquestBranch.hearButchery(offenderEntityInstance, remainsInstance);
    }

    public void partWitnesses(EntityInstance offenderEntityInstance) {
        npcWitnessBranch.part(offenderEntityInstance);
    }

    public void keepWitnesses(WorldHandle worldHandle, ObjectArrayList<CrimeRecordStruct> out) {
        npcWitnessBranch.keep(worldHandle, out);
    }

    public boolean isWatchedAt(WorldHandle worldHandle, long chunkCoordinate, Vector3 position) {
        return npcPerceptionBranch.isWatchedAt(worldHandle, chunkCoordinate, position.x, position.y, position.z);
    }

    public void witness(EntityInstance offenderEntityInstance, long wrongedIdentity, float regard) {
        npcWardenBranch.witness(offenderEntityInstance, wrongedIdentity, regard);
    }

    public long findHome(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        return findHome(
                entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF, position.y, position.z + size.z * EngineSetting.HALF);
    }

    private long findHome(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        for (int i = 0; i < places.size(); i++) {

            ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(placeChunkCoordinates.getLong(i));

            if (chunkInstance != null && chunkInstance.getWorldHandle() == worldHandle
                    && ConstructPlacementUtility.contains(
                            worldHandle, places.get(i), placeChunkCoordinates.getLong(i), chunkCoordinate, x, y, z))
                return isPeopled(chunkInstance, places.get(i))
                        ? placeIdentities.getLong(i) : ProgressionSetting.IDENTITY_NONE;
        }

        return ProgressionSetting.IDENTITY_NONE;
    }

    private boolean isPeopled(ChunkInstance chunkInstance, WorldSpawnStruct worldSpawnStruct) {

        double day = clockManager.getCalendarDay();
        int place = resolvePlace(chunkInstance, worldSpawnStruct);

        return npcPlaceBranch.getPlaces().getKind(place) == NpcPlaceKind.HOME && (npcHouseholdBranch.isHeld(place, day)
                || npcHouseholdBranch.gatherPlace(place, day).getCount() > 0);
    }

    public void claimItem(WorldItemInstance worldItemInstance, ItemInstance itemInstance) {

        if (worldItemInstance.getOrigin() == WorldItemOrigin.PLACED)
            return;

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        long home = findHome(
                worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate()).getWorldHandle(),
                worldItemInstance.getChunkCoordinate(),
                (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * EngineSetting.HALF / resolution,
                worldItemInstance.getMinY() / resolution,
                (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * EngineSetting.HALF / resolution);

        if (home != ProgressionSetting.IDENTITY_NONE)
            own(itemInstance, home);
    }

    private void own(ItemInstance itemInstance, long home) {

        itemInstance.setOwnerIdentity(home);

        if (!itemInstance.hasContainer())
            return;

        ObjectArrayList<ContainerSlotStruct> slots = itemInstance.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++)
            own(slots.get(i).getItemInstance(), home);
    }

    // Talk \\

    public void beginTalk(int resident, EntityInstance entityInstance) {
        npcTableStruct.setTalker(resident, entityInstance);
    }

    public boolean openEncounter(
            int resident,
            EntityInstance entityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {
        return encounterManager.openTalk(
                resident, npcTableStruct.getEntityInstance(resident), entityInstance, dialogueExchangeInstance);
    }

    public void endTalk(int resident) {

        encounterManager.closeTalk(resident, npcTableStruct.getEntityInstance(resident));
        npcTableStruct.setTalker(resident, null);
    }

    public void brief(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        dialogueExchangeInstance.getMatters().clear();
        npcMomentBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        npcSituationBranch.brief(resident, dialogueExchangeInstance.getMatters());
        npcWardenBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        npcWitnessBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        npcOutlawBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        npcKeeperBranch.brief(resident, entityInstance, dialogueExchangeInstance);
        npcNeedBranch.brief(resident, entityInstance, dialogueExchangeInstance);
        npcRankBranch.brief(resident, entityInstance, dialogueExchangeInstance);
        npcLandBranch.brief(resident, dialogueExchangeInstance.getMatters());
        npcHoldingBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        npcClassBranch.brief(resident, entityInstance, dialogueExchangeInstance.getMatters());
        loreHearerStruct.set(
                residentEntityInstance.getConductHandle().getIdentity(),
                residentEntityInstance.getCareerHandle().getActiveProfessionID(),
                residentEntityInstance.getConductHandle()
                        .getAffinity(entityInstance.getConductHandle().getIdentity()),
                npcLandBranch.findGovernment(residentEntityInstance));
        loreManager.brief(dialogueExchangeInstance, loreHearerStruct);
        encounterManager.brief(resident, residentEntityInstance, entityInstance, dialogueExchangeInstance);
    }

    public boolean act(int resident, EntityInstance entityInstance, DialogueExchangeInstance dialogueExchangeInstance) {
        return switch (dialogueExchangeInstance.getAction()) {
            case NONE, BROWSE -> false;
            case LEAVE -> true;
            case RENAME -> {
                dialogueManager.callBeing(npcTableStruct.getEntityInstance(resident), entityInstance,
                        dialogueExchangeInstance.getGiven());

                yield false;
            }
            case INTRODUCE -> {
                dialogueManager.introduceBeing(npcTableStruct.getEntityInstance(resident), entityInstance);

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
            case ATONE, DISMISS, DEFY -> {
                npcWardenBranch.settle(resident, entityInstance, dialogueExchangeInstance.getAction());

                yield false;
            }
            case BRIBE, HUSH -> {
                npcWitnessBranch.settle(resident, entityInstance, dialogueExchangeInstance.getAction());

                yield false;
            }
            case PAY, HAGGLE, ACCEPT, REFUSE -> {
                npcKeeperBranch.settle(resident, entityInstance, dialogueExchangeInstance);

                yield false;
            }
            case ASK, RECEIVE, RECEIVE_GIFT, MISS -> {
                npcNeedBranch.settle(resident, entityInstance, dialogueExchangeInstance);

                yield false;
            }
            case RAISE -> {
                npcRankBranch.raise(resident, entityInstance, dialogueExchangeInstance.getHeard());

                yield false;
            }
            case SELL_SHOP, HAND_TAKINGS -> {
                npcHoldingBranch.settle(resident, entityInstance, dialogueExchangeInstance.getAction());

                yield false;
            }
            case ENCOUNTER -> encounterManager.settle(
                    resident, npcTableStruct.getEntityInstance(resident), entityInstance, dialogueExchangeInstance);
            case ENROL -> {
                npcClassBranch.enrol(resident, entityInstance);

                yield false;
            }
        };
    }

    public String resolveCalled(int resident, EntityInstance entityInstance) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        if (entityInstance.getDispositionHandle()
                .knowsName(residentEntityInstance.getConductHandle().getIdentity()))
            return DialogueTextUtility.toName(residentEntityInstance.getDispositionHandle().getName());

        if (npcTableStruct.getRole(resident) == NpcHouseholdRole.STUDENT)
            return EntitySetting.NPC_CALLED_STUDENT;

        return npcTableStruct.isYoung(resident)
                ? EntitySetting.NPC_CALLED_YOUNG
                : dialogueManager.resolveTitle(residentEntityInstance);
    }

    public LandVerdict surveyLand(EntityInstance entityInstance, int claimBlocks) {
        return npcHoldingBranch.survey(entityInstance, claimBlocks);
    }

    public boolean claimLand(EntityInstance entityInstance, ItemInstance itemInstance) {
        return npcHoldingBranch.claim(entityInstance, itemInstance);
    }

    public ShopInstance findShop(int resident) {
        return npcKeeperBranch.findShop(resident);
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

    public PortraitStruct findOutlaw(WorldHandle worldHandle, double worldX, double worldZ) {
        return npcOutlawBranch.find(worldHandle, worldX, worldZ);
    }

    public boolean isOutlaw(int resident) {
        return npcOutlawBranch.isOutlaw(
                npcTableStruct.getNpcHandle(resident),
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity());
    }

    public int countNear(EntityInstance entityInstance, float reach) {

        int count = 0;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isPlaced(resident) && !npcTableStruct.isFallen(resident)
                    && npcTableStruct.getEntityInstance(resident) != entityInstance
                    && npcTableStruct.getEntityInstance(resident).getWorldHandle() == entityInstance.getWorldHandle()
                    && npcPerceptionBranch.resolveDistanceSquared(resident, entityInstance) <= reach * reach)
                count++;
        }

        return count;
    }

    public boolean isApproachable(int resident) {
        return npcTableStruct.getMind(resident).isPeaceful() || npcWitnessBranch.isCornered(resident)
                || npcTableStruct.isTalking(resident) && npcTableStruct.getMind(resident) == NpcMind.RETURN;
    }

    public int chooseResident(EntityInstance entityInstance) {
        return npcSituationBranch.choose(entityInstance);
    }

    public void beginSituation(int resident, EntityInstance entityInstance) {
        npcSituationBranch.begin(resident, entityInstance);
    }

    public void endSituation() {
        npcSituationBranch.end();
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

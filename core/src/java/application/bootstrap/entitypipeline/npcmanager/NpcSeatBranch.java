package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructSpawnStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcSeatBranch extends BranchPackage {

    /*
     * Who rules where, for NpcManager, known without any castle coming into the world. Every province is ruled from its
     * seat, by the strongest being that rules and lives at a spot set there for certain, and a province a kingdom holds
     * answers to that kingdom's crown as well. Who sits on a throne follows from how the land is governed: in the seat
     * of a kingdom's own capital the ruler its government names, on every other throne its government's vassal, and
     * always the same being, so a fallen king is the lord of what was its capital. find() finds who rules the ground a
     * being stands on by tracing the holder of each of the two spots as it would come into the world; it is kept until
     * another chunk is asked about, the day turns or somebody falls. findOwn() finds the seat a resident who rules sits
     * in.
     */

    // Internal
    private NpcManager npcManager;
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private ProfessionManager professionManager;
    private PlaceManager placeManager;
    private SettlementManager settlementManager;
    private KingdomManager kingdomManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;

    // Seat
    private WorldHandle askedWorldHandle;
    private long askedChunkCoordinate;
    private long askedDay;
    private boolean found;
    private boolean inCapital;
    private long seatIdentity;
    private double seatX;
    private double seatZ;
    private String rulerName;
    private String kingdomName;
    private String crownName;

    // Scratch
    private IntArrayList placeScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.placeScratch = new IntArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.placeManager = get(PlaceManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
    }

    // Find \\

    boolean find(EntityInstance entityInstance) {

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        long day = (long) Math.floor(clockManager.getCalendarDay());

        if (worldHandle == askedWorldHandle && chunkCoordinate == askedChunkCoordinate && day == askedDay)
            return found;

        this.askedWorldHandle = worldHandle;
        this.askedChunkCoordinate = chunkCoordinate;
        this.askedDay = day;
        this.crownName = null;
        this.found = false;

        if (!worldHandle.isGlobe())
            return false;

        npcFrameBranch.locate(entityInstance);

        long provinceID = placeManager.resolveProvince(
                worldHandle, npcFrameBranch.getLocatedX(), npcFrameBranch.getLocatedZ()).getPlaceID();

        findCrown(worldHandle, provinceID);
        findRuler(worldHandle, provinceID);

        return found;
    }

    void forget() {
        this.askedWorldHandle = null;
    }

    private void findCrown(WorldHandle worldHandle, long provinceID) {

        KingdomStruct kingdomStruct = kingdomManager.findKingdom(worldHandle, provinceID);

        if (kingdomStruct == null)
            return;

        this.inCapital = kingdomStruct.getCapitalProvinceID() == provinceID;
        this.kingdomName = kingdomStruct.getKingdomName();

        int capital = findSeat(worldHandle, kingdomStruct.getCapitalProvinceID());

        if (capital != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            this.crownName = nameRuler(worldHandle, capital);
    }

    private void findRuler(WorldHandle worldHandle, long provinceID) {

        int seat = findSeat(worldHandle, provinceID);

        if (seat == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return;

        this.found = true;
        this.seatIdentity = npcPlaceBranch.getPlaces().getIdentity(seat);
        this.seatX = npcPlaceBranch.getPlaces().getAnchorX(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.seatZ = npcPlaceBranch.getPlaces().getAnchorZ(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.rulerName = nameRuler(worldHandle, seat);
    }

    private int findSeat(WorldHandle worldHandle, long provinceID) {

        int strongest = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        long seatCell = settlementManager.getSeatCell(worldHandle, provinceID);

        if (seatCell == WorldSetting.SETTLEMENT_CELL_NONE)
            return strongest;

        int strength = EntitySetting.NPC_RULING_NONE;
        IntArrayList planPlaces = npcPlaceBranch.resolvePlanPlaces(
                worldHandle, settlementManager.getTown(worldHandle, seatCell));

        for (int i = 0; i < planPlaces.size(); i++) {

            if (!npcPlaceBranch.getPlaces().getDwelling(planPlaces.getInt(i)).isMain())
                continue;

            ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(planPlaces.getInt(i));
            int throne = findThrone(constructHandle);

            if (throne == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int ruling = npcManager.getNpcHandleFromNpcID(constructHandle.getSpawns().get(throne).getNpcID())
                    .getRuling();

            if (ruling <= strength)
                continue;

            strongest = planPlaces.getInt(i);
            strength = ruling;
        }

        return strongest;
    }

    private int findThrone(ConstructHandle constructHandle) {

        ObjectArrayList<ConstructSpawnStruct> spawns = constructHandle.getSpawns();
        int certainEnd = constructHandle.getParts().length > 0
                ? constructHandle.getParts()[0].getFirstSpawn() : spawns.size();

        for (int i = 0; i < certainEnd; i++)
            if (spawns.get(i).getChance() >= 1f
                    && npcManager.getNpcHandleFromNpcID(spawns.get(i).getNpcID()).isRuler())
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Crown \\

    NpcHandle resolveHolder(WorldHandle worldHandle, int place, NpcHandle npcHandle) {

        if (!npcHandle.isRuler())
            return npcHandle;

        long townCell = npcPlaceBranch.getPlaces().getTownCell(place);
        long provinceID = locateSeatProvince(worldHandle, place, townCell);
        KingdomStruct kingdomStruct = kingdomManager.findKingdom(worldHandle, provinceID);
        boolean crown = npcHandle.isCrowned() && kingdomStruct != null
                && kingdomStruct.getCapitalProvinceID() == provinceID
                && townCell != WorldSetting.SETTLEMENT_CELL_NONE
                && settlementManager.getSeatCell(worldHandle, provinceID) == townCell;
        GovernmentHandle governmentHandle = kingdomManager.findGovernment(worldHandle, provinceID);

        return npcManager.getNpcHandleFromNpcName(
                crown ? governmentHandle.getRulerNpcName() : governmentHandle.getVassalNpcName());
    }

    private long locateSeatProvince(WorldHandle worldHandle, int place, long townCell) {

        if (townCell == WorldSetting.SETTLEMENT_CELL_NONE)
            return kingdomManager.locateProvince(
                    worldHandle, npcPlaceBranch.getPlaces().getAnchorX(place),
                    npcPlaceBranch.getPlaces().getAnchorZ(place));

        LayoutPlanStruct layoutPlanStruct = settlementManager.getTown(worldHandle, townCell);

        return kingdomManager.locateProvince(
                worldHandle, layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ());
    }

    private String nameRuler(WorldHandle worldHandle, int seat) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(seat);
        int throne = findThrone(constructHandle);
        NpcHandle npcHandle = resolveHolder(worldHandle, seat, npcManager.getNpcHandleFromNpcID(
                constructHandle.getSpawns().get(throne).getNpcID()));
        RaceData raceData = npcManager.resolveRaceData(npcHandle);
        NpcLineageStruct npcLineageStruct = npcLifeBranch.trace(
                IdentityUtility.fromSpawn(npcPlaceTableStruct.getLineIdentity(seat), throne), worldHandle, npcHandle,
                raceData);
        short genderID = raceData.getGenderID(npcLineageStruct.getGenderIndex());

        return professionManager.getProfessionHandleFromProfessionID(npcHandle.getProfessionID()).getTitle(genderID)
                + EntitySetting.NPC_SEAT_TITLE_SEPARATOR
                + DialogueTextUtility.toName(dialogueManager.drawName(genderID, npcLineageStruct.getIdentity()));
    }

    // Own \\

    long findOwn(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        short npcID = npcTableStruct.getNpcHandle(resident).getNpcID();

        npcFrameBranch.locate(entityInstance);

        double x = npcFrameBranch.getLocatedX();
        double z = npcFrameBranch.getLocatedZ();
        double nearest = Double.POSITIVE_INFINITY;
        long ownIdentity = ProgressionSetting.IDENTITY_NONE;

        npcPlaceBranch.collect(
                entityInstance.getWorldHandle(), x, z, EntitySetting.NPC_SEAT_OWN_BLOCKS, placeScratch);

        for (int i = 0; i < placeScratch.size(); i++) {

            int place = placeScratch.getInt(i);

            if (!npcPlaceBranch.getPlaces().getDwelling(place).isMain())
                continue;

            ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);
            int throne = findThrone(constructHandle);
            double distance = npcPlaceBranch.measureBlocks(entityInstance.getWorldHandle(), place, x, z);

            if (throne == EngineSetting.INDEX_NOT_FOUND || distance >= nearest
                    || resolveHolder(entityInstance.getWorldHandle(), place, npcManager.getNpcHandleFromNpcID(
                            constructHandle.getSpawns().get(throne).getNpcID())).getNpcID() != npcID)
                continue;

            nearest = distance;
            ownIdentity = npcPlaceBranch.getPlaces().getIdentity(place);
        }

        return ownIdentity;
    }

    // Accessible \\

    boolean hasCrown() {
        return crownName != null;
    }

    boolean isInCapital() {
        return inCapital;
    }

    String getKingdomName() {
        return kingdomName;
    }

    long getSeatIdentity() {
        return seatIdentity;
    }

    double getSeatX() {
        return seatX;
    }

    double getSeatZ() {
        return seatZ;
    }

    String getRulerName() {
        return rulerName;
    }

    String getCrownName() {
        return crownName;
    }
}

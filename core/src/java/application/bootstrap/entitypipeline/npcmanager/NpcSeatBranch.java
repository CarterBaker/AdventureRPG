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
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructSpawnStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcSeatBranch extends BranchPackage {

    /*
     * Who rules where, for NpcManager, known without any castle coming into the world. A place is a seat when a being
     * that rules lives at a spot set in it for certain, and the land about answers to the strongest seat within reach
     * and, of those as strong, the nearest. find() finds the seat that rules a world block, and who holds it now, by
     * tracing the spot's holder as it would come into the world; it is kept until another chunk is asked about, the day
     * turns or somebody falls. findOwn() finds the seat a resident who rules sits in.
     */

    // Internal
    private NpcManager npcManager;
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private ProfessionManager professionManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcPlaceBranch npcPlaceBranch;

    // Seat
    private WorldHandle askedWorldHandle;
    private long askedChunkCoordinate;
    private long askedDay;
    private boolean found;
    private long seatIdentity;
    private double seatX;
    private double seatZ;
    private String rulerName;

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

        npcFrameBranch.locate(entityInstance);

        int seat = findStrongest(worldHandle, npcFrameBranch.getLocatedX(), npcFrameBranch.getLocatedZ());

        this.found = seat != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        if (found)
            describe(worldHandle, seat);

        return found;
    }

    void forget() {
        this.askedWorldHandle = null;
    }

    private int findStrongest(WorldHandle worldHandle, double x, double z) {

        int strongest = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        int strength = EntitySetting.NPC_RULING_NONE;
        double nearest = Double.POSITIVE_INFINITY;

        npcPlaceBranch.collect(worldHandle, x, z, EntitySetting.NPC_SEAT_REACH_BLOCKS, placeScratch);

        for (int i = 0; i < placeScratch.size(); i++) {

            int place = placeScratch.getInt(i);
            ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);
            int throne = findThrone(constructHandle);

            if (throne == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int ruling = npcManager.getNpcHandleFromNpcID(constructHandle.getSpawns().get(throne).getNpcID())
                    .getRuling();
            double distance = npcPlaceBranch.measureBlocks(worldHandle, place, x, z);

            if (ruling < strength || ruling == strength && distance >= nearest)
                continue;

            strongest = place;
            strength = ruling;
            nearest = distance;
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

    // Describe \\

    private void describe(WorldHandle worldHandle, int seat) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(seat);
        int throne = findThrone(constructHandle);
        NpcHandle npcHandle = npcManager.getNpcHandleFromNpcID(constructHandle.getSpawns().get(throne).getNpcID());
        RaceData raceData = npcManager.resolveRaceData(npcHandle);
        NpcLineageStruct npcLineageStruct = npcLifeBranch.trace(
                IdentityUtility.fromSpawn(npcPlaceTableStruct.getLineIdentity(seat), throne), worldHandle, npcHandle,
                raceData);
        short genderID = raceData.getGenderID(npcLineageStruct.getGenderIndex());

        this.seatIdentity = npcPlaceTableStruct.getIdentity(seat);
        this.seatX = npcPlaceTableStruct.getAnchorX(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.seatZ = npcPlaceTableStruct.getAnchorZ(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.rulerName = professionManager.getProfessionHandleFromProfessionID(npcHandle.getProfessionID())
                .getTitle(genderID) + EntitySetting.NPC_SEAT_TITLE_SEPARATOR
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
            ConstructHandle constructHandle = npcPlaceBranch.getPlaces().getConstruct(place);
            int throne = findThrone(constructHandle);
            double distance = npcPlaceBranch.measureBlocks(entityInstance.getWorldHandle(), place, x, z);

            if (throne == EngineSetting.INDEX_NOT_FOUND || distance >= nearest
                    || constructHandle.getSpawns().get(throne).getNpcID() != npcID)
                continue;

            nearest = distance;
            ownIdentity = npcPlaceBranch.getPlaces().getIdentity(place);
        }

        return ownIdentity;
    }

    // Accessible \\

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
}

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
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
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

        double x = NpcWayBranch.resolveX(entityInstance);
        double z = NpcWayBranch.resolveZ(entityInstance);
        int seat = findStrongest(worldHandle, x, z);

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
            ConstructSpawnStruct constructSpawnStruct = findThrone(npcPlaceBranch.getPlaces().getConstruct(place));

            if (constructSpawnStruct == null)
                continue;

            int ruling = npcManager.getNpcHandleFromNpcID(constructSpawnStruct.getNpcID()).getRuling();
            double distance = resolveDistanceSquared(worldHandle, place, x, z);

            if (ruling < strength || ruling == strength && distance >= nearest)
                continue;

            strongest = place;
            strength = ruling;
            nearest = distance;
        }

        return strongest;
    }

    private ConstructSpawnStruct findThrone(ConstructHandle constructHandle) {

        ObjectArrayList<ConstructSpawnStruct> spawns = constructHandle.getSpawns();
        int certainEnd = constructHandle.getParts().length > 0
                ? constructHandle.getParts()[0].getFirstSpawn() : spawns.size();

        for (int i = 0; i < certainEnd; i++)
            if (spawns.get(i).getChance() >= 1f
                    && npcManager.getNpcHandleFromNpcID(spawns.get(i).getNpcID()).isRuler())
                return spawns.get(i);

        return null;
    }

    private double resolveDistanceSquared(WorldHandle worldHandle, int place, double x, double z) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        double deltaX = WorldWrapUtility.wrappedBlockDeltaX(
                worldHandle, (double) npcPlaceTableStruct.getAnchorX(place), x);
        double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(
                worldHandle, (double) npcPlaceTableStruct.getAnchorZ(place), z);

        return deltaX * deltaX + deltaZ * deltaZ;
    }

    // Describe \\

    private void describe(WorldHandle worldHandle, int seat) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        ConstructSpawnStruct constructSpawnStruct = findThrone(npcPlaceTableStruct.getConstruct(seat));
        NpcHandle npcHandle = npcManager.getNpcHandleFromNpcID(constructSpawnStruct.getNpcID());
        RaceData raceData = npcManager.resolveRaceData(npcHandle);
        NpcLineageStruct npcLineageStruct = npcLifeBranch.trace(
                resolveThroneIdentity(worldHandle, seat, constructSpawnStruct), worldHandle, npcHandle, raceData);
        short genderID = raceData.getGenderID(npcLineageStruct.getGenderIndex());

        this.seatIdentity = npcPlaceTableStruct.getIdentity(seat);
        this.seatX = npcPlaceTableStruct.getAnchorX(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.seatZ = npcPlaceTableStruct.getAnchorZ(seat) + WorldSetting.BLOCK_CENTER_OFFSET;
        this.rulerName = professionManager.getProfessionHandleFromProfessionID(npcHandle.getProfessionID())
                .getTitle(genderID) + EntitySetting.NPC_SEAT_TITLE_SEPARATOR
                + DialogueTextUtility.toName(dialogueManager.drawName(genderID, npcLineageStruct.getIdentity()));
    }

    private long resolveThroneIdentity(
            WorldHandle worldHandle,
            int seat,
            ConstructSpawnStruct constructSpawnStruct) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int turns = npcPlaceTableStruct.getTurns(seat);
        long blockX = npcPlaceTableStruct.getAnchorX(seat) + ConstructPlacementUtility.rotateX(
                constructSpawnStruct.getOffsetX(), constructSpawnStruct.getOffsetZ(), turns);
        long blockZ = npcPlaceTableStruct.getAnchorZ(seat) + ConstructPlacementUtility.rotateZ(
                constructSpawnStruct.getOffsetX(), constructSpawnStruct.getOffsetZ(), turns);
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack(
                (int) Math.floorDiv(blockX, (long) EngineSetting.CHUNK_SIZE),
                (int) Math.floorDiv(blockZ, (long) EngineSetting.CHUNK_SIZE)));

        return IdentityUtility.fromSpawn(
                chunkCoordinate,
                (int) Math.floorMod(blockX, (long) EngineSetting.CHUNK_SIZE),
                npcPlaceTableStruct.getAnchorY(seat) + constructSpawnStruct.getOffsetY(),
                (int) Math.floorMod(blockZ, (long) EngineSetting.CHUNK_SIZE));
    }

    // Own \\

    long findOwn(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        short npcID = npcTableStruct.getNpcHandle(resident).getNpcID();
        double x = NpcWayBranch.resolveX(entityInstance);
        double z = NpcWayBranch.resolveZ(entityInstance);
        double nearest = Double.POSITIVE_INFINITY;
        long ownIdentity = ProgressionSetting.IDENTITY_NONE;

        npcPlaceBranch.collect(
                entityInstance.getWorldHandle(), x, z, EntitySetting.NPC_SEAT_OWN_BLOCKS, placeScratch);

        for (int i = 0; i < placeScratch.size(); i++) {

            int place = placeScratch.getInt(i);
            ConstructSpawnStruct constructSpawnStruct = findThrone(npcPlaceBranch.getPlaces().getConstruct(place));
            double distance = resolveDistanceSquared(entityInstance.getWorldHandle(), place, x, z);

            if (constructSpawnStruct == null || constructSpawnStruct.getNpcID() != npcID || distance >= nearest)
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

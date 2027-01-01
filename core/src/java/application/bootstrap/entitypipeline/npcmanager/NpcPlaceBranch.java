package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.ints.IntComparator;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcPlaceBranch extends BranchPackage {

    /*
     * Every place people live at or work at, for NpcManager, known without any
     * chunk generating: the homes, inns and commons each settlement's or
     * road's plan stands up, and every other construct it stands as a site,
     * read from its lots as SettlementManager plans them, each known by the
     * identity its anchor gives it. The line of people who hold it comes from
     * the plan it stands in, who lives there and its number among its like in
     * that plan, so whatever ground a settlement is built over, the same lines
     * fill it; outside a plan it comes from the column the place stands on.
     * collect() gathers the places a settlement plan stands within a reach of
     * a world block, ordered by identity, so whatever looks about a place
     * finds the same places in the same order however much of the world has
     * been seen, and resolvePlanPlaces() those of one plan, in the order it
     * lays them; resolveChunk() and resolveCell() say which chunk of the world
     * a place and a cell of its floor stand in and where. A place a plan does not stand, a lone construct of the
     * world's, is known as it comes into the world but is never among those
     * another finds about it. All are let go when the world, or how its
     * settlements are planned, changes.
     */

    // Internal
    private SettlementManager settlementManager;
    private NpcManager npcManager;
    private NpcFrameBranch npcFrameBranch;

    // Places
    private NpcPlaceTableStruct npcPlaceTableStruct;
    private Long2ObjectOpenHashMap<IntArrayList> planKey2Places;
    private WorldHandle worldHandle;
    private int revision;

    // Scratch
    private ObjectArrayList<LayoutPlanStruct> layoutScratch;
    private Int2IntOpenHashMap dwellerNameSeed2Count;
    private IntComparator identityOrder;
    private Vector3 pointScratch;

    // Internal \\

    @Override
    protected void create() {

        // Places
        this.npcPlaceTableStruct = new NpcPlaceTableStruct();
        this.planKey2Places = new Long2ObjectOpenHashMap<>();

        // Scratch
        this.layoutScratch = new ObjectArrayList<>();
        this.dwellerNameSeed2Count = new Int2IntOpenHashMap();
        this.identityOrder = (first, second) -> Long.compare(npcPlaceTableStruct.getIdentity(first),
                npcPlaceTableStruct.getIdentity(second));
        this.pointScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.settlementManager = get(SettlementManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
    }

    // Catalogue \\

    boolean prepare(WorldHandle worldHandle) {

        if (this.worldHandle == worldHandle && revision == settlementManager.getRevision())
            return false;

        this.worldHandle = worldHandle;
        this.revision = settlementManager.getRevision();
        npcPlaceTableStruct.clear();
        planKey2Places.clear();

        return true;
    }

    int resolve(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct,
            long anchorX,
            int anchorY,
            long anchorZ,
            int quarterTurns) {

        long identity = IdentityUtility.fromHome(
                anchorX, anchorY, anchorZ, constructDwellingStruct.getNumber());
        int index = npcPlaceTableStruct.find(identity);

        if (index != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return index;

        catalogue(worldHandle, anchorX, anchorZ, 0.0);
        index = npcPlaceTableStruct.find(identity);

        return index != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                ? index
                : npcPlaceTableStruct.add(
                        identity,
                        IdentityUtility.fromGround(
                                worldHandle.getBloodlineSeed(), IdentityUtility.fromHome(anchorX, 0, anchorZ, 0),
                                resolveDwellerNameSeed(constructHandle, constructDwellingStruct),
                                constructDwellingStruct.getNumber()),
                        resolveKind(constructHandle, constructDwellingStruct),
                        constructHandle,
                        constructDwellingStruct,
                        anchorX,
                        anchorY,
                        anchorZ,
                        quarterTurns,
                        WorldSetting.SETTLEMENT_CELL_NONE);
    }

    void collect(WorldHandle worldHandle, double x, double z, double reach, IntArrayList out) {

        out.clear();
        catalogue(worldHandle, x, z, reach);

        for (int i = 0; i < layoutScratch.size(); i++) {

            IntArrayList planPlaces = planKey2Places.get(layoutScratch.get(i).getPlanKey());

            for (int j = 0; j < planPlaces.size(); j++) {

                int index = planPlaces.getInt(j);

                if (measureBlocks(worldHandle, index, x, z) <= reach && !out.contains(index))
                    out.add(index);
            }
        }

        IntArrays.quickSort(out.elements(), 0, out.size(), identityOrder);
    }

    double measureBlocks(WorldHandle worldHandle, int place, double x, double z) {
        return npcFrameBranch.measureBlocks(
                worldHandle, x, z, npcPlaceTableStruct.getAnchorX(place), npcPlaceTableStruct.getAnchorZ(place));
    }

    long resolveChunk(WorldHandle worldHandle, long nearChunkCoordinate, int place) {
        return npcFrameBranch.settleChunk(worldHandle, nearChunkCoordinate, npcFrameBranch.toFrame(
                worldHandle, nearChunkCoordinate,
                npcPlaceTableStruct.getAnchorX(place) + WorldSetting.BLOCK_CENTER_OFFSET, 0f,
                npcPlaceTableStruct.getAnchorZ(place) + WorldSetting.BLOCK_CENTER_OFFSET, pointScratch));
    }

    boolean isUnderRoof(EntityInstance entityInstance, int place) {
        return place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                && findStoodCell(entityInstance, place) != EngineSetting.INDEX_NOT_FOUND;
    }

    boolean isInside(EntityInstance entityInstance, int place) {

        ConstructDwellingStruct constructDwellingStruct = npcPlaceTableStruct.getDwelling(place);
        int cell = findStoodCell(entityInstance, place) - constructDwellingStruct.getFirstFloorCell();

        return cell >= 0 && cell < constructDwellingStruct.getFloorCellCount();
    }

    private int findStoodCell(EntityInstance entityInstance, int place) {

        long anchorX = npcPlaceTableStruct.getAnchorX(place);
        long anchorZ = npcPlaceTableStruct.getAnchorZ(place);

        npcFrameBranch.locate(entityInstance);
        npcFrameBranch.unfold(entityInstance.getWorldHandle(), anchorX, anchorZ, npcFrameBranch.getLocatedX(),
                npcFrameBranch.getLocatedZ());

        int turns = -npcPlaceTableStruct.getTurns(place);
        int offsetX = (int) Math.floor(npcFrameBranch.getUnfoldedX() - anchorX);
        int offsetZ = (int) Math.floor(npcFrameBranch.getUnfoldedZ() - anchorZ);
        int offsetY = (int) Math.floor(entityInstance.getWorldPositionStruct().getPosition().y)
                - npcPlaceTableStruct.getAnchorY(place);
        int cellX = ConstructPlacementUtility.rotateX(offsetX, offsetZ, turns);
        int cellZ = ConstructPlacementUtility.rotateZ(offsetX, offsetZ, turns);
        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(place);

        int cell = constructHandle.findFloorCell(cellX, offsetY, cellZ);

        return cell != EngineSetting.INDEX_NOT_FOUND
                ? cell : constructHandle.findFloorCell(cellX, offsetY - 1, cellZ);
    }

    // School \\

    boolean isClassOf(int home, int place) {
        return npcPlaceTableStruct.getKind(place) == NpcPlaceKind.CLASS
                && resolveSchool(home) == resolveSchool(place)
                && (npcPlaceTableStruct.getKind(home) == NpcPlaceKind.HALL || resolveTeacherPlace(place) == home);
    }

    int resolveTeacherPlace(int classPlace) {
        return npcPlaceTableStruct.find(
                resolveDwelling(classPlace, npcPlaceTableStruct.getDwelling(classPlace).getTeacherNumber()));
    }

    int resolveTaughtPlace(int home) {

        int number = npcPlaceTableStruct.getDwelling(home).getNumber();

        for (ConstructDwellingStruct constructDwellingStruct : npcPlaceTableStruct.getConstruct(home).getDwellings())
            if (constructDwellingStruct.isClass() && constructDwellingStruct.getTeacherNumber() == number)
                return npcPlaceTableStruct.find(resolveDwelling(home, constructDwellingStruct.getNumber()));

        return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    long resolveSchool(int place) {
        return resolveDwelling(place, 0);
    }

    private long resolveDwelling(int place, int number) {
        return IdentityUtility.fromHome(
                npcPlaceTableStruct.getAnchorX(place), npcPlaceTableStruct.getAnchorY(place),
                npcPlaceTableStruct.getAnchorZ(place), number);
    }

    Vector3 resolveCell(WorldHandle worldHandle, long chunkCoordinate, int place, int cell, Vector3 out) {

        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(place);
        int turns = npcPlaceTableStruct.getTurns(place);
        long blockX = npcPlaceTableStruct.getAnchorX(place);
        long blockZ = npcPlaceTableStruct.getAnchorZ(place);
        int blockY = npcPlaceTableStruct.getAnchorY(place);

        if (cell != EngineSetting.INDEX_NOT_FOUND) {

            int cellX = constructHandle.getFloorCellX(cell);
            int cellZ = constructHandle.getFloorCellZ(cell);

            blockX += ConstructPlacementUtility.rotateX(cellX, cellZ, turns);
            blockZ += ConstructPlacementUtility.rotateZ(cellX, cellZ, turns);
            blockY += constructHandle.getFloorCellY(cell);
        }

        return npcFrameBranch.toFrame(
                worldHandle, chunkCoordinate, blockX + WorldSetting.BLOCK_CENTER_OFFSET, blockY,
                blockZ + WorldSetting.BLOCK_CENTER_OFFSET, out);
    }

    private void catalogue(WorldHandle worldHandle, double x, double z, double reach) {

        settlementManager.collectLayouts(worldHandle, x - reach, z - reach, x + reach, z + reach, layoutScratch);

        for (int i = 0; i < layoutScratch.size(); i++)
            resolvePlanPlaces(worldHandle, layoutScratch.get(i));
    }

    IntArrayList resolvePlanPlaces(WorldHandle worldHandle, LayoutPlanStruct layoutPlanStruct) {

        long planKey = layoutPlanStruct.getPlanKey();
        IntArrayList knownPlanPlaces = planKey2Places.get(planKey);

        if (knownPlanPlaces != null)
            return knownPlanPlaces;

        IntArrayList planPlaces = new IntArrayList();
        LayoutLotStruct[] lots = layoutPlanStruct.getLots();
        long townCell = layoutPlanStruct.getLayoutHandle() != null
                ? settlementManager.findTownCell(layoutPlanStruct) : WorldSetting.SETTLEMENT_CELL_NONE;

        dwellerNameSeed2Count.clear();

        for (LayoutLotStruct layoutLotStruct : lots)
            planPlaces.add(addPlace(worldHandle, planKey, townCell, layoutLotStruct,
                    layoutLotStruct.getConstructHandle().getMainDwelling()));

        for (LayoutLotStruct layoutLotStruct : lots)
            for (ConstructDwellingStruct constructDwellingStruct : layoutLotStruct.getConstructHandle().getDwellings())
                if (!constructDwellingStruct.isMain())
                    planPlaces.add(addPlace(worldHandle, planKey, townCell, layoutLotStruct, constructDwellingStruct));

        planKey2Places.put(planKey, planPlaces);

        return planPlaces;
    }

    private int addPlace(
            WorldHandle worldHandle,
            long planKey,
            long townCell,
            LayoutLotStruct layoutLotStruct,
            ConstructDwellingStruct constructDwellingStruct) {

        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        int dwellerNameSeed = resolveDwellerNameSeed(constructHandle, constructDwellingStruct);

        return npcPlaceTableStruct.add(
                IdentityUtility.fromHome(
                        layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorY(), layoutLotStruct.getAnchorZ(),
                        constructDwellingStruct.getNumber()),
                IdentityUtility.fromGround(
                        worldHandle.getBloodlineSeed(), planKey, dwellerNameSeed,
                        dwellerNameSeed2Count.addTo(dwellerNameSeed, 1)),
                resolveKind(constructHandle, constructDwellingStruct),
                constructHandle,
                constructDwellingStruct,
                layoutLotStruct.getAnchorX(),
                layoutLotStruct.getAnchorY(),
                layoutLotStruct.getAnchorZ(),
                layoutLotStruct.getQuarterTurns(),
                townCell);
    }

    private int resolveDwellerNameSeed(
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct) {
        return constructDwellingStruct.isHome()
                ? RegistryUtility.toNameSeed(
                        npcManager.getNpcHandleFromNpcID(constructDwellingStruct.getNpcID()).getNpcName())
                : constructHandle.getNameSeed();
    }

    private static NpcPlaceKind resolveKind(
            ConstructHandle constructHandle,
            ConstructDwellingStruct constructDwellingStruct) {

        if (constructDwellingStruct.isClass())
            return NpcPlaceKind.CLASS;

        if (constructDwellingStruct.getStudents() > 0)
            return NpcPlaceKind.HALL;

        if (constructDwellingStruct.isHome())
            return NpcPlaceKind.HOME;

        if (constructHandle.getLodgingRooms() > 0)
            return NpcPlaceKind.INN;

        return constructHandle.isCommons() ? NpcPlaceKind.COMMONS : NpcPlaceKind.SITE;
    }

    // Accessible \\

    NpcPlaceTableStruct getPlaces() {
        return npcPlaceTableStruct;
    }
}

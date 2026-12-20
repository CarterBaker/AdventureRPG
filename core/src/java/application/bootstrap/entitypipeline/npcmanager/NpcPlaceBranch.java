package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.registry.RegistryUtility;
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
     * identity its anchor gives it. collect() gathers the places a settlement
     * plan stands within a reach of a world block, ordered by identity, so
     * whatever looks about a place finds the same places in the same order
     * however much of the world has been seen. A place a plan does not stand,
     * a lone construct of the world's, is known as it comes into the world but
     * is never among those another finds about it. All are let go when the
     * world, or how its settlements are planned, changes.
     */

    // Internal
    private SettlementManager settlementManager;

    // Places
    private NpcPlaceTableStruct npcPlaceTableStruct;
    private Long2ObjectOpenHashMap<IntArrayList> planKey2Places;
    private WorldHandle worldHandle;
    private int revision;

    // Scratch
    private ObjectArrayList<LayoutPlanStruct> layoutScratch;
    private IntComparator identityOrder;

    // Internal \\

    @Override
    protected void create() {

        // Places
        this.npcPlaceTableStruct = new NpcPlaceTableStruct();
        this.planKey2Places = new Long2ObjectOpenHashMap<>();

        // Scratch
        this.layoutScratch = new ObjectArrayList<>();
        this.identityOrder = (first, second) -> Long.compare(npcPlaceTableStruct.getIdentity(first),
                npcPlaceTableStruct.getIdentity(second));
    }

    @Override
    protected void get() {
        this.settlementManager = get(SettlementManager.class);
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
            long anchorX,
            int anchorY,
            long anchorZ,
            int quarterTurns) {

        long identity = IdentityUtility.fromHome(anchorX, anchorY, anchorZ);
        int index = npcPlaceTableStruct.find(identity);

        if (index != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return index;

        catalogue(worldHandle, anchorX, anchorZ, 0.0);
        index = npcPlaceTableStruct.find(identity);

        return index != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                ? index
                : npcPlaceTableStruct.add(
                        identity, resolveKind(constructHandle), constructHandle, anchorX, anchorY, anchorZ,
                        quarterTurns, false);
    }

    void collect(WorldHandle worldHandle, double x, double z, double reach, IntArrayList out) {

        out.clear();
        catalogue(worldHandle, x, z, reach);

        for (int i = 0; i < layoutScratch.size(); i++) {

            IntArrayList planPlaces = planKey2Places.get(resolvePlanKey(layoutScratch.get(i)));

            for (int j = 0; j < planPlaces.size(); j++) {

                int index = planPlaces.getInt(j);
                double deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle,
                        (double) npcPlaceTableStruct.getAnchorX(index), x);
                double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle,
                        (double) npcPlaceTableStruct.getAnchorZ(index), z);

                if (deltaX * deltaX + deltaZ * deltaZ <= reach * reach && !out.contains(index))
                    out.add(index);
            }
        }

        IntArrays.quickSort(out.elements(), 0, out.size(), identityOrder);
    }

    private void catalogue(WorldHandle worldHandle, double x, double z, double reach) {

        settlementManager.collectLayouts(worldHandle, x - reach, z - reach, x + reach, z + reach, layoutScratch);

        for (int i = 0; i < layoutScratch.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = layoutScratch.get(i);
            long planKey = resolvePlanKey(layoutPlanStruct);

            if (planKey2Places.containsKey(planKey))
                continue;

            IntArrayList planPlaces = new IntArrayList();
            LayoutLotStruct[] lots = layoutPlanStruct.getLots();

            for (LayoutLotStruct lot : lots) {

                ConstructHandle constructHandle = lot.getConstructHandle();

                planPlaces.add(npcPlaceTableStruct.add(
                        IdentityUtility.fromHome(lot.getAnchorX(), lot.getAnchorY(), lot.getAnchorZ()),
                        resolveKind(constructHandle),
                        constructHandle,
                        lot.getAnchorX(),
                        lot.getAnchorY(),
                        lot.getAnchorZ(),
                        lot.getQuarterTurns(),
                        true));
            }

            planKey2Places.put(planKey, planPlaces);
        }
    }

    private static long resolvePlanKey(LayoutPlanStruct layoutPlanStruct) {

        long layoutSeed = layoutPlanStruct.getLayoutHandle() != null
                ? RegistryUtility.toNameSeed(layoutPlanStruct.getLayoutHandle().getLayoutName())
                : 0L;

        long referenceX = Double.doubleToLongBits(layoutPlanStruct.getReferenceX());
        long referenceZ = Double.doubleToLongBits(layoutPlanStruct.getReferenceZ());

        return (referenceX * EngineSetting.HASH_PRIME + referenceZ) * EngineSetting.HASH_PRIME + layoutSeed;
    }

    private static NpcPlaceKind resolveKind(ConstructHandle constructHandle) {

        if (constructHandle.hasHousehold())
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

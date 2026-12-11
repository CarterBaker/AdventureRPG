package application.bootstrap.entitypipeline.npcmanager;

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
    private NpcPlaceTableStruct places;
    private Long2ObjectOpenHashMap<IntArrayList> planKey2Places;
    private WorldHandle worldHandle;
    private int revision;

    // Scratch
    private ObjectArrayList<LayoutPlanStruct> layoutScratch;
    private IntComparator identityOrder;

    // Base \\

    @Override
    protected void create() {

        // Places
        this.places = new NpcPlaceTableStruct();
        this.planKey2Places = new Long2ObjectOpenHashMap<>();

        // Scratch
        this.layoutScratch = new ObjectArrayList<>();
        this.identityOrder = (first, second) -> Long.compare(places.getIdentity(first), places.getIdentity(second));
    }

    @Override
    protected void get() {
        this.settlementManager = get(SettlementManager.class);
    }

    // Catalogue \\

    // True, every place let go, when the world asked about or how its settlements are planned changed since the
    // places were known
    boolean prepare(WorldHandle worldHandle) {

        if (this.worldHandle == worldHandle && revision == settlementManager.getRevision())
            return false;

        this.worldHandle = worldHandle;
        this.revision = settlementManager.getRevision();
        places.clear();
        planKey2Places.clear();

        return true;
    }

    // The place a construct lived at stands as, known from its plan when one stands it, or on its own otherwise
    int resolve(
            WorldHandle worldHandle,
            ConstructHandle construct,
            long anchorX,
            int anchorY,
            long anchorZ,
            int quarterTurns) {

        long identity = IdentityUtility.fromHome(anchorX, anchorY, anchorZ);
        int index = places.find(identity);

        if (index != NpcPlaceTableStruct.NONE)
            return index;

        catalogue(worldHandle, anchorX, anchorZ, 0.0);
        index = places.find(identity);

        return index != NpcPlaceTableStruct.NONE
                ? index
                : places.add(
                        identity, resolveKind(construct), construct, anchorX, anchorY, anchorZ, quarterTurns, false);
    }

    // Every place a plan stands within a reach of a world block, ordered by identity, written to out
    void collect(WorldHandle worldHandle, double x, double z, double reach, IntArrayList out) {

        out.clear();
        catalogue(worldHandle, x, z, reach);

        for (int i = 0; i < layoutScratch.size(); i++) {

            IntArrayList planPlaces = planKey2Places.get(resolvePlanKey(layoutScratch.get(i)));

            for (int j = 0; j < planPlaces.size(); j++) {

                int index = planPlaces.getInt(j);
                double deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, (double) places.getAnchorX(index), x);
                double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, (double) places.getAnchorZ(index), z);

                if (deltaX * deltaX + deltaZ * deltaZ <= reach * reach && !out.contains(index))
                    out.add(index);
            }
        }

        IntArrays.quickSort(out.elements(), 0, out.size(), identityOrder);
    }

    // Every plan reaching a reach of a world block, each read for the places its lots stand the first time
    private void catalogue(WorldHandle worldHandle, double x, double z, double reach) {

        settlementManager.collectLayouts(worldHandle, x - reach, z - reach, x + reach, z + reach, layoutScratch);

        for (int i = 0; i < layoutScratch.size(); i++) {

            LayoutPlanStruct plan = layoutScratch.get(i);
            long planKey = resolvePlanKey(plan);

            if (planKey2Places.containsKey(planKey))
                continue;

            IntArrayList planPlaces = new IntArrayList();
            LayoutLotStruct[] lots = plan.getLots();

            for (LayoutLotStruct lot : lots) {

                ConstructHandle construct = lot.getConstructHandle();

                planPlaces.add(places.add(
                        IdentityUtility.fromHome(lot.getAnchorX(), lot.getAnchorY(), lot.getAnchorZ()),
                        resolveKind(construct),
                        construct,
                        lot.getAnchorX(),
                        lot.getAnchorY(),
                        lot.getAnchorZ(),
                        lot.getQuarterTurns(),
                        true));
            }

            planKey2Places.put(planKey, planPlaces);
        }
    }

    // A plan known by its layout and the point it is laid about
    private static long resolvePlanKey(LayoutPlanStruct plan) {
        long layoutSeed = plan.getLayoutHandle() != null
                ? RegistryUtility.toNameSeed(plan.getLayoutHandle().getLayoutName())
                : 0L;

        return (Double.doubleToLongBits(plan.getReferenceX()) * 31L + Double.doubleToLongBits(plan.getReferenceZ()))
                * 31L + layoutSeed;
    }

    // A household's home, or else an inn when it lets rooms, or else a commons, or else a site
    private static NpcPlaceKind resolveKind(ConstructHandle construct) {

        if (construct.hasHousehold())
            return NpcPlaceKind.HOME;

        if (construct.getLodgingRooms() > 0)
            return NpcPlaceKind.INN;

        return construct.isCommons() ? NpcPlaceKind.COMMONS : NpcPlaceKind.SITE;
    }

    // Accessible \\

    NpcPlaceTableStruct getPlaces() {
        return places;
    }
}

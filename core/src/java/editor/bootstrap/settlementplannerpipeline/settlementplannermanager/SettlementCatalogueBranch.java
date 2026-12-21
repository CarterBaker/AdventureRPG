package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerArchitectureStruct;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerEntryStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementCatalogueBranch extends BranchPackage {

    /*
     * Everything the settlement planner can design: every layout, village and
     * dungeon alike, then every construct, each by name, gathered the first
     * time it is asked for and again whenever a layout is edited live, since
     * its shown name may change. For the chosen settlement it also lists the
     * architectures that build it, led by the biome's own choice; a construct
     * has none to choose. Lookups by name and kind find an entry again when a
     * placement is brought back into the planner.
     */

    // Internal
    private LayoutManager layoutManager;
    private ConstructManager constructManager;
    private ArchitectureManager architectureManager;

    // Catalogue
    private ObjectArrayList<SettlementPlannerEntryStruct> entries;
    private ObjectArrayList<SettlementPlannerArchitectureStruct> architectures;

    // Internal \\

    @Override
    protected void create() {

        this.entries = new ObjectArrayList<>();
        this.architectures = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.layoutManager = get(LayoutManager.class);
        this.constructManager = get(ConstructManager.class);
        this.architectureManager = get(ArchitectureManager.class);
    }

    // Entries \\

    ObjectArrayList<SettlementPlannerEntryStruct> getEntries() {

        if (entries.isEmpty())
            gatherEntries();

        return entries;
    }

    void refreshEntries() {

        entries.clear();
        gatherEntries();
    }

    private void gatherEntries() {

        ObjectArrayList<LayoutHandle> layouts = layoutManager.getLayoutHandles();

        for (int i = 0; i < layouts.size(); i++)
            entries.add(new SettlementPlannerEntryStruct(
                    WorldPlacementKind.SETTLEMENT,
                    layouts.get(i).getLayoutName(),
                    layouts.get(i).getDisplayName()));

        ConstructHandle[] constructs = constructManager.getConstructHandles();

        for (int i = 0; i < constructs.length; i++)
            entries.add(new SettlementPlannerEntryStruct(
                    WorldPlacementKind.CONSTRUCT,
                    constructs[i].getConstructName(),
                    constructs[i].getConstructName()));
    }

    int indexOfEntry(WorldPlacementKind kind, String name) {

        ObjectArrayList<SettlementPlannerEntryStruct> catalogue = getEntries();

        for (int i = 0; i < catalogue.size(); i++)
            if (catalogue.get(i).getKind() == kind && catalogue.get(i).getName().equals(name))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Architectures \\

    void gatherArchitectures(SettlementPlannerEntryStruct settlementPlannerEntryStruct) {

        architectures.clear();

        if (settlementPlannerEntryStruct == null || !settlementPlannerEntryStruct.isSettlement())
            return;

        architectures.add(new SettlementPlannerArchitectureStruct(
                "", SettlementPlannerSetting.SETTLEMENT_PLANNER_ARCHITECTURE_BIOME));

        short layoutID = layoutManager.getLayoutIDFromLayoutName(settlementPlannerEntryStruct.getName());
        ObjectArrayList<ArchitectureHandle> handles = architectureManager.getArchitectureHandles();

        for (int i = 0; i < handles.size(); i++)
            if (handles.get(i).buildsLayout(layoutID))
                architectures.add(new SettlementPlannerArchitectureStruct(
                        handles.get(i).getArchitectureName(), handles.get(i).getDisplayName()));
    }

    ObjectArrayList<SettlementPlannerArchitectureStruct> getArchitectures() {
        return architectures;
    }

    boolean isBuildable(SettlementPlannerEntryStruct settlementPlannerEntryStruct) {
        return !settlementPlannerEntryStruct.isSettlement() || architectures.size() > 1;
    }

    int indexOfArchitecture(String architectureName) {

        for (int i = 0; i < architectures.size(); i++)
            if (architectures.get(i).getArchitectureName().equals(architectureName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Footprint \\

    int resolveRadiusBlocks(SettlementPlannerEntryStruct settlementPlannerEntryStruct) {
        return settlementPlannerEntryStruct.isSettlement()
                ? layoutManager.getLayoutHandleFromLayoutName(settlementPlannerEntryStruct.getName()).getRadiusBlocks()
                : constructManager.getConstructHandleFromConstructName(
                        settlementPlannerEntryStruct.getName()).getHorizontalReachBlocks();
    }
}

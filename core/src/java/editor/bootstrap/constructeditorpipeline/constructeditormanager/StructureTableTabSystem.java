package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftAssetWriter;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableDialogSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StructureTableTabSystem extends SystemPackage {

    /*
     * Sets the editor's structure drafting table up in its tab: the tab's
     * menus are drawn into a target of their own, and the table opens at
     * once writing construct files into the game's assets — each through
     * InfoManager, so a structure is checked and recorded as every content
     * file is, and the Info Panel shows what was written. Closing the tab
     * over unsaved work asks first through the table's dialog, and closing
     * the table closes the tab. Closing the tab takes back its asset writer.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ConstructDraftManager constructDraftManager;
    private InfoManager infoManager;
    private StructureTableSystem structureTableSystem;
    private StructureTableDialogSystem structureTableDialogSystem;
    private TabManager tabManager;

    // Writer
    private DraftAssetWriter assetWriter;

    // Internal \\

    @Override
    protected void create() {
        this.assetWriter = this::writeStructure;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.infoManager = get(InfoManager.class);
        this.structureTableSystem = get(StructureTableSystem.class);
        this.structureTableDialogSystem = get(StructureTableDialogSystem.class);
        this.tabManager = get(TabManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        constructDraftManager.setAssetWriter(assetWriter);
        structureTableDialogSystem.setCloseAction(() -> tabManager.closeTabOf(windowInstance));
        tabManager.setCloseGuard(windowInstance, structureTableDialogSystem::allowClose);
        structureTableSystem.open(DraftStorage.ASSETS, null);
    }

    @Override
    protected void dispose() {
        constructDraftManager.clearAssetWriter(assetWriter);
    }

    // Write \\

    private String writeStructure(String constructName, ArpgObjectStruct constructArpg) {

        if (!infoManager.writeDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructArpg))
            return infoManager.getRefusal();

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName);

        return CraftingSetting.DRAFTING_STATUS_NONE;
    }

    // Accessible \\

    public int getStoreyLayerRevision() {

        if (!structureTableSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        return constructDraftSessionInstance.getBlueprint().getStoreyCount() * WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS
                + constructDraftSessionInstance.getStorey();
    }

    public void buildStoreyLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (!structureTableSystem.isOpen())
            return;

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        for (int storey = constructDraftSessionInstance.getBlueprint().getStoreyCount() - 1; storey >= 0; storey--)
            roots.add(new LayerNodeStruct(Integer.toString(storey),
                    WorldSetting.STRUCTURE_TABLE_TEXT_STOREY + (storey + 1),
                    storey == constructDraftSessionInstance.getStorey()));
    }

    public void selectStoreyLayer(String layerKey) {

        if (!structureTableSystem.isOpen())
            return;

        ConstructDraftSessionInstance constructDraftSessionInstance = structureTableSystem.getSession();

        constructDraftManager.stepStorey(
                constructDraftSessionInstance, Integer.parseInt(layerKey) - constructDraftSessionInstance.getStorey());
    }
}

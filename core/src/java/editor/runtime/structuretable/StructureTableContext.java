package editor.runtime.structuretable;

import application.bootstrap.menupipeline.menueventsmanager.menus.structuretable.StructureTableBranch;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableDialogSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableRenderSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.runtime.EditorSetting;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StructureTableContext extends ContextPackage
        implements FileMenuProvider, LayersProvider, PropertiesProvider {

    /*
     * Editor tab holding the structure drafting table, the very table a
     * player stands at in the game — the same systems, menus and branch —
     * except that the structures drawn at it are written into the game's
     * constructs, the authoring tools are offered, and the table stays open
     * for as long as the tab does; closing the tab over unsaved work asks
     * first. The table keeps its own buttons, and the shared tabs drive it as
     * well: its storeys are layers in the Layers tab, the storey picked the
     * one drawn, and the Properties tab holds the construct's entry.
     */

    // Internal
    private ConstructDraftManager constructDraftManager;
    private StructureTableSystem structureTableSystem;
    private StructureTableDialogSystem structureTableDialogSystem;
    private StructureTableRenderSystem structureTableRenderSystem;
    private StructureTableBranch structureTableBranch;
    private StructureTableTabSystem structureTableTabSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;
    private LayersSourceSystem layersSourceSystem;
    private PropertiesSourceSystem propertiesSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.structureTableSystem = create(StructureTableSystem.class);
        this.structureTableDialogSystem = create(StructureTableDialogSystem.class);
        this.structureTableRenderSystem = create(StructureTableRenderSystem.class);
        this.structureTableBranch = create(StructureTableBranch.class);
        this.structureTableTabSystem = create(StructureTableTabSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.constructDraftManager = get(ConstructDraftManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Layers \\

    // Moves whenever the storey picked or the number of storeys does
    @Override
    public int getLayerRevision() {

        if (!structureTableSystem.isOpen())
            return EngineSetting.INDEX_NOT_FOUND;

        ConstructDraftSessionInstance session = structureTableSystem.getSession();

        return session.getBlueprint().getStoreyCount() * WorldSetting.CONSTRUCT_DRAFT_MAX_STOREYS
                + session.getStorey();
    }

    @Override
    public String getLayerTitle() {
        return EditorSetting.STRUCTURE_TABLE_LAYER_TITLE;
    }

    // Every storey, the top first, the one drawn picked
    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        if (!structureTableSystem.isOpen())
            return;

        ConstructDraftSessionInstance session = structureTableSystem.getSession();

        for (int storey = session.getBlueprint().getStoreyCount() - 1; storey >= 0; storey--)
            roots.add(new LayerNodeStruct(Integer.toString(storey),
                    WorldSetting.STRUCTURE_TABLE_TEXT_STOREY + (storey + 1), storey == session.getStorey()));
    }

    @Override
    public void selectLayer(String layerKey) {

        if (!structureTableSystem.isOpen())
            return;

        ConstructDraftSessionInstance session = structureTableSystem.getSession();

        constructDraftManager.stepStorey(session, Integer.parseInt(layerKey) - session.getStorey());
    }

    // No storey can be hidden
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Properties \\

    // The construct selected in the Hierarchy, the structure last written from the table among them
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_STRUCTURE_TABLE;
    }
}

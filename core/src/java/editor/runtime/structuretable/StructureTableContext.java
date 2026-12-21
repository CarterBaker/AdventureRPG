package editor.runtime.structuretable;

import application.bootstrap.menupipeline.menueventsmanager.menus.structuretable.StructureTableBranch;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableDialogSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableRenderSystem;
import application.bootstrap.worldpipeline.constructdraftmanager.StructureTableSystem;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.StructureTableTabSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import engine.root.ContextPackage;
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
    private StructureTableTabSystem structureTableTabSystem;

    // Internal \\

    @Override
    protected void create() {

        create(StructureTableSystem.class);
        create(StructureTableDialogSystem.class);
        create(StructureTableRenderSystem.class);
        create(StructureTableBranch.class);
        this.structureTableTabSystem = create(StructureTableTabSystem.class);
        create(FileMenuSourceSystem.class);
        create(LayersSourceSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return structureTableTabSystem.getStoreyLayerRevision();
    }

    @Override
    public String getLayerTitle() {
        return ConstructEditorSetting.STRUCTURE_TABLE_LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        structureTableTabSystem.buildStoreyLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        structureTableTabSystem.selectStoreyLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return ConstructEditorSetting.FILE_MENU_STRUCTURE_TABLE;
    }
}

package editor.runtime.recorderkeys;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.RecorderBranch;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderKeysSystem;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderRowSystem;
import editor.bootstrap.recorderpipeline.recording.RecorderPane;
import editor.bootstrap.recorderpipeline.recording.RecorderTabProvider;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderKeysContext extends ContextPackage
        implements RecorderTabProvider, ToolCanvasProvider, ToolActionProvider, LayersProvider, PaletteRowSource,
        FileMenuProvider, PropertiesProvider, CharacterViewRowSource {

    /*
     * Editor tab for the keys of the layer picked in the Layers tab, of the
     * take the Timeline's selected clip plays: a row for every value it holds
     * and, for a character, a row of its movement and one of its gestures,
     * each strip showing its keys or nodes across the stretch of the timeline
     * the Timeline shows; the Sounds layer a row for each sound it names. The
     * graph of the value selected is the Keys Graph tab beside it, and what
     * can be done to keys, sounds and nodes the Tools tab's actions. While it
     * is worked in, the recorder's keys and deletes act on its keys, and the
     * Properties tab lists the keys selected to move, set and give a mode,
     * then keeps the lane and clip selected. The Palette tab
     * lists the takes of the open recording. All state lives
     * in RecorderManager; clicks, drags and the wheel go to RecorderBranch.
     */

    // Internal
    private RecorderBranch recorderBranch;
    private RecorderManager recorderManager;

    // Internal \\

    @Override
    protected void create() {

        create(RecorderRowSystem.class);
        create(RecorderKeysSystem.class);
        create(ToolCanvasSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {

        this.recorderBranch = get(RecorderBranch.class);
        this.recorderManager = get(RecorderManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tab \\

    @Override
    public String getRecorderMenu() {
        return RecorderSetting.RECORDER_KEYS_MENU;
    }

    @Override
    public RecorderPane getRecorderPane() {
        return RecorderPane.KEYS;
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return recorderManager.getToolCanvas();
    }

    @Override
    public void runToolAction(String actionKey) {
        recorderBranch.actSetting(actionKey, getWindow());
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return recorderManager.getKeyRowRevision();
    }

    @Override
    public String getRowTitle() {
        return recorderManager.getRowsTitle(true);
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        recorderManager.buildKeyRows(rows);
        recorderManager.buildRows(rows, true);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return RecorderSetting.RECORDER_MUSIC_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        recorderManager.stepRow(key, steps);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return recorderManager.getLayerRevision();
    }

    @Override
    public String getLayerTitle() {
        return recorderManager.getLayerTitle();
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        recorderManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        recorderManager.selectLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return recorderManager.getLayerRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        recorderManager.buildTakeRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return RecorderSetting.RECORDER_TAKE_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return RecorderSetting.FILE_MENU_RECORDER;
    }
}

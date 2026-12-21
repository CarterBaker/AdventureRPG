package editor.runtime.timeline;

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
import editor.bootstrap.recorderpipeline.recordermanager.DevRecorderSoundSystem;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderRowSystem;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderTimelineSystem;
import editor.bootstrap.recorderpipeline.recording.RecorderPane;
import editor.bootstrap.recorderpipeline.recording.RecorderSoundHost;
import editor.bootstrap.recorderpipeline.recording.RecorderTabProvider;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TimelineContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, RecorderTabProvider, RecorderSoundHost, FileMenuProvider,
        PropertiesProvider, LayersProvider, PaletteRowSource,
        CharacterViewRowSource {

    /*
     * Editor tab for the recorder's timeline: its lanes of clips to move,
     * split, trim, stamp, mute and strip of channels, zoomed and scrolled,
     * sounds dropped onto them from the sound library, saved recordings from
     * the Palette tab to nest, and transitions on their edges from the
     * transitions tool, each clip showing the nodes of what the player does
     * along it; its title names the recording open and the ones it was opened
     * inside. A nested clip clicked twice opens its recording. The transport
     * is the Recorder tab beside it, and a media file with no picture plays
     * its sound here when neither a Dev window nor the Recorder tab is open.
     * All state lives in RecorderManager; this tab only shows it and hands
     * clicks, drags and the wheel to RecorderBranch. The tab is a tool
     * canvas, the timeline, for as long as it is open: the Tools tab lays,
     * renames and deletes the take picked and edits the clip, keys, sound,
     * transition and node selected, nests clips and exports MIDI, and File's
     * Export sends the media file out as a video or as music. Working in it
     * makes the clips what the recorder's deletes act on. The Properties tab
     * sets the export, then shows the mix of the lane selected and the clip
     * selected's channels, mute, time ramp and instrument; the Palette tab
     * every take of the open recording to pick and lay, and the Layers tab
     * the layers of the selected clip's take.
     */

    // Internal
    private RecorderBranch recorderBranch;
    private RecorderManager recorderManager;

    // Internal \\

    @Override
    protected void create() {

        create(RecorderRowSystem.class);
        create(RecorderTimelineSystem.class);
        create(DevRecorderSoundSystem.class);
        create(ToolCanvasSystem.class);
        create(FileMenuSourceSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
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
        return RecorderSetting.RECORDER_TIMELINE_MENU;
    }

    @Override
    public RecorderPane getRecorderPane() {
        return RecorderPane.TIMELINE;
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
        return recorderManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return recorderManager.getRowsTitle(false);
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        recorderManager.buildSettingsRows(rows);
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

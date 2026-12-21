package editor.runtime.recorder;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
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
import editor.bootstrap.recorderpipeline.recordermanager.RecorderTransportSystem;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderPane;
import editor.bootstrap.recorderpipeline.recording.RecorderSoundHost;
import editor.bootstrap.recorderpipeline.recording.RecorderTabProvider;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderContext extends ContextPackage
        implements RecorderTabProvider, RecorderSoundHost, FileMenuProvider, PropertiesProvider, CharacterViewRowSource,
        LayersProvider, PaletteRowSource {

    /*
     * Editor tab for the recorder's transport: record, play, pause and stop
     * in the Dev window, the loop that runs playing round the range marked,
     * with the status saying what they did or why they could not and the
     * clock beside them. A media file with no picture plays its sound here
     * when no Dev window is open. Its other work is in the tabs beside it: the
     * Timeline, where clips are laid and edited; the Keys, where every value
     * of the layer picked in the Layers tab is a row of keys; and the Keys
     * Graph of the value selected. The media files themselves are made
     * through the File menu and opened from the Palette tab. All state lives in RecorderManager; this
     * tab only shows it and hands clicks to RecorderBranch. Its layers in the
     * Layers tab are the channels, each eye open while the next take records
     * it, as the Preview's layers say what it plays, and its Palette is every
     * take of the open media file to pick and lay. With a media file open
     * the Properties tab sets its export, and its tempo, meter and key.
     */

    // Internal
    private RecorderManager recorderManager;

    // Internal \\

    @Override
    protected void create() {

        create(RecorderRowSystem.class);
        create(RecorderTransportSystem.class);
        create(DevRecorderSoundSystem.class);
        create(FileMenuSourceSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
    }

    @Override
    protected void get() {
        this.recorderManager = get(RecorderManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tab \\

    @Override
    public String getRecorderMenu() {
        return RecorderSetting.RECORDER_MENU;
    }

    @Override
    public RecorderPane getRecorderPane() {
        return null;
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
        return RecorderSetting.RECORDER_TRANSPORT_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        recorderManager.buildSettingsRows(rows);
        recorderManager.buildRows(rows, false);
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
        return RecorderSetting.RECORDER_LAYERS_TITLE_ARMED;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        recorderManager.buildChannelLayers(roots, false);
    }

    @Override
    public void selectLayer(String layerKey) {
    }

    @Override
    public void toggleLayerVisible(String layerKey) {

        RecorderChannel channel = recorderManager.resolveChannelLayer(layerKey);

        if (channel != null)
            recorderManager.toggleArm(channel);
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

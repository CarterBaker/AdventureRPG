package editor.runtime.dialoguetrainer;

import editor.bootstrap.dialoguetrainerpipeline.DialogueTrainerSetting;
import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.dialoguetrainer.panel.DialogueTrainerPanelSystem;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DialogueTrainerContext extends ContextPackage
        implements LayersProvider, PaletteRowSource, PropertiesProvider, CharacterViewRowSource, FileMenuProvider {

    /*
     * Editor tab, the Dialogue menu's, that trains the dialogue models on
     * talks held in the Preview as the game holds them. Its header holds Play,
     * which opens a talk with the nearest being at peace in the Preview worked
     * in last, Stop, which ends it as leaving the talk would, and the Detect
     * Tags switch; below them the words of a line said that may be swapped
     * for tags, or, while an answer waits, a button for every verdict, those
     * that turn it down having the being answer again. The Palette tab lists
     * the tags, clicked or carried into the Preview to type them, and every
     * talk trained under its topic; the Layers tab the talk picked, each turn
     * holding every answer given; the Properties tab the answer picked, and
     * for the one waiting what the line meant and the better reply. File,
     * Save writes the lessons. All state lives in DialogueTrainerManager; this
     * tab only shows it.
     */

    // Internal
    private DialogueTrainerManager dialogueTrainerManager;
    private DialogueTrainerPanelSystem dialogueTrainerPanelSystem;
    private LayersSourceSystem layersSourceSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.dialogueTrainerPanelSystem = create(DialogueTrainerPanelSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.dialogueTrainerManager = get(DialogueTrainerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return dialogueTrainerManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return DialogueTrainerSetting.LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        dialogueTrainerManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        dialogueTrainerManager.selectLayer(layerKey);
    }

    // No answer can be hidden
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Palette \\

    // Every tag, then every talk trained under its topic
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return dialogueTrainerManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        dialogueTrainerManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return DialogueTrainerSetting.ROW_TEMPLATES;
    }

    // The palette holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    // The answer picked, or the talk in hand
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return dialogueTrainerManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return TabSetting.TAB_TITLE_DIALOGUE_TRAINER;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        dialogueTrainerManager.buildRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return DialogueTrainerSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        dialogueTrainerManager.stepRow(key, steps);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_DIALOGUE_TRAINER;
    }
}

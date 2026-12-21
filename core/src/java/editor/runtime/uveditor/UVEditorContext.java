package editor.runtime.uveditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterModeProvider;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorModeSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.UVEditorRenderSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.UVEditorToolSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.UVEditorViewSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class UVEditorContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, PropertiesProvider, PaletteRowSource,
        CharacterViewRowSource, FileMenuProvider, CharacterModeProvider {

    /*
     * The UV Editor, the flat half of the UV tool beside the Character UV tab, as Blender's UV Editing workspace pairs
     * its UV Editor with the 3D view: the UVs of the part's faces selected there laid over the tile they are textured
     * with, selected, moved, turned and scaled with the Tools tab's tools, and unwrapped, packed, evened, stitched,
     * pinned and flipped by its actions; the Properties tab fine-tunes the centre of the UVs selected, the Palette tab
     * lists the maps of the texture under them, and the File and Edit menus save and undo the character. While it is
     * the active window it works the editor in the UV mode on the region picked for the modelling tabs. All state lives
     * in CharacterEditorManager; this tab reads input, keeps its view and draws.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private UVEditorToolSystem uvEditorToolSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.characterEditorModeSystem = create(CharacterEditorModeSystem.class);
        this.uvEditorToolSystem = create(UVEditorToolSystem.class);
        create(UVEditorViewSystem.class);
        create(UVEditorRenderSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Mode \\

    @Override
    public CharacterEditorMode getMode() {
        return CharacterEditorMode.UV;
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.UV_EDITOR;
    }

    @Override
    public void runToolAction(String actionKey) {

        characterEditorModeSystem.adopt();
        uvEditorToolSystem.act(actionKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return characterEditorManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return CharacterEditorSetting.CHARACTER_PROPERTIES_TITLE
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                + TabSetting.TAB_TITLE_UV_EDITOR;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        characterEditorManager.buildPropertyRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return CharacterEditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        characterEditorManager.step(key, steps);
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.IMAGE;
    }

    @Override
    public int getPaletteRevision() {
        return characterEditorManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        characterEditorManager.buildPickRows(rows);
        characterEditorManager.buildMapRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return CharacterEditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        characterEditorManager.step(key, steps);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return CharacterEditorSetting.FILE_MENU_CHARACTER;
    }
}

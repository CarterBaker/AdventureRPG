package editor.runtime.materials;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsPanelSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialsContext extends ContextPackage
        implements PropertiesProvider, CharacterViewRowSource, FileMenuProvider {

    /*
     * The Materials tab, the editor's one list of materials: the material of
     * the workspace open, then every texture of every baked pack, pack by
     * pack, the one chosen marked and described. A material pressed is
     * chosen, the one the Hair tab's new strands grow in, its Brush paints,
     * the Paint tab's Material tool lays and the Material Viewer shows;
     * carried out of the tab and let go over an Item Editor, it colours the
     * part under the pointer. While it was worked in last the Properties tab
     * holds the chosen material's maps and parameters and the File menu makes,
     * saves, exports and imports materials of the workspace. All state lives
     * in MaterialsManager; this tab only shows it and hands presses and drags
     * to MaterialsBranch. The shared tool keys work while it is focused.
     */

    // Internal
    private MaterialsManager materialsManager;

    // Internal \\

    @Override
    protected void create() {

        create(MaterialsPanelSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.materialsManager = get(MaterialsManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return materialsManager.getRevision() + materialsManager.getValueRevision();
    }

    @Override
    public String getRowTitle() {
        return MaterialsSetting.MATERIALS_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        materialsManager.buildRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return MaterialsSetting.MATERIALS_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        materialsManager.stepRow(key, steps);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return MaterialsSetting.FILE_MENU_MATERIALS;
    }
}

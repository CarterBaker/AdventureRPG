package editor.bootstrap.materialspipeline.materialsmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class MaterialViewerMenuSystem extends SystemPackage {

    /*
     * Opens the Material Viewer's status line over the viewport. It names the
     * material shown and the shape it is shown on, then what the last file
     * action did, rewritten only when the materials or the tool options
     * change.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private MaterialsManager materialsManager;
    private ToolManager toolManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;

    // Status
    private int shownRevision;
    private int shownOptionRevision;

    // Internal \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownOptionRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.materialsManager = get(MaterialsManager.class);
        this.toolManager = get(ToolManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(MaterialsSetting.MATERIAL_VIEWER_MENU_VIEWER, windowInstance);
        this.elementInstance = menuInstance.getEntryPoint(MaterialsSetting.MATERIAL_VIEWER_ENTRY_STATUS);

        if (elementInstance == null)
            throwException(
            "Material Viewer menu '" + MaterialsSetting.MATERIAL_VIEWER_MENU_VIEWER + "' has no entry point "
                    + MaterialsSetting.MATERIAL_VIEWER_ENTRY_STATUS + ".");
    }

    // Update \\

    @Override
    protected void update() {

        if (materialsManager.getRevision() == shownRevision && toolManager.getOptionRevision() == shownOptionRevision)
            return;

        this.shownRevision = materialsManager.getRevision();
        this.shownOptionRevision = toolManager.getOptionRevision();

        elementInstance.setFontText(describe());
    }

    private String describe() {

        int shape = Math.clamp(
                (int) toolManager.getOption(ToolCanvas.MATERIAL_VIEWER, ToolOption.SHAPE),
                0,
                ToolSetting.TOOL_SHAPE_NAMES.length - 1);
        StringBuilder stringBuilder = new StringBuilder(MaterialsSetting.MATERIAL_VIEWER_STATUS_PREFIX)
                .append(CharacterViewUtility.toResourceLabel(materialsManager.getChosenName()))
                .append(MaterialsSetting.MATERIAL_VIEWER_STATUS_SEPARATOR)
                .append(ToolSetting.TOOL_SHAPE_NAMES[shape]);

        if (!materialsManager.getStatusMessage().isEmpty())
            stringBuilder.append(MaterialsSetting.MATERIAL_VIEWER_STATUS_SEPARATOR).append(
            materialsManager.getStatusMessage());

        return stringBuilder.toString();
    }
}

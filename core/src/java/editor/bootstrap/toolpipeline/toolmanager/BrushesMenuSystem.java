package editor.bootstrap.toolpipeline.toolmanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.ToolSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BrushesMenuSystem extends SystemPackage {

    /*
     * Opens the Brushes menu: one row per brush, a paint program's preset
     * list, with the thumbnail of the stroke it makes, its name and the shape
     * of its tip, the one in use highlighted and every row carrying its
     * brush's name, rebuilt only when the brushes move.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private BrushManager brushManager;

    // Menus
    private MenuInstance menuInstance;

    // Rows
    private ObjectArrayList<ElementInstance> brushElements;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Rows
        this.brushElements = new ObjectArrayList<>();

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.brushManager = get(BrushManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ToolSetting.BRUSHES_MENU_BRUSHES, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (brushManager.getRevision() == shownRevision)
            return;

        shownRevision = brushManager.getRevision();
        refreshBrushes();
    }

    // Brushes \\

    private void refreshBrushes() {

        for (int i = 0; i < brushElements.size(); i++)
            menuManager.eject(menuInstance, ToolSetting.BRUSHES_ENTRY_BRUSHES, brushElements.get(i));

        brushElements.clear();

        BrushHandle brushHandle = brushManager.getActiveBrush();
        ObjectArrayList<BrushHandle> brushes = brushManager.getBrushes();

        for (int i = 0; i < brushes.size(); i++)
            brushElements.add(injectBrush(brushes.get(i), brushes.get(i) == brushHandle));
    }

    private ElementInstance injectBrush(BrushHandle brushHandle, boolean selected) {

        String template = selected
                ? ToolSetting.BRUSHES_TEMPLATE_BRUSH_ROW_SELECTED
                : ToolSetting.BRUSHES_TEMPLATE_BRUSH_ROW;

        return menuManager.inject(
                menuInstance, ToolSetting.BRUSHES_ENTRY_BRUSHES, template,
                element -> {
                    element.setActionArgOverride(brushHandle.getBrushName());
                    setChildText(element, ToolSetting.BRUSHES_ELEMENT_BRUSH_LABEL, brushHandle.getDisplayName());
                    setChildText(element, ToolSetting.BRUSHES_ELEMENT_BRUSH_DETAIL, brushHandle.getShape().getLabel());

                    ElementInstance elementInstance =
                            element.findChildById(ToolSetting.BRUSHES_ELEMENT_BRUSH_THUMBNAIL);

                    if (elementInstance != null && elementInstance.hasSprite())
                        elementInstance.getSpriteInstance().setTexture(brushManager.getThumbnail(brushHandle));
                });
    }

    // Utility \\

    private void setChildText(ElementInstance elementInstance, String childID, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childID);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }
}

package editor.bootstrap.treeviewerpipeline.treeviewermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.treeimpostorpipeline.treeimpostormanager.TreeImpostorManager;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class TreeViewerMenuSystem extends SystemPackage {

    /*
     * Opens the Tree Viewer's status line over the viewport, which names the
     * species, the layer shown and how many vertices it draws, the age and
     * seed the preview grows from, the viewer's last message and the impostor
     * baking, if any, rewritten only when the viewer, its preview, its layers
     * or the bake change.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private TreeViewerManager treeViewerManager;
    private TreeViewerLayerSystem treeViewerLayerSystem;
    private TreeImpostorManager treeImpostorManager;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.treeViewerManager = get(TreeViewerManager.class);
        this.treeViewerLayerSystem = get(TreeViewerLayerSystem.class);
        this.treeImpostorManager = get(TreeImpostorManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(TreeViewerSetting.MENU_VIEWER, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = treeViewerLayerSystem.getRevision() + treeImpostorManager.getRevision();

        if (revision == shownRevision)
            return;

        shownRevision = revision;

        ElementInstance elementInstance = menuInstance.getEntryPoint(TreeViewerSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(TreeViewerSetting.STATUS_PREFIX + describe());
    }

    private String describe() {

        String treeName = treeViewerManager.getTreeName();

        if (treeName == null)
            return TreeViewerSetting.STATUS_NONE;

        StringBuilder stringBuilder = new StringBuilder(treeName).append(TreeViewerSetting.STATUS_SEPARATOR);
        int shown = treeViewerLayerSystem.getShownLayer();

        if (shown == EngineSetting.INDEX_NOT_FOUND)
            stringBuilder.append(TreeViewerSetting.STATUS_HIDDEN);
        else if (shown == TreeViewerSetting.TREE_VIEWER_LAYER_SHARED
                && !treeViewerManager.isPreviewImpostorLayer(shown))
            stringBuilder.append(treeViewerLayerSystem.getName(shown)).append(TreeViewerSetting.STATUS_NO_IMPOSTOR);
        else
            stringBuilder.append(treeViewerLayerSystem.getName(shown))
                    .append(' ')
                    .append(treeViewerManager.getPreviewLayer(shown).getVertexCount())
                    .append(TreeViewerSetting.STATUS_VERTICES);

        stringBuilder.append(TreeViewerSetting.STATUS_SEPARATOR)
                .append(TreeViewerSetting.STATUS_AGE)
                .append(Math.round(treeViewerManager.getAge() * TreeViewerSetting.STATUS_PERCENT))
                .append(TreeViewerSetting.STATUS_PERCENT_SIGN)
                .append(TreeViewerSetting.STATUS_SEPARATOR)
                .append(TreeViewerSetting.STATUS_SEED)
                .append(treeViewerManager.getSeed());

        if (treeViewerManager.getStatusMessage() != null)
            stringBuilder.append(TreeViewerSetting.STATUS_SEPARATOR).append(treeViewerManager.getStatusMessage());

        if (treeImpostorManager.getBakingName() != null)
            stringBuilder.append(TreeViewerSetting.STATUS_SEPARATOR)
                    .append(TreeViewerSetting.STATUS_BAKING)
                    .append(treeImpostorManager.getBakingName())
                    .append(TreeViewerSetting.STATUS_SEPARATOR)
                    .append(treeImpostorManager.getQueuedCount())
                    .append(TreeViewerSetting.STATUS_QUEUED);

        return stringBuilder.toString();
    }
}

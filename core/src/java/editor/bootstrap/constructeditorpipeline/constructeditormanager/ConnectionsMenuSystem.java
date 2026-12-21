package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class ConnectionsMenuSystem extends SystemPackage {

    /*
     * Opens the Connections tab's menu over the viewport: the status line
     * counts the pieces joined and names the one picked, where it stands
     * and how far it is turned, then the last action's message, or how to
     * begin while nothing is joined, rewritten only when the tab's revision
     * moves. The axis gizmo is every viewport's own (ViewGizmoSystem).
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ConnectionsManager connectionsManager;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.connectionsManager = get(ConnectionsManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ConstructEditorSetting.MENU_CONNECTIONS, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = connectionsManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;

        ElementInstance elementInstance = menuInstance.getEntryPoint(ConstructEditorSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(describe());
    }

    private String describe() {

        stringBuilder.setLength(0);
        stringBuilder.append(ConstructEditorSetting.CONNECTIONS_STATUS_PREFIX);

        int pieces = connectionsManager.getPieces().size();
        String message = connectionsManager.getStatusMessage();

        if (pieces == 0)
            stringBuilder.append(ConstructEditorSetting.CONNECTIONS_STATUS_NONE);
        else
            stringBuilder.append(pieces).append(ConstructEditorSetting.CONNECTIONS_STATUS_PIECES);

        String picked = connectionsManager.describePicked();

        if (!picked.isEmpty())
            stringBuilder.append(ConstructEditorSetting.STATUS_SEPARATOR).append(picked);

        if (!message.isEmpty())
            stringBuilder.append(ConstructEditorSetting.STATUS_SEPARATOR).append(message);

        return stringBuilder.toString();
    }
}

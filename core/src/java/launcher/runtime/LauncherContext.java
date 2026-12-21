package launcher.runtime;

import application.bootstrap.menupipeline.menumanager.MenuSystem;
import engine.root.ContextPackage;
import launcher.runtime.menu.LauncherMenuSystem;
import launcher.runtime.menueventsmanager.LauncherMenuEventsManager;
import launcher.runtime.window.LauncherWindowSystem;

public class LauncherContext extends ContextPackage {

    /*
     * Context paired with the launcher's borderless, transparent window. Binds
     * the menu render target, owns the launcher's menu branches, opens its
     * menus, and gives the window its body through LauncherWindowSystem.
     * Nothing else runs — no world, player or sky — and the launcher must
     * never pin the cursor.
     */

    // Internal \\

    @Override
    protected void create() {

        // Runtime
        create(MenuSystem.class);
        create(LauncherMenuEventsManager.class);
        create(LauncherMenuSystem.class);
        create(LauncherWindowSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }
}

package application.bootstrap.menupipeline.menu;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MenuHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded menu definition. Registered and owned by MenuManager. Wraps MenuData and holds
     * the root node list of the fully resolved element tree needed to instantiate a MenuInstance at runtime.
     */

    // Internal
    private MenuData dataMenuData;
    private ObjectArrayList<MenuNodeStruct> nodes;

    // Constructor \\

    public void constructor(MenuData menuData, ObjectArrayList<MenuNodeStruct> nodes) {

        this.dataMenuData = menuData;
        this.nodes = nodes;
    }

    // Accessible \\

    public MenuData getMenuData() {
        return dataMenuData;
    }

    public String getName() {
        return dataMenuData.getName();
    }

    public boolean isLockInput() {
        return dataMenuData.isLockInput();
    }

    public boolean isRaycastInput() {
        return dataMenuData.isRaycastInput();
    }

    public boolean hasCanvasArea() {
        return dataMenuData.hasCanvasArea();
    }

    public ObjectArrayList<String> getEntryPoints() {
        return dataMenuData.getEntryPoints();
    }

    public ObjectArrayList<MenuNodeStruct> getNodes() {
        return nodes;
    }
}
package application.bootstrap.menupipeline.menu;

import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.LayoutStruct;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MenuNodeStruct extends StructPackage {

    /*
     * One node of a resolved menu tree: its master ElementHandle, per-placement overrides for callbacks, sprite, text,
     * color and layout, and its ordered children. Hover states are defined on the master only.
     */

    // Master
    private ElementHandle masterElementHandle;

    // Overrides
    private final String spriteNameOverride;
    private final String textOverride;
    private final MenuColorStruct overrideMenuColorStruct;
    private LayoutStruct overrideLayoutStruct;

    // Callbacks
    private final String actionClassOverride;
    private final String actionMethodOverride;
    private final String actionArgOverride;
    private final String onDragClassOverride;
    private final String onDragMethodOverride;
    private final String onDragArgOverride;

    // Tree
    private final ObjectArrayList<MenuNodeStruct> children;

    // Constructor \\

    public MenuNodeStruct(ElementHandle masterElementHandle, ObjectArrayList<MenuNodeStruct> children) {

        this.masterElementHandle = masterElementHandle;
        this.spriteNameOverride = null;
        this.textOverride = null;
        this.overrideMenuColorStruct = null;
        this.overrideLayoutStruct = null;
        this.actionClassOverride = null;
        this.actionMethodOverride = null;
        this.actionArgOverride = null;
        this.onDragClassOverride = null;
        this.onDragMethodOverride = null;
        this.onDragArgOverride = null;
        this.children = children != null ? children : new ObjectArrayList<>();
    }

    public MenuNodeStruct(
            ElementHandle masterElementHandle,
            String spriteNameOverride,
            String textOverride,
            MenuColorStruct colorOverrideMenuColorStruct,
            String actionClassOverride,
            String actionMethodOverride,
            String actionArgOverride,
            String onDragClassOverride,
            String onDragMethodOverride,
            String onDragArgOverride,
            LayoutStruct layoutOverrideLayoutStruct,
            ObjectArrayList<MenuNodeStruct> children) {

        this.masterElementHandle = masterElementHandle;
        this.spriteNameOverride = spriteNameOverride;
        this.textOverride = textOverride;
        this.overrideMenuColorStruct = colorOverrideMenuColorStruct;
        this.actionClassOverride = actionClassOverride;
        this.actionMethodOverride = actionMethodOverride;
        this.actionArgOverride = actionArgOverride;
        this.onDragClassOverride = onDragClassOverride;
        this.onDragMethodOverride = onDragMethodOverride;
        this.onDragArgOverride = onDragArgOverride;
        this.overrideLayoutStruct = layoutOverrideLayoutStruct;
        this.children = children != null ? children : new ObjectArrayList<>();
    }

    // Deferred Resolution \\

    public void setMaster(ElementHandle masterElementHandle) {
        this.masterElementHandle = masterElementHandle;
    }

    public void setLayoutOverride(LayoutStruct layoutOverrideLayoutStruct) {
        this.overrideLayoutStruct = layoutOverrideLayoutStruct;
    }

    // Accessible \\

    public ElementHandle getMaster() {
        return masterElementHandle;
    }

    public String getSpriteNameOverride() {
        return spriteNameOverride;
    }

    public String getTextOverride() {
        return textOverride;
    }

    public MenuColorStruct getColorOverride() {
        return overrideMenuColorStruct;
    }

    public LayoutStruct getLayoutOverride() {
        return overrideLayoutStruct;
    }

    public boolean hasChildren() {
        return !children.isEmpty();
    }

    public ObjectArrayList<MenuNodeStruct> getChildren() {
        return children;
    }

    public String getActionClassOverride() {
        return actionClassOverride;
    }

    public String getActionMethodOverride() {
        return actionMethodOverride;
    }

    public String getActionArgOverride() {
        return actionArgOverride;
    }

    public String getOnDragClassOverride() {
        return onDragClassOverride;
    }

    public String getOnDragMethodOverride() {
        return onDragMethodOverride;
    }

    public String getOnDragArgOverride() {
        return onDragArgOverride;
    }
}
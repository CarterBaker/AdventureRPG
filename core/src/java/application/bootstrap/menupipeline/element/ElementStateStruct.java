package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.menu.MenuNodeStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ElementStateStruct extends StructPackage {

    /*
     * Defines a visual state override for an element. Used by click_state, on_hover_enter, on_hover, and on_hover_exit.
     * All four are identical in capability — sprite, layout, color, text, children, master reference, and an optional
     * method callback.
     */

    // Master
    private final ElementHandle masterElementHandle;

    // Visuals
    private final String spriteOverride;
    private final String textOverride;
    private final MenuColorStruct overrideMenuColorStruct;
    private final LayoutStruct overrideLayoutStruct;

    // Callback
    private final String actionClass;
    private final String actionMethod;
    private final String actionArg;

    // Children
    private final ObjectArrayList<MenuNodeStruct> children;

    // Constructor \\

    public ElementStateStruct(
            ElementHandle masterElementHandle,
            String spriteOverride,
            String textOverride,
            MenuColorStruct colorOverrideMenuColorStruct,
            LayoutStruct layoutOverrideLayoutStruct,
            String actionClass,
            String actionMethod,
            String actionArg,
            ObjectArrayList<MenuNodeStruct> children) {

        this.masterElementHandle = masterElementHandle;
        this.spriteOverride = spriteOverride;
        this.textOverride = textOverride;
        this.overrideMenuColorStruct = colorOverrideMenuColorStruct;
        this.overrideLayoutStruct = layoutOverrideLayoutStruct;
        this.actionClass = actionClass;
        this.actionMethod = actionMethod;
        this.actionArg = actionArg;
        this.children = children;
    }

    // Accessible \\

    public ElementHandle getMaster() {
        return masterElementHandle;
    }

    public boolean hasMaster() {
        return masterElementHandle != null;
    }

    public String getSpriteOverride() {
        return spriteOverride;
    }

    public boolean hasSpriteOverride() {
        return spriteOverride != null;
    }

    public String getTextOverride() {
        return textOverride;
    }

    public MenuColorStruct getColorOverride() {
        return overrideMenuColorStruct;
    }

    public boolean hasColorOverride() {
        return overrideMenuColorStruct != null;
    }

    public LayoutStruct getLayoutOverride() {
        return overrideLayoutStruct;
    }

    public boolean hasLayoutOverride() {
        return overrideLayoutStruct != null;
    }

    public String getActionClass() {
        return actionClass;
    }

    public String getActionMethod() {
        return actionMethod;
    }

    public String getActionArg() {
        return actionArg;
    }

    public boolean hasAction() {
        return actionClass != null && actionMethod != null;
    }

    public ObjectArrayList<MenuNodeStruct> getChildren() {
        return children;
    }

    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }
}
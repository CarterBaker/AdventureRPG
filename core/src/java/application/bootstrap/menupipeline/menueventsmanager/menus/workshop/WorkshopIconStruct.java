package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import engine.root.StructPackage;

public class WorkshopIconStruct extends StructPackage {

    /*
     * One item pictured in a workshop's panel: the item under its look, the element it is drawn in and the list that
     * element scrolls in, outside of which it is not shown.
     */

    // Item
    private final ItemDefinitionHandle itemDefinitionHandle;
    private final long look;

    // Place
    private final ElementInstance elementInstance;
    private final ElementInstance listElementInstance;

    // Constructor \\

    public WorkshopIconStruct(
            ItemDefinitionHandle itemDefinitionHandle,
            long look,
            ElementInstance elementInstance,
            ElementInstance listElementInstance) {

        // Item
        this.itemDefinitionHandle = itemDefinitionHandle;
        this.look = look;

        // Place
        this.elementInstance = elementInstance;
        this.listElementInstance = listElementInstance;
    }

    // Accessible \\

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }

    public long getLook() {
        return look;
    }

    public ElementInstance getElement() {
        return elementInstance;
    }

    public boolean isVisible() {
        return elementInstance.getComputedW() > 0f
                && elementInstance.getComputedTop() >= listElementInstance.getComputedTop()
                && elementInstance.getComputedTop() + elementInstance.getComputedH()
                        <= listElementInstance.getComputedTop() + listElementInstance.getComputedH();
    }
}

package application.bootstrap.shoppipeline.shop;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.StructPackage;

public class ShopGoodStruct extends StructPackage {

    /*
     * One good a shop has this while: what it is known by in the world's saves, the day the shop has another in its
     * place, the item itself, nothing once it has gone, and where it stands on a shelf, nothing while it is kept in the
     * back.
     */

    // Identity
    private final long identity;
    private final double replacedDay;
    private final ItemDefinitionHandle itemDefinitionHandle;

    // Item
    private ItemInstance itemInstance;
    private WorldItemInstance worldItemInstance;

    // Constructor \\

    public ShopGoodStruct(
            long identity,
            double replacedDay,
            ItemDefinitionHandle itemDefinitionHandle,
            ItemInstance itemInstance) {

        // Identity
        this.identity = identity;
        this.replacedDay = replacedDay;
        this.itemDefinitionHandle = itemDefinitionHandle;

        // Item
        this.itemInstance = itemInstance;
    }

    // Management \\

    public void setWorldItemInstance(WorldItemInstance worldItemInstance) {
        this.worldItemInstance = worldItemInstance;
    }

    public void sell() {

        this.itemInstance = null;
        this.worldItemInstance = null;
    }

    // Accessible \\

    public long getIdentity() {
        return identity;
    }

    public double getReplacedDay() {
        return replacedDay;
    }

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }

    public boolean isSold() {
        return itemInstance == null;
    }

    public ItemInstance getItemInstance() {
        return itemInstance;
    }

    public WorldItemInstance getWorldItemInstance() {
        return worldItemInstance;
    }
}

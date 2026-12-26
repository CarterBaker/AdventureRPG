package application.bootstrap.questpipeline.need;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;

public class NeedThingStruct extends StructPackage {

    /*
     * One thing a need may be about, as its file lists it: what whoever asks calls it, and the item it is, none for a
     * message, which is only words.
     */

    // Identity
    private final String called;
    private final ItemDefinitionHandle itemDefinitionHandle;

    // Constructor \\

    public NeedThingStruct(String called, ItemDefinitionHandle itemDefinitionHandle) {

        this.called = called;
        this.itemDefinitionHandle = itemDefinitionHandle;
    }

    // Accessible \\

    public String getCalled() {
        return called;
    }

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return itemDefinitionHandle;
    }
}

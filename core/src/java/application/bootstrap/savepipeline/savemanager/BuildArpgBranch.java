package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class BuildArpgBranch extends BranchPackage {

    /*
     * Turns what has been put into something half built, a ship in its yard or a house on its ground, into the tree it
     * is saved as and back again: the courses fitted, what was put in and what is on its way.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

    @Override
    protected void get() {
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
    }

    // Write \\

    ArpgObjectStruct buildStore(BuildStoreStruct buildStoreStruct) {

        ArpgObjectStruct storeArpg = new ArpgObjectStruct();

        storeArpg.addProperty(SaveSetting.BUILD_KEY_FITTED, buildStoreStruct.getFittedCount());
        storeArpg.add(SaveSetting.BUILD_KEY_STORED, buildCounts(buildStoreStruct.getStoredItems()));
        storeArpg.add(SaveSetting.BUILD_KEY_ORDERED, buildCounts(buildStoreStruct.getOrderedItems()));
        storeArpg.addProperty(SaveSetting.BUILD_KEY_DELIVERY_DAY, buildStoreStruct.getDeliveryDay());

        return storeArpg;
    }

    private static ArpgArrayStruct buildCounts(Reference2IntOpenHashMap<ItemDefinitionHandle> itemCounts) {

        ArpgArrayStruct countsArpg = new ArpgArrayStruct();

        for (Reference2IntMap.Entry<ItemDefinitionHandle> entry : itemCounts.reference2IntEntrySet()) {

            ArpgObjectStruct entryArpg = new ArpgObjectStruct();

            entryArpg.addProperty(SaveSetting.BUILD_KEY_ITEM, entry.getKey().getItemName());
            entryArpg.addProperty(SaveSetting.BUILD_KEY_COUNT, entry.getIntValue());
            countsArpg.add(entryArpg);
        }

        return countsArpg;
    }

    // Read \\

    BuildStoreStruct restoreStore(ArpgObjectStruct storeArpg) {

        BuildStoreStruct buildStoreStruct = new BuildStoreStruct();

        buildStoreStruct.setFittedCount(storeArpg.get(SaveSetting.BUILD_KEY_FITTED).getAsInt());
        restoreCounts(storeArpg.getAsArray(SaveSetting.BUILD_KEY_STORED), buildStoreStruct.getStoredItems());
        restoreCounts(storeArpg.getAsArray(SaveSetting.BUILD_KEY_ORDERED), buildStoreStruct.getOrderedItems());
        buildStoreStruct.setDeliveryDay(storeArpg.get(SaveSetting.BUILD_KEY_DELIVERY_DAY).getAsDouble());

        return buildStoreStruct;
    }

    private void restoreCounts(ArpgArrayStruct countsArpg, Reference2IntOpenHashMap<ItemDefinitionHandle> out) {
        for (int i = 0; i < countsArpg.size(); i++) {

            ArpgObjectStruct entryArpg = countsArpg.get(i).getAsObject();

            out.put(itemDefinitionManager.getItemHandleFromItemName(
                            entryArpg.get(SaveSetting.BUILD_KEY_ITEM).getAsString()),
                    entryArpg.get(SaveSetting.BUILD_KEY_COUNT).getAsInt());
        }
    }
}

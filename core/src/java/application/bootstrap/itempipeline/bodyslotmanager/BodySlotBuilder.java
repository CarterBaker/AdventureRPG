package application.bootstrap.itempipeline.bodyslotmanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.bodyslot.BodySlotData;
import application.bootstrap.itempipeline.bodyslot.BodySlotHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BodySlotBuilder extends BuilderPackage {

    /*
     * Parses body slot ARPG files into BodySlotHandle instances: each entry
     * of the "body_slots" array is a slot number from one to
     * BODY_SLOT_MAX and the label it is known by. Bootstrap-only.
     */

    // Build \\

    ObjectArrayList<BodySlotHandle> build(File arpgFile) {

        ArpgArrayStruct slotArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), ItemSetting.BODY_SLOT_KEY_SLOTS);
        ObjectArrayList<BodySlotHandle> bodySlots = new ObjectArrayList<>();

        for (int i = 0; i < slotArray.size(); i++)
            bodySlots.add(parseBodySlot(slotArray.get(i).getAsObject(), arpgFile));

        return bodySlots;
    }

    // Parse \\

    private BodySlotHandle parseBodySlot(ArpgObjectStruct slotArpg, File arpgFile) {

        int slot = ArpgUtility.validateInt(slotArpg, ItemSetting.BODY_SLOT_KEY_SLOT);

        if (slot < ItemSetting.BODY_SLOT_MIN || slot > ItemSetting.BODY_SLOT_MAX)
            throwException("Body slot " + slot + " lies outside " + ItemSetting.BODY_SLOT_MIN + " to "
                    + ItemSetting.BODY_SLOT_MAX + ". Source: " + arpgFile.getName());

        BodySlotHandle bodySlotHandle = create(BodySlotHandle.class);

        bodySlotHandle.constructor(new BodySlotData(
                slot, ArpgUtility.getString(slotArpg, ItemSetting.BODY_SLOT_KEY_LABEL, Integer.toString(slot))));

        return bodySlotHandle;
    }
}

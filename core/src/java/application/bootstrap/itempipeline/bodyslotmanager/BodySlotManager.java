package application.bootstrap.itempipeline.bodyslotmanager;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.bodyslot.BodySlotHandle;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;

public class BodySlotManager extends ManagerPackage {

    /*
     * Owns the body slots for the engine lifetime, each under its own number,
     * a number declared twice rejected. A set of slots is held as a mask, one
     * bit a slot, so whether two sets share a slot is one comparison:
     * resolveMask() is the one reading of a list of slot numbers, rejecting a
     * number no file declares. The first lookup of a slot not yet held loads
     * every slot file.
     */

    // Slots
    private BodySlotHandle[] slot2BodySlotHandle;

    // Internal \\

    @Override
    protected void create() {

        // Slots
        this.slot2BodySlotHandle = new BodySlotHandle[ItemSetting.BODY_SLOT_MAX + 1];
        create(BodySlotLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    void addBodySlotHandle(BodySlotHandle bodySlotHandle) {

        int slot = bodySlotHandle.getSlot();

        if (slot2BodySlotHandle[slot] != null)
            throwException("Duplicate body slot: " + slot + " is declared more than once — every slot number "
                    + "must be unique");

        slot2BodySlotHandle[slot] = bodySlotHandle;
    }

    // Mask \\

    public long resolveMask(ArpgArrayStruct slotsArpg, String ownerName) {

        long mask = 0L;

        for (int i = 0; i < slotsArpg.size(); i++)
            mask |= toMask(getBodySlotHandle(slotsArpg.get(i).getAsInt(), ownerName).getSlot());

        return mask;
    }

    private long toMask(int slot) {
        return 1L << (slot - ItemSetting.BODY_SLOT_MIN);
    }

    // Accessible \\

    public BodySlotHandle getBodySlotHandle(int slot, String ownerName) {

        if (slot >= ItemSetting.BODY_SLOT_MIN && slot <= ItemSetting.BODY_SLOT_MAX
                && slot2BodySlotHandle[slot] == null)
            internalLoader.requestAll();

        if (slot < ItemSetting.BODY_SLOT_MIN || slot > ItemSetting.BODY_SLOT_MAX || slot2BodySlotHandle[slot] == null)
            throwException("'" + ownerName + "' names body slot " + slot + ", which no body slot file declares.");

        return slot2BodySlotHandle[slot];
    }
}

package application.bootstrap.entitypipeline.inventory;

import application.bootstrap.itempipeline.itemdefinition.EquipmentSide;
import engine.root.StructPackage;

public class EquipmentBoxStruct extends StructPackage {

    /*
     * One equipment box of a body, as its race declares it: the name saves
     * and lives name it by, the label it is shown with, its place in the
     * body's list, and the body slots it stands for, which choose the option
     * a piece put in it is worn by. A hand box carries anything picked up,
     * worn by a fit or not; the pack box's piece is where carried things go
     * when it holds a container. A hideable box's piece can be left off the
     * character's look without taking it off. The side picks the model a
     * paired piece is drawn as, and the board where the inventory shows it,
     * if at all. Its anchors are where a piece not bent with the body is
     * fixed, each to a bone.
     */

    // Identity
    private final String boxName;
    private final String label;
    private final int boxIndex;

    // Slots
    private final long slotMask;

    // Rules
    private final boolean hand;
    private final boolean pack;
    private final boolean hideable;

    // Placement
    private final EquipmentSide equipmentSide;
    private final EquipmentBoard equipmentBoard;
    private final EquipmentAnchorStruct[] anchors;

    // Constructor \\

    public EquipmentBoxStruct(
            String boxName,
            String label,
            int boxIndex,
            long slotMask,
            boolean hand,
            boolean pack,
            boolean hideable,
            EquipmentSide equipmentSide,
            EquipmentBoard equipmentBoard,
            EquipmentAnchorStruct[] anchors) {

        // Identity
        this.boxName = boxName;
        this.label = label;
        this.boxIndex = boxIndex;

        // Slots
        this.slotMask = slotMask;

        // Rules
        this.hand = hand;
        this.pack = pack;
        this.hideable = hideable;

        // Placement
        this.equipmentSide = equipmentSide;
        this.equipmentBoard = equipmentBoard;
        this.anchors = anchors;
    }

    // Accessible \\

    public String getBoxName() {
        return boxName;
    }

    public String getLabel() {
        return label;
    }

    public int getBoxIndex() {
        return boxIndex;
    }

    public long getSlotMask() {
        return slotMask;
    }

    public boolean isHand() {
        return hand;
    }

    public boolean isPack() {
        return pack;
    }

    public boolean isHideable() {
        return hideable;
    }

    public EquipmentSide getEquipmentSide() {
        return equipmentSide;
    }

    public EquipmentBoard getEquipmentBoard() {
        return equipmentBoard;
    }

    public EquipmentAnchorStruct[] getAnchors() {
        return anchors;
    }
}

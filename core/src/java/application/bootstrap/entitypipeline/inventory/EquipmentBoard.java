package application.bootstrap.entitypipeline.inventory;

public enum EquipmentBoard {

    /*
     * Where on the inventory's equipment board an equipment box is shown: the
     * column on the screen's left or right of the preview, the bag spot under
     * the left column, the rows of small boxes under the preview, or nowhere,
     * for a box the board never offers, as an implant a doctor fits. These
     * are the board's own places, laid out by its menu; which box stands in
     * each, and in what order, is the body's.
     */

    NONE,
    LEFT,
    RIGHT,
    PACK,
    ROWS;
}

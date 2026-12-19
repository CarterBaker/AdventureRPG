package application.bootstrap.worldpipeline.block;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;

class SubBlockPaletteHandle extends BlockTypePaletteHandle {

    /*
     * Partial child of BlockPaletteHandle. A cell belongs here exactly while
     * its block is subdivided, and this child owns its octant mask. Full masks
     * collapse back to a whole block and empty ones become air, so no cell is
     * claimed twice. Masks are realized on the first subdivided cell.
     */

    // Masks
    private byte[] masks;

    // Constructor \\

    @Override
    void constructor(int totalCells, BlockStoragePoolStruct blockStoragePoolStruct) {

        super.constructor(totalCells, blockStoragePoolStruct);

        if (masks != null)
            Arrays.fill(masks, (byte) GeometrySetting.SUB_BLOCK_MASK_FULL);
    }

    @Override
    void releaseStorage() {

        super.releaseStorage();
        blockStoragePoolStruct.giveBytes(masks);
        masks = null;
    }

    private void ensureMasks() {

        if (masks != null)
            return;

        masks = blockStoragePoolStruct.takeBytes(totalCells);
        Arrays.fill(masks, (byte) GeometrySetting.SUB_BLOCK_MASK_FULL);
    }

    // Management \\

    @Override
    void add(int cellIndex) {

        super.add(cellIndex);
        ensureMasks();
    }

    @Override
    void remove(int cellIndex) {

        super.remove(cellIndex);

        if (masks != null)
            masks[cellIndex] = (byte) GeometrySetting.SUB_BLOCK_MASK_FULL;
    }

    @Override
    void fillAll() {
        throwException("A subdivided cell is only ever written one cell at a time through its mask — "
                + "no block definition may declare PARTIAL geometry, so nothing can fill this palette wholesale.");
    }

    @Override
    void clear() {

        super.clear();

        if (masks != null)
            Arrays.fill(masks, (byte) GeometrySetting.SUB_BLOCK_MASK_FULL);
    }

    // Mask \\

    int getMask(int cellIndex) {

        if (!contains(cellIndex))
            return GeometrySetting.SUB_BLOCK_MASK_FULL;

        return masks[cellIndex] & GeometrySetting.SUB_BLOCK_MASK_FULL;
    }

    void setMask(int cellIndex, int mask) {

        if (!contains(cellIndex))
            return;

        masks[cellIndex] = (byte) mask;
    }
}

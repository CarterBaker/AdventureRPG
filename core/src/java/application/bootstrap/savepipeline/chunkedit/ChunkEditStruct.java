package application.bootstrap.savepipeline.chunkedit;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class ChunkEditStruct extends StructPackage {

    /*
     * Every cell of one chunk the world was changed in after it was
     * generated, in the chunk's canonical axes: the cell packed from its
     * height and its place across and along the chunk, what it holds now, its
     * block, sub-block mask and coverage, the calendar day it was last
     * changed on, so its settlement can mend it in time, and, once the chunk
     * has generated
     * this session, what generation stood there, so the cell can be given
     * back. A cell edited again is written over, so each is kept once
     * whatever was done to it, and a cell brought back to what generation
     * stood is forgotten, the world needing nothing kept to stand it again.
     */

    // Cells
    private final Int2IntOpenHashMap cell2Index;
    private final IntArrayList cells;
    private final ShortArrayList blocks;
    private final IntArrayList masks;
    private final ShortArrayList coverages;
    private final DoubleArrayList days;

    // Original — what generation stood in each cell, known once the chunk has generated this session
    private final BooleanArrayList known;
    private final ShortArrayList originalBlocks;
    private final IntArrayList originalMasks;
    private final ShortArrayList originalCoverages;

    // Constructor \\

    public ChunkEditStruct() {

        // Cells
        this.cell2Index = new Int2IntOpenHashMap();
        this.cell2Index.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cells = new IntArrayList();
        this.blocks = new ShortArrayList();
        this.masks = new IntArrayList();
        this.coverages = new ShortArrayList();
        this.days = new DoubleArrayList();

        // Original
        this.known = new BooleanArrayList();
        this.originalBlocks = new ShortArrayList();
        this.originalMasks = new IntArrayList();
        this.originalCoverages = new ShortArrayList();
    }

    // Management \\

    // A cell as the world's saves keep it, changed on a day, before the chunk has generated and what stood there is
    // known
    public void add(int cell, short blockID, int mask, short coverage, double day) {
        cell2Index.put(cell, cells.size());
        cells.add(cell);
        blocks.add(blockID);
        masks.add(mask);
        coverages.add(coverage);
        days.add(day);
        known.add(false);
        originalBlocks.add(EngineSetting.REGISTRY_RESERVED_ID);
        originalMasks.add(GeometrySetting.SUB_BLOCK_MASK_EMPTY);
        originalCoverages.add(CoverageUtility.NONE);
    }

    // A cell changed live on a day: what stood there first is kept as its original the first time it changes, and a
    // cell changed back to that is forgotten
    public void record(
            int cell,
            short priorBlockID,
            int priorMask,
            short priorCoverage,
            short blockID,
            int mask,
            short coverage,
            double day) {

        int index = cell2Index.get(cell);

        if (index == EngineSetting.INDEX_NOT_FOUND) {
            add(cell, blockID, mask, coverage, day);
            index = cells.size() - 1;
            setOriginal(index, priorBlockID, priorMask, priorCoverage);
        }

        blocks.set(index, blockID);
        masks.set(index, mask);
        coverages.set(index, coverage);
        days.set(index, day);

        if (isOriginal(index))
            remove(index);
    }

    // What generation stood in a cell, learned as its chunk generates
    public void setOriginal(int index, short blockID, int mask, short coverage) {
        known.set(index, true);
        originalBlocks.set(index, blockID);
        originalMasks.set(index, mask);
        originalCoverages.set(index, coverage);
    }

    // A cell taken out by the last in its place, so every index after it holds
    public void remove(int index) {

        int last = cells.size() - 1;

        cell2Index.remove(cells.getInt(index));

        if (index != last) {
            cells.set(index, cells.getInt(last));
            blocks.set(index, blocks.getShort(last));
            masks.set(index, masks.getInt(last));
            coverages.set(index, coverages.getShort(last));
            days.set(index, days.getDouble(last));
            known.set(index, known.getBoolean(last));
            originalBlocks.set(index, originalBlocks.getShort(last));
            originalMasks.set(index, originalMasks.getInt(last));
            originalCoverages.set(index, originalCoverages.getShort(last));
            cell2Index.put(cells.getInt(index), index);
        }

        cells.removeInt(last);
        blocks.removeShort(last);
        masks.removeInt(last);
        coverages.removeShort(last);
        days.removeDouble(last);
        known.removeBoolean(last);
        originalBlocks.removeShort(last);
        originalMasks.removeInt(last);
        originalCoverages.removeShort(last);
    }

    // Accessible \\

    // The calendar day a cell was last changed on
    public double getDay(int index) {
        return days.getDouble(index);
    }

    public int size() {
        return cells.size();
    }

    public int indexOf(int cell) {
        return cell2Index.get(cell);
    }

    public int getCell(int index) {
        return cells.getInt(index);
    }

    public short getBlock(int index) {
        return blocks.getShort(index);
    }

    public int getMask(int index) {
        return masks.getInt(index);
    }

    public short getCoverage(int index) {
        return coverages.getShort(index);
    }

    // True once what generation stood in the cell is known, so it can be given back
    public boolean isKnown(int index) {
        return known.getBoolean(index);
    }

    // True while the cell holds just what generation stood there
    public boolean isOriginal(int index) {
        return known.getBoolean(index)
                && blocks.getShort(index) == originalBlocks.getShort(index)
                && masks.getInt(index) == originalMasks.getInt(index)
                && coverages.getShort(index) == originalCoverages.getShort(index);
    }

    public short getOriginalBlock(int index) {
        return originalBlocks.getShort(index);
    }

    public int getOriginalMask(int index) {
        return originalMasks.getInt(index);
    }

    public short getOriginalCoverage(int index) {
        return originalCoverages.getShort(index);
    }
}

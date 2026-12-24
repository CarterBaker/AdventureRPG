package application.bootstrap.savepipeline.chunkedit;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class ChunkEditStruct extends StructPackage {

    /*
     * Every cell of one chunk the world was changed in after it was generated, in the chunk's canonical axes: the cell
     * packed from its height and its place across and along the chunk, what it holds now, its block, sub-block mask,
     * orientation and coverage, the calendar day it was last changed on, so its settlement can mend it in time, and, once the chunk has
     * generated this session, what generation stood there, so the cell can be given back. A cell edited again is
     * written over, so each is kept once whatever was done to it, and a cell brought back to what generation stood is
     * forgotten, the world needing nothing kept to stand it again.
     */

    // Cells
    private final Int2IntOpenHashMap cell2Index;
    private final IntArrayList cells;
    private final ShortArrayList blocks;
    private final IntArrayList masks;
    private final ShortArrayList orientations;
    private final ShortArrayList coverages;
    private final DoubleArrayList days;

    // Original
    private final BooleanArrayList known;
    private final ShortArrayList originalBlocks;
    private final IntArrayList originalMasks;
    private final ShortArrayList originalOrientations;
    private final ShortArrayList originalCoverages;

    // Constructor \\

    public ChunkEditStruct() {

        // Cells
        this.cell2Index = new Int2IntOpenHashMap();
        this.cell2Index.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.cells = new IntArrayList();
        this.blocks = new ShortArrayList();
        this.masks = new IntArrayList();
        this.orientations = new ShortArrayList();
        this.coverages = new ShortArrayList();
        this.days = new DoubleArrayList();

        // Original
        this.known = new BooleanArrayList();
        this.originalBlocks = new ShortArrayList();
        this.originalMasks = new IntArrayList();
        this.originalOrientations = new ShortArrayList();
        this.originalCoverages = new ShortArrayList();
    }

    // Management \\

    public void add(int cell, short blockID, int mask, short orientation, short coverage, double day) {

        cell2Index.put(cell, cells.size());
        cells.add(cell);
        blocks.add(blockID);
        masks.add(mask);
        orientations.add(orientation);
        coverages.add(coverage);
        days.add(day);
        known.add(false);
        originalBlocks.add(EngineSetting.REGISTRY_RESERVED_ID);
        originalMasks.add(GeometrySetting.SUB_BLOCK_MASK_EMPTY);
        originalOrientations.add(WorldSetting.DEFAULT_BLOCK_ORIENTATION);
        originalCoverages.add(WorldSetting.COVERAGE_NONE);
    }

    public void record(
            int cell,
            short priorBlockID,
            int priorMask,
            short priorOrientation,
            short priorCoverage,
            short blockID,
            int mask,
            short orientation,
            short coverage,
            double day) {

        int index = cell2Index.get(cell);

        if (index == EngineSetting.INDEX_NOT_FOUND) {
            add(cell, blockID, mask, orientation, coverage, day);
            index = cells.size() - 1;
            setOriginal(index, priorBlockID, priorMask, priorOrientation, priorCoverage);
        }

        blocks.set(index, blockID);
        masks.set(index, mask);
        orientations.set(index, orientation);
        coverages.set(index, coverage);
        days.set(index, day);

        if (isOriginal(index))
            remove(index);
    }

    public void setOriginal(int index, short blockID, int mask, short orientation, short coverage) {

        known.set(index, true);
        originalBlocks.set(index, blockID);
        originalMasks.set(index, mask);
        originalOrientations.set(index, orientation);
        originalCoverages.set(index, coverage);
    }

    public void remove(int index) {

        int last = cells.size() - 1;

        cell2Index.remove(cells.getInt(index));

        if (index != last) {
            cells.set(index, cells.getInt(last));
            blocks.set(index, blocks.getShort(last));
            masks.set(index, masks.getInt(last));
            orientations.set(index, orientations.getShort(last));
            coverages.set(index, coverages.getShort(last));
            days.set(index, days.getDouble(last));
            known.set(index, known.getBoolean(last));
            originalBlocks.set(index, originalBlocks.getShort(last));
            originalMasks.set(index, originalMasks.getInt(last));
            originalOrientations.set(index, originalOrientations.getShort(last));
            originalCoverages.set(index, originalCoverages.getShort(last));
            cell2Index.put(cells.getInt(index), index);
        }

        cells.removeInt(last);
        blocks.removeShort(last);
        masks.removeInt(last);
        orientations.removeShort(last);
        coverages.removeShort(last);
        days.removeDouble(last);
        known.removeBoolean(last);
        originalBlocks.removeShort(last);
        originalMasks.removeInt(last);
        originalOrientations.removeShort(last);
        originalCoverages.removeShort(last);
    }

    // Accessible \\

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

    public short getOrientation(int index) {
        return orientations.getShort(index);
    }

    public short getCoverage(int index) {
        return coverages.getShort(index);
    }

    public boolean isKnown(int index) {
        return known.getBoolean(index);
    }

    public boolean isOriginal(int index) {
        return known.getBoolean(index)
                && blocks.getShort(index) == originalBlocks.getShort(index)
                && masks.getInt(index) == originalMasks.getInt(index)
                && orientations.getShort(index) == originalOrientations.getShort(index)
                && coverages.getShort(index) == originalCoverages.getShort(index);
    }

    public short getOriginalBlock(int index) {
        return originalBlocks.getShort(index);
    }

    public int getOriginalMask(int index) {
        return originalMasks.getInt(index);
    }

    public short getOriginalOrientation(int index) {
        return originalOrientations.getShort(index);
    }

    public short getOriginalCoverage(int index) {
        return originalCoverages.getShort(index);
    }
}

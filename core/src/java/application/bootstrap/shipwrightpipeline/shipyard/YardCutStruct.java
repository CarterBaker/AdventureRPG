package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class YardCutStruct extends StructPackage {

    /*
     * A finished vehicle while its courses are being cut out of it: the grid saying which part fills every sub-voxel,
     * each part's kilograms to a sub-voxel, and the pieces the vehicle falls into before they are put together into
     * courses. A piece is a whole small part, one length of one layer of a large one, or one length of the spine or
     * one rib, and keeps the part it is drawn as, its stage, its weight, its bounds and at last its course.
     */

    // Vehicle
    private final ObjectArrayList<VehiclePartStruct> parts;
    private final SubVoxelGridStruct ownerSubVoxelGridStruct;

    // Parts
    private final int[] firstPieces;
    private final int[] lengthCounts;
    private final float[] cellKilograms;

    // Pieces
    private final IntArrayList pieceParts;
    private final IntArrayList pieceStages;
    private final DoubleArrayList pieceKilograms;
    private final IntArrayList pieceBounds;
    private int[] pieceCourses;

    // Constructor \\

    public YardCutStruct(ObjectArrayList<VehiclePartStruct> parts) {

        // Vehicle
        this.parts = parts;
        this.ownerSubVoxelGridStruct = new SubVoxelGridStruct();

        // Parts
        this.firstPieces = new int[parts.size()];
        this.lengthCounts = new int[parts.size()];
        this.cellKilograms = new float[parts.size()];

        // Pieces
        this.pieceParts = new IntArrayList();
        this.pieceStages = new IntArrayList();
        this.pieceKilograms = new DoubleArrayList();
        this.pieceBounds = new IntArrayList();
    }

    // Pieces \\

    public int addPieces(int count, int partIndex, int stageIndex) {

        int first = pieceParts.size();

        for (int i = 0; i < count; i++) {

            pieceParts.add(partIndex);
            pieceStages.add(stageIndex);
            pieceKilograms.add(0.0);

            for (int bound = 0; bound < EngineSetting.BOX_INT_STRIDE; bound++)
                pieceBounds.add(bound < EngineSetting.AXIS_COUNT ? Integer.MAX_VALUE : Integer.MIN_VALUE);
        }

        return first;
    }

    public void addCell(int piece, float kilograms, int x, int y, int z) {

        addKilograms(piece, kilograms);
        includeBounds(piece, x, y, z, x + 1, y + 1, z + 1);
    }

    public void addKilograms(int piece, float kilograms) {
        pieceKilograms.set(piece, pieceKilograms.getDouble(piece) + kilograms);
    }

    public void includeBounds(int piece, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        int base = piece * EngineSetting.BOX_INT_STRIDE;

        lower(base + EngineSetting.BOX_MIN_X, minX);
        lower(base + EngineSetting.BOX_MIN_Y, minY);
        lower(base + EngineSetting.BOX_MIN_Z, minZ);
        raise(base + EngineSetting.BOX_MAX_X, maxX);
        raise(base + EngineSetting.BOX_MAX_Y, maxY);
        raise(base + EngineSetting.BOX_MAX_Z, maxZ);
    }

    private void lower(int index, int value) {
        if (value < pieceBounds.getInt(index))
            pieceBounds.set(index, value);
    }

    private void raise(int index, int value) {
        if (value > pieceBounds.getInt(index))
            pieceBounds.set(index, value);
    }

    public void setPieceCourses(int[] pieceCourses) {
        this.pieceCourses = pieceCourses;
    }

    // Parts \\

    public void setPart(int partIndex, int firstPiece, int lengthCount) {

        firstPieces[partIndex] = firstPiece;
        lengthCounts[partIndex] = lengthCount;
    }

    public void setCellKilograms(int partIndex, float kilograms) {
        cellKilograms[partIndex] = kilograms;
    }

    // Accessible \\

    public int getPartCount() {
        return parts.size();
    }

    public VehiclePartStruct getPart(int partIndex) {
        return parts.get(partIndex);
    }

    public SubVoxelGridStruct getOwnerGrid() {
        return ownerSubVoxelGridStruct;
    }

    public int getFirstPiece(int partIndex) {
        return firstPieces[partIndex];
    }

    public int getLengthCount(int partIndex) {
        return lengthCounts[partIndex];
    }

    public float getCellKilograms(int partIndex) {
        return cellKilograms[partIndex];
    }

    public int getPieceCount() {
        return pieceParts.size();
    }

    public int getPiecePart(int piece) {
        return pieceParts.getInt(piece);
    }

    public int getPieceStage(int piece) {
        return pieceStages.getInt(piece);
    }

    public float getPieceKilograms(int piece) {
        return (float) pieceKilograms.getDouble(piece);
    }

    public boolean isPieceEmpty(int piece) {
        return getPieceBound(piece, EngineSetting.BOX_MAX_X) == Integer.MIN_VALUE;
    }

    public int getPieceBound(int piece, int bound) {
        return pieceBounds.getInt(piece * EngineSetting.BOX_INT_STRIDE + bound);
    }

    public int getPieceCourse(int piece) {
        return pieceCourses[piece];
    }
}

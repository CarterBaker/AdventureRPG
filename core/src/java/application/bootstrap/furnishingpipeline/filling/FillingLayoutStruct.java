package application.bootstrap.furnishingpipeline.filling;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FillingLayoutStruct extends StructPackage {

    /*
     * What lies on one piece of furniture, as FillingLayoutBranch lays it out: each thing with the corner of its model
     * grid in the sub-voxels the furniture's own corner was given in, its orientation and the day another takes its
     * place. Also the scratch the laying out needs, so each thread and each caller keeps its own: where the furniture
     * stands, and the rectangles of the surface being filled already taken, in cells along its length and its depth.
     */

    // Things
    private final ObjectArrayList<ItemDefinitionHandle> items;
    private final IntArrayList corners;
    private final IntArrayList orientations;
    private final DoubleArrayList renewDays;

    // Scratch
    private final int[] origin;
    private final IntArrayList claims;

    // Constructor \\

    public FillingLayoutStruct() {

        // Things
        this.items = new ObjectArrayList<>();
        this.corners = new IntArrayList();
        this.orientations = new IntArrayList();
        this.renewDays = new DoubleArrayList();

        // Scratch
        this.origin = new int[EngineSetting.AXIS_COUNT];
        this.claims = new IntArrayList();
    }

    // Things \\

    public void clear() {

        items.clear();
        corners.clear();
        orientations.clear();
        renewDays.clear();
    }

    public void add(
            ItemDefinitionHandle itemDefinitionHandle,
            int cornerX,
            int cornerY,
            int cornerZ,
            int orientation,
            double renewDay) {

        items.add(itemDefinitionHandle);
        corners.add(cornerX);
        corners.add(cornerY);
        corners.add(cornerZ);
        orientations.add(orientation);
        renewDays.add(renewDay);
    }

    // Claims \\

    public void clearClaims() {
        claims.clear();
    }

    public void claim(int length, int depth, int lengthSize, int depthSize) {

        claims.add(length);
        claims.add(depth);
        claims.add(length + lengthSize);
        claims.add(depth + depthSize);
    }

    public boolean isClear(int length, int depth, int lengthSize, int depthSize) {

        for (int i = 0; i < claims.size(); i += FurnishingSetting.FILLING_CLAIM_STRIDE)
            if (length < claims.getInt(i + FurnishingSetting.FILLING_CLAIM_END_LENGTH)
                    && depth < claims.getInt(i + FurnishingSetting.FILLING_CLAIM_END_DEPTH)
                    && length + lengthSize > claims.getInt(i)
                    && depth + depthSize > claims.getInt(i + 1))
                return false;

        return true;
    }

    public int getLastLength() {
        return claims.getInt(claims.size() - FurnishingSetting.FILLING_CLAIM_STRIDE);
    }

    public int getLastDepth() {
        return claims.getInt(claims.size() - FurnishingSetting.FILLING_CLAIM_STRIDE + 1);
    }

    // Accessible \\

    public int getCount() {
        return items.size();
    }

    public ItemDefinitionHandle getItem(int index) {
        return items.get(index);
    }

    public int getCorner(int index, int axis) {
        return corners.getInt(index * EngineSetting.AXIS_COUNT + axis);
    }

    public int getOrientation(int index) {
        return orientations.getInt(index);
    }

    public double getRenewDay(int index) {
        return renewDays.getDouble(index);
    }

    public int[] getOrigin() {
        return origin;
    }
}

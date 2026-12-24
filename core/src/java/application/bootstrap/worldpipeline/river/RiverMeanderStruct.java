package application.bootstrap.worldpipeline.river;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class RiverMeanderStruct extends StructPackage {

    /*
     * A river line being wound into meanders, one entry a node along it:
     * where it stands, the point of the traced line it grew from and the way
     * that line ran there, how far the valley floor lets it swing to the left
     * and to the right of that point, and how flat its ground lies. Nodes are
     * added, copied and split together, so every field keeps one entry a
     * node.
     */

    // Nodes
    private final DoubleArrayList x;
    private final DoubleArrayList z;

    // Base
    private final DoubleArrayList baseX;
    private final DoubleArrayList baseZ;
    private final DoubleArrayList baseTangentX;
    private final DoubleArrayList baseTangentZ;

    // Valley
    private final FloatArrayList roomLeft;
    private final FloatArrayList roomRight;
    private final FloatArrayList flatness;

    // Constructor \\

    public RiverMeanderStruct() {

        // Nodes
        this.x = new DoubleArrayList();
        this.z = new DoubleArrayList();

        // Base
        this.baseX = new DoubleArrayList();
        this.baseZ = new DoubleArrayList();
        this.baseTangentX = new DoubleArrayList();
        this.baseTangentZ = new DoubleArrayList();

        // Valley
        this.roomLeft = new FloatArrayList();
        this.roomRight = new FloatArrayList();
        this.flatness = new FloatArrayList();
    }

    // Management \\

    public void clear() {

        x.clear();
        z.clear();
        baseX.clear();
        baseZ.clear();
        baseTangentX.clear();
        baseTangentZ.clear();
        roomLeft.clear();
        roomRight.clear();
        flatness.clear();
    }

    public void add(
            double nodeX,
            double nodeZ,
            double tangentX,
            double tangentZ,
            float left,
            float right,
            float flat) {

        x.add(nodeX);
        z.add(nodeZ);
        baseX.add(nodeX);
        baseZ.add(nodeZ);
        baseTangentX.add(tangentX);
        baseTangentZ.add(tangentZ);
        roomLeft.add(left);
        roomRight.add(right);
        flatness.add(flat);
    }

    public void addFrom(RiverMeanderStruct source, int index, double nodeX, double nodeZ) {

        x.add(nodeX);
        z.add(nodeZ);
        baseX.add(source.baseX.getDouble(index));
        baseZ.add(source.baseZ.getDouble(index));
        baseTangentX.add(source.baseTangentX.getDouble(index));
        baseTangentZ.add(source.baseTangentZ.getDouble(index));
        roomLeft.add(source.roomLeft.getFloat(index));
        roomRight.add(source.roomRight.getFloat(index));
        flatness.add(source.flatness.getFloat(index));
    }

    public void addBetween(RiverMeanderStruct source, int index) {

        int next = index + 1;

        x.add((source.x.getDouble(index) + source.x.getDouble(next)) * EngineSetting.HALF_DOUBLE);
        z.add((source.z.getDouble(index) + source.z.getDouble(next)) * EngineSetting.HALF_DOUBLE);
        baseX.add((source.baseX.getDouble(index) + source.baseX.getDouble(next)) * EngineSetting.HALF_DOUBLE);
        baseZ.add((source.baseZ.getDouble(index) + source.baseZ.getDouble(next)) * EngineSetting.HALF_DOUBLE);
        baseTangentX.add(source.baseTangentX.getDouble(index));
        baseTangentZ.add(source.baseTangentZ.getDouble(index));
        roomLeft.add(Math.min(source.roomLeft.getFloat(index), source.roomLeft.getFloat(next)));
        roomRight.add(Math.min(source.roomRight.getFloat(index), source.roomRight.getFloat(next)));
        flatness.add(Math.min(source.flatness.getFloat(index), source.flatness.getFloat(next)));
    }

    public void move(int index, double nodeX, double nodeZ) {

        x.set(index, nodeX);
        z.set(index, nodeZ);
    }

    // Accessible \\

    public int size() {
        return x.size();
    }

    public double getX(int index) {
        return x.getDouble(index);
    }

    public double getZ(int index) {
        return z.getDouble(index);
    }

    public double getBaseX(int index) {
        return baseX.getDouble(index);
    }

    public double getBaseZ(int index) {
        return baseZ.getDouble(index);
    }

    public double getBaseTangentX(int index) {
        return baseTangentX.getDouble(index);
    }

    public double getBaseTangentZ(int index) {
        return baseTangentZ.getDouble(index);
    }

    public float getRoomLeft(int index) {
        return roomLeft.getFloat(index);
    }

    public float getRoomRight(int index) {
        return roomRight.getFloat(index);
    }

    public float getFlatness(int index) {
        return flatness.getFloat(index);
    }
}

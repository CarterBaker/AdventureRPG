package editor.bootstrap.charactereditorpipeline.charactermesh;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class CharacterStrandStruct extends StructPackage {

    /*
     * One strand of a groom, a guide curve as Blender's hair curves and
     * Maya's XGen guides are: its points from the root on the surface to the
     * tip, three floats each, the surface's normal at the root its card lies
     * flat against, the bone the root grows from, the texture its card is
     * painted with, its card's width at the root in blocks and the share of
     * that width the tip narrows to. Whether it is selected rides with it.
     */

    // Curve
    private final FloatArrayList points;
    private final Vector3 normal;

    // Card
    private String boneName;
    private String textureName;
    private float width;
    private float taper;

    // Selection
    private boolean selected;

    // Constructor \\

    public CharacterStrandStruct(Vector3 normal, String boneName, String textureName, float width, float taper) {

        // Curve
        this.points = new FloatArrayList();
        this.normal = new Vector3(normal);

        // Card
        this.boneName = boneName;
        this.textureName = textureName;
        this.width = width;
        this.taper = taper;
    }

    public CharacterStrandStruct(CharacterStrandStruct sourceCharacterStrandStruct) {

        this(
                sourceCharacterStrandStruct.normal, sourceCharacterStrandStruct.boneName,
                sourceCharacterStrandStruct.textureName, sourceCharacterStrandStruct.width,
                sourceCharacterStrandStruct.taper);
        points.addAll(sourceCharacterStrandStruct.points);
        this.selected = sourceCharacterStrandStruct.selected;
    }

    // Points \\

    public void addPoint(float x, float y, float z) {

        points.add(x);
        points.add(y);
        points.add(z);
    }

    public void setPoint(int pointIndex, float x, float y, float z) {

        int base = pointIndex * EngineSetting.AXIS_COUNT;

        points.set(base, x);
        points.set(base + EngineSetting.AXIS_Y, y);
        points.set(base + EngineSetting.AXIS_Z, z);
    }

    public void keepPoints(int count) {
        points.size(count * EngineSetting.AXIS_COUNT);
    }

    public int getPointCount() {
        return points.size() / EngineSetting.AXIS_COUNT;
    }

    public float getX(int pointIndex) {
        return points.getFloat(pointIndex * EngineSetting.AXIS_COUNT);
    }

    public float getY(int pointIndex) {
        return points.getFloat(pointIndex * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Y);
    }

    public float getZ(int pointIndex) {
        return points.getFloat(pointIndex * EngineSetting.AXIS_COUNT + EngineSetting.AXIS_Z);
    }

    public void getPoint(int pointIndex, Vector3 out) {
        out.set(getX(pointIndex), getY(pointIndex), getZ(pointIndex));
    }

    public float getSegmentLength(int pointIndex) {

        float dx = getX(pointIndex + 1) - getX(pointIndex);
        float dy = getY(pointIndex + 1) - getY(pointIndex);
        float dz = getZ(pointIndex + 1) - getZ(pointIndex);

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public float getLength() {

        float length = 0f;

        for (int i = 0; i + 1 < getPointCount(); i++)
            length += getSegmentLength(i);

        return length;
    }

    public FloatArrayList getPoints() {
        return points;
    }

    // Accessible \\

    public Vector3 getNormal() {
        return normal;
    }

    public String getBoneName() {
        return boneName;
    }

    public String getTextureName() {
        return textureName;
    }

    public void setTextureName(String textureName) {
        this.textureName = textureName;
    }

    public float getWidth() {
        return width;
    }

    public void setWidth(float width) {
        this.width = width;
    }

    public float getTaper() {
        return taper;
    }

    public void setTaper(float taper) {
        this.taper = taper;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}

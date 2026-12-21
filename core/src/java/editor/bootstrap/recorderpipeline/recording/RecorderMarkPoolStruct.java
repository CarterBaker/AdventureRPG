package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.menupipeline.element.ElementInstance;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderMarkPoolStruct extends StructPackage {

    /*
     * The marks of one kind the Keys graph or the Keys rows draw — the
     * stretches of the graph's line, its keys, the handles of the key
     * selected, the sides of a box drawn to select by — made once from their
     * template into the graph's layer for them and kept, so drawing the graph
     * again only places them. Each remembers where it was last placed, so one
     * that has not moved is left as it stands, and those a drawing no longer
     * needs are set aside.
     */

    // Pool
    private final String template;
    private final ElementInstance elementInstance;
    private final ObjectArrayList<ElementInstance> marks;
    private int used;
    private int shown;

    // Placement
    private final FloatArrayList placedX;
    private final FloatArrayList placedY;
    private final FloatArrayList placedLength;
    private final FloatArrayList placedDegrees;

    // Constructor \\

    public RecorderMarkPoolStruct(String template, ElementInstance elementInstance) {

        // Pool
        this.template = template;
        this.elementInstance = elementInstance;
        this.marks = new ObjectArrayList<>();

        // Placement
        this.placedX = new FloatArrayList();
        this.placedY = new FloatArrayList();
        this.placedLength = new FloatArrayList();
        this.placedDegrees = new FloatArrayList();
    }

    // Management \\

    public void begin() {
        this.used = 0;
    }

    public void add(ElementInstance elementInstance) {

        marks.add(elementInstance);
        placedX.add(Float.NaN);
        placedY.add(Float.NaN);
        placedLength.add(Float.NaN);
        placedDegrees.add(Float.NaN);
    }

    public int next() {
        return used++;
    }

    public boolean isPlaced(int index, float x, float y, float length, float degrees) {

        if (placedX.getFloat(index) == x && placedY.getFloat(index) == y
                && placedLength.getFloat(index) == length && placedDegrees.getFloat(index) == degrees)
            return true;

        placedX.set(index, x);
        placedY.set(index, y);
        placedLength.set(index, length);
        placedDegrees.set(index, degrees);

        return false;
    }

    public void forget(int index) {
        placedX.set(index, Float.NaN);
    }

    // Accessible \\

    public String getTemplate() {
        return template;
    }

    public ElementInstance getContainer() {
        return elementInstance;
    }

    public boolean isExhausted() {
        return used == marks.size();
    }

    public ElementInstance get(int index) {
        return marks.get(index);
    }

    public int getUsed() {
        return used;
    }

    public int getShown() {
        return shown;
    }

    public void setShown(int shown) {
        this.shown = shown;
    }
}

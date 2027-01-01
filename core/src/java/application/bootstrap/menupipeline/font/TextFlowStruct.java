package application.bootstrap.menupipeline.font;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class TextFlowStruct extends StructPackage {

    /*
     * A long text set in lines over pages of one size, as TypesetUtility breaks it: for every line the characters it
     * holds, where it starts, how much wider its spaces are, how large it is and whether it starts in italics. All
     * sizes are in the pixels the font was rasterized at, so a page looks the same at any size it is drawn. One is set
     * again for the next text, keeping its storage, and its revision tells a label that it was.
     */

    // Text
    private String text;
    private int revision;

    // Page
    private float pageWidth;
    private float lineHeight;
    private int linesPerPage;

    // Lines
    private final IntArrayList starts;
    private final IntArrayList ends;
    private final FloatArrayList lefts;
    private final FloatArrayList spaceWidenings;
    private final FloatArrayList scales;
    private final BooleanArrayList italics;

    // Constructor \\

    public TextFlowStruct() {

        // Text
        this.text = "";

        // Lines
        this.starts = new IntArrayList();
        this.ends = new IntArrayList();
        this.lefts = new FloatArrayList();
        this.spaceWidenings = new FloatArrayList();
        this.scales = new FloatArrayList();
        this.italics = new BooleanArrayList();
    }

    // Management \\

    public void begin(String text, float pageWidth, float lineHeight, int linesPerPage) {

        // Text
        this.text = text;
        this.revision++;

        // Page
        this.pageWidth = pageWidth;
        this.lineHeight = lineHeight;
        this.linesPerPage = linesPerPage;

        // Lines
        starts.clear();
        ends.clear();
        lefts.clear();
        spaceWidenings.clear();
        scales.clear();
        italics.clear();
    }

    public void release() {
        this.text = "";
    }

    public void addLine(int start, int end, float left, float spaceWidening, float scale, boolean italic) {

        starts.add(start);
        ends.add(end);
        lefts.add(left);
        spaceWidenings.add(spaceWidening);
        scales.add(scale);
        italics.add(italic);
    }

    // Accessible \\

    public String getText() {
        return text;
    }

    public int getRevision() {
        return revision;
    }

    public float getPageWidth() {
        return pageWidth;
    }

    public float getLineHeight() {
        return lineHeight;
    }

    public int getLinesPerPage() {
        return linesPerPage;
    }

    public int getLineCount() {
        return starts.size();
    }

    public int getPageCount() {
        return (starts.size() + linesPerPage - 1) / linesPerPage;
    }

    public int getStart(int line) {
        return starts.getInt(line);
    }

    public int getEnd(int line) {
        return ends.getInt(line);
    }

    public float getLeft(int line) {
        return lefts.getFloat(line);
    }

    public float getSpaceWidening(int line) {
        return spaceWidenings.getFloat(line);
    }

    public float getScale(int line) {
        return scales.getFloat(line);
    }

    public boolean isItalic(int line) {
        return italics.getBoolean(line);
    }

    public int findPage(int character) {

        int low = 0;
        int high = starts.size() - 1;

        while (low < high) {

            int middle = (low + high + 1) >>> 1;

            if (starts.getInt(middle) <= character)
                low = middle;
            else
                high = middle - 1;
        }

        return low / linesPerPage;
    }
}

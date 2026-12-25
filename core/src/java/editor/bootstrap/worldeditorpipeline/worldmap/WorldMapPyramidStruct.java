package editor.bootstrap.worldeditorpipeline.worldmap;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.WorldMapPageUtility;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class WorldMapPyramidStruct extends StructPackage {

    /*
     * How a globe's faces are cut into pages at every level, and where each
     * page stands: pages are numbered level by level, the finest first, face
     * by face and row by row, and lie in the page table the same way, each
     * level's faces side by side in rows below the level before. Each page
     * keeps the atlas slot it lies in, the last frame it was wanted, and
     * whether the map was painted since it was cut.
     */

    // Layout
    private final int faceTexels;
    private final int topLevel;
    private final int[] level2PagesPerSide;
    private final int[] level2FirstPage;
    private final int[] level2TableRow;
    private final int tableHeight;

    // Pages
    private final int[] page2Slot;
    private final int[] page2WantedFrame;
    private final boolean[] page2Stale;

    // Constructor \\

    public WorldMapPyramidStruct(int faceTexels) {

        // Layout
        this.faceTexels = faceTexels;
        this.topLevel = WorldMapPageUtility.getTopLevel(faceTexels);
        this.level2PagesPerSide = new int[topLevel + 1];
        this.level2FirstPage = new int[topLevel + 1];
        this.level2TableRow = new int[topLevel + 1];

        int pageCount = 0;
        int tableRows = 0;

        for (int level = 0; level <= topLevel; level++) {

            int pagesPerSide = WorldMapPageUtility.getPagesPerSide(faceTexels, level);

            level2PagesPerSide[level] = pagesPerSide;
            level2FirstPage[level] = pageCount;
            level2TableRow[level] = tableRows;
            pageCount += WorldSetting.GLOBE_FACE_COUNT * pagesPerSide * pagesPerSide;
            tableRows += pagesPerSide;
        }

        this.tableHeight = tableRows;

        // Pages
        this.page2Slot = new int[pageCount];
        this.page2WantedFrame = new int[pageCount];
        this.page2Stale = new boolean[pageCount];

        for (int page = 0; page < pageCount; page++) {
            page2Slot[page] = EngineSetting.INDEX_NOT_FOUND;
            page2WantedFrame[page] = EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Layout \\

    public int toPage(int level, int face, int pageX, int pageY) {

        int pagesPerSide = level2PagesPerSide[level];

        return level2FirstPage[level] + (face * pagesPerSide + pageY) * pagesPerSide + pageX;
    }

    public int toLevel(int page) {

        int level = topLevel;

        while (page < level2FirstPage[level])
            level--;

        return level;
    }

    public int toFace(int page, int level) {
        return (page - level2FirstPage[level]) / (level2PagesPerSide[level] * level2PagesPerSide[level]);
    }

    public int toPageX(int page, int level) {
        return (page - level2FirstPage[level]) % level2PagesPerSide[level];
    }

    public int toPageY(int page, int level) {
        return (page - level2FirstPage[level]) / level2PagesPerSide[level] % level2PagesPerSide[level];
    }

    // Accessible \\

    public int getFaceTexels() {
        return faceTexels;
    }

    public int getTopLevel() {
        return topLevel;
    }

    public int getPagesPerSide(int level) {
        return level2PagesPerSide[level];
    }

    public int getTableRow(int level) {
        return level2TableRow[level];
    }

    public int getTableWidth() {
        return WorldSetting.GLOBE_FACE_COUNT * level2PagesPerSide[0];
    }

    public int getTableHeight() {
        return tableHeight;
    }

    public int getSlot(int page) {
        return page2Slot[page];
    }

    public void setSlot(int page, int slot) {
        this.page2Slot[page] = slot;
    }

    public int getWantedFrame(int page) {
        return page2WantedFrame[page];
    }

    public void setWantedFrame(int page, int frame) {
        this.page2WantedFrame[page] = frame;
    }

    public boolean isStale(int page) {
        return page2Stale[page];
    }

    public void setStale(int page, boolean stale) {
        this.page2Stale[page] = stale;
    }
}

package editor.bootstrap.tabpipeline.docknode;

import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DockNodeStruct extends StructPackage {

    /*
     * One node of a dock BSP tree. A leaf holds a stack of tabs in strip order
     * and the one of them shown; a split holds two children and the divider
     * ratio, clamped by DockLayoutSystem so neither side collapses. Bounds are
     * recomputed top-down every frame.
     */

    // Bounds
    private float x;
    private float y;
    private float w;
    private float h;

    // Split
    private boolean isSplit;
    private boolean splitHorizontal;
    private DockNodeStruct firstDockNodeStruct;
    private DockNodeStruct secondDockNodeStruct;
    private float ratio;

    // Leaf
    private final ObjectArrayList<TabHandle> tabs;
    private TabHandle activeTabHandle;

    // Constructor \\

    public DockNodeStruct() {

        // Split
        this.ratio = TabSetting.RATIO_DEFAULT;

        // Leaf
        this.tabs = new ObjectArrayList<>();
    }

    // Bounds \\

    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
    }

    public float getW() {
        return w;
    }

    public void setW(float w) {
        this.w = w;
    }

    public float getH() {
        return h;
    }

    public void setH(float h) {
        this.h = h;
    }

    // Split \\

    public boolean isSplit() {
        return isSplit;
    }

    public void setSplit(boolean isSplit) {
        this.isSplit = isSplit;
    }

    public boolean isSplitHorizontal() {
        return splitHorizontal;
    }

    public void setSplitHorizontal(boolean splitHorizontal) {
        this.splitHorizontal = splitHorizontal;
    }

    public DockNodeStruct getFirst() {
        return firstDockNodeStruct;
    }

    public void setFirst(DockNodeStruct firstDockNodeStruct) {
        this.firstDockNodeStruct = firstDockNodeStruct;
    }

    public DockNodeStruct getSecond() {
        return secondDockNodeStruct;
    }

    public void setSecond(DockNodeStruct secondDockNodeStruct) {
        this.secondDockNodeStruct = secondDockNodeStruct;
    }

    public float getRatio() {
        return ratio;
    }

    public void setRatio(float ratio) {
        this.ratio = ratio;
    }

    // Leaf \\

    public ObjectArrayList<TabHandle> getTabs() {
        return tabs;
    }

    public TabHandle getActiveTab() {
        return activeTabHandle;
    }

    public void setActiveTab(TabHandle activeTabHandle) {
        this.activeTabHandle = activeTabHandle;
    }
}
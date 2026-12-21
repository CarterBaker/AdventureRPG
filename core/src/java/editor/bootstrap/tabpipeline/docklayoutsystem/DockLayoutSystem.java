package editor.bootstrap.tabpipeline.docklayoutsystem;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.util.DropZone;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DockLayoutSystem extends SystemPackage {

    /*
     * Keeps one BSP dock tree per OS window, each leaf a stack of tabs with
     * one of them shown. Adds, splits, stacks and removes leaves and tabs,
     * propagates dock bounds into leaf rects each frame, and resolves dividers
     * and leaves for window-local coordinates. Split ratios are finite and
     * clamped, collapse() is the one rule for a split that lost a child, and
     * a stack losing its shown tab shows the neighbour that took its place.
     */

    // Roots
    private Object2ObjectOpenHashMap<WindowInstance, DockNodeStruct> roots;

    // Internal \\

    @Override
    protected void create() {
        this.roots = new Object2ObjectOpenHashMap<>();
    }

    // Management \\

    public void addTab(WindowInstance osWindowInstance, TabHandle tabHandle) {

        DockNodeStruct rootDockNodeStruct = roots.get(osWindowInstance);

        if (rootDockNodeStruct == null) {
            roots.put(osWindowInstance, createLeaf(tabHandle));
            return;
        }

        DockNodeStruct largestDockNodeStruct = findLargestLeaf(rootDockNodeStruct);

        splitNode(largestDockNodeStruct, tabHandle, resolveSplitDirection(largestDockNodeStruct));
    }

    public void addTabToLeaf(DockNodeStruct leafDockNodeStruct, TabHandle tabHandle, DropZone zone) {

        if (leafDockNodeStruct == null || tabHandle == null || zone == null)
            return;

        if (zone == DropZone.CENTER) {
            stackTab(leafDockNodeStruct, tabHandle);
            return;
        }

        splitNode(leafDockNodeStruct, tabHandle, zone);
    }

    public void stackTab(DockNodeStruct leafDockNodeStruct, TabHandle tabHandle) {

        leafDockNodeStruct.getTabs().add(tabHandle);
        leafDockNodeStruct.setActiveTab(tabHandle);
    }

    public void activateTab(DockNodeStruct leafDockNodeStruct, TabHandle tabHandle) {

        if (!leafDockNodeStruct.getTabs().contains(tabHandle))
            throwException("Cannot show tab '" + tabHandle.getTabTitle() + "' in a stack that does not hold it.");

        leafDockNodeStruct.setActiveTab(tabHandle);
    }

    public void removeTab(WindowInstance osWindowInstance, TabHandle tabHandle) {

        DockNodeStruct rootDockNodeStruct = roots.get(osWindowInstance);

        if (rootDockNodeStruct == null)
            return;

        rootDockNodeStruct = pruneTab(rootDockNodeStruct, tabHandle);
        roots.put(osWindowInstance, rootDockNodeStruct);
    }

    // Windows \\

    public void initWindow(WindowInstance osWindowInstance) {
        roots.put(osWindowInstance, null);
    }

    public void removeWindow(WindowInstance osWindowInstance) {
        roots.remove(osWindowInstance);
    }

    // Rects \\

    public void computeRects(WindowInstance osWindowInstance, float x, float y, float w, float h) {

        DockNodeStruct rootDockNodeStruct = roots.get(osWindowInstance);

        if (rootDockNodeStruct == null)
            return;

        propagateRect(rootDockNodeStruct, x, y, w, h);
    }

    public DockNodeStruct findLeaf(WindowInstance osWindowInstance, TabHandle tabHandle) {
        return findLeaf(roots.get(osWindowInstance), tabHandle);
    }

    // Divider \\

    public DockNodeStruct findDividerAt(WindowInstance osWindowInstance, float x, float y) {
        return findDividerAt(roots.get(osWindowInstance), x, y);
    }

    private DockNodeStruct findDividerAt(DockNodeStruct dockNodeStruct, float sx, float sy) {

        if (dockNodeStruct == null || !dockNodeStruct.isSplit())
            return null;

        DockNodeStruct hitDockNodeStruct = findDividerAt(dockNodeStruct.getFirst(), sx, sy);

        if (hitDockNodeStruct != null)
            return hitDockNodeStruct;

        hitDockNodeStruct = findDividerAt(dockNodeStruct.getSecond(), sx, sy);

        if (hitDockNodeStruct != null)
            return hitDockNodeStruct;

        if (dockNodeStruct.isSplitHorizontal()) {
            float dividerY = dockNodeStruct.getFirst().getY() + dockNodeStruct.getFirst().getH();

            if (sx >= dockNodeStruct.getX() && sx <= dockNodeStruct.getX() + dockNodeStruct.getW()
                    && sy >= dividerY - TabSetting.DIVIDER_HIT_TOLERANCE
                    && sy <= dividerY + TabSetting.DIVIDER_HIT_TOLERANCE)
                return dockNodeStruct;
        } else {
            float dividerX = dockNodeStruct.getFirst().getX() + dockNodeStruct.getFirst().getW();

            if (sy >= dockNodeStruct.getY() && sy <= dockNodeStruct.getY() + dockNodeStruct.getH()
                    && sx >= dividerX - TabSetting.DIVIDER_HIT_TOLERANCE
                    && sx <= dividerX + TabSetting.DIVIDER_HIT_TOLERANCE)
                return dockNodeStruct;
        }

        return null;
    }

    public void setSplitRatio(DockNodeStruct dockNodeStruct, float ratio) {

        float finiteRatio = Float.isFinite(ratio) ? ratio : TabSetting.RATIO_DEFAULT;

        dockNodeStruct.setRatio(Math.max(TabSetting.RATIO_MIN, Math.min(TabSetting.RATIO_MAX, finiteRatio)));
    }

    // Hit Testing \\

    public DockNodeStruct findLeafAt(WindowInstance osWindowInstance, float localX, float localY) {
        return findLeafAt(roots.get(osWindowInstance), localX, localY);
    }

    private DockNodeStruct findLeafAt(DockNodeStruct dockNodeStruct, float sx, float sy) {

        if (dockNodeStruct == null)
            return null;

        if (!containsPoint(dockNodeStruct, sx, sy))
            return null;

        if (!dockNodeStruct.isSplit())
            return dockNodeStruct;

        DockNodeStruct hitDockNodeStruct = findLeafAt(dockNodeStruct.getFirst(), sx, sy);

        if (hitDockNodeStruct != null)
            return hitDockNodeStruct;

        return findLeafAt(dockNodeStruct.getSecond(), sx, sy);
    }

    private boolean containsPoint(DockNodeStruct dockNodeStruct, float sx, float sy) {
        return sx >= dockNodeStruct.getX()
                && sx < dockNodeStruct.getX() + dockNodeStruct.getW()
                && sy >= dockNodeStruct.getY()
                && sy < dockNodeStruct.getY() + dockNodeStruct.getH();
    }

    // Tree Traversal \\

    private DockNodeStruct findLargestLeaf(DockNodeStruct dockNodeStruct) {

        if (!dockNodeStruct.isSplit())
            return dockNodeStruct;

        DockNodeStruct largestFirstDockNodeStruct = findLargestLeaf(dockNodeStruct.getFirst());
        DockNodeStruct largestSecondDockNodeStruct = findLargestLeaf(dockNodeStruct.getSecond());

        return largestFirstDockNodeStruct.getW()
                * largestFirstDockNodeStruct.getH() >= largestSecondDockNodeStruct.getW()
                * largestSecondDockNodeStruct.getH()
                ? largestFirstDockNodeStruct
                : largestSecondDockNodeStruct;
    }

    private DockNodeStruct findLeaf(DockNodeStruct dockNodeStruct, TabHandle tabHandle) {

        if (dockNodeStruct == null)
            return null;

        if (!dockNodeStruct.isSplit())
            return dockNodeStruct.getTabs().contains(tabHandle) ? dockNodeStruct : null;

        DockNodeStruct resultDockNodeStruct = findLeaf(dockNodeStruct.getFirst(), tabHandle);

        return resultDockNodeStruct != null ? resultDockNodeStruct : findLeaf(dockNodeStruct.getSecond(), tabHandle);
    }

    private void propagateRect(DockNodeStruct dockNodeStruct, float x, float y, float w, float h) {

        dockNodeStruct.setX(x);
        dockNodeStruct.setY(y);
        dockNodeStruct.setW(w);
        dockNodeStruct.setH(h);

        if (!dockNodeStruct.isSplit())
            return;

        boolean horizontal = dockNodeStruct.isSplitHorizontal();
        float split = resolveSplit(dockNodeStruct, horizontal ? h : w, horizontal);

        if (horizontal) {
            propagateRect(dockNodeStruct.getFirst(), x, y, w, split);
            propagateRect(dockNodeStruct.getSecond(), x, y + split, w, h - split);
        } else {
            propagateRect(dockNodeStruct.getFirst(), x, y, split, h);
            propagateRect(dockNodeStruct.getSecond(), x + split, y, w - split, h);
        }
    }

    private float resolveSplit(DockNodeStruct dockNodeStruct, float length, boolean horizontal) {

        float firstMin = resolveMinExtent(dockNodeStruct.getFirst(), horizontal);
        float secondMin = resolveMinExtent(dockNodeStruct.getSecond(), horizontal);

        if (length < firstMin + secondMin)
            return length * firstMin / (firstMin + secondMin);

        return Math.clamp(length * dockNodeStruct.getRatio(), firstMin, length - secondMin);
    }

    private float resolveMinExtent(DockNodeStruct dockNodeStruct, boolean horizontal) {

        if (!dockNodeStruct.isSplit())
            return TabSetting.DOCK_PANEL_MIN_SIZE;

        float first = resolveMinExtent(dockNodeStruct.getFirst(), horizontal);
        float second = resolveMinExtent(dockNodeStruct.getSecond(), horizontal);

        return dockNodeStruct.isSplitHorizontal() == horizontal ? first + second : Math.max(first, second);
    }

    // Split And Merge \\

    private DropZone resolveSplitDirection(DockNodeStruct leafDockNodeStruct) {
        return leafDockNodeStruct.getH() > leafDockNodeStruct.getW() ? DropZone.BOTTOM : DropZone.RIGHT;
    }

    private void splitNode(DockNodeStruct leafDockNodeStruct, TabHandle incomingTabHandle, DropZone zone) {

        boolean splitHorizontal = zone == DropZone.TOP || zone == DropZone.BOTTOM;
        boolean incomingIsSecond = zone == DropZone.RIGHT || zone == DropZone.BOTTOM;

        DockNodeStruct preservedDockNodeStruct = new DockNodeStruct();
        DockNodeStruct createdDockNodeStruct = createLeaf(incomingTabHandle);

        moveTabs(leafDockNodeStruct, preservedDockNodeStruct);
        leafDockNodeStruct.setSplit(true);
        leafDockNodeStruct.setSplitHorizontal(splitHorizontal);
        leafDockNodeStruct.setRatio(TabSetting.RATIO_DEFAULT);

        if (incomingIsSecond) {
            leafDockNodeStruct.setFirst(preservedDockNodeStruct);
            leafDockNodeStruct.setSecond(createdDockNodeStruct);
        } else {
            leafDockNodeStruct.setFirst(createdDockNodeStruct);
            leafDockNodeStruct.setSecond(preservedDockNodeStruct);
        }
    }

    private DockNodeStruct pruneTab(DockNodeStruct dockNodeStruct, TabHandle tabHandle) {

        if (dockNodeStruct == null)
            return null;

        if (!dockNodeStruct.isSplit()) {
            unstackTab(dockNodeStruct, tabHandle);
            return dockNodeStruct.getTabs().isEmpty() ? null : dockNodeStruct;
        }

        dockNodeStruct.setFirst(pruneTab(dockNodeStruct.getFirst(), tabHandle));
        dockNodeStruct.setSecond(pruneTab(dockNodeStruct.getSecond(), tabHandle));

        return collapse(dockNodeStruct);
    }

    private void moveTabs(DockNodeStruct sourceDockNodeStruct, DockNodeStruct targetDockNodeStruct) {

        targetDockNodeStruct.getTabs().addAll(sourceDockNodeStruct.getTabs());
        targetDockNodeStruct.setActiveTab(sourceDockNodeStruct.getActiveTab());
        sourceDockNodeStruct.getTabs().clear();
        sourceDockNodeStruct.setActiveTab(null);
    }

    private void unstackTab(DockNodeStruct leafDockNodeStruct, TabHandle tabHandle) {

        ObjectArrayList<TabHandle> tabs = leafDockNodeStruct.getTabs();
        int index = tabs.indexOf(tabHandle);

        if (index < 0)
            return;

        tabs.remove(index);

        if (leafDockNodeStruct.getActiveTab() == tabHandle)
            leafDockNodeStruct.setActiveTab(tabs.isEmpty() ? null : tabs.get(Math.min(index, tabs.size() - 1)));
    }

    private DockNodeStruct collapse(DockNodeStruct dockNodeStruct) {

        if (dockNodeStruct.getFirst() == null)
            return dockNodeStruct.getSecond();

        if (dockNodeStruct.getSecond() == null)
            return dockNodeStruct.getFirst();

        return dockNodeStruct;
    }

    // Layouts \\

    public Object2ObjectOpenHashMap<WindowInstance, DockNodeStruct> getRoots() {
        return roots;
    }

    public DockNodeStruct createLeaf(TabHandle tabHandle) {

        DockNodeStruct leafDockNodeStruct = new DockNodeStruct();

        stackTab(leafDockNodeStruct, tabHandle);

        return leafDockNodeStruct;
    }

    public DockNodeStruct createSplit(
            DockNodeStruct firstDockNodeStruct,
            DockNodeStruct secondDockNodeStruct,
            boolean splitHorizontal,
            float ratio) {

        DockNodeStruct dockNodeStruct = new DockNodeStruct();

        dockNodeStruct.setSplit(true);
        dockNodeStruct.setSplitHorizontal(splitHorizontal);
        dockNodeStruct.setFirst(firstDockNodeStruct);
        dockNodeStruct.setSecond(secondDockNodeStruct);
        setSplitRatio(dockNodeStruct, ratio);

        return collapse(dockNodeStruct);
    }

    public void restoreRoot(WindowInstance osWindowInstance, DockNodeStruct rootDockNodeStruct) {
        roots.put(osWindowInstance, rootDockNodeStruct);
    }
}
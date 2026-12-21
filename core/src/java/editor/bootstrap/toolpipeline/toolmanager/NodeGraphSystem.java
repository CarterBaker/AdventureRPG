package editor.bootstrap.toolpipeline.toolmanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.NodeGraphSource;
import editor.bootstrap.toolpipeline.tool.NodeGraphStruct;
import engine.input.Buttons;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NodeGraphSystem extends SystemPackage {

    /*
     * Draws the window's NodeGraphSource as a node editor draws its graph:
     * every node a card of its title and lines, laid out in columns from the
     * links (each node one column past the first node linking to it, the
     * nodes nothing links to first and trailing nodes last), and every link
     * a line from card to card ending in an arrowhead, a link and its twin
     * running back drawn side by side. A card clicked is handed back to the
     * source by its key; a drag over the graph's empty ground slides the
     * whole graph. Cards and links are made again only when the graph's
     * shape changes (its nodes, their line counts, its links); otherwise a
     * revision only rewrites their text and shade, so a slider dragged in the
     * Properties tab touches no element but the ones it changes.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private InputManager inputManager;
    private NodeGraphSource nodeGraphSource;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance nodeLayerElementInstance;
    private ElementInstance statusLabelElementInstance;

    // Graph
    private NodeGraphStruct nodeGraphStruct;
    private IntArrayList shape;
    private IntArrayList shownShape;

    // Elements
    private ObjectArrayList<ElementInstance> cards;
    private ObjectArrayList<ElementInstance> cardTitles;
    private ObjectArrayList<ElementInstance> cardLines;
    private ObjectArrayList<ElementInstance> links;
    private ObjectArrayList<ElementInstance> linkEnds;

    // Layout
    private IntArrayList columns;
    private IntArrayList columnOrder;
    private FloatArrayList columnDepth;
    private FloatArrayList centerX;
    private FloatArrayList centerY;
    private FloatArrayList heights;
    private FloatArrayList linkOffsets;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct framingColorMenuColorStruct;
    private MenuColorStruct pickedColorMenuColorStruct;

    // View
    private float panX;
    private float panY;
    private boolean panning;
    private float lastMouseX;
    private float lastMouseY;

    // State
    private int shownRevision;
    private float placedHeight;

    // Internal \\

    @Override
    protected void create() {

        // Graph
        this.nodeGraphStruct = new NodeGraphStruct();
        this.shape = new IntArrayList();
        this.shownShape = new IntArrayList();

        // Elements
        this.cards = new ObjectArrayList<>();
        this.cardTitles = new ObjectArrayList<>();
        this.cardLines = new ObjectArrayList<>();
        this.links = new ObjectArrayList<>();
        this.linkEnds = new ObjectArrayList<>();

        // Layout
        this.columns = new IntArrayList();
        this.columnOrder = new IntArrayList();
        this.columnDepth = new FloatArrayList();
        this.centerX = new FloatArrayList();
        this.centerY = new FloatArrayList();
        this.heights = new FloatArrayList();
        this.linkOffsets = new FloatArrayList();

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.CONTROL, ToolSetting.NODE_GRAPH_NODE_ALPHA);
        this.framingColorMenuColorStruct = new MenuColorStruct(ThemeColor.HEADER, ToolSetting.NODE_GRAPH_NODE_ALPHA);
        this.pickedColorMenuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, ToolSetting.NODE_GRAPH_PICKED_ALPHA);

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.placedHeight = Float.NaN;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void awake() {

        if (!(context instanceof NodeGraphSource contextNodeGraphSource)) {
            throwException("NodeGraphSystem needs a context that is a NodeGraphSource: " + context);
            return;
        }

        this.nodeGraphSource = contextNodeGraphSource;

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ToolSetting.MENU_NODE_GRAPH, windowInstance);
        this.elementInstance = menuInstance.getEntryPoint(ToolSetting.ENTRY_NODE_GRAPH_LINKS);
        this.nodeLayerElementInstance = menuInstance.getEntryPoint(ToolSetting.ENTRY_NODE_GRAPH_NODES);
        this.statusLabelElementInstance = menuInstance.getEntryPoint(ToolSetting.ENTRY_NODE_GRAPH_STATUS);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = nodeGraphSource.getGraphRevision();

        if (revision != shownRevision) {
            this.shownRevision = revision;
            refreshGraph();
        }

        if (panning && !inputManager.getRawInput(context.getWindow()).isMouseDown(Buttons.LEFT))
            this.panning = false;

        if (nodeLayerElementInstance.getComputedH() != placedHeight)
            place();
    }

    // Graph \\

    private void refreshGraph() {

        nodeGraphStruct.clear();
        nodeGraphSource.buildGraph(nodeGraphStruct);
        resolveShape();

        if (!shape.equals(shownShape)) {
            rebuild();

            IntArrayList swap = shownShape;

            this.shownShape = shape;
            this.shape = swap;
        }

        writeCards();
        statusLabelElementInstance.setFontText(nodeGraphSource.getGraphStatus());
    }

    private void resolveShape() {

        shape.clear();
        shape.add(nodeGraphStruct.getNodeCount());

        for (int i = 0; i < nodeGraphStruct.getNodeCount(); i++) {
            shape.add(nodeGraphStruct.getLineCount(i));
            shape.add(nodeGraphStruct.isTrailing(i) ? 1 : 0);
        }

        shape.add(nodeGraphStruct.getLinkCount());

        for (int i = 0; i < nodeGraphStruct.getLinkCount(); i++) {
            shape.add(nodeGraphStruct.getLinkFrom(i));
            shape.add(nodeGraphStruct.getLinkTo(i));
        }
    }

    private void rebuild() {

        ejectAll(nodeLayerElementInstance);
        ejectAll(elementInstance);
        cards.clear();
        cardTitles.clear();
        cardLines.clear();
        links.clear();
        linkEnds.clear();

        for (int i = 0; i < nodeGraphStruct.getNodeCount(); i++) {

            ElementInstance elementInstance =
                    menuManager.inject(nodeLayerElementInstance, ToolSetting.TEMPLATE_NODE_GRAPH_CARD, null);
            ElementInstance lineListElementInstance =
                    elementInstance.findChildById(ToolSetting.ELEMENT_NODE_GRAPH_CARD_LINES);

            cards.add(elementInstance);
            cardTitles.add(elementInstance.findChildById(ToolSetting.ELEMENT_NODE_GRAPH_CARD_TITLE));

            for (int j = 0; j < nodeGraphStruct.getLineCount(i); j++)
                cardLines.add(menuManager.inject(lineListElementInstance, ToolSetting.TEMPLATE_NODE_GRAPH_LINE, null));
        }

        for (int i = 0; i < nodeGraphStruct.getLinkCount(); i++) {
            links.add(menuManager.inject(elementInstance, ToolSetting.TEMPLATE_NODE_GRAPH_LINK, null));
            linkEnds.add(menuManager.inject(elementInstance, ToolSetting.TEMPLATE_NODE_GRAPH_LINK_END, null));
        }

        layout();
        this.panX = 0f;
        this.panY = 0f;
        slide();
        this.placedHeight = Float.NaN;
    }

    private void ejectAll(ElementInstance elementInstance) {
        while (!elementInstance.getChildren().isEmpty())
            menuManager.eject(elementInstance, elementInstance.getChildren().get(0));
    }

    private void writeCards() {

        int line = 0;

        for (int i = 0; i < cards.size(); i++) {

            ElementInstance elementInstance = cards.get(i);

            elementInstance.setActionArgOverride(nodeGraphStruct.getKey(i));
            elementInstance.setColorOverride(nodeGraphStruct.isPicked(i)
                    ? pickedColorMenuColorStruct
                    : nodeGraphStruct.isFraming(i) ? framingColorMenuColorStruct : menuColorStruct);
            cardTitles.get(i).setFontText(nodeGraphStruct.getTitle(i));

            for (int j = 0; j < nodeGraphStruct.getLineCount(i); j++)
                cardLines.get(line++).setFontText(nodeGraphStruct.getLine(i, j));
        }
    }

    // Layout \\

    private void layout() {

        int nodeCount = nodeGraphStruct.getNodeCount();

        columns.clear();
        columnOrder.clear();

        for (int i = 0; i < nodeCount; i++)
            columns.add(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < nodeCount; i++)
            if (!nodeGraphStruct.isTrailing(i) && !hasIncomingLink(i))
                spread(i);

        for (int i = 0; i < nodeCount; i++)
            if (!nodeGraphStruct.isTrailing(i) && columns.getInt(i) == EngineSetting.INDEX_NOT_FOUND)
                spread(i);

        int lastColumn = 0;

        for (int i = 0; i < nodeCount; i++)
            lastColumn = Math.max(lastColumn, columns.getInt(i) + 1);

        for (int i = 0; i < nodeCount; i++)
            if (nodeGraphStruct.isTrailing(i))
                columns.set(i, lastColumn);

        stack(lastColumn + 1);
        resolveLinkOffsets();
    }

    private boolean hasIncomingLink(int node) {

        for (int i = 0; i < nodeGraphStruct.getLinkCount(); i++)
            if (nodeGraphStruct.getLinkTo(i) == node && nodeGraphStruct.getLinkFrom(i) != node
                    && !nodeGraphStruct.isTrailing(nodeGraphStruct.getLinkFrom(i)))
                return true;

        return false;
    }

    private void spread(int root) {

        columns.set(root, 0);

        int head = columnOrder.size();

        columnOrder.add(root);

        while (head < columnOrder.size()) {

            int node = columnOrder.getInt(head++);

            for (int i = 0; i < nodeGraphStruct.getLinkCount(); i++) {

                int next = nodeGraphStruct.getLinkTo(i);

                if (nodeGraphStruct.getLinkFrom(i) != node || nodeGraphStruct.isTrailing(next)
                        || columns.getInt(next) != EngineSetting.INDEX_NOT_FOUND)
                    continue;

                columns.set(next, columns.getInt(node) + 1);
                columnOrder.add(next);
            }
        }
    }

    private void stack(int columnCount) {

        columnDepth.clear();
        centerX.clear();
        centerY.clear();
        heights.clear();

        for (int i = 0; i < columnCount; i++)
            columnDepth.add(0f);

        for (int i = 0; i < nodeGraphStruct.getNodeCount(); i++) {

            int column = columns.getInt(i);
            float height = ToolSetting.NODE_GRAPH_CARD_HEADER + nodeGraphStruct.getLineCount(i)
                    * ToolSetting.NODE_GRAPH_CARD_LINE + ToolSetting.NODE_GRAPH_CARD_PADDING;
            float top = columnDepth.getFloat(column);

            centerX.add(column * (ToolSetting.NODE_GRAPH_CARD_WIDTH + ToolSetting.NODE_GRAPH_COLUMN_GAP)
                    + ToolSetting.NODE_GRAPH_CARD_WIDTH * EngineSetting.HALF);
            centerY.add(top + height * EngineSetting.HALF);
            heights.add(height);
            columnDepth.set(column, top + height + ToolSetting.NODE_GRAPH_ROW_GAP);

            cards.get(i).setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(ToolSetting.NODE_GRAPH_CARD_WIDTH),
                    DimensionValueStruct.ofAbsolute(height)));
        }
    }

    private void resolveLinkOffsets() {

        linkOffsets.clear();

        for (int i = 0; i < nodeGraphStruct.getLinkCount(); i++) {

            int from = nodeGraphStruct.getLinkFrom(i);
            int to = nodeGraphStruct.getLinkTo(i);

            float side = from < to ? 1f : -1f;

            linkOffsets.add(nodeGraphStruct.hasLink(to, from) ? side * ToolSetting.NODE_GRAPH_LINK_TWIN_OFFSET : 0f);
        }
    }

    // Place \\

    private void place() {

        this.placedHeight = nodeLayerElementInstance.getComputedH();

        for (int i = 0; i < cards.size(); i++)
            cards.get(i).setPositionOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(toLayerX(centerX.getFloat(i))),
                    DimensionValueStruct.ofAbsolute(toLayerY(centerY.getFloat(i)))));

        for (int i = 0; i < links.size(); i++)
            placeLink(i);
    }

    private void placeLink(int link) {

        int from = nodeGraphStruct.getLinkFrom(link);
        int to = nodeGraphStruct.getLinkTo(link);
        int columnStep = Integer.compare(columns.getInt(to), columns.getInt(from));
        float halfWidth = ToolSetting.NODE_GRAPH_CARD_WIDTH * EngineSetting.HALF;
        float fromX = centerX.getFloat(from);
        float fromY = centerY.getFloat(from);
        float toX = centerX.getFloat(to);
        float toY = centerY.getFloat(to);

        if (columnStep != 0) {
            fromX += columnStep * halfWidth;
            toX -= columnStep * halfWidth;
        } else {
            int rowStep = Float.compare(toY, fromY);

            fromY += rowStep * heights.getFloat(from) * EngineSetting.HALF;
            toY -= rowStep * heights.getFloat(to) * EngineSetting.HALF;
        }

        float startX = toLayerX(fromX);
        float startY = toLayerY(fromY);
        float endX = toLayerX(toX);
        float endY = toLayerY(toY);
        float length = (float) Math.hypot(endX - startX, endY - startY);

        if (length <= 0f)
            return;

        float offset = linkOffsets.getFloat(link);
        float normalX = -(endY - startY) / length * offset;
        float normalY = (endX - startX) / length * offset;
        ElementInstance elementInstance = links.get(link);
        ElementInstance endElementInstance = linkEnds.get(link);

        elementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(startX + normalX),
                DimensionValueStruct.ofAbsolute(startY + normalY)));
        elementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(length),
                DimensionValueStruct.ofAbsolute(ToolSetting.NODE_GRAPH_LINK_PIXELS)));
        elementInstance.setRotation((float) Math.toDegrees(Math.atan2(endY - startY, endX - startX)));

        endElementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(endX + normalX),
                DimensionValueStruct.ofAbsolute(endY + normalY)));
        endElementInstance.setRotation(ToolSetting.NODE_GRAPH_LINK_END_DEGREES);
    }

    private float toLayerX(float graphX) {
        return ToolSetting.NODE_GRAPH_MARGIN + graphX;
    }

    private float toLayerY(float graphY) {
        return placedHeight - ToolSetting.NODE_GRAPH_MARGIN - graphY;
    }

    // View \\

    public void dragView(WindowInstance windowInstance) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);

        if (panning) {
            this.panX += mouseX - lastMouseX;
            this.panY += mouseY - lastMouseY;
            slide();
        }

        this.panning = true;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private void slide() {

        DimensionVector2Struct dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(panX),
                DimensionValueStruct.ofAbsolute(panY));

        elementInstance.setPositionOverride(dimensionVector2Struct);
        nodeLayerElementInstance.setPositionOverride(dimensionVector2Struct);
    }

    // Pick \\

    public void pickNode(String nodeKey) {
        nodeGraphSource.pickGraphNode(nodeKey);
    }
}

package editor.runtime.nodegraph;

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
import editor.runtime.EditorSetting;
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
    private NodeGraphSource source;

    // Menus
    private MenuInstance graphMenu;
    private ElementInstance linkLayer;
    private ElementInstance nodeLayer;
    private ElementInstance statusLabel;

    // Graph
    private NodeGraphStruct graph;
    private IntArrayList shape;
    private IntArrayList shownShape;

    // Elements
    private ObjectArrayList<ElementInstance> cards;
    private ObjectArrayList<ElementInstance> cardTitles;
    private ObjectArrayList<ElementInstance> cardLines;
    private ObjectArrayList<ElementInstance> links;
    private ObjectArrayList<ElementInstance> linkEnds;

    // Layout — each node's column and its card's centre and height, measured from the graph's top left, x right and
    // y down; each link's offset off the line between its cards
    private IntArrayList columns;
    private IntArrayList columnOrder;
    private FloatArrayList columnDepth;
    private FloatArrayList centerX;
    private FloatArrayList centerY;
    private FloatArrayList heights;
    private FloatArrayList linkOffsets;

    // Colors
    private MenuColorStruct nodeColor;
    private MenuColorStruct framingColor;
    private MenuColorStruct pickedColor;

    // View — how far the graph is slid from where it was laid out, and the pointer a slide last stood at
    private float panX;
    private float panY;
    private boolean panning;
    private float lastMouseX;
    private float lastMouseY;

    // State
    private int shownRevision;
    private float placedHeight;

    // Base \\

    @Override
    protected void create() {

        // Graph
        this.graph = new NodeGraphStruct();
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
        this.nodeColor = new MenuColorStruct(ThemeColor.CONTROL, EditorSetting.NODE_GRAPH_NODE_ALPHA);
        this.framingColor = new MenuColorStruct(ThemeColor.HEADER, EditorSetting.NODE_GRAPH_NODE_ALPHA);
        this.pickedColor = new MenuColorStruct(ThemeColor.ACCENT, EditorSetting.NODE_GRAPH_PICKED_ALPHA);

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

        if (!(context instanceof NodeGraphSource graphSource)) {
            throwException("NodeGraphSystem needs a context that is a NodeGraphSource: " + context);
            return;
        }

        this.source = graphSource;

        WindowInstance window = context.getWindow();

        menuManager.setMenuTargetFbo(window, fboManager.cloneFbo(RenderSetting.FBO_UI, window));
        this.graphMenu = menuManager.openMenu(EditorSetting.MENU_NODE_GRAPH, window);
        this.linkLayer = graphMenu.getEntryPoint(EditorSetting.ENTRY_NODE_GRAPH_LINKS);
        this.nodeLayer = graphMenu.getEntryPoint(EditorSetting.ENTRY_NODE_GRAPH_NODES);
        this.statusLabel = graphMenu.getEntryPoint(EditorSetting.ENTRY_NODE_GRAPH_STATUS);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = source.getGraphRevision();

        if (revision != shownRevision) {
            this.shownRevision = revision;
            refreshGraph();
        }

        if (panning && !inputManager.getRawInput(context.getWindow()).isMouseDown(Buttons.LEFT))
            this.panning = false;

        if (nodeLayer.getComputedH() != placedHeight)
            place();
    }

    // Graph \\

    private void refreshGraph() {

        graph.clear();
        source.buildGraph(graph);
        resolveShape();

        if (!shape.equals(shownShape)) {
            rebuild();
            IntArrayList swap = shownShape;
            this.shownShape = shape;
            this.shape = swap;
        }

        writeCards();
        statusLabel.setFontText(source.getGraphStatus());
    }

    // What the cards and links stand on: the node count, each node's line count and trailing mark, and every link
    private void resolveShape() {

        shape.clear();
        shape.add(graph.getNodeCount());

        for (int i = 0; i < graph.getNodeCount(); i++) {
            shape.add(graph.getLineCount(i));
            shape.add(graph.isTrailing(i) ? 1 : 0);
        }

        shape.add(graph.getLinkCount());

        for (int i = 0; i < graph.getLinkCount(); i++) {
            shape.add(graph.getLinkFrom(i));
            shape.add(graph.getLinkTo(i));
        }
    }

    // Every card and link made again for a graph of another shape, laid out afresh with the slide undone
    private void rebuild() {

        ejectAll(nodeLayer);
        ejectAll(linkLayer);
        cards.clear();
        cardTitles.clear();
        cardLines.clear();
        links.clear();
        linkEnds.clear();

        for (int i = 0; i < graph.getNodeCount(); i++) {

            ElementInstance card = menuManager.inject(nodeLayer, EditorSetting.TEMPLATE_NODE_GRAPH_CARD, null);
            ElementInstance lineList = card.findChildById(EditorSetting.ELEMENT_NODE_GRAPH_CARD_LINES);

            cards.add(card);
            cardTitles.add(card.findChildById(EditorSetting.ELEMENT_NODE_GRAPH_CARD_TITLE));

            for (int j = 0; j < graph.getLineCount(i); j++)
                cardLines.add(menuManager.inject(lineList, EditorSetting.TEMPLATE_NODE_GRAPH_LINE, null));
        }

        for (int i = 0; i < graph.getLinkCount(); i++) {
            links.add(menuManager.inject(linkLayer, EditorSetting.TEMPLATE_NODE_GRAPH_LINK, null));
            linkEnds.add(menuManager.inject(linkLayer, EditorSetting.TEMPLATE_NODE_GRAPH_LINK_END, null));
        }

        layout();
        this.panX = 0f;
        this.panY = 0f;
        slide();
        this.placedHeight = Float.NaN;
    }

    private void ejectAll(ElementInstance layer) {
        while (!layer.getChildren().isEmpty())
            menuManager.eject(layer, layer.getChildren().get(0));
    }

    // Every card's title, lines, key and shade
    private void writeCards() {

        int line = 0;

        for (int i = 0; i < cards.size(); i++) {

            ElementInstance card = cards.get(i);

            card.setActionArgOverride(graph.getKey(i));
            card.setColorOverride(graph.isPicked(i)
                    ? pickedColor
                    : graph.isFraming(i) ? framingColor : nodeColor);
            cardTitles.get(i).setFontText(graph.getTitle(i));

            for (int j = 0; j < graph.getLineCount(i); j++)
                cardLines.get(line++).setFontText(graph.getLine(i, j));
        }
    }

    // Layout \\

    // Each node's column, then its card's place down its column
    private void layout() {

        int nodeCount = graph.getNodeCount();

        columns.clear();
        columnOrder.clear();

        for (int i = 0; i < nodeCount; i++)
            columns.add(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < nodeCount; i++)
            if (!graph.isTrailing(i) && !hasIncomingLink(i))
                spread(i);

        for (int i = 0; i < nodeCount; i++)
            if (!graph.isTrailing(i) && columns.getInt(i) == EngineSetting.INDEX_NOT_FOUND)
                spread(i);

        int lastColumn = 0;

        for (int i = 0; i < nodeCount; i++)
            lastColumn = Math.max(lastColumn, columns.getInt(i) + 1);

        for (int i = 0; i < nodeCount; i++)
            if (graph.isTrailing(i))
                columns.set(i, lastColumn);

        stack(lastColumn + 1);
        resolveLinkOffsets();
    }

    private boolean hasIncomingLink(int node) {

        for (int i = 0; i < graph.getLinkCount(); i++)
            if (graph.getLinkTo(i) == node && graph.getLinkFrom(i) != node
                    && !graph.isTrailing(graph.getLinkFrom(i)))
                return true;

        return false;
    }

    // The node set in the first column and every node it reaches one column past the node reaching it first
    private void spread(int root) {

        columns.set(root, 0);
        int head = columnOrder.size();
        columnOrder.add(root);

        while (head < columnOrder.size()) {

            int node = columnOrder.getInt(head++);

            for (int i = 0; i < graph.getLinkCount(); i++) {

                int next = graph.getLinkTo(i);

                if (graph.getLinkFrom(i) != node || graph.isTrailing(next)
                        || columns.getInt(next) != EngineSetting.INDEX_NOT_FOUND)
                    continue;

                columns.set(next, columns.getInt(node) + 1);
                columnOrder.add(next);
            }
        }
    }

    // Every card stacked down its column in the order the source named the nodes
    private void stack(int columnCount) {

        columnDepth.clear();
        centerX.clear();
        centerY.clear();
        heights.clear();

        for (int i = 0; i < columnCount; i++)
            columnDepth.add(0f);

        for (int i = 0; i < graph.getNodeCount(); i++) {

            int column = columns.getInt(i);
            float height = EditorSetting.NODE_GRAPH_CARD_HEADER + graph.getLineCount(i)
                    * EditorSetting.NODE_GRAPH_CARD_LINE + EditorSetting.NODE_GRAPH_CARD_PADDING;
            float top = columnDepth.getFloat(column);

            centerX.add(column * (EditorSetting.NODE_GRAPH_CARD_WIDTH + EditorSetting.NODE_GRAPH_COLUMN_GAP)
                    + EditorSetting.NODE_GRAPH_CARD_WIDTH * 0.5f);
            centerY.add(top + height * 0.5f);
            heights.add(height);
            columnDepth.set(column, top + height + EditorSetting.NODE_GRAPH_ROW_GAP);

            cards.get(i).setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(EditorSetting.NODE_GRAPH_CARD_WIDTH),
                    DimensionValueStruct.ofAbsolute(height)));
        }
    }

    // A link whose twin runs back between the same cards drawn to one side, the twin to the other
    private void resolveLinkOffsets() {

        linkOffsets.clear();

        for (int i = 0; i < graph.getLinkCount(); i++) {

            int from = graph.getLinkFrom(i);
            int to = graph.getLinkTo(i);

            float side = from < to ? 1f : -1f;

            linkOffsets.add(graph.hasLink(to, from) ? side * EditorSetting.NODE_GRAPH_LINK_TWIN_OFFSET : 0f);
        }
    }

    // Place \\

    // Every card and link set where the layout puts it, measured up from the bottom of the graph's ground
    private void place() {

        this.placedHeight = nodeLayer.getComputedH();

        for (int i = 0; i < cards.size(); i++)
            cards.get(i).setPositionOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(toLayerX(centerX.getFloat(i))),
                    DimensionValueStruct.ofAbsolute(toLayerY(centerY.getFloat(i)))));

        for (int i = 0; i < links.size(); i++)
            placeLink(i);
    }

    // A link from the side of its card facing the card it runs to, to the facing side of that card
    private void placeLink(int link) {

        int from = graph.getLinkFrom(link);
        int to = graph.getLinkTo(link);
        int columnStep = Integer.compare(columns.getInt(to), columns.getInt(from));
        float halfWidth = EditorSetting.NODE_GRAPH_CARD_WIDTH * 0.5f;
        float fromX = centerX.getFloat(from);
        float fromY = centerY.getFloat(from);
        float toX = centerX.getFloat(to);
        float toY = centerY.getFloat(to);

        if (columnStep != 0) {
            fromX += columnStep * halfWidth;
            toX -= columnStep * halfWidth;
        } else {
            int rowStep = Float.compare(toY, fromY);
            fromY += rowStep * heights.getFloat(from) * 0.5f;
            toY -= rowStep * heights.getFloat(to) * 0.5f;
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
        ElementInstance line = links.get(link);
        ElementInstance end = linkEnds.get(link);

        line.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(startX + normalX),
                DimensionValueStruct.ofAbsolute(startY + normalY)));
        line.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(length),
                DimensionValueStruct.ofAbsolute(EditorSetting.NODE_GRAPH_LINK_PIXELS)));
        line.setRotation((float) Math.toDegrees(Math.atan2(endY - startY, endX - startX)));

        end.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(endX + normalX),
                DimensionValueStruct.ofAbsolute(endY + normalY)));
        end.setRotation(EditorSetting.NODE_GRAPH_LINK_END_DEGREES);
    }

    private float toLayerX(float graphX) {
        return EditorSetting.NODE_GRAPH_MARGIN + graphX;
    }

    private float toLayerY(float graphY) {
        return placedHeight - EditorSetting.NODE_GRAPH_MARGIN - graphY;
    }

    // View \\

    // A drag over the graph's empty ground slides both layers under the pointer
    public void dragView(WindowInstance window) {

        float mouseX = inputManager.getHoverMouseX(window);
        float mouseY = inputManager.getHoverMouseY(window);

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

        DimensionVector2Struct offset = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(panX),
                DimensionValueStruct.ofAbsolute(panY));

        linkLayer.setPositionOverride(offset);
        nodeLayer.setPositionOverride(offset);
    }

    // Pick \\

    // A card clicked, handed to the source by its node's key
    public void pickNode(String nodeKey) {
        source.pickGraphNode(nodeKey);
    }
}

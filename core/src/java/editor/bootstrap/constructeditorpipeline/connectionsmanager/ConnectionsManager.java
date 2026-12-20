package editor.bootstrap.constructeditorpipeline.connectionsmanager;

import java.util.function.Consumer;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsDropProvider;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsPieceStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layersmanager.LayersManager;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConnectionsManager extends ManagerPackage {

    /*
     * Owns the Connections tab's shared state: an assembly of partial
     * constructs joined exit to entrance, as the dungeon formula joins them,
     * and the layer picked in it, a piece or one of its connectors. A piece
     * carried out of the Palette tab joins at the layer picked when let go
     * over the tab, or at the row under the pointer when let go over the
     * Layers tab (ConnectionsDropProvider); a row clicked joins at the layer
     * picked, and the first piece stands alone at the origin. Every piece is
     * settled again from its connectors, through
     * ConstructPlacementUtility.resolveJoin(), whenever a construct is
     * rebuilt live, and a piece whose connectors no longer join is taken
     * away with everything joined beyond it. Adding and deleting connectors
     * is the Info Panel's own edit of the construct, made through
     * InfoManager.editEntry(), so the construct is saved and reverted as any
     * content; a piece picked opens its construct in the Hierarchy and the
     * Properties tab, where its connectors' offsets, facings and sockets are
     * edited. Pieces that can join the one picked, either way, are told
     * apart in the Palette tab and the viewport.
     */

    // Internal
    private InfoManager infoManager;
    private ConstructManager constructManager;
    private LayersManager layersManager;
    private WindowManager windowManager;

    // Assembly
    private ObjectArrayList<ConnectionsPieceStruct> pieces;
    private int nextSerial;
    private String layerKey;

    // Drag — the piece carried, and whether its drag was reported since the last update
    private String draggedConstruct;
    private boolean dragReported;

    // Scratch
    private ConstructJoinStruct joinScratch;
    private IntOpenHashSet serialScratch;

    // Status
    private String statusMessage;
    private int revision;
    private int settledConstructRevision;

    // Base \\

    @Override
    protected void create() {

        // Assembly
        this.pieces = new ObjectArrayList<>();

        // Scratch
        this.joinScratch = new ConstructJoinStruct();
        this.serialScratch = new IntOpenHashSet();

        // Status
        this.statusMessage = "";
        this.settledConstructRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
        this.constructManager = get(ConstructManager.class);
        this.layersManager = get(LayersManager.class);
        this.windowManager = get(WindowManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        int constructRevision = constructManager.getRevision();

        if (constructRevision != settledConstructRevision) {
            this.settledConstructRevision = constructRevision;
            settle();
        }

        if (draggedConstruct == null)
            return;

        if (dragReported) {
            dragReported = false;
            return;
        }

        String constructName = draggedConstruct;
        draggedConstruct = null;
        drop(constructName);
    }

    // Drag \\

    // Reported every frame a piece's Palette row is held, from the press until it is let go
    public void dragPiece(String constructName) {
        this.draggedConstruct = constructName;
        this.dragReported = true;
    }

    // Let go over the tab, the piece joins at the layer picked; over the Layers tab listing it, at the row there
    private void drop(String constructName) {

        WindowInstance window = windowManager.getHoveredWindow();
        ContextPackage context = window != null && window.hasContext() ? window.getContext() : null;

        if (context instanceof ConnectionsDropProvider provider) {
            provider.dropPiece(constructName, null);
            return;
        }

        if (!(layersManager.getProvider() instanceof ConnectionsDropProvider provider))
            return;

        String dropKey = layersManager.findDropLayer(provider);

        if (dropKey != null)
            provider.dropPiece(constructName, dropKey);
    }

    // Join \\

    // A piece joined at a layer, the one picked when none is named: the first piece stands alone, an exit takes it
    // by an entrance its socket joins, and a piece takes it at its first free exit that does
    public boolean attach(String constructName, String targetKey) {

        ConstructHandle handle = resolveHandle(constructName);

        if (handle == null)
            return false;

        if (pieces.isEmpty()) {
            add(new ConnectionsPieceStruct(
                    nextSerial++, constructName, EngineSetting.INDEX_NOT_FOUND, null, null));
            return true;
        }

        String key = targetKey != null ? targetKey : layerKey;
        ConnectionsPieceStruct parent = findPiece(key);

        if (parent == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return false;
        }

        ConstructHandle parentHandle = resolveHandle(parent.getConstructName());
        String connectorName = findConnectorName(key);

        if (connectorName != null)
            return attachAtExit(parent, findConnector(parentHandle, connectorName), handle);

        ConstructConnectorStruct[] connectors = parentHandle.getConnectors();

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getRole() == ConstructConnectorRole.EXIT
                    && !isOccupied(parent, connectors[i].getName())
                    && findEntrance(connectors[i], handle, null) != null)
                return attachAtExit(parent, connectors[i], handle);

        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_FREE_EXIT + constructName);
        return false;
    }

    private boolean attachAtExit(ConnectionsPieceStruct parent, ConstructConnectorStruct exit, ConstructHandle handle) {

        if (exit == null || exit.getRole() != ConstructConnectorRole.EXIT) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NOT_EXIT);
            return false;
        }

        if (isOccupied(parent, exit.getName())) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_IN_USE);
            return false;
        }

        ConstructConnectorStruct entrance = findEntrance(exit, handle, null);

        if (entrance == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_FREE_EXIT + handle.getConstructName());
            return false;
        }

        add(new ConnectionsPieceStruct(
                nextSerial++, handle.getConstructName(), parent.getSerial(), exit.getName(), entrance.getName()));

        return true;
    }

    private void add(ConnectionsPieceStruct piece) {

        pieces.add(piece);
        settle();
        pickPiece(piece);
        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_JOINED + piece.getConstructName());
    }

    // The piece picked joined by the next of its entrances its exit joins, round to the first
    public void nextJoin() {

        ConnectionsPieceStruct piece = findPiece(layerKey);
        ConnectionsPieceStruct parent = piece != null ? findPiece(piece.getParentSerial()) : null;

        if (parent == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        ConstructConnectorStruct exit = findConnector(
                resolveHandle(parent.getConstructName()), piece.getParentExit());
        ConstructConnectorStruct entrance = findEntrance(
                exit, resolveHandle(piece.getConstructName()), piece.getEntrance());

        if (entrance == null || entrance.getName().equals(piece.getEntrance())) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_OTHER_JOIN);
            return;
        }

        piece.setEntrance(entrance.getName());
        settle();
        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_JOINED + piece.getConstructName());
    }

    // Every piece stood where its connectors put it, in the order joined so a piece follows the one it joins; one
    // whose construct or connectors are gone is taken away with everything joined beyond it
    private void settle() {

        serialScratch.clear();
        int before = pieces.size();

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct piece = pieces.get(i);

            if (!place(piece)) {
                serialScratch.add(piece.getSerial());
                pieces.remove(i--);
            }
        }

        if (pieces.size() != before) {

            if (findPiece(layerKey) == null)
                this.layerKey = null;

            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_LOOSE);
        }

        serialScratch.clear();
        notifyChanged();
    }

    private boolean place(ConnectionsPieceStruct piece) {

        ConstructHandle handle = resolveHandle(piece.getConstructName());

        if (handle == null)
            return false;

        if (piece.getParentSerial() == EngineSetting.INDEX_NOT_FOUND) {
            piece.place(0L, 0, 0L, 0);
            return true;
        }

        ConnectionsPieceStruct parent = findPiece(piece.getParentSerial());

        if (parent == null || serialScratch.contains(piece.getParentSerial()))
            return false;

        ConstructConnectorStruct exit = findConnector(
                resolveHandle(parent.getConstructName()), piece.getParentExit());
        ConstructConnectorStruct entrance = findConnector(handle, piece.getEntrance());

        if (exit == null || entrance == null || !exit.joins(entrance))
            return false;

        ConstructPlacementUtility.resolveJoin(
                parent.getX(), parent.getY(), parent.getZ(), parent.getQuarterTurns(), exit, entrance, joinScratch);
        piece.place(joinScratch.getX(), joinScratch.getY(), joinScratch.getZ(), joinScratch.getQuarterTurns());

        return true;
    }

    // Layers \\

    // The first piece, holding its connectors, each exit holding the piece joined at it, and so on outward
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        if (!pieces.isEmpty())
            roots.add(buildPieceNode(pieces.get(0)));
    }

    private LayerNodeStruct buildPieceNode(ConnectionsPieceStruct piece) {

        String pieceKey = toPieceKey(piece);
        ObjectArrayList<LayerNodeStruct> children = new ObjectArrayList<>();
        ConstructConnectorStruct[] connectors = resolveHandle(piece.getConstructName()).getConnectors();

        for (int i = 0; i < connectors.length; i++)
            children.add(buildConnectorNode(piece, connectors[i]));

        LayerNodeStruct node = new LayerNodeStruct(pieceKey, toPieceLabel(piece), holds(pieceKey, children));

        if (pieceKey.equals(layerKey))
            node.markChosen();

        for (int i = 0; i < children.size(); i++)
            node.addChild(children.get(i));

        return node;
    }

    private LayerNodeStruct buildConnectorNode(ConnectionsPieceStruct piece, ConstructConnectorStruct connector) {

        String connectorKey = toConnectorKey(piece, connector.getName());
        ConnectionsPieceStruct joined = findJoined(piece, connector.getName());
        LayerNodeStruct joinedNode = joined != null ? buildPieceNode(joined) : null;
        boolean active = connectorKey.equals(layerKey) || joinedNode != null && joinedNode.isActive();
        LayerNodeStruct node = new LayerNodeStruct(connectorKey, toConnectorLabel(connector), active);

        if (joinedNode == null)
            return node;

        if (connectorKey.equals(layerKey))
            node.markChosen();

        node.addChild(joinedNode);

        return node;
    }

    private boolean holds(String key, ObjectArrayList<LayerNodeStruct> children) {

        if (key.equals(layerKey))
            return true;

        for (int i = 0; i < children.size(); i++)
            if (children.get(i).isActive())
                return true;

        return false;
    }

    // A piece or a connector picked, the piece's construct opened in the Hierarchy and the Properties tab
    public void selectLayer(String selectedKey) {

        this.layerKey = selectedKey;
        this.statusMessage = "";

        ConnectionsPieceStruct piece = findPiece(selectedKey);

        if (piece != null)
            infoManager.selectEntry(
                    InfoSetting.INFO_SCHEMA_CONSTRUCTS, piece.getConstructName(), piece.getConstructName());

        notifyChanged();
    }

    private void pickPiece(ConnectionsPieceStruct piece) {
        selectLayer(toPieceKey(piece));
    }

    // The piece picked taken away with everything joined beyond it, or the connector picked taken off its construct
    public void deleteLayer() {

        ConnectionsPieceStruct piece = findPiece(layerKey);

        if (piece == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        String connectorName = findConnectorName(layerKey);

        if (connectorName != null) {
            editConnectors(piece.getConstructName(), connectorsArpg -> {
                for (int i = 0; i < connectorsArpg.size(); i++)
                    if (connectorName.equals(ArpgUtility.getString(
                            connectorsArpg.get(i).getAsObject(), EditorSetting.CONNECTIONS_FIELD_NAME, "")))
                        connectorsArpg.remove(i--);
            });
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_REMOVED + connectorName);
            return;
        }

        serialScratch.clear();

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct candidate = pieces.get(i);

            if (candidate == piece || serialScratch.contains(candidate.getParentSerial())) {
                serialScratch.add(candidate.getSerial());
                pieces.remove(i--);
            }
        }

        serialScratch.clear();
        this.layerKey = null;
        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_REMOVED + piece.getConstructName());
    }

    // Connectors \\

    // A new entrance on the near side of the piece picked, or a new exit on its far side, facing out, its socket the
    // piece's first, all edited after in the Properties tab
    public void addConnector(ConstructConnectorRole role) {

        ConnectionsPieceStruct piece = findPiece(layerKey);

        if (piece == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        ConstructHandle handle = resolveHandle(piece.getConstructName());
        ConstructConnectorStruct[] connectors = handle.getConnectors();
        boolean exit = role == ConstructConnectorRole.EXIT;
        String prefix = ArpgUtility.toEnumName(role) + EditorSetting.CONNECTIONS_NAME_SEPARATOR;
        String name = resolveFreeName(connectors, prefix);
        String socket = connectors.length > 0
                ? connectors[0].getSocket()
                : WorldSetting.DEFAULT_CONSTRUCT_CONNECTOR_SOCKET;
        ArpgObjectStruct connectorArpg = new ArpgObjectStruct();
        ArpgArrayStruct offsetArpg = new ArpgArrayStruct();

        offsetArpg.add((long) ((handle.getMinOffsetX() + handle.getMaxOffsetX()) / 2));
        offsetArpg.add((long) handle.getMinOffsetY());
        offsetArpg.add((long) (exit ? handle.getMaxOffsetZ() : handle.getMinOffsetZ()));
        connectorArpg.addProperty(EditorSetting.CONNECTIONS_FIELD_NAME, name);
        connectorArpg.addProperty(EditorSetting.CONNECTIONS_FIELD_ROLE, ArpgUtility.toEnumName(role));
        connectorArpg.addProperty(EditorSetting.CONNECTIONS_FIELD_SOCKET, socket);
        connectorArpg.add(EditorSetting.CONNECTIONS_FIELD_OFFSET, offsetArpg);
        connectorArpg.addProperty(EditorSetting.CONNECTIONS_FIELD_FACING,
                ArpgUtility.toEnumName(exit ? Direction3Vector.NORTH : Direction3Vector.SOUTH));

        editConnectors(piece.getConstructName(), connectorsArpg -> connectorsArpg.add(connectorArpg));
        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_ADDED + name);
    }

    private static String resolveFreeName(ConstructConnectorStruct[] connectors, String prefix) {

        for (int number = 1; ; number++) {

            String name = prefix + number;

            if (findConnector(connectors, name) == null)
                return name;
        }
    }

    // A construct's connectors changed through the Info Panel's own edit, rebuilt live by the Layout Planner's
    // listener and settled here once its revision moves
    private void editConnectors(String constructName, Consumer<ArpgArrayStruct> editor) {

        infoManager.editEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName, constructArpg -> {

            if (!ArpgUtility.hasArray(constructArpg, EditorSetting.CONNECTIONS_FIELD_CONNECTORS))
                constructArpg.add(EditorSetting.CONNECTIONS_FIELD_CONNECTORS, new ArpgArrayStruct());

            ArpgArrayStruct connectorsArpg = constructArpg.getAsArray(EditorSetting.CONNECTIONS_FIELD_CONNECTORS);

            editor.accept(connectorsArpg);

            if (connectorsArpg.size() == 0)
                constructArpg.remove(EditorSetting.CONNECTIONS_FIELD_CONNECTORS);
        });
    }

    // Tools \\

    // A Tools tab action: a new entrance or exit on the piece picked, or its next join
    public void act(String actionKey) {

        if (actionKey.equals(EditorSetting.CONNECTIONS_KEY_ADD_ENTRANCE))
            addConnector(ConstructConnectorRole.ENTRANCE);
        else if (actionKey.equals(EditorSetting.CONNECTIONS_KEY_ADD_EXIT))
            addConnector(ConstructConnectorRole.EXIT);
        else if (actionKey.equals(EditorSetting.CONNECTIONS_KEY_NEXT_JOIN))
            nextJoin();
    }

    // Palette \\

    // Every partial construct the game has, the one picked selected and those that join it told apart
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.CONNECTIONS_PALETTE_PIECES));

        ConnectionsPieceStruct picked = findPiece(layerKey);
        ConstructHandle pickedHandle = picked != null ? resolveHandle(picked.getConstructName()) : null;
        ConstructHandle[] handles = constructManager.getConstructHandles();

        for (int i = 0; i < handles.length; i++) {

            ConstructHandle handle = handles[i];

            if (handle.getType() != ConstructType.PARTIAL)
                continue;

            String label = pickedHandle != null && connects(pickedHandle, handle)
                    ? handle.getConstructName() + EditorSetting.CONNECTIONS_LABEL_CONNECTS
                    : handle.getConstructName();

            rows.add(CharacterViewRowStruct.item(
                    EditorSetting.CONNECTIONS_ROW_PIECE + handle.getConstructName(),
                    label,
                    pickedHandle == handle));
        }
    }

    // The construct a Palette row stands for, null for any other row
    public String findPaletteRow(String rowKey) {
        return rowKey.startsWith(EditorSetting.CONNECTIONS_ROW_PIECE)
                ? rowKey.substring(EditorSetting.CONNECTIONS_ROW_PIECE.length())
                : null;
    }

    // File \\

    public void save() {

        ConnectionsPieceStruct piece = findPiece(layerKey);

        if (piece == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, piece.getConstructName())
                ? EditorSetting.CONNECTIONS_MESSAGE_SAVED
                : EditorSetting.CONNECTIONS_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + piece.getConstructName());
    }

    public void revert() {

        ConnectionsPieceStruct piece = findPiece(layerKey);

        if (piece == null) {
            setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, piece.getConstructName());
        setStatusMessage(EditorSetting.CONNECTIONS_MESSAGE_REVERTED + piece.getConstructName());
    }

    // Lookup \\

    // A loaded partial construct, null for any other
    public ConstructHandle resolveHandle(String constructName) {

        if (constructName == null || !constructManager.hasConstruct(constructName))
            return null;

        ConstructHandle handle = constructManager.getConstructHandleFromConstructName(constructName);

        return handle.getType() == ConstructType.PARTIAL ? handle : null;
    }

    // Whether either construct has an exit joining an entrance of the other
    public static boolean connects(ConstructHandle first, ConstructHandle second) {
        return leadsInto(first, second) || leadsInto(second, first);
    }

    private static boolean leadsInto(ConstructHandle from, ConstructHandle into) {

        ConstructConnectorStruct[] exits = from.getConnectors();

        for (int i = 0; i < exits.length; i++)
            if (findEntrance(exits[i], into, null) != null)
                return true;

        return false;
    }

    // The entrance of a construct an exit joins, the one after a named entrance when one is named, round to the
    // first; null when none joins
    private static ConstructConnectorStruct findEntrance(
            ConstructConnectorStruct exit,
            ConstructHandle handle,
            String after) {

        ConstructConnectorStruct[] connectors = handle.getConnectors();
        int start = 0;

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getName().equals(after))
                start = i + 1;

        for (int step = 0; step < connectors.length; step++) {

            ConstructConnectorStruct entrance = connectors[(start + step) % connectors.length];

            if (exit.joins(entrance))
                return entrance;
        }

        return null;
    }

    private static ConstructConnectorStruct findConnector(ConstructHandle handle, String connectorName) {
        return handle != null ? findConnector(handle.getConnectors(), connectorName) : null;
    }

    private static ConstructConnectorStruct findConnector(ConstructConnectorStruct[] connectors, String name) {

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getName().equals(name))
                return connectors[i];

        return null;
    }

    // The piece joined at a piece's exit, null while the exit is free
    private ConnectionsPieceStruct findJoined(ConnectionsPieceStruct parent, String exitName) {

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct piece = pieces.get(i);

            if (piece.getParentSerial() == parent.getSerial() && exitName.equals(piece.getParentExit()))
                return piece;
        }

        return null;
    }

    private boolean isOccupied(ConnectionsPieceStruct parent, String exitName) {
        return findJoined(parent, exitName) != null;
    }

    // The piece a layer key names, itself or through one of its connectors; null for none
    private ConnectionsPieceStruct findPiece(String key) {

        if (key == null)
            return null;

        String body;

        if (key.startsWith(EditorSetting.CONNECTIONS_LAYER_PIECE))
            body = key.substring(EditorSetting.CONNECTIONS_LAYER_PIECE.length());
        else if (key.startsWith(EditorSetting.CONNECTIONS_LAYER_CONNECTOR))
            body = key.substring(EditorSetting.CONNECTIONS_LAYER_CONNECTOR.length(),
                    key.indexOf(EditorSetting.CONNECTIONS_LAYER_SEPARATOR,
                            EditorSetting.CONNECTIONS_LAYER_CONNECTOR.length()));
        else
            return null;

        return findPiece(Integer.parseInt(body));
    }

    private ConnectionsPieceStruct findPiece(int serial) {

        for (int i = 0; i < pieces.size(); i++)
            if (pieces.get(i).getSerial() == serial)
                return pieces.get(i);

        return null;
    }

    // The connector a layer key names, null for a piece's own key
    private static String findConnectorName(String key) {

        if (key == null || !key.startsWith(EditorSetting.CONNECTIONS_LAYER_CONNECTOR))
            return null;

        return key.substring(key.indexOf(
                EditorSetting.CONNECTIONS_LAYER_SEPARATOR, EditorSetting.CONNECTIONS_LAYER_CONNECTOR.length()) + 1);
    }

    // Labels \\

    private static String toPieceKey(ConnectionsPieceStruct piece) {
        return EditorSetting.CONNECTIONS_LAYER_PIECE + piece.getSerial();
    }

    private static String toConnectorKey(ConnectionsPieceStruct piece, String connectorName) {
        return EditorSetting.CONNECTIONS_LAYER_CONNECTOR + piece.getSerial()
                + EditorSetting.CONNECTIONS_LAYER_SEPARATOR + connectorName;
    }

    // A piece read as its construct, where it stands and how far it is turned
    private static String toPieceLabel(ConnectionsPieceStruct piece) {
        return piece.getConstructName() + EditorSetting.CONNECTIONS_LABEL_SEPARATOR
                + piece.getX() + ", " + piece.getY() + ", " + piece.getZ()
                + EditorSetting.CONNECTIONS_LABEL_SEPARATOR
                + piece.getQuarterTurns() * EditorSetting.CONNECTIONS_DEGREES_PER_TURN
                + EditorSetting.CONNECTIONS_LABEL_TURNS;
    }

    // A connector read as its role, its name and its socket
    private static String toConnectorLabel(ConstructConnectorStruct connector) {

        String role = connector.getRole() == ConstructConnectorRole.EXIT
                ? EditorSetting.CONNECTIONS_LABEL_EXIT
                : EditorSetting.CONNECTIONS_LABEL_ENTRANCE;

        return role + connector.getName() + EditorSetting.CONNECTIONS_LABEL_SEPARATOR + connector.getSocket();
    }

    // Status \\

    public void setStatusMessage(String message) {
        this.statusMessage = message;
        this.revision++;
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    public ObjectArrayList<ConnectionsPieceStruct> getPieces() {
        return pieces;
    }

    // The piece picked, itself or through one of its connectors; null with none
    public ConnectionsPieceStruct getPickedPiece() {
        return findPiece(layerKey);
    }

    // The piece picked read as its label, empty with none
    public String describePicked() {

        ConnectionsPieceStruct piece = findPiece(layerKey);

        return piece != null ? toPieceLabel(piece) : "";
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}

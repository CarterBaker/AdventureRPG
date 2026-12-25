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
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsDropProvider;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsPieceStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layersmanager.LayersManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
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
    private EditorMessageManager editorMessageManager;

    // Assembly
    private ObjectArrayList<ConnectionsPieceStruct> pieces;
    private int nextSerial;
    private String layerKey;

    // Drag
    private String draggedConstruct;
    private boolean dragReported;

    // Scratch
    private ConstructJoinStruct scratchConstructJoinStruct;
    private IntOpenHashSet serialScratch;

    // Status
    private String statusMessage;
    private int revision;
    private int settledConstructRevision;

    // Internal \\

    @Override
    protected void create() {

        // Assembly
        this.pieces = new ObjectArrayList<>();

        // Scratch
        this.scratchConstructJoinStruct = new ConstructJoinStruct();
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
        this.editorMessageManager = get(EditorMessageManager.class);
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

    public void dragPiece(String constructName) {

        this.draggedConstruct = constructName;
        this.dragReported = true;
    }

    private void drop(String constructName) {

        WindowInstance windowInstance = windowManager.getHoveredWindow();
        ContextPackage context =
                windowInstance != null && windowInstance.hasContext() ? windowInstance.getContext() : null;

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

    public boolean attach(String constructName, String targetKey) {

        ConstructHandle constructHandle = resolveHandle(constructName);

        if (constructHandle == null)
            return false;

        if (pieces.isEmpty()) {
            add(new ConnectionsPieceStruct(
                    nextSerial++, constructName, EngineSetting.INDEX_NOT_FOUND, null, null));
            return true;
        }

        String key = targetKey != null ? targetKey : layerKey;
        ConnectionsPieceStruct parentConnectionsPieceStruct = findPiece(key);

        if (parentConnectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return false;
        }

        ConstructHandle parentConstructHandle = resolveHandle(parentConnectionsPieceStruct.getConstructName());
        String connectorName = findConnectorName(key);

        if (connectorName != null)
            return attachAtExit(
                    parentConnectionsPieceStruct, findConnector(parentConstructHandle, connectorName), constructHandle);

        ConstructConnectorStruct[] connectors = parentConstructHandle.getConnectors();

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getRole() == ConstructConnectorRole.EXIT
                    && !isOccupied(parentConnectionsPieceStruct, connectors[i].getName())
                    && findEntrance(connectors[i], constructHandle, null) != null)
                return attachAtExit(parentConnectionsPieceStruct, connectors[i], constructHandle);

        setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_FREE_EXIT + constructName);

        return false;
    }

    private boolean attachAtExit(
            ConnectionsPieceStruct parentConnectionsPieceStruct,
            ConstructConnectorStruct exitConstructConnectorStruct,
            ConstructHandle constructHandle) {

        if (exitConstructConnectorStruct == null
                || exitConstructConnectorStruct.getRole() != ConstructConnectorRole.EXIT) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NOT_EXIT);
            return false;
        }

        if (isOccupied(parentConnectionsPieceStruct, exitConstructConnectorStruct.getName())) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_IN_USE);
            return false;
        }

        ConstructConnectorStruct entranceConstructConnectorStruct =
                findEntrance(exitConstructConnectorStruct, constructHandle, null);

        if (entranceConstructConnectorStruct == null) {
            setStatusMessage(
                    ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_FREE_EXIT + constructHandle.getConstructName());
            return false;
        }

        add(
                new ConnectionsPieceStruct(
                        nextSerial++, constructHandle.getConstructName(), parentConnectionsPieceStruct.getSerial(),
                        exitConstructConnectorStruct.getName(), entranceConstructConnectorStruct.getName()));

        return true;
    }

    private void add(ConnectionsPieceStruct connectionsPieceStruct) {

        pieces.add(connectionsPieceStruct);
        settle();
        pickPiece(connectionsPieceStruct);
        setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_JOINED + connectionsPieceStruct.getConstructName());
    }

    public void nextJoin() {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);
        ConnectionsPieceStruct parentConnectionsPieceStruct =
                connectionsPieceStruct != null ? findPiece(connectionsPieceStruct.getParentSerial()) : null;

        if (parentConnectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        ConstructConnectorStruct exitConstructConnectorStruct = findConnector(
                resolveHandle(parentConnectionsPieceStruct.getConstructName()), connectionsPieceStruct.getParentExit());
        ConstructConnectorStruct entranceConstructConnectorStruct = findEntrance(
                exitConstructConnectorStruct, resolveHandle(connectionsPieceStruct.getConstructName()),
                connectionsPieceStruct.getEntrance());

        if (entranceConstructConnectorStruct == null
                || entranceConstructConnectorStruct.getName().equals(connectionsPieceStruct.getEntrance())) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_OTHER_JOIN);
            return;
        }

        connectionsPieceStruct.setEntrance(entranceConstructConnectorStruct.getName());
        settle();
        setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_JOINED + connectionsPieceStruct.getConstructName());
    }

    private void settle() {

        serialScratch.clear();

        int before = pieces.size();

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct connectionsPieceStruct = pieces.get(i);

            if (!place(connectionsPieceStruct)) {
                serialScratch.add(connectionsPieceStruct.getSerial());
                pieces.remove(i--);
            }
        }

        if (pieces.size() != before) {

            if (findPiece(layerKey) == null)
                this.layerKey = null;

            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_LOOSE);
        }

        serialScratch.clear();
        notifyChanged();
    }

    private boolean place(ConnectionsPieceStruct connectionsPieceStruct) {

        ConstructHandle constructHandle = resolveHandle(connectionsPieceStruct.getConstructName());

        if (constructHandle == null)
            return false;

        if (connectionsPieceStruct.getParentSerial() == EngineSetting.INDEX_NOT_FOUND) {
            connectionsPieceStruct.place(0L, 0, 0L, 0);
            return true;
        }

        ConnectionsPieceStruct parentConnectionsPieceStruct = findPiece(connectionsPieceStruct.getParentSerial());

        if (parentConnectionsPieceStruct == null || serialScratch.contains(connectionsPieceStruct.getParentSerial()))
            return false;

        ConstructConnectorStruct exitConstructConnectorStruct = findConnector(
                resolveHandle(parentConnectionsPieceStruct.getConstructName()), connectionsPieceStruct.getParentExit());
        ConstructConnectorStruct entranceConstructConnectorStruct =
                findConnector(constructHandle, connectionsPieceStruct.getEntrance());

        if (exitConstructConnectorStruct == null || entranceConstructConnectorStruct == null
                || !exitConstructConnectorStruct.joins(entranceConstructConnectorStruct))
            return false;

        ConstructPlacementUtility.resolveJoin(
                parentConnectionsPieceStruct.getX(), parentConnectionsPieceStruct.getY(),
                parentConnectionsPieceStruct.getZ(), parentConnectionsPieceStruct.getQuarterTurns(),
                exitConstructConnectorStruct, entranceConstructConnectorStruct, scratchConstructJoinStruct);
        connectionsPieceStruct.place(
                scratchConstructJoinStruct.getX(), scratchConstructJoinStruct.getY(), scratchConstructJoinStruct.getZ(),
                scratchConstructJoinStruct.getQuarterTurns());

        return true;
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        if (!pieces.isEmpty())
            roots.add(buildPieceNode(pieces.get(0)));
    }

    private LayerNodeStruct buildPieceNode(ConnectionsPieceStruct connectionsPieceStruct) {

        String pieceKey = toPieceKey(connectionsPieceStruct);
        ObjectArrayList<LayerNodeStruct> children = new ObjectArrayList<>();
        ConstructConnectorStruct[] connectors =
                resolveHandle(connectionsPieceStruct.getConstructName()).getConnectors();

        for (int i = 0; i < connectors.length; i++)
            children.add(buildConnectorNode(connectionsPieceStruct, connectors[i]));

        LayerNodeStruct layerNodeStruct =
                new LayerNodeStruct(pieceKey, toPieceLabel(connectionsPieceStruct), holds(pieceKey, children));

        if (pieceKey.equals(layerKey))
            layerNodeStruct.markChosen();

        for (int i = 0; i < children.size(); i++)
            layerNodeStruct.addChild(children.get(i));

        return layerNodeStruct;
    }

    private LayerNodeStruct buildConnectorNode(
            ConnectionsPieceStruct connectionsPieceStruct,
            ConstructConnectorStruct constructConnectorStruct) {

        String connectorKey = toConnectorKey(connectionsPieceStruct, constructConnectorStruct.getName());
        ConnectionsPieceStruct joinedConnectionsPieceStruct =
                findJoined(connectionsPieceStruct, constructConnectorStruct.getName());
        LayerNodeStruct joinedLayerNodeStruct =
                joinedConnectionsPieceStruct != null ? buildPieceNode(joinedConnectionsPieceStruct) : null;
        boolean active =
                connectorKey.equals(layerKey) || joinedLayerNodeStruct != null && joinedLayerNodeStruct.isActive();
        LayerNodeStruct layerNodeStruct =
                new LayerNodeStruct(connectorKey, toConnectorLabel(constructConnectorStruct), active);

        if (joinedLayerNodeStruct == null)
            return layerNodeStruct;

        if (connectorKey.equals(layerKey))
            layerNodeStruct.markChosen();

        layerNodeStruct.addChild(joinedLayerNodeStruct);

        return layerNodeStruct;
    }

    private boolean holds(String key, ObjectArrayList<LayerNodeStruct> children) {

        if (key.equals(layerKey))
            return true;

        for (int i = 0; i < children.size(); i++)
            if (children.get(i).isActive())
                return true;

        return false;
    }

    public void selectLayer(String selectedKey) {

        this.layerKey = selectedKey;
        this.statusMessage = "";

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(selectedKey);

        if (connectionsPieceStruct != null)
            infoManager.selectEntry(
                    InfoSetting.INFO_SCHEMA_CONSTRUCTS, connectionsPieceStruct.getConstructName(),
                    connectionsPieceStruct.getConstructName());

        notifyChanged();
    }

    private void pickPiece(ConnectionsPieceStruct connectionsPieceStruct) {
        selectLayer(toPieceKey(connectionsPieceStruct));
    }

    public void deleteLayer() {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);

        if (connectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        String connectorName = findConnectorName(layerKey);

        if (connectorName != null) {
            editConnectors(connectionsPieceStruct.getConstructName(), connectorsArpg -> {
                for (int i = 0; i < connectorsArpg.size(); i++)
                    if (connectorName.equals(ArpgUtility.getString(
                            connectorsArpg.get(i).getAsObject(), ConstructEditorSetting.CONNECTIONS_FIELD_NAME, "")))
                        connectorsArpg.remove(i--);
            });
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_REMOVED + connectorName);
            return;
        }

        serialScratch.clear();

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct candidateConnectionsPieceStruct = pieces.get(i);

            if (candidateConnectionsPieceStruct == connectionsPieceStruct
                    || serialScratch.contains(candidateConnectionsPieceStruct.getParentSerial())) {
                serialScratch.add(candidateConnectionsPieceStruct.getSerial());
                pieces.remove(i--);
            }
        }

        serialScratch.clear();
        this.layerKey = null;
        setStatusMessage(
                ConstructEditorSetting.CONNECTIONS_MESSAGE_REMOVED + connectionsPieceStruct.getConstructName());
    }

    // Connectors \\

    public void addConnector(ConstructConnectorRole role) {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);

        if (connectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        ConstructHandle constructHandle = resolveHandle(connectionsPieceStruct.getConstructName());
        ConstructConnectorStruct[] connectors = constructHandle.getConnectors();
        boolean exit = role == ConstructConnectorRole.EXIT;
        String prefix = ArpgUtility.toEnumName(role) + ConstructEditorSetting.CONNECTIONS_NAME_SEPARATOR;
        String name = resolveFreeName(connectors, prefix);
        String socket = connectors.length > 0
                ? connectors[0].getSocket()
                : WorldSetting.DEFAULT_CONSTRUCT_CONNECTOR_SOCKET;
        ArpgObjectStruct connectorArpg = new ArpgObjectStruct();
        ArpgArrayStruct offsetArpg = new ArpgArrayStruct();

        offsetArpg.add(
                (
                        long) ((
                                constructHandle.getMinOffsetX()
                                        + constructHandle.getMaxOffsetX()) / EngineSetting.HALVES_PER_WHOLE));
        offsetArpg.add((long) constructHandle.getMinOffsetY());
        offsetArpg.add((long) (exit ? constructHandle.getMaxOffsetZ() : constructHandle.getMinOffsetZ()));
        connectorArpg.addProperty(ConstructEditorSetting.CONNECTIONS_FIELD_NAME, name);
        connectorArpg.addProperty(ConstructEditorSetting.CONNECTIONS_FIELD_ROLE, ArpgUtility.toEnumName(role));
        connectorArpg.addProperty(ConstructEditorSetting.CONNECTIONS_FIELD_SOCKET, socket);
        connectorArpg.add(ConstructEditorSetting.CONNECTIONS_FIELD_OFFSET, offsetArpg);
        connectorArpg.addProperty(ConstructEditorSetting.CONNECTIONS_FIELD_FACING,
                ArpgUtility.toEnumName(exit ? Direction3Vector.NORTH : Direction3Vector.SOUTH));

        editConnectors(connectionsPieceStruct.getConstructName(), connectorsArpg -> connectorsArpg.add(connectorArpg));
        setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_ADDED + name);
    }

    private static String resolveFreeName(ConstructConnectorStruct[] connectors, String prefix) {
        for (int number = 1; ; number++) {

            String name = prefix + number;

            if (findConnector(connectors, name) == null)
                return name;
        }
    }

    private void editConnectors(String constructName, Consumer<ArpgArrayStruct> editor) {
        infoManager.editEntry(InfoSetting.INFO_SCHEMA_CONSTRUCTS, constructName, constructName, constructArpg -> {

            if (!ArpgUtility.hasArray(constructArpg, ConstructEditorSetting.CONNECTIONS_FIELD_CONNECTORS))
                constructArpg.add(ConstructEditorSetting.CONNECTIONS_FIELD_CONNECTORS, new ArpgArrayStruct());

            ArpgArrayStruct connectorsArpg =
                    constructArpg.getAsArray(ConstructEditorSetting.CONNECTIONS_FIELD_CONNECTORS);

            editor.accept(connectorsArpg);

            if (connectorsArpg.size() == 0)
                constructArpg.remove(ConstructEditorSetting.CONNECTIONS_FIELD_CONNECTORS);
        });
    }

    // Tools \\

    public void act(String actionKey) {
        if (actionKey.equals(ConstructEditorSetting.CONNECTIONS_KEY_ADD_ENTRANCE))
            addConnector(ConstructConnectorRole.ENTRANCE);
        else if (actionKey.equals(ConstructEditorSetting.CONNECTIONS_KEY_ADD_EXIT))
            addConnector(ConstructConnectorRole.EXIT);
        else if (actionKey.equals(ConstructEditorSetting.CONNECTIONS_KEY_NEXT_JOIN))
            nextJoin();
    }

    // Palette \\

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(ConstructEditorSetting.CONNECTIONS_PALETTE_PIECES));

        ConnectionsPieceStruct pickedConnectionsPieceStruct = findPiece(layerKey);
        ConstructHandle pickedConstructHandle =
                pickedConnectionsPieceStruct != null
                        ? resolveHandle(pickedConnectionsPieceStruct.getConstructName())
                        : null;
        ConstructHandle[] handles = constructManager.getConstructHandles();

        for (int i = 0; i < handles.length; i++) {

            ConstructHandle constructHandle = handles[i];

            if (constructHandle.getType() != ConstructType.PARTIAL)
                continue;

            String label = pickedConstructHandle != null && connects(pickedConstructHandle, constructHandle)
                    ? constructHandle.getConstructName() + ConstructEditorSetting.CONNECTIONS_LABEL_CONNECTS
                    : constructHandle.getConstructName();

            rows.add(CharacterViewRowStruct.item(
                    ConstructEditorSetting.CONNECTIONS_ROW_PIECE + constructHandle.getConstructName(),
                    label,
                    pickedConstructHandle == constructHandle));
        }
    }

    public String findPaletteRow(String rowKey) {
        return rowKey.startsWith(ConstructEditorSetting.CONNECTIONS_ROW_PIECE)
                ? rowKey.substring(ConstructEditorSetting.CONNECTIONS_ROW_PIECE.length())
                : null;
    }

    // File \\

    public void save() {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);

        if (connectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        String message =
                infoManager.saveDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, connectionsPieceStruct.getConstructName())
                        ? ConstructEditorSetting.CONNECTIONS_MESSAGE_SAVED
                        : ConstructEditorSetting.CONNECTIONS_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + connectionsPieceStruct.getConstructName());
    }

    public void revert() {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);

        if (connectionsPieceStruct == null) {
            setStatusMessage(ConstructEditorSetting.CONNECTIONS_MESSAGE_NO_PIECE);
            return;
        }

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_CONSTRUCTS, connectionsPieceStruct.getConstructName());
        setStatusMessage(
                ConstructEditorSetting.CONNECTIONS_MESSAGE_REVERTED + connectionsPieceStruct.getConstructName());
    }

    // Lookup \\

    public ConstructHandle resolveHandle(String constructName) {

        if (constructName == null || !constructManager.hasConstruct(constructName))
            return null;

        ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(constructName);

        return constructHandle.getType() == ConstructType.PARTIAL ? constructHandle : null;
    }

    public static boolean connects(ConstructHandle firstConstructHandle, ConstructHandle secondConstructHandle) {
        return leadsInto(firstConstructHandle, secondConstructHandle)
                || leadsInto(secondConstructHandle, firstConstructHandle);
    }

    private static boolean leadsInto(ConstructHandle fromConstructHandle, ConstructHandle intoConstructHandle) {

        ConstructConnectorStruct[] exits = fromConstructHandle.getConnectors();

        for (int i = 0; i < exits.length; i++)
            if (findEntrance(exits[i], intoConstructHandle, null) != null)
                return true;

        return false;
    }

    private static ConstructConnectorStruct findEntrance(
            ConstructConnectorStruct exitConstructConnectorStruct,
            ConstructHandle constructHandle,
            String after) {

        ConstructConnectorStruct[] connectors = constructHandle.getConnectors();
        int start = 0;

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getName().equals(after))
                start = i + 1;

        for (int step = 0; step < connectors.length; step++) {

            ConstructConnectorStruct entranceConstructConnectorStruct = connectors[(start + step) % connectors.length];

            if (exitConstructConnectorStruct.joins(entranceConstructConnectorStruct))
                return entranceConstructConnectorStruct;
        }

        return null;
    }

    private static ConstructConnectorStruct findConnector(ConstructHandle constructHandle, String connectorName) {
        return constructHandle != null ? findConnector(constructHandle.getConnectors(), connectorName) : null;
    }

    private static ConstructConnectorStruct findConnector(ConstructConnectorStruct[] connectors, String name) {

        for (int i = 0; i < connectors.length; i++)
            if (connectors[i].getName().equals(name))
                return connectors[i];

        return null;
    }

    private ConnectionsPieceStruct findJoined(ConnectionsPieceStruct parentConnectionsPieceStruct, String exitName) {

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct connectionsPieceStruct = pieces.get(i);

            if (connectionsPieceStruct.getParentSerial() == parentConnectionsPieceStruct.getSerial()
                    && exitName.equals(connectionsPieceStruct.getParentExit()))
                return connectionsPieceStruct;
        }

        return null;
    }

    private boolean isOccupied(ConnectionsPieceStruct parentConnectionsPieceStruct, String exitName) {
        return findJoined(parentConnectionsPieceStruct, exitName) != null;
    }

    private ConnectionsPieceStruct findPiece(String key) {

        if (key == null)
            return null;

        String body;

        if (key.startsWith(ConstructEditorSetting.CONNECTIONS_LAYER_PIECE))
            body = key.substring(ConstructEditorSetting.CONNECTIONS_LAYER_PIECE.length());
        else if (key.startsWith(ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR))
            body = key.substring(ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR.length(),
                    key.indexOf(ConstructEditorSetting.CONNECTIONS_LAYER_SEPARATOR,
                            ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR.length()));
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

    private static String findConnectorName(String key) {

        if (key == null || !key.startsWith(ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR))
            return null;

        return key.substring(
                key.indexOf(
                        ConstructEditorSetting.CONNECTIONS_LAYER_SEPARATOR,
                        ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR.length())
                        + 1);
    }

    // Labels \\

    private static String toPieceKey(ConnectionsPieceStruct connectionsPieceStruct) {
        return ConstructEditorSetting.CONNECTIONS_LAYER_PIECE + connectionsPieceStruct.getSerial();
    }

    private static String toConnectorKey(ConnectionsPieceStruct connectionsPieceStruct, String connectorName) {
        return ConstructEditorSetting.CONNECTIONS_LAYER_CONNECTOR + connectionsPieceStruct.getSerial()
                + ConstructEditorSetting.CONNECTIONS_LAYER_SEPARATOR + connectorName;
    }

    private static String toPieceLabel(ConnectionsPieceStruct connectionsPieceStruct) {
        return connectionsPieceStruct.getConstructName() + ConstructEditorSetting.CONNECTIONS_LABEL_SEPARATOR
                + connectionsPieceStruct.getX() + ", " + connectionsPieceStruct.getY() + ", "
                + connectionsPieceStruct.getZ() + ConstructEditorSetting.CONNECTIONS_LABEL_SEPARATOR
                + connectionsPieceStruct.getQuarterTurns() * ConstructEditorSetting.CONNECTIONS_DEGREES_PER_TURN
                + ConstructEditorSetting.CONNECTIONS_LABEL_TURNS;
    }

    private static String toConnectorLabel(ConstructConnectorStruct constructConnectorStruct) {

        String role = constructConnectorStruct.getRole() == ConstructConnectorRole.EXIT
                ? ConstructEditorSetting.CONNECTIONS_LABEL_EXIT
                : ConstructEditorSetting.CONNECTIONS_LABEL_ENTRANCE;

        return role + constructConnectorStruct.getName() + ConstructEditorSetting.CONNECTIONS_LABEL_SEPARATOR
                + constructConnectorStruct.getSocket();
    }

    // Status \\

    public void setStatusMessage(String message) {

        this.statusMessage = message;
        editorMessageManager.report(message);
        this.revision++;
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    public ObjectArrayList<ConnectionsPieceStruct> getPieces() {
        return pieces;
    }

    public ConnectionsPieceStruct getPickedPiece() {
        return findPiece(layerKey);
    }

    public String describePicked() {

        ConnectionsPieceStruct connectionsPieceStruct = findPiece(layerKey);

        return connectionsPieceStruct != null ? toPieceLabel(connectionsPieceStruct) : "";
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}

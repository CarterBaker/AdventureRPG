package editor.bootstrap.cameraplannerpipeline.cameraplannermanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.cameraplannerpipeline.CameraPlannerSetting;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CameraPlannerManager extends ManagerPackage {

    /*
     * Owns the camera planner's shared design, the camera the World Editor
     * stands wherever its Place tool clicks while it places cameras: the
     * name it is told apart by, each new camera taking the next free number,
     * and its view, the height above the ground it looks out from and its
     * yaw and pitch. A placed, selected or picked
     * camera is edited from then on: every change to its name or view, and
     * every move to exact coordinates, is applied to it live through the
     * World Editor, and it is pinned through PlayerManager, so the main menu
     * of every Preview tab looks out from it as it is edited. Every camera
     * of the active world is listed to pick from; the main menu picks one of
     * them at random each time it opens. Deselect lets the camera go, and
     * every preview with it.
     */

    // Internal
    private WorldManager worldManager;
    private PlayerManager playerManager;
    private WorldEditorManager worldEditorManager;
    private ToolManager toolManager;
    private TabManager tabManager;
    private EditorMessageManager editorMessageManager;
    private CameraPlannerRowBranch cameraPlannerRowBranch;

    // Design
    private String name;
    private float height;
    private float yaw;
    private float pitch;

    // World
    private WorldHandle worldHandle;
    private WorldPlacementStruct editedWorldPlacementStruct;
    private int shownPlacementRevision;

    // Cameras
    private ObjectArrayList<WorldPlacementStruct> cameras;

    // Status
    private String statusMessage;
    private int revision;
    private int rowRevision;

    // Scratch
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.cameraPlannerRowBranch = create(CameraPlannerRowBranch.class);

        // Design
        this.name = CameraPlannerSetting.CAMERA_PLANNER_DEFAULT_NAME;
        this.height = CameraPlannerSetting.CAMERA_PLANNER_DEFAULT_HEIGHT;
        this.yaw = CameraPlannerSetting.CAMERA_PLANNER_DEFAULT_YAW;
        this.pitch = CameraPlannerSetting.CAMERA_PLANNER_DEFAULT_PITCH;

        // World
        this.shownPlacementRevision = EngineSetting.INDEX_NOT_FOUND;

        // Cameras
        this.cameras = new ObjectArrayList<>();

        // Scratch
        this.statusStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.playerManager = get(PlayerManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.toolManager = get(ToolManager.class);
        this.tabManager = get(TabManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        syncWorld();
        syncPlacements();
    }

    private void syncWorld() {

        WorldHandle openWorldHandle = worldEditorManager.getOpenWorldHandle();

        if (openWorldHandle == worldHandle)
            return;

        this.worldHandle = openWorldHandle;
        setEditedPlacement(null);
        this.shownPlacementRevision = EngineSetting.INDEX_NOT_FOUND;
        notifyChanged();
    }

    private void syncPlacements() {

        int placementRevision = worldManager.getPlacementRevision();

        if (placementRevision == shownPlacementRevision)
            return;

        this.shownPlacementRevision = placementRevision;

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        cameras.clear();

        for (int i = 0; i < placements.length; i++)
            if (placements[i].getKind() == WorldPlacementKind.CAMERA)
                cameras.add(placements[i]);

        if (editedWorldPlacementStruct != null && !cameras.contains(editedWorldPlacementStruct))
            detach();

        rowRevision++;
        notifyChanged();
    }

    // Actions \\

    public void runAction(String actionKey, WindowInstance windowInstance) {
        switch (actionKey) {
            case CameraPlannerSetting.CAMERA_PLANNER_ACTION_PLACE -> place();
            case CameraPlannerSetting.CAMERA_PLANNER_ACTION_PREVIEW -> preview(windowInstance);
            case CameraPlannerSetting.CAMERA_PLANNER_ACTION_DESELECT -> detach();
            case CameraPlannerSetting.CAMERA_PLANNER_ACTION_REMOVE -> removeEditedPlacement();
            default -> throwException("The camera planner has no action \"" + actionKey + "\"");
        }
    }

    // Placing \\

    private void place() {

        worldEditorManager.showCameras();

        if (toolManager.getCanvas() == ToolCanvas.CAMERAS)
            toolManager.selectTool(EditorTool.PLACE);

        setStatusMessage(CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_PLACING);
    }

    public WorldPlacementStruct createNewPlacement(long worldX, long worldZ) {

        int number = cameras.size() + 1;

        while (isNameTaken(toDefaultName(number)))
            number++;

        this.name = toDefaultName(number);

        return createPlacement(worldX, worldZ);
    }

    private String toDefaultName(int number) {
        return CameraPlannerSetting.CAMERA_PLANNER_DEFAULT_NAME + CameraPlannerSetting.CAMERA_PLANNER_NAME_SEPARATOR
                + number;
    }

    private boolean isNameTaken(String cameraName) {

        for (int i = 0; i < cameras.size(); i++)
            if (cameras.get(i).getName().equals(cameraName))
                return true;

        return false;
    }

    private WorldPlacementStruct createPlacement(long worldX, long worldZ) {
        return new WorldPlacementStruct(
                WorldPlacementKind.CAMERA,
                name,
                "",
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                worldX,
                worldZ,
                0,
                height,
                yaw,
                pitch);
    }

    // Preview \\

    private void preview(WindowInstance windowInstance) {

        tabManager.openPreview(windowInstance.getGLWindow());
        setStatusMessage(
                CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_PREVIEWING
                        + (
                                editedWorldPlacementStruct != null
                                        ? editedWorldPlacementStruct.getName()
                                        : CameraPlannerSetting.CAMERA_PLANNER_PREVIEW_RANDOM));
    }

    // Selection \\

    public void selectCamera(int index) {

        if (index < 0 || index >= cameras.size())
            return;

        worldEditorManager.showCameras();
        editPlacement(cameras.get(index));
    }

    public void editPlacement(WorldPlacementStruct worldPlacementStruct) {

        loadDesign(worldPlacementStruct);
        setEditedPlacement(worldPlacementStruct);
        rowRevision++;
        setStatusMessage(CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_EDITING + worldPlacementStruct.getName());
    }

    public void detach() {

        if (editedWorldPlacementStruct == null)
            return;

        setEditedPlacement(null);
        rowRevision++;
        setStatusMessage(CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_RELEASED);
    }

    private void setEditedPlacement(WorldPlacementStruct worldPlacementStruct) {

        this.editedWorldPlacementStruct = worldPlacementStruct;
        playerManager.pinMenuCamera(worldPlacementStruct);
    }

    private void loadDesign(WorldPlacementStruct worldPlacementStruct) {

        this.name = worldPlacementStruct.getName();
        this.height = worldPlacementStruct.getHeight();
        this.yaw = worldPlacementStruct.getYaw();
        this.pitch = worldPlacementStruct.getPitch();
    }

    private boolean requireEditedPlacement() {

        if (editedWorldPlacementStruct != null)
            return true;

        setStatusMessage(CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_NOTHING_EDITED);

        return false;
    }

    public void removeEditedPlacement() {

        if (!requireEditedPlacement())
            return;

        WorldPlacementStruct removedWorldPlacementStruct = editedWorldPlacementStruct;
        String refusal = worldEditorManager.removePlacement(removedWorldPlacementStruct);

        if (refusal != null) {
            setStatusMessage(refusal);
            return;
        }

        setEditedPlacement(null);
        rowRevision++;
        setStatusMessage(CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_REMOVED + removedWorldPlacementStruct.getName());
    }

    // View \\

    void stepHeight(int step) {

        this.height = clampHeight(height + step * CameraPlannerSetting.CAMERA_PLANNER_HEIGHT_STEP);
        applyDesign();
    }

    void stepYaw(int step) {

        this.yaw = wrapYaw(yaw + step * CameraPlannerSetting.CAMERA_PLANNER_YAW_STEP);
        applyDesign();
    }

    void stepPitch(int step) {

        this.pitch = clampPitch(pitch + step * CameraPlannerSetting.CAMERA_PLANNER_PITCH_STEP);
        applyDesign();
    }

    boolean isNameValid(String text) {
        return !text.trim().isEmpty();
    }

    boolean isValueValid(String text) {
        try {
            return Float.isFinite(Float.parseFloat(text.trim()));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    void setName(String text) {

        if (!isNameValid(text))
            return;

        this.name = text.trim();
        applyDesign();
    }

    void setHeight(String text) {

        if (!isValueValid(text))
            return;

        this.height = clampHeight(Float.parseFloat(text.trim()));
        applyDesign();
    }

    void setYaw(String text) {

        if (!isValueValid(text))
            return;

        this.yaw = wrapYaw(Float.parseFloat(text.trim()));
        applyDesign();
    }

    void setPitch(String text) {

        if (!isValueValid(text))
            return;

        this.pitch = clampPitch(Float.parseFloat(text.trim()));
        applyDesign();
    }

    String getName() {
        return name;
    }

    float getHeight() {
        return height;
    }

    float getYaw() {
        return yaw;
    }

    float getPitch() {
        return pitch;
    }

    String formatHeight() {
        return formatValue(height);
    }

    String formatYaw() {
        return formatValue(yaw);
    }

    String formatPitch() {
        return formatValue(pitch);
    }

    private float clampHeight(float value) {
        return Math.max(0f, Math.min(WorldSetting.MENU_CAMERA_HEIGHT_MAX, value));
    }

    private float wrapYaw(float value) {

        float wrapped = value % WorldSetting.MENU_CAMERA_YAW_TURN;

        wrapped = wrapped < 0f ? wrapped + WorldSetting.MENU_CAMERA_YAW_TURN : wrapped;

        return wrapped < WorldSetting.MENU_CAMERA_YAW_TURN ? wrapped : 0f;
    }

    private float clampPitch(float value) {
        return Math.max(
                -EngineSetting.CAMERA_MAX_PITCH_DEGREES,
                Math.min(EngineSetting.CAMERA_MAX_PITCH_DEGREES, value));
    }

    // Placement \\

    boolean isCoordinateValid(String text) {

        if (editedWorldPlacementStruct == null)
            return false;

        try {
            Long.parseLong(text.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    void setEditedX(String text) {
        if (isCoordinateValid(text))
            reportMove(applyDesignAt(Long.parseLong(text.trim()), editedWorldPlacementStruct.getWorldZ()));
    }

    void setEditedZ(String text) {
        if (isCoordinateValid(text))
            reportMove(applyDesignAt(editedWorldPlacementStruct.getWorldX(), Long.parseLong(text.trim())));
    }

    void stepEdited(int stepsX, int stepsZ) {
        if (editedWorldPlacementStruct != null)
            reportMove(applyDesignAt(
                    editedWorldPlacementStruct.getWorldX() + stepsX,
                    editedWorldPlacementStruct.getWorldZ() + stepsZ));
    }

    private void reportMove(String refusal) {
        setStatusMessage(refusal != null ? refusal : CameraPlannerSetting.CAMERA_PLANNER_MESSAGE_MOVED);
    }

    String formatEditedX() {
        return editedWorldPlacementStruct != null ? Long.toString(editedWorldPlacementStruct.getWorldX()) : "";
    }

    String formatEditedZ() {
        return editedWorldPlacementStruct != null ? Long.toString(editedWorldPlacementStruct.getWorldZ()) : "";
    }

    // Design \\

    private void applyDesign() {

        if (editedWorldPlacementStruct == null) {
            notifyChanged();
            return;
        }

        String refusal = applyDesignAt(editedWorldPlacementStruct.getWorldX(), editedWorldPlacementStruct.getWorldZ());

        if (refusal == null)
            return;

        loadDesign(editedWorldPlacementStruct);
        setStatusMessage(refusal);
    }

    private String applyDesignAt(long worldX, long worldZ) {

        WorldPlacementStruct designWorldPlacementStruct = createPlacement(worldX, worldZ);
        String refusal = worldEditorManager.replacePlacement(editedWorldPlacementStruct, designWorldPlacementStruct);

        if (refusal == null)
            setEditedPlacement(designWorldPlacementStruct);

        rowRevision++;
        notifyChanged();

        return refusal;
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    public String getStatusText() {

        statusStringBuilder.setLength(0);
        statusStringBuilder.append(describeDesign());

        if (statusMessage != null)
            statusStringBuilder.append(CameraPlannerSetting.CAMERA_PLANNER_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    public String describeDesign() {
        return name + CameraPlannerSetting.CAMERA_PLANNER_STATUS_SEPARATOR + describeView();
    }

    private String describeView() {
        return CameraPlannerSetting.CAMERA_PLANNER_STATUS_HEIGHT + formatValue(height)
                + CameraPlannerSetting.CAMERA_PLANNER_STATUS_YAW + formatValue(yaw)
                + CameraPlannerSetting.CAMERA_PLANNER_STATUS_PITCH + formatValue(pitch);
    }

    public String describePlacement(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementStruct.getName() + CameraPlannerSetting.CAMERA_PLANNER_STATUS_COLUMN_X
                + worldPlacementStruct.getWorldX() + CameraPlannerSetting.CAMERA_PLANNER_STATUS_Z
                + worldPlacementStruct.getWorldZ();
    }

    public String describeCount() {
        return cameras.isEmpty()
                ? CameraPlannerSetting.CAMERA_PLANNER_STATUS_NONE
                : CameraPlannerSetting.CAMERA_PLANNER_STATUS_COUNT + cameras.size();
    }

    private String formatValue(float value) {
        return String.format(CameraPlannerSetting.CAMERA_PLANNER_VALUE_FORMAT, value);
    }

    // Accessible \\

    public CameraPlannerRowBranch getRows() {
        return cameraPlannerRowBranch;
    }

    public boolean isEditing() {
        return editedWorldPlacementStruct != null;
    }

    public ObjectArrayList<WorldPlacementStruct> getCameras() {
        return cameras;
    }

    public boolean isEdited(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementStruct == editedWorldPlacementStruct;
    }

    public int getRevision() {
        return revision;
    }

    public int getRowRevision() {
        return rowRevision;
    }
}

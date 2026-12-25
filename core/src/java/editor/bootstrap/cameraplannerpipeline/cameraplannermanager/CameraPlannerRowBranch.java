package editor.bootstrap.cameraplannerpipeline.cameraplannermanager;

import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.cameraplannerpipeline.CameraPlannerSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CameraPlannerRowBranch extends BranchPackage implements PropertyRowSource {

    /*
     * Lists the camera being edited in the Properties tab, or the next one to be placed while none is: its name, its
     * height, yaw and pitch, and where it stands once it does.
     */

    // Internal
    private CameraPlannerManager cameraPlannerManager;

    // Internal \\

    @Override
    protected void get() {
        this.cameraPlannerManager = get(CameraPlannerManager.class);
    }

    // Rows \\

    @Override
    public int getRowRevision() {
        return cameraPlannerManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return cameraPlannerManager.isEditing()
                ? CameraPlannerSetting.CAMERA_PLANNER_ROWS_TITLE
                : CameraPlannerSetting.CAMERA_PLANNER_ROWS_TITLE_NEXT;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.text(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_NAME,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_NAME,
                cameraPlannerManager.getName()));
        rows.add(CharacterViewRowStruct.ranged(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_HEIGHT,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_HEIGHT,
                cameraPlannerManager.formatHeight(),
                cameraPlannerManager.getHeight(),
                0f,
                WorldSetting.MENU_CAMERA_HEIGHT_MAX,
                CameraPlannerSetting.CAMERA_PLANNER_HEIGHT_STEP));
        rows.add(CharacterViewRowStruct.ranged(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_YAW,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_YAW,
                cameraPlannerManager.formatYaw(),
                cameraPlannerManager.getYaw(),
                0f,
                WorldSetting.MENU_CAMERA_YAW_TURN,
                CameraPlannerSetting.CAMERA_PLANNER_YAW_STEP));
        rows.add(CharacterViewRowStruct.ranged(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_PITCH,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_PITCH,
                cameraPlannerManager.formatPitch(),
                cameraPlannerManager.getPitch(),
                -EngineSetting.CAMERA_MAX_PITCH_DEGREES,
                EngineSetting.CAMERA_MAX_PITCH_DEGREES,
                CameraPlannerSetting.CAMERA_PLANNER_PITCH_STEP));

        if (!cameraPlannerManager.isEditing())
            return;

        rows.add(CharacterViewRowStruct.number(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_X,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_X,
                cameraPlannerManager.formatEditedX()));
        rows.add(CharacterViewRowStruct.number(
                CameraPlannerSetting.CAMERA_PLANNER_KEY_Z,
                CameraPlannerSetting.CAMERA_PLANNER_LABEL_Z,
                cameraPlannerManager.formatEditedZ()));
    }

    @Override
    public void stepRow(String key, int steps) {
        switch (key) {
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_HEIGHT -> cameraPlannerManager.stepHeight(steps);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_YAW -> cameraPlannerManager.stepYaw(steps);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_PITCH -> cameraPlannerManager.stepPitch(steps);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_X -> cameraPlannerManager.stepEdited(steps, 0);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_Z -> cameraPlannerManager.stepEdited(0, steps);
            default -> throwException("The camera planner has no value to step: \"" + key + "\"");
        }
    }

    // Text \\

    @Override
    public String getRowText(String key) {
        return switch (key) {
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_NAME -> cameraPlannerManager.getName();
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_HEIGHT -> cameraPlannerManager.formatHeight();
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_YAW -> cameraPlannerManager.formatYaw();
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_PITCH -> cameraPlannerManager.formatPitch();
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_X -> cameraPlannerManager.formatEditedX();
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_Z -> cameraPlannerManager.formatEditedZ();
            default -> "";
        };
    }

    @Override
    public boolean isRowTextValid(String key, String text) {
        return switch (key) {
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_NAME -> cameraPlannerManager.isNameValid(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_X, CameraPlannerSetting.CAMERA_PLANNER_KEY_Z ->
                    cameraPlannerManager.isCoordinateValid(text);
            default -> cameraPlannerManager.isValueValid(text);
        };
    }

    @Override
    public void setRowText(String key, String text) {
        switch (key) {
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_NAME -> cameraPlannerManager.setName(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_HEIGHT -> cameraPlannerManager.setHeight(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_YAW -> cameraPlannerManager.setYaw(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_PITCH -> cameraPlannerManager.setPitch(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_X -> cameraPlannerManager.setEditedX(text);
            case CameraPlannerSetting.CAMERA_PLANNER_KEY_Z -> cameraPlannerManager.setEditedZ(text);
            default -> throwException("The camera planner has no value to type: \"" + key + "\"");
        }
    }
}

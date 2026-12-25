package editor.bootstrap.itemeditorpipeline.itemeditormanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class ItemEditorFrameSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * What this window's camera frames: the active item's model, however
     * many blocks it spans, about the middle of its blocks and held in a
     * sphere reaching their corners, so a larger or smaller model frames the
     * same.
     */

    // Internal
    private ItemEditorManager itemEditorManager;

    // Internal \\

    @Override
    protected void get() {
        this.itemEditorManager = get(ItemEditorManager.class);
    }

    // Accessible \\

    @Override
    public boolean isShown() {
        return itemEditorManager.getActiveDocument() != null;
    }

    @Override
    public float getCenter(int axis) {

        SubVoxelModelStruct subVoxelModelStruct = getModel();

        return EngineSetting.HALF * switch (axis) {
            case EngineSetting.AXIS_X -> subVoxelModelStruct.getBlocksX();
            case EngineSetting.AXIS_Y -> subVoxelModelStruct.getBlocksY();
            default -> subVoxelModelStruct.getBlocksZ();
        };
    }

    @Override
    public boolean takesOrthographic() {
        return true;
    }

    @Override
    public float getBoundingRadius() {

        SubVoxelModelStruct subVoxelModelStruct = getModel();
        float x = subVoxelModelStruct.getBlocksX();
        float y = subVoxelModelStruct.getBlocksY();
        float z = subVoxelModelStruct.getBlocksZ();

        return EngineSetting.HALF * (float) Math.sqrt(x * x + y * y + z * z);
    }

    private SubVoxelModelStruct getModel() {
        return itemEditorManager.getActiveDocument().getModel();
    }
}

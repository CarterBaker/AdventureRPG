package editor.bootstrap.tabpipeline.util;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class TabDragLayoutStruct extends StructPackage {

    /*
     * Pure rect math for drop zone positioning. Computes the screen-space
     * origin and dimensions of the half-panel a tab would occupy after a
     * directed split into a given leaf, or the whole leaf when it would stack
     * there. No allocation, no state.
     */

    // Zone Rect \\

    public float zoneX(float leafX, float leafW, DropZone zone) {

        if (zone == DropZone.RIGHT)
            return leafX + leafW * EngineSetting.HALF;

        return leafX;
    }

    public float zoneY(float leafY, float leafH, DropZone zone) {

        if (zone == DropZone.BOTTOM)
            return leafY + leafH * EngineSetting.HALF;

        return leafY;
    }

    public float zoneW(float leafW, DropZone zone) {

        if (zone == DropZone.LEFT || zone == DropZone.RIGHT)
            return leafW * EngineSetting.HALF;

        return leafW;
    }

    public float zoneH(float leafH, DropZone zone) {

        if (zone == DropZone.TOP || zone == DropZone.BOTTOM)
            return leafH * EngineSetting.HALF;

        return leafH;
    }
}
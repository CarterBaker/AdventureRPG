package application.bootstrap.shipwrightpipeline.util;

import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector4;

public class ShipwrightViewUtility extends EngineUtility {

    /*
     * The one way the drafting table and the easel place a quad of their
     * paper material over a window rectangle: the rectangle, in window pixels
     * from the bottom left, given as its corners in clip space.
     */

    // View \\

    public static void toViewRect(
            float left,
            float bottom,
            float width,
            float height,
            WindowInstance windowInstance,
            Vector4 out) {

        float windowWidth = windowInstance.getWidth();
        float windowHeight = windowInstance.getHeight();

        out.set(
                left / windowWidth * EngineSetting.CLIP_SPACE_SPAN - 1f,
                bottom / windowHeight * EngineSetting.CLIP_SPACE_SPAN - 1f,
                (left + width) / windowWidth * EngineSetting.CLIP_SPACE_SPAN - 1f,
                (bottom + height) / windowHeight * EngineSetting.CLIP_SPACE_SPAN - 1f);
    }
}

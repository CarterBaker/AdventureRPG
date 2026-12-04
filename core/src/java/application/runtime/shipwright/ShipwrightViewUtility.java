package application.runtime.shipwright;

import application.kernel.windowpipeline.window.WindowInstance;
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
            WindowInstance window,
            Vector4 out) {

        float windowWidth = window.getWidth();
        float windowHeight = window.getHeight();

        out.set(
                left / windowWidth * 2f - 1f,
                bottom / windowHeight * 2f - 1f,
                (left + width) / windowWidth * 2f - 1f,
                (bottom + height) / windowHeight * 2f - 1f);
    }
}

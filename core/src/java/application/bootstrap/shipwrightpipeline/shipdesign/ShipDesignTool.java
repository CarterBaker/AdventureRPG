package application.bootstrap.shipwrightpipeline.shipdesign;

import application.bootstrap.imagepipeline.util.ImageStroke;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;

public enum ShipDesignTool {

    /*
     * What the easel's cursor does to the layer picked: the Brush lays the colour chosen with the brush in use, Erase
     * wears the layer clear with it, Fill lays the colour over every texel joined to the one struck and alike, and Pick
     * takes the colour seen under the cursor as the colour chosen. A tool that strokes names the stroke it lays.
     */

    BRUSH(ShipwrightSetting.SHIP_DESIGN_TOOL_BRUSH, ImageStroke.PAINT),
    ERASE(ShipwrightSetting.SHIP_DESIGN_TOOL_ERASE, ImageStroke.ERASE),
    FILL(ShipwrightSetting.SHIP_DESIGN_TOOL_FILL, null),
    PICK(ShipwrightSetting.SHIP_DESIGN_TOOL_PICK, null);

    // Values
    public static final ShipDesignTool[] VALUES = values();

    // Identity
    private final String title;

    // Stroke
    private final ImageStroke stroke;

    // Constructor \\

    ShipDesignTool(String title, ImageStroke stroke) {

        // Identity
        this.title = title;

        // Stroke
        this.stroke = stroke;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public ImageStroke getStroke() {
        return stroke;
    }

    public boolean isStroking() {
        return stroke != null;
    }
}

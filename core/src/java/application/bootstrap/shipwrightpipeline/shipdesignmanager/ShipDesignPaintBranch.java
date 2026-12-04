package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class ShipDesignPaintBranch extends BranchPackage {

    /*
     * Paints the layer picked of the design on an easel at its cursor, with
     * the code the Image Editor paints with: a stroke lays the colour chosen
     * from the design palette with the brush in use in the Brushes, never
     * blending, so a soft tip dithers rather than mixing a colour the palette
     * lacks, and Erase wears the layer clear; Fill lays the colour over every
     * texel joined to the one struck and alike; Pick takes the colour seen
     * there, laid over the white ground, as the palette entry nearest it.
     * Every stroke and fill is one step of the design's history.
     */

    // Internal
    private ImageManager imageManager;
    private BrushManager brushManager;

    // Scratch — main thread only
    private ImageBrushStruct brush;

    // Base \\

    @Override
    protected void create() {
        this.brush = new ImageBrushStruct();
    }

    @Override
    protected void get() {
        this.imageManager = get(ImageManager.class);
        this.brushManager = get(BrushManager.class);
    }

    // Strokes \\

    // The tool in hand put to work at the cursor, or Erase whatever is in hand: a stroke begun, a fill or a pick
    void begin(ShipDesignSessionInstance session, boolean erasing) {

        end(session);

        ShipDesignTool tool = erasing ? ShipDesignTool.ERASE : session.getTool();
        ImageDocumentInstance layer = resolveLayer(session.getLayered());
        int x = session.getCursorX();
        int y = session.getCursorY();

        switch (tool) {

            case FILL -> {
                int before = layer.getRevision();
                imageManager.fill(layer, x, y, resolveColor(session));
                imageManager.recordStep(session.getLayered(), layer, before);
            }

            case PICK -> session.setColorIndex(ImageColorUtility.quantize(
                    ImageColorUtility.over(EngineSetting.SHIP_DESIGN_GROUND,
                            session.getLayered().getStack().getComposite().getPixel(x, y), 1f),
                    EngineSetting.SHIP_DESIGN_PALETTE));

            default -> {
                brush.set(
                        brushManager.getActiveBrush(),
                        tool.getStroke(),
                        session.getBrushSize(),
                        EngineSetting.SHIP_DESIGN_BRUSH_STRENGTH,
                        0f,
                        false);
                brush.setTransparent(true);
                brush.setColor(resolveColor(session));
                session.beginStroke(layer);
                imageManager.beginStroke(layer, x, y, brush);
            }
        }
    }

    // The stroke under way carried on to the cursor
    void carry(ShipDesignSessionInstance session) {
        if (session.isStroking())
            imageManager.continueStroke(session.getStrokeDocument(), session.getCursorX(), session.getCursorY(), brush);
    }

    // The stroke under way ended as one step of the design's history
    void end(ShipDesignSessionInstance session) {

        if (!session.isStroking())
            return;

        ImageDocumentInstance document = session.getStrokeDocument();

        imageManager.endStroke(document);
        imageManager.recordStep(session.getLayered(), document, session.getStrokeRevision());
        session.endStroke();
    }

    // Utility \\

    private static ImageDocumentInstance resolveLayer(ImageLayeredInstance layered) {

        ImageLayerStackStruct stack = layered.getStack();

        return stack.getLayer(stack.getActiveLayer());
    }

    // The colour chosen, its palette entry opaque
    private static int resolveColor(ShipDesignSessionInstance session) {
        return ImageColorUtility.toPaletteColor(EngineSetting.SHIP_DESIGN_PALETTE[session.getColorIndex()]);
    }
}

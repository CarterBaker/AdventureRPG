package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import engine.root.BranchPackage;

class ShipDesignPaintBranch extends BranchPackage {

    /*
     * Paints the layer picked of the design on an easel at its cursor, with the code the Image Editor paints with: a
     * stroke lays the colour chosen from the design palette with the brush in use in the Brushes, never blending, so a
     * soft tip dithers rather than mixing a colour the palette lacks, and Erase wears the layer clear; Fill lays the
     * colour over every texel joined to the one struck and alike; Pick takes the colour seen there, laid over the white
     * ground, as the palette entry nearest it. Every stroke and fill is one step of the design's history.
     */

    // Internal
    private ImageManager imageManager;
    private BrushManager brushManager;

    // Brush
    private ImageBrushStruct imageBrushStruct;

    // Internal \\

    @Override
    protected void create() {
        this.imageBrushStruct = new ImageBrushStruct();
    }

    @Override
    protected void get() {

        this.imageManager = get(ImageManager.class);
        this.brushManager = get(BrushManager.class);
    }

    // Strokes \\

    void begin(ShipDesignSessionInstance shipDesignSessionInstance, boolean erasing) {

        end(shipDesignSessionInstance);

        ShipDesignTool tool = erasing ? ShipDesignTool.ERASE : shipDesignSessionInstance.getTool();
        ImageDocumentInstance layerImageDocumentInstance = resolveLayer(shipDesignSessionInstance.getLayered());
        int x = shipDesignSessionInstance.getCursorX();
        int y = shipDesignSessionInstance.getCursorY();

        switch (tool) {

            case FILL -> {
                int before = layerImageDocumentInstance.getRevision();

                imageManager.fill(layerImageDocumentInstance, x, y, resolveColor(shipDesignSessionInstance));
                imageManager.recordStep(shipDesignSessionInstance.getLayered(), layerImageDocumentInstance, before);
            }

            case PICK -> shipDesignSessionInstance.setColorIndex(ImageColorUtility.quantize(
                    ImageColorUtility.over(ShipwrightSetting.SHIP_DESIGN_GROUND,
                            shipDesignSessionInstance.getLayered().getStack().getComposite().getPixel(x, y), 1f),
                    ShipwrightSetting.SHIP_DESIGN_PALETTE));

            default -> {
                imageBrushStruct.set(
                        brushManager.getActiveBrush(),
                        tool.getStroke(),
                        shipDesignSessionInstance.getBrushSize(),
                        ShipwrightSetting.SHIP_DESIGN_BRUSH_STRENGTH,
                        0f,
                        false);
                imageBrushStruct.setTransparent(true);
                imageBrushStruct.setColor(resolveColor(shipDesignSessionInstance));
                shipDesignSessionInstance.beginStroke(layerImageDocumentInstance);
                imageManager.beginStroke(layerImageDocumentInstance, x, y, imageBrushStruct);
            }
        }
    }

    void carry(ShipDesignSessionInstance shipDesignSessionInstance) {
        if (shipDesignSessionInstance.isStroking())
            imageManager.continueStroke(shipDesignSessionInstance.getStrokeDocument(),
                    shipDesignSessionInstance.getCursorX(), shipDesignSessionInstance.getCursorY(), imageBrushStruct);
    }

    void end(ShipDesignSessionInstance shipDesignSessionInstance) {

        if (!shipDesignSessionInstance.isStroking())
            return;

        ImageDocumentInstance imageDocumentInstance = shipDesignSessionInstance.getStrokeDocument();

        imageManager.endStroke(imageDocumentInstance);
        imageManager.recordStep(shipDesignSessionInstance.getLayered(), imageDocumentInstance,
                shipDesignSessionInstance.getStrokeRevision());
        shipDesignSessionInstance.endStroke();
    }

    // Utility \\

    private static ImageDocumentInstance resolveLayer(ImageLayeredInstance imageLayeredInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        return imageLayerStackInstance.getLayer(imageLayerStackInstance.getActiveLayer());
    }

    private static int resolveColor(ShipDesignSessionInstance shipDesignSessionInstance) {
        return ImageColorUtility
                .toPaletteColor(ShipwrightSetting.SHIP_DESIGN_PALETTE[shipDesignSessionInstance.getColorIndex()]);
    }
}

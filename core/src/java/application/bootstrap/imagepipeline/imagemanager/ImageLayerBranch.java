package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class ImageLayerBranch extends BranchPackage {

    /*
     * Lays a layered image flat, a rectangle at a time, the one way every
     * editor's layers combine. Where the base keeps its own alpha the base
     * is taken as it is and each layer shown above it colours it by its
     * alpha and opacity; otherwise the image starts clear and every layer
     * shown, the base included, is laid over what is below it by its alpha
     * and opacity.
     */

    // Composite \\

    void composite(ImageLayerStackStruct imageLayerStackStruct, int minX, int minY, int maxX, int maxY) {

        Pixmap composite = imageLayerStackStruct.getComposite();
        boolean baseAlphaKept = imageLayerStackStruct.isBaseAlphaKept();
        int first = baseAlphaKept ? 1 : 0;

        for (int y = minY; y <= maxY; y++)
            for (int x = minX; x <= maxX; x++) {

                int flat = baseAlphaKept ? imageLayerStackStruct.getLayer(0).getPixmap().getPixel(x, y) : 0;

                for (int l = first; l < imageLayerStackStruct.getLayerCount(); l++) {

                    if (!imageLayerStackStruct.isLayerVisible(l))
                        continue;

                    int over = imageLayerStackStruct.getLayer(l).getPixmap().getPixel(x, y);

                    flat = baseAlphaKept
                            ? ImageColorUtility.mix(
                                    flat,
                                    over | EngineSetting.PACKED_COLOR_CHANNEL_MASK,
                                    (over & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                                            / EngineSetting.COLOR_CHANNEL_BYTE_MAX
                                            * imageLayerStackStruct.getOpacity(l),
                                    false)
                            : ImageColorUtility.over(flat, over, imageLayerStackStruct.getOpacity(l));
                }

                composite.drawPixel(x, y, flat);
            }
    }
}

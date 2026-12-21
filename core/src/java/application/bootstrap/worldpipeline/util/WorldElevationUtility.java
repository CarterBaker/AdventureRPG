package application.bootstrap.worldpipeline.util;

import java.io.File;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;

public final class WorldElevationUtility extends EngineUtility {

    /*
     * Reads a world's height layer, the grey image beside its world image that
     * raises and lowers the ground the biome field shapes. A pixel's level is
     * its red channel: neutral is no elevation, the darkest level -1 and the
     * brightest 1. Positions read the layer through a cubic B-spline over the
     * four by four pixels around them, wrapping both ways on a torus and
     * reading across the image faces on a globe,
     * so painted levels become broad, smooth slopes rather than steps. The
     * layer's file is the world image's name with the height suffix, in the
     * same folder and format.
     */

    // File \\

    public static File resolveHeightLayerFile(File worldFile) {
        return new File(
                worldFile.getParentFile(),
                FileUtility.getFileName(worldFile) + WorldSetting.WORLD_HEIGHT_LAYER_SUFFIX
                        + EngineSetting.EXTENSION_SEPARATOR + FileUtility.getExtension(worldFile));
    }

    public static boolean isHeightLayerFile(File file) {
        return FileUtility.getFileName(file).endsWith(WorldSetting.WORLD_HEIGHT_LAYER_SUFFIX);
    }

    public static Pixmap createNeutralLayer(int width, int height) {

        Pixmap layer = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        int neutral = toLayerColor(WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL);

        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                layer.drawPixel(x, y, neutral);

        return layer;
    }

    // Level \\

    public static int toLayerColor(int level) {
        return (level << EngineSetting.PACKED_COLOR_ALPHA_SHIFT)
                | (level << (Byte.SIZE * EngineSetting.HALVES_PER_WHOLE))
                | (level << Byte.SIZE)
                | EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    public static int toLevel(int layerColor) {
        return layerColor >>> EngineSetting.PACKED_COLOR_ALPHA_SHIFT;
    }

    public static float toElevation(int level) {

        int offset = level - WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL;

        return offset >= 0
                ? offset / (float) (WorldSetting.WORLD_HEIGHT_LAYER_MAX_LEVEL
                        - WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL)
                : offset / (float) WorldSetting.WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL;
    }

    // Sample \\

    // Any thread
    public static float sampleElevation(SurfacePointStruct surfacePointStruct) {

        WorldHandle worldHandle = surfacePointStruct.getWorldHandle();
        Pixmap layer = worldHandle.getHeightLayer();

        if (surfacePointStruct.isGlobe()) {

            GlobeTexelStruct globeTexelStruct = surfacePointStruct.getTexel();

            return sampleSpline(
                    layer, globeTexelStruct.getX() - EngineSetting.HALF_DOUBLE, globeTexelStruct.getY()
                    - EngineSetting.HALF_DOUBLE, globeTexelStruct.getFace(), layer.getHeight(),
                    surfacePointStruct.getTexelScratch());
        }

        double blocksPerPixel = EngineSetting.CHUNKS_PER_PIXEL * (double) EngineSetting.CHUNK_SIZE;

        return sampleSpline(
                layer, surfacePointStruct.getX() / blocksPerPixel
                - EngineSetting.HALF_DOUBLE, surfacePointStruct.getZ() / blocksPerPixel
                - EngineSetting.HALF_DOUBLE, -1, 0, null);
    }

    private static float sampleSpline(
            Pixmap layer,
            double latticeX,
            double latticeZ,
            int face,
            int faceTexels,
            GlobeTexelStruct globeTexelStruct) {

        int width = layer.getWidth();
        int height = layer.getHeight();
        int baseX = (int) Math.floor(latticeX) - 1;
        int baseZ = (int) Math.floor(latticeZ) - 1;
        float tx = (float) (latticeX - Math.floor(latticeX));
        float tz = (float) (latticeZ - Math.floor(latticeZ));

        float elevation = 0f;

        for (int j = 0; j < WorldSetting.WORLD_ELEVATION_SPLINE_TAPS; j++) {

            float row = 0f;

            for (int i = 0; i < WorldSetting.WORLD_ELEVATION_SPLINE_TAPS; i++) {

                int pixelX;
                int pixelZ;

                if (face >= 0) {

                    long pixel =
                            GlobeUtility.resolveImagePixel(faceTexels, face, baseX + i, baseZ + j, globeTexelStruct);

                    pixelX = Coordinate2Long.unpackX(pixel);
                    pixelZ = Coordinate2Long.unpackY(pixel);
                } else {
                    pixelX = Math.floorMod(baseX + i, width);
                    pixelZ = Math.floorMod(baseZ + j, height);
                }

                row += CurveUtility.cubicBSplineWeight(i, tx) * toElevation(toLevel(layer.getPixel(pixelX, pixelZ)));
            }

            elevation += row * CurveUtility.cubicBSplineWeight(j, tz);
        }

        return elevation;
    }
}

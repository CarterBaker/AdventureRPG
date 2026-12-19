package application.bootstrap.imagepipeline.util;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagemap.MapGenerateScratchStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public class MapGenerateUtility extends EngineUtility {

    /*
     * Turns an image into its material maps the way a map generator does,
     * on float images held in a scratch, rows top first: the height is the
     * image's brightness with the forms larger than the detail size taken
     * away (a high pass), softened, stretched by its contrast and turned over
     * when dark is high; displacement is the height about its mid level and
     * bump the finest detail alone; the normal is the height's slope (Sobel)
     * bent by the strength, green up for OpenGL and down for DirectX;
     * occlusion and cavity darken where the height sits below its blurred
     * surroundings, widely and closely; curvature is the height's Laplacian,
     * ridges bright and creases dark; thickness is bright where the
     * surroundings sit low; roughness rises from its base where the image is
     * dark and glossiness is its inverse; metallic and tint are one value;
     * the specular colour runs from the dielectric level to the image's
     * colour as metallic rises and diffuse loses what metal takes; emissive
     * keeps the image's colour where it is brighter than the threshold; and
     * opacity is the image's alpha or brightness, cut when asked. Blurs are
     * two passes of a running box, so their cost holds whatever the radius,
     * and edges clamp. Nothing allocates.
     */

    // Height \\

    public static void toLuminance(int[] rgba, float[] out, int count) {
        for (int i = 0; i < count; i++)
            out[i] = toChannel(rgba[i], EngineSetting.RGBA_RED_OFFSET) * EngineSetting.SKY_LUMINANCE_R
                    + toChannel(rgba[i], EngineSetting.RGBA_GREEN_OFFSET) * EngineSetting.SKY_LUMINANCE_G
                    + toChannel(rgba[i], EngineSetting.RGBA_BLUE_OFFSET) * EngineSetting.SKY_LUMINANCE_B;
    }

    public static void resolveHeight(
            float[] luminance,
            float[] height,
            float[] blurred,
            float[] scratch,
            int width,
            int rows,
            int detailRadius,
            int softRadius,
            float contrast,
            boolean invert) {

        int count = width * rows;

        blur(luminance, blurred, scratch, width, rows, detailRadius);

        for (int i = 0; i < count; i++) {

            float value = (luminance[i] - blurred[i]) * contrast + EngineSetting.HALF;

            height[i] = invert ? 1f - value : value;
        }

        if (softRadius > 0) {
            blur(height, blurred, scratch, width, rows, softRadius);
            System.arraycopy(blurred, 0, height, 0, count);
        }

        for (int i = 0; i < count; i++)
            height[i] = Math.clamp(height[i], 0f, 1f);
    }

    // Normal \\

    public static void resolveNormal(float[] height, int width, int rows, int x, int y, float strength, float[] out) {

        float left = sample(height, width, rows, x - 1, y);
        float right = sample(height, width, rows, x + 1, y);
        float upLeft = sample(height, width, rows, x - 1, y - 1);
        float up = sample(height, width, rows, x, y - 1);
        float upRight = sample(height, width, rows, x + 1, y - 1);
        float downLeft = sample(height, width, rows, x - 1, y + 1);
        float down = sample(height, width, rows, x, y + 1);
        float downRight = sample(height, width, rows, x + 1, y + 1);

        float slopeX = (upRight + ImageSetting.IMAGE_SOBEL_CENTER_WEIGHT * right + downRight)
                - (upLeft + ImageSetting.IMAGE_SOBEL_CENTER_WEIGHT * left + downLeft);
        float slopeDown = (downLeft + ImageSetting.IMAGE_SOBEL_CENTER_WEIGHT * down + downRight)
                - (upLeft + ImageSetting.IMAGE_SOBEL_CENTER_WEIGHT * up + upRight);
        float nx = -slopeX * strength;
        float ny = slopeDown * strength;
        float length = (float) Math.sqrt(nx * nx + ny * ny + 1f);

        out[EngineSetting.AXIS_X] = nx / length * EngineSetting.HALF + EngineSetting.HALF;
        out[EngineSetting.AXIS_Y] = ny / length * EngineSetting.HALF + EngineSetting.HALF;
        out[EngineSetting.AXIS_Z] = 1f / length * EngineSetting.HALF + EngineSetting.HALF;
    }

    // Occlusion \\

    public static void resolveOcclusion(
            float[] height,
            float[] occlusion,
            float[] scratch,
            int width,
            int rows,
            int radius,
            float strength) {

        blur(height, occlusion, scratch, width, rows, radius);

        int count = width * rows;
        float scale = strength * ImageSetting.IMAGE_OCCLUSION_STRENGTH_SCALE;

        for (int i = 0; i < count; i++)
            occlusion[i] = Math.clamp(1f - Math.max(0f, occlusion[i] - height[i]) * scale, 0f, 1f);
    }

    // Roughness \\

    public static float resolveRoughness(float luminance, float base, float variation) {
        return Math.clamp(base + (EngineSetting.HALF - luminance) * variation * EngineSetting.SIGNED_UNIT_SPAN, 0f, 1f);
    }

    // Blur \\

    public static void blur(float[] in, float[] out, float[] scratch, int width, int rows, int radius) {

        if (radius <= 0) {
            System.arraycopy(in, 0, out, 0, width * rows);
            return;
        }

        boxRows(in, scratch, width, rows, radius);
        boxColumns(scratch, out, width, rows, radius);
        boxRows(out, scratch, width, rows, radius);
        boxColumns(scratch, out, width, rows, radius);
    }

    private static void boxRows(float[] in, float[] out, int width, int rows, int radius) {

        float share = 1f / (radius * EngineSetting.RADIUS_SIDES + 1);

        for (int y = 0; y < rows; y++) {

            int base = y * width;
            float sum = 0f;

            for (int k = -radius; k <= radius; k++)
                sum += in[base + Math.clamp(k, 0, width - 1)];

            for (int x = 0; x < width; x++) {
                out[base + x] = sum * share;
                sum += in[base + Math.min(x + radius + 1, width - 1)] - in[base + Math.max(x - radius, 0)];
            }
        }
    }

    private static void boxColumns(float[] in, float[] out, int width, int rows, int radius) {

        float share = 1f / (radius * EngineSetting.RADIUS_SIDES + 1);

        for (int x = 0; x < width; x++) {

            float sum = 0f;

            for (int k = -radius; k <= radius; k++)
                sum += in[Math.clamp(k, 0, rows - 1) * width + x];

            for (int y = 0; y < rows; y++) {
                out[y * width + x] = sum * share;
                sum += in[Math.min(y + radius + 1, rows - 1) * width + x] - in[Math.max(y - radius, 0) * width + x];
            }
        }
    }

    // Generators \\

    public static void generateNormal(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {
        writeNormal(mapGenerateScratchStruct, settings, out, false);
    }

    public static void generateNormalDirectX(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {
        writeNormal(mapGenerateScratchStruct, settings, out, true);
    }

    private static void writeNormal(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out,
            boolean greenDown) {

        int width = mapGenerateScratchStruct.getWidth();
        int rows = mapGenerateScratchStruct.getRows();
        float[] normal = mapGenerateScratchStruct.getNormal();
        float strength = MapGenerateOption.NORMAL_STRENGTH.get(settings);

        resolveHeight(mapGenerateScratchStruct, settings);

        for (int y = 0; y < rows; y++)
            for (int x = 0; x < width; x++) {
                resolveNormal(mapGenerateScratchStruct.getHeight(), width, rows, x, y, strength, normal);
                out[y * width + x] = toColor(
                        normal[EngineSetting.AXIS_X],
                        greenDown ? 1f - normal[EngineSetting.AXIS_Y] : normal[EngineSetting.AXIS_Y],
                        normal[EngineSetting.AXIS_Z]);
            }
    }

    public static void generateHeight(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {

        resolveHeight(mapGenerateScratchStruct, settings);
        writeGreys(mapGenerateScratchStruct.getHeight(), out, mapGenerateScratchStruct.getCount());
    }

    public static void generateDisplacement(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {

        float[] height = mapGenerateScratchStruct.getHeight();
        float offset = MapGenerateOption.MID_LEVEL.get(settings) - EngineSetting.HALF;

        resolveHeight(mapGenerateScratchStruct, settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++)
            out[i] = toGrey(height[i] + offset);
    }

    public static void generateBump(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {

        float[] luminance = mapGenerateScratchStruct.getLuminance();
        float[] work = mapGenerateScratchStruct.getWork();
        float contrast = MapGenerateOption.HEIGHT_CONTRAST.get(settings);
        boolean invert = MapGenerateOption.HEIGHT_INVERT.isOn(settings);

        blur(
                luminance,
                work,
                mapGenerateScratchStruct.getScratch(),
                mapGenerateScratchStruct.getWidth(),
                mapGenerateScratchStruct.getRows(),
                Math.round(MapGenerateOption.BUMP_DETAIL.get(settings)));

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++) {
            float value = (luminance[i] - work[i]) * contrast + EngineSetting.HALF;

            out[i] = toGrey(invert ? 1f - value : value);
        }
    }

    public static void generateOcclusion(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {
        writeOcclusion(mapGenerateScratchStruct, settings, out, MapGenerateOption.OCCLUSION_RADIUS.get(settings));
    }

    public static void generateCavity(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {
        writeOcclusion(mapGenerateScratchStruct, settings, out, MapGenerateOption.CAVITY_RADIUS.get(settings));
    }

    private static void writeOcclusion(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out,
            float radius) {

        resolveHeight(mapGenerateScratchStruct, settings);
        resolveOcclusion(
                mapGenerateScratchStruct.getHeight(),
                mapGenerateScratchStruct.getWork(),
                mapGenerateScratchStruct.getScratch(),
                mapGenerateScratchStruct.getWidth(),
                mapGenerateScratchStruct.getRows(),
                Math.max(1, Math.round(radius)),
                MapGenerateOption.OCCLUSION_STRENGTH.get(settings));
        writeGreys(mapGenerateScratchStruct.getWork(), out, mapGenerateScratchStruct.getCount());
    }

    public static void generateCurvature(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {

        int width = mapGenerateScratchStruct.getWidth();
        int rows = mapGenerateScratchStruct.getRows();
        float[] height = mapGenerateScratchStruct.getHeight();
        float strength = MapGenerateOption.CURVATURE_STRENGTH.get(settings);

        resolveHeight(mapGenerateScratchStruct, settings);

        for (int y = 0; y < rows; y++)
            for (int x = 0; x < width; x++) {

                float around = sample(height, width, rows, x - 1, y) + sample(height, width, rows, x + 1, y)
                        + sample(height, width, rows, x, y - 1) + sample(height, width, rows, x, y + 1);

                out[y * width + x] = toGrey(EngineSetting.HALF
                        + (height[y * width + x] * ImageSetting.IMAGE_LAPLACIAN_NEIGHBOURS - around) * strength);
            }
    }

    public static void generateThickness(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {

        float[] work = mapGenerateScratchStruct.getWork();

        resolveHeight(mapGenerateScratchStruct, settings);
        blur(
                mapGenerateScratchStruct.getHeight(),
                work,
                mapGenerateScratchStruct.getScratch(),
                mapGenerateScratchStruct.getWidth(),
                mapGenerateScratchStruct.getRows(),
                Math.round(MapGenerateOption.THICKNESS_RADIUS.get(settings)));

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++)
            out[i] = toGrey(1f - work[i]);
    }

    public static void generateRoughness(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {
        writeRoughness(mapGenerateScratchStruct, settings, out, false);
    }

    public static void generateGlossiness(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {
        writeRoughness(mapGenerateScratchStruct, settings, out, true);
    }

    private static void writeRoughness(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out,
            boolean glossy) {

        float[] luminance = mapGenerateScratchStruct.getLuminance();
        float base = MapGenerateOption.ROUGHNESS_BASE.get(settings);
        float variation = MapGenerateOption.ROUGHNESS_VARIATION.get(settings);
        boolean invert = MapGenerateOption.HEIGHT_INVERT.isOn(settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++) {
            float roughness = resolveRoughness(invert ? 1f - luminance[i] : luminance[i], base, variation);

            out[i] = toGrey(glossy ? 1f - roughness : roughness);
        }
    }

    public static void generateMetallic(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {
        writeLevel(MapGenerateOption.METALLIC.get(settings), out, mapGenerateScratchStruct.getCount());
    }

    public static void generateTint(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {
        writeLevel(MapGenerateOption.TINT_AMOUNT.get(settings), out, mapGenerateScratchStruct.getCount());
    }

    public static void generateSpecular(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {

        int[] pixels = mapGenerateScratchStruct.getPixels();
        float dielectric = MapGenerateOption.SPECULAR_LEVEL.get(settings)
                * ImageSetting.MAP_GENERATE_MAX_DIELECTRIC_SPECULAR;
        float metallic = MapGenerateOption.METALLIC.get(settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++)
            out[i] = toColor(
                    dielectric + (toChannel(pixels[i], EngineSetting.RGBA_RED_OFFSET) - dielectric) * metallic,
                    dielectric + (toChannel(pixels[i], EngineSetting.RGBA_GREEN_OFFSET) - dielectric) * metallic,
                    dielectric + (toChannel(pixels[i], EngineSetting.RGBA_BLUE_OFFSET) - dielectric) * metallic);
    }

    public static void generateDiffuse(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {

        int[] pixels = mapGenerateScratchStruct.getPixels();
        float kept = 1f - MapGenerateOption.METALLIC.get(settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++)
            out[i] = toColor(
                    toChannel(pixels[i], EngineSetting.RGBA_RED_OFFSET) * kept,
                    toChannel(pixels[i], EngineSetting.RGBA_GREEN_OFFSET) * kept,
                    toChannel(pixels[i], EngineSetting.RGBA_BLUE_OFFSET) * kept);
    }

    public static void generateEmissive(
            MapGenerateScratchStruct mapGenerateScratchStruct,
            float[] settings,
            int[] out) {

        int[] pixels = mapGenerateScratchStruct.getPixels();
        float[] luminance = mapGenerateScratchStruct.getLuminance();
        float threshold = MapGenerateOption.GLOW_THRESHOLD.get(settings);
        float softness = Math.max(
                MapGenerateOption.GLOW_SOFTNESS.get(settings), ImageSetting.MAP_GENERATE_MIN_GLOW_SOFTNESS);
        float strength = MapGenerateOption.GLOW_STRENGTH.get(settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++) {

            float t = Math.clamp(
                    (luminance[i] - threshold + softness) / (softness * EngineSetting.RADIUS_SIDES), 0f, 1f);
            float glow = CurveUtility.smoothstep(t) * strength;

            out[i] = toColor(
                    toChannel(pixels[i], EngineSetting.RGBA_RED_OFFSET) * glow,
                    toChannel(pixels[i], EngineSetting.RGBA_GREEN_OFFSET) * glow,
                    toChannel(pixels[i], EngineSetting.RGBA_BLUE_OFFSET) * glow);
        }
    }

    public static void generateOpacity(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out) {

        int[] pixels = mapGenerateScratchStruct.getPixels();
        float[] luminance = mapGenerateScratchStruct.getLuminance();
        boolean fromBrightness = MapGenerateOption.OPACITY_FROM_BRIGHTNESS.isOn(settings);
        float cutoff = MapGenerateOption.OPACITY_CUTOFF.get(settings);
        boolean invert = MapGenerateOption.HEIGHT_INVERT.isOn(settings);

        for (int i = 0; i < mapGenerateScratchStruct.getCount(); i++) {

            float read = fromBrightness ? luminance[i] : toChannel(pixels[i], EngineSetting.RGBA_ALPHA_OFFSET);
            float opacity = invert ? 1f - read : read;

            out[i] = toGrey(cutoff > 0f ? (opacity >= cutoff ? 1f : 0f) : opacity);
        }
    }

    private static void resolveHeight(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings) {
        resolveHeight(
                mapGenerateScratchStruct.getLuminance(),
                mapGenerateScratchStruct.getHeight(),
                mapGenerateScratchStruct.getBlurred(),
                mapGenerateScratchStruct.getScratch(),
                mapGenerateScratchStruct.getWidth(),
                mapGenerateScratchStruct.getRows(),
                Math.max(1, Math.round(MapGenerateOption.HEIGHT_DETAIL.get(settings))),
                Math.round(MapGenerateOption.HEIGHT_SOFTNESS.get(settings)),
                MapGenerateOption.HEIGHT_CONTRAST.get(settings),
                MapGenerateOption.HEIGHT_INVERT.isOn(settings));
    }

    private static void writeGreys(float[] values, int[] out, int count) {
        for (int i = 0; i < count; i++)
            out[i] = toGrey(values[i]);
    }

    private static void writeLevel(float value, int[] out, int count) {

        int grey = toGrey(value);

        for (int i = 0; i < count; i++)
            out[i] = grey;
    }

    // Utility \\

    private static float sample(float[] values, int width, int rows, int x, int y) {
        return values[Math.clamp(y, 0, rows - 1) * width + Math.clamp(x, 0, width - 1)];
    }

    public static float toChannel(int rgba, int channel) {
        return (rgba >>> toShift(channel) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
    }

    public static int toGrey(float value) {
        return toColor(value, value, value);
    }

    public static int toColor(float r, float g, float b) {
        return toByte(r) << toShift(EngineSetting.RGBA_RED_OFFSET)
                | toByte(g) << toShift(EngineSetting.RGBA_GREEN_OFFSET)
                | toByte(b) << toShift(EngineSetting.RGBA_BLUE_OFFSET)
                | EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    private static int toByte(float value) {
        return Math.round(Math.clamp(value, 0f, 1f) * EngineSetting.COLOR_CHANNEL_BYTE_MAX);
    }

    private static int toShift(int channel) {
        return (EngineSetting.COLOR_CHANNEL_COUNT - 1 - channel) * Byte.SIZE;
    }
}

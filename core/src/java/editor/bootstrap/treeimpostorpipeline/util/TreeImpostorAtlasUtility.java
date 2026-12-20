package editor.bootstrap.treeimpostorpipeline.util;

import java.nio.ByteBuffer;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.treeimpostorpipeline.TreeImpostorSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.matrices.Matrix4;

public final class TreeImpostorAtlasUtility extends EngineUtility {

    /*
     * The geometry and texels of an impostor bake. Every frame across and
     * down of the hemi-octahedral atlas stands for the direction its centre
     * decodes to, the inverse of TreeImpostor.glsl's encoding, and is seen
     * along it by an orthographic camera framed on the shared tree's sphere,
     * its right the world's up crossed with that direction and its up that
     * direction crossed with its right, as the game's quad is laid. A frame
     * read back (BGRA, rows bottom first) is copied into the atlas as RGBA.
     * Before compressing, every texel the tree leaves empty takes the colour
     * of a covered neighbour, a few rings out, so filtering never draws a
     * dark fringe, and each smaller level averages the covered texels of the
     * four beneath it, its coverage their mean. Every level is then BC7, from
     * the whole atlas down to one texel.
     */

    // Directions \\

    public static void resolveDirection(int frameX, int frameY, float[] out) {

        int frames = WorldSetting.TREE_IMPOSTOR_FRAMES;
        float u = (frameX + EngineSetting.CELL_CENTER_OFFSET) / frames * EngineSetting.SIGNED_UNIT_SPAN - 1f;
        float v = (frameY + EngineSetting.CELL_CENTER_OFFSET) / frames * EngineSetting.SIGNED_UNIT_SPAN - 1f;
        float x = (u + v) * EngineSetting.HALF;
        float z = (u - v) * EngineSetting.HALF;
        float y = 1f - Math.abs(x) - Math.abs(z);
        float length = (float) Math.sqrt(x * x + y * y + z * z);

        out[EngineSetting.AXIS_X] = x / length;
        out[EngineSetting.AXIS_Y] = y / length;
        out[EngineSetting.AXIS_Z] = z / length;
    }

    public static void writeViewProjection(float[] direction, float centerY, float radius, Matrix4 out) {

        float dx = direction[EngineSetting.AXIS_X];
        float dy = direction[EngineSetting.AXIS_Y];
        float dz = direction[EngineSetting.AXIS_Z];
        float rightX = dz;
        float rightZ = -dx;
        float across = (float) Math.sqrt(rightX * rightX + rightZ * rightZ);

        if (across < TreeImpostorSetting.TREE_IMPOSTOR_MIN_ACROSS) {
            rightX = 1f;
            rightZ = 0f;
        } else {
            rightX /= across;
            rightZ /= across;
        }

        float upX = dy * rightZ;
        float upY = dz * rightX - dx * rightZ;
        float upZ = -dy * rightX;
        float scale = 1f / radius;

        out.set(
                rightX * scale, 0f, rightZ * scale, 0f,
                upX * scale, upY * scale, upZ * scale, -upY * centerY * scale,
                -dx * scale, -dy * scale, -dz * scale, dy * centerY * scale,
                0f, 0f, 0f, 1f);
    }

    // Frames \\

    public static void copyFrame(ByteBuffer bgra, byte[] atlas, int frameX, int frameY) {

        int texels = WorldSetting.TREE_IMPOSTOR_FRAME_TEXELS;
        int atlasTexels = WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS;
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;

        for (int row = 0; row < texels; row++)
            for (int column = 0; column < texels; column++) {

                int from = (row * texels + column) * channels;
                int to = ((frameY * texels + row) * atlasTexels + frameX * texels + column) * channels;

                atlas[to + EngineSetting.RGBA_RED_OFFSET] = bgra.get(from + EngineSetting.BGRA_RED_OFFSET);
                atlas[to + EngineSetting.RGBA_GREEN_OFFSET] = bgra.get(from + EngineSetting.BGRA_GREEN_OFFSET);
                atlas[to + EngineSetting.RGBA_BLUE_OFFSET] = bgra.get(from + EngineSetting.BGRA_BLUE_OFFSET);
                atlas[to + EngineSetting.RGBA_ALPHA_OFFSET] = bgra.get(from + EngineSetting.BGRA_ALPHA_OFFSET);
            }
    }

    // Compression \\

    public static void dilate(byte[] albedo, byte[] normal, boolean[] covered, boolean[] scratch) {

        int size = WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS;
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;

        for (int texel = 0; texel < covered.length; texel++)
            covered[texel] =
                    (albedo[texel * channels + EngineSetting.RGBA_ALPHA_OFFSET] & EngineSetting.UNSIGNED_BYTE_MASK) > 0;

        for (int ring = 0; ring < TreeImpostorSetting.TREE_IMPOSTOR_DILATE_RINGS; ring++) {

            System.arraycopy(covered, 0, scratch, 0, covered.length);

            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++) {

                    int texel = y * size + x;

                    if (scratch[texel])
                        continue;

                    int source = findCoveredNeighbour(scratch, x, y, size);

                    if (source == EngineSetting.INDEX_NOT_FOUND)
                        continue;

                    for (int channel = 0; channel < EngineSetting.COLOR_RGB_CHANNEL_COUNT; channel++) {
                        albedo[texel * channels + channel] = albedo[source * channels + channel];
                        normal[texel * channels + channel] = normal[source * channels + channel];
                    }

                    covered[texel] = true;
                }
        }
    }

    private static int findCoveredNeighbour(boolean[] covered, int x, int y, int size) {

        if (x > 0 && covered[y * size + x - 1])
            return y * size + x - 1;

        if (x + 1 < size && covered[y * size + x + 1])
            return y * size + x + 1;

        if (y > 0 && covered[(y - 1) * size + x])
            return (y - 1) * size + x;

        if (y + 1 < size && covered[(y + 1) * size + x])
            return (y + 1) * size + x;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public static byte[] compress(
            byte[] map,
            byte[] albedo,
            boolean coverageChannel,
            TextureCompressionScratchStruct textureCompressionScratchStruct) {

        int size = WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS;
        byte[] out = new byte[TextureCompressionUtility.getChainBytes(size)];
        byte[] level = map.clone();
        byte[] levelCoverage = albedo.clone();
        int offset = 0;

        for (int edge = size; edge >= 1; edge >>= 1) {

            TextureCompressionUtility.encodeBC7(level, edge, edge, out, offset, textureCompressionScratchStruct);
            offset += TextureCompressionUtility.getLevelBytes(edge, edge);

            if (edge == 1)
                break;

            byte[] smaller =
                    new byte[(edge / EngineSetting.HALVES_PER_WHOLE) * (edge / EngineSetting.HALVES_PER_WHOLE)
                    * EngineSetting.COLOR_CHANNEL_COUNT];
            byte[] smallerCoverage = new byte[smaller.length];

            downsample(level, levelCoverage, edge, smaller, smallerCoverage, coverageChannel);
            level = smaller;
            levelCoverage = smallerCoverage;
        }

        return out;
    }

    private static void downsample(
            byte[] level,
            byte[] coverage,
            int edge,
            byte[] smaller,
            byte[] smallerCoverage,
            boolean coverageChannel) {

        int half = edge / EngineSetting.HALVES_PER_WHOLE;
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;

        for (int y = 0; y < half; y++)
            for (int x = 0; x < half; x++) {

                float weight = 0f;
                float alpha = 0f;
                float red = 0f;
                float green = 0f;
                float blue = 0f;

                for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

                    int texel = ((y * EngineSetting.HALVES_PER_WHOLE + (corner >> 1)) * edge
                            + x * EngineSetting.HALVES_PER_WHOLE + (corner & 1)) * channels;
                    float covered =
                            (coverage[texel + EngineSetting.RGBA_ALPHA_OFFSET] & EngineSetting.UNSIGNED_BYTE_MASK)
                            / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
                    float texelWeight = Math.max(covered, TreeImpostorSetting.TREE_IMPOSTOR_EMPTY_WEIGHT);

                    red += (level[texel + EngineSetting.RGBA_RED_OFFSET] & EngineSetting.UNSIGNED_BYTE_MASK)
                            * texelWeight;
                    green += (level[texel + EngineSetting.RGBA_GREEN_OFFSET] & EngineSetting.UNSIGNED_BYTE_MASK)
                            * texelWeight;
                    blue += (level[texel + EngineSetting.RGBA_BLUE_OFFSET] & EngineSetting.UNSIGNED_BYTE_MASK)
                            * texelWeight;

                    weight += texelWeight;
                    alpha += covered;
                }

                int to = (y * half + x) * channels;
                int meanAlpha =
                        Math.round(alpha / RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.COLOR_CHANNEL_BYTE_MAX);

                smaller[to + EngineSetting.RGBA_RED_OFFSET] = (byte) Math.round(red / weight);
                smaller[to + EngineSetting.RGBA_GREEN_OFFSET] = (byte) Math.round(green / weight);
                smaller[to + EngineSetting.RGBA_BLUE_OFFSET] = (byte) Math.round(blue / weight);

                smaller[to + EngineSetting.RGBA_ALPHA_OFFSET] = coverageChannel
                        ? (byte) meanAlpha
                        : (byte) EngineSetting.UNSIGNED_BYTE_MAX;
                smallerCoverage[to + EngineSetting.RGBA_ALPHA_OFFSET] = (byte) meanAlpha;
            }
    }
}

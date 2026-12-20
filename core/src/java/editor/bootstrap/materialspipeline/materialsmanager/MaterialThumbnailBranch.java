package editor.bootstrap.materialspipeline.materialsmanager;

import java.nio.ByteBuffer;
import java.util.Arrays;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

class MaterialThumbnailBranch extends BranchPackage {

    /*
     * Makes the thumbnail every material of the Materials tab is listed with,
     * as Substance and Blender show a material library: the material's albedo
     * image read from its pack once, shrunk by averaging every texel that
     * falls in each thumbnail texel, and uploaded as an editor texture kept
     * for as long as the editor runs. The image itself is let go at once, so
     * only the small textures stay. Thumbnails are made one call at a time,
     * so the tab builds them a few a frame instead of reading every pack
     * image in one stall.
     */

    // Internal
    private TextureManager textureManager;
    private MaterialSampleBranch materialSampleBranch;

    // Thumbnails
    private Object2IntOpenHashMap<String> materialName2Thumbnail;

    // Scratch
    private ByteBuffer texels;
    private long[] sums;

    // Internal \\

    @Override
    protected void create() {

        int texelCount = MaterialsSetting.MATERIALS_THUMBNAIL_SIZE * MaterialsSetting.MATERIALS_THUMBNAIL_SIZE;

        // Thumbnails
        this.materialName2Thumbnail = new Object2IntOpenHashMap<>();

        // Scratch
        this.texels = BufferUtility.newByteBuffer(texelCount * EngineSetting.COLOR_CHANNEL_COUNT);
        this.sums = new long[texelCount * (EngineSetting.COLOR_CHANNEL_COUNT + 1)];
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.materialSampleBranch = get(MaterialSampleBranch.class);
    }

    @Override
    protected void dispose() {

        for (int texture : materialName2Thumbnail.values())
            textureManager.deleteTexture2D(texture);

        materialName2Thumbnail.clear();
    }

    // Draw \\

    private void shrink(Pixmap image) {

        int size = MaterialsSetting.MATERIALS_THUMBNAIL_SIZE;
        int channels = EngineSetting.COLOR_CHANNEL_COUNT;
        int stride = channels + 1;
        int width = image.getWidth();
        int height = image.getHeight();

        Arrays.fill(sums, 0L);

        for (int y = 0; y < Math.max(height, size); y++)
            for (int x = 0; x < Math.max(width, size); x++) {

                int rgba = image.getPixel(x * width / Math.max(width, size), y * height / Math.max(height, size));
                int cell = ((size - 1 - y * size / Math.max(height, size)) * size + x * size / Math.max(width, size))
                        * stride;

                int channelMask = EngineSetting.PACKED_COLOR_CHANNEL_MASK;

                sums[cell + EngineSetting.RGBA_RED_OFFSET] += rgba >>> EngineSetting.RGBA_RED_SHIFT;
                sums[cell + EngineSetting.RGBA_GREEN_OFFSET] += (rgba >>> EngineSetting.RGBA_GREEN_SHIFT) & channelMask;
                sums[cell + EngineSetting.RGBA_BLUE_OFFSET] += (rgba >>> EngineSetting.RGBA_BLUE_SHIFT) & channelMask;
                sums[cell + EngineSetting.RGBA_ALPHA_OFFSET] += rgba & channelMask;
                sums[cell + channels]++;
            }

        image.dispose();
        texels.clear();

        for (int cell = 0; cell < size * size; cell++) {

            long count = Math.max(1L, sums[cell * stride + channels]);

            for (int c = 0; c < channels; c++)
                texels.put((byte) (sums[cell * stride + c] / count));
        }

        texels.flip();
    }

    // Accessible \\

    boolean hasThumbnail(String materialName) {
        return materialName2Thumbnail.containsKey(materialName);
    }

    int resolveThumbnail(String materialName) {

        if (materialName2Thumbnail.containsKey(materialName))
            return materialName2Thumbnail.getInt(materialName);

        int size = MaterialsSetting.MATERIALS_THUMBNAIL_SIZE;
        int texture = textureManager.createTexture2D(
                size, size, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_LINEAR);

        shrink(materialSampleBranch.readMap(materialName, MaterialsSetting.MATERIALS_THUMBNAIL_MAP));
        textureManager.updateTexture2D(texture, 0, 0, size, size, texels);
        materialName2Thumbnail.put(materialName, texture);

        return texture;
    }
}

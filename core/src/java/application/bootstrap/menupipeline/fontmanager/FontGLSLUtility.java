package application.bootstrap.menupipeline.fontmanager;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;

import org.lwjgl.BufferUtils;

import application.bootstrap.menupipeline.MenuSetting;
import engine.graphics.gl.GL30;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

class FontGLSLUtility extends EngineUtility {

    /*
     * GL30 texture array upload for the font pipeline. A font is a single-layer array holding only how much of each
     * pixel its glyphs cover, one byte each, since the color comes from the label. GL_LINEAR instead of GL_NEAREST
     * because fonts are not pixel art, and glyphs are drawn once at the size of a title, with a short chain of halved
     * copies for the small text of the menus. Package-private — only FontManager internals may call these.
     */

    // GPU Upload \\

    static int pushTextureArray(BufferedImage[] layers) {

        int depth = layers.length;

        if (depth == 0)
            throwException("[GLSLUtility] No layers provided for font texture array");

        BufferedImage first = layers[0];
        int width = first.getWidth();
        int height = first.getHeight();

        if (!(EngineContext.gl20 instanceof GL30))
            throwException("[GLSLUtility] GL30 required for texture arrays");

        GL30 gl30 = (GL30) EngineContext.gl20;

        int handle = EngineContext.gl20.glGenTexture();

        if (handle == 0)
            throwException("[GLSLUtility] Failed to generate GPU handle for font texture array");

        EngineContext.gl20.glBindTexture(EngineSetting.GL_TEXTURE_2D_ARRAY, handle);

        gl30.glTexImage3D(
                EngineSetting.GL_TEXTURE_2D_ARRAY,
                0,
                EngineSetting.GL_R8,
                width, height, depth,
                0,
                EngineSetting.GL_RED,
                EngineSetting.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);

        for (int layer = 0; layer < depth; layer++)
            gl30.glTexSubImage3D(
                    EngineSetting.GL_TEXTURE_2D_ARRAY,
                    0,
                    0, 0, layer,
                    width, height, 1,
                    EngineSetting.GL_RED,
                    EngineSetting.GL_UNSIGNED_BYTE,
                    readCoverage(layers[layer]));

        EngineContext.gl20.glTexParameteri(EngineSetting.GL_TEXTURE_2D_ARRAY, EngineSetting.GL_TEXTURE_MAX_LEVEL,
                MenuSetting.FONT_MIP_MAX_LEVEL);
        gl30.glGenerateMipmap(EngineSetting.GL_TEXTURE_2D_ARRAY);
        EngineContext.gl20.glTexParameteri(EngineSetting.GL_TEXTURE_2D_ARRAY, EngineSetting.GL_TEXTURE_MIN_FILTER,
                EngineSetting.GL_LINEAR_MIPMAP_LINEAR);
        EngineContext.gl20.glTexParameteri(EngineSetting.GL_TEXTURE_2D_ARRAY, EngineSetting.GL_TEXTURE_MAG_FILTER,
                EngineSetting.GL_LINEAR);
        EngineContext.gl20.glTexParameteri(EngineSetting.GL_TEXTURE_2D_ARRAY, EngineSetting.GL_TEXTURE_WRAP_S,
                EngineSetting.GL_CLAMP_TO_EDGE);
        EngineContext.gl20.glTexParameteri(EngineSetting.GL_TEXTURE_2D_ARRAY, EngineSetting.GL_TEXTURE_WRAP_T,
                EngineSetting.GL_CLAMP_TO_EDGE);

        EngineContext.gl20.glBindTexture(EngineSetting.GL_TEXTURE_2D_ARRAY, 0);

        return handle;
    }

    private static ByteBuffer readCoverage(BufferedImage layer) {

        int width = layer.getWidth();
        int[] row = new int[width];
        ByteBuffer coverage = BufferUtils.createByteBuffer(width * layer.getHeight());

        for (int y = 0; y < layer.getHeight(); y++) {

            layer.getRGB(0, y, width, 1, row, 0, width);

            for (int x = 0; x < width; x++)
                coverage.put((byte) (row[x] >>> EngineSetting.PACKED_COLOR_ALPHA_SHIFT));
        }

        return coverage.flip();
    }
}
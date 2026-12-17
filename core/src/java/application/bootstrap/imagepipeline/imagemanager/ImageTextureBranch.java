package application.bootstrap.imagepipeline.imagemanager;

import java.nio.ByteBuffer;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.memory.BufferUtility;

class ImageTextureBranch extends BranchPackage {

    /*
     * Main thread — keeps each image's GPU texture current. A texture is made
     * the first time a view asks for one, filled whole, and from then on only
     * the rows a frame's changes span are uploaded, once per frame however
     * many views draw it. Texels are nearest-filtered, so pixels stay crisp
     * at any zoom.
     */

    // Internal
    private TextureManager textureManager;

    // Internal \\

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    // Upload \\

    void upload(ImageDocumentInstance imageDocumentInstance) {

        if (!imageDocumentInstance.isTextureRequested())
            return;

        ImageRegionStruct imageRegionStruct = imageDocumentInstance.getUploadRegion();

        if (imageDocumentInstance.getTexture() == 0) {

            imageDocumentInstance.setTexture(textureManager.createTexture2D(
                    imageDocumentInstance.getWidth(),
                    imageDocumentInstance.getHeight(),
                    EngineSetting.GL_CLAMP_TO_EDGE,
                    EngineSetting.GL_NEAREST));

            imageRegionStruct.include(0, 0);
            imageRegionStruct.include(imageDocumentInstance.getWidth() - 1, imageDocumentInstance.getHeight() - 1);
        }

        if (imageRegionStruct.isEmpty())
            return;

        int rowBytes = imageDocumentInstance.getWidth() * EngineSetting.COLOR_CHANNEL_COUNT;
        int offset = imageRegionStruct.getMinY() * rowBytes;
        int length = imageRegionStruct.getHeight() * rowBytes;
        ByteBuffer pixels = imageDocumentInstance.getPixmap().getPixels().duplicate();
        ByteBuffer rows = BufferUtility.newByteBuffer(length);

        pixels.clear();
        pixels.position(offset).limit(offset + length);
        rows.put(pixels);

        textureManager.updateTexture2D(
                imageDocumentInstance.getTexture(),
                0,
                imageRegionStruct.getMinY(),
                imageDocumentInstance.getWidth(),
                imageRegionStruct.getHeight(),
                rows);
        imageRegionStruct.clear();
    }

    // Dispose \\

    void delete(ImageDocumentInstance imageDocumentInstance) {
        if (imageDocumentInstance.getTexture() != 0)
            textureManager.deleteTexture2D(imageDocumentInstance.getTexture());
    }
}

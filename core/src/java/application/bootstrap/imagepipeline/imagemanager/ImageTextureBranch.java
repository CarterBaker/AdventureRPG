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
     * the pixels a frame's changes span are uploaded, once per frame however
     * many views draw it. Texels are nearest-filtered, so pixels stay crisp at
     * any zoom.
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

        ByteBuffer pixels = BufferUtility.newByteBuffer(
                imageRegionStruct.getWidth() * imageRegionStruct.getHeight() * EngineSetting.COLOR_CHANNEL_COUNT);

        imageDocumentInstance.getPixmap().readPixels(
                imageRegionStruct.getMinX(),
                imageRegionStruct.getMinY(),
                imageRegionStruct.getWidth(),
                imageRegionStruct.getHeight(),
                pixels);
        textureManager.updateTexture2D(
                imageDocumentInstance.getTexture(),
                imageRegionStruct.getMinX(),
                imageRegionStruct.getMinY(),
                imageRegionStruct.getWidth(),
                imageRegionStruct.getHeight(),
                pixels);
        imageRegionStruct.clear();
    }

    // Dispose \\

    void delete(ImageDocumentInstance imageDocumentInstance) {
        if (imageDocumentInstance.getTexture() != 0)
            textureManager.deleteTexture2D(imageDocumentInstance.getTexture());
    }
}

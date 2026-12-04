package application.bootstrap.imagepipeline;

import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import engine.root.PipelinePackage;

public class ImagePipeline extends PipelinePackage {

    /*
     * Registers the image editing framework the editor's painting tools and
     * the game's design table share, so everything that paints into an image
     * shares one set of open images, their history and their GPU textures.
     */

    // Internal \\

    @Override
    protected void create() {
        create(ImageManager.class);
    }
}

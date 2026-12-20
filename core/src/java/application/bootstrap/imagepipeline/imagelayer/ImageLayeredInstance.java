package application.bootstrap.imagepipeline.imagelayer;

import java.io.File;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageLayeredInstance extends InstancePackage {

    /*
     * One layered image open for painting, as a painting tool's document is:
     * its name, the .arpg file it saves to and the prefix its documents are
     * named under in ImageManager, the layered image itself and the document
     * its flattened layers are shown through, and the documents its undo and
     * redo steps painted, oldest first across its layers. The Image Editor's
     * images and the game's ship designs are each one.
     */

    // Identity
    private String imageName;
    private File file;
    private String documentPrefix;

    // Image
    private ImageLayerStackInstance imageLayerStackInstance;
    private ImageDocumentInstance compositeImageDocumentInstance;

    // History
    private ObjectArrayList<ImageDocumentInstance> undoDocuments;
    private ObjectArrayList<ImageDocumentInstance> redoDocuments;

    // Internal \\

    @Override
    protected void create() {

        // History
        this.undoDocuments = new ObjectArrayList<>();
        this.redoDocuments = new ObjectArrayList<>();
    }

    // Constructor \\

    public void constructor(String imageName, File file, String documentPrefix, int width, int height) {

        // Identity
        this.imageName = imageName;
        this.file = file;
        this.documentPrefix = documentPrefix;

        // Image
        this.imageLayerStackInstance = create(ImageLayerStackInstance.class);
        imageLayerStackInstance.constructor(width, height, false);
    }

    // Image \\

    public void setComposite(ImageDocumentInstance compositeImageDocumentInstance) {
        this.compositeImageDocumentInstance = compositeImageDocumentInstance;
    }

    // State \\

    public boolean isDirty() {
        return imageLayerStackInstance.isDirty();
    }

    // Accessible \\

    public String getImageName() {
        return imageName;
    }

    public File getFile() {
        return file;
    }

    public String getDocumentPrefix() {
        return documentPrefix;
    }

    public ImageLayerStackInstance getStack() {
        return imageLayerStackInstance;
    }

    public ImageDocumentInstance getComposite() {
        return compositeImageDocumentInstance;
    }

    public int getWidth() {
        return imageLayerStackInstance.getWidth();
    }

    public int getHeight() {
        return imageLayerStackInstance.getHeight();
    }

    public ObjectArrayList<ImageDocumentInstance> getUndoDocuments() {
        return undoDocuments;
    }

    public ObjectArrayList<ImageDocumentInstance> getRedoDocuments() {
        return redoDocuments;
    }
}

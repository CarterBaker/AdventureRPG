package application.bootstrap.imagepipeline.imagedocument;

import java.io.File;

import application.bootstrap.imagepipeline.imagehistory.ImageHistoryStruct;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapTileStruct;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageDocumentInstance extends InstancePackage {

    /*
     * One image open for editing: its name, the file it saves to, and the
     * pixels it edits in place — its owner's own Pixmap, so whatever reads
     * them sees every change at once — and whether its edges wrap, or, for a
     * globe's image, whether its pixels are cube map faces side by side, a
     * pixel past a face's edge being the one on the face beyond, read about
     * the face an edit is anchored on. Such an image saves each face to a file
     * of its own. It holds its GPU texture with the region still to upload,
     * the stroke being drawn, the undo step being recorded, as the tiles it
     * changes were before it, and its undo and redo history. The revision
     * moves on every change; the unsaved region spans the changes not yet
     * saved.
     */

    // Identity
    private String imageName;
    private File[] files;

    // Pixels
    private Pixmap pixmap;
    private boolean wrapping;

    // Cube
    private int cubeFaceTexels;
    private int anchorFace;
    private GlobeTexelStruct globeTexelStruct;
    private Vector3Double cubeDirection;

    // GPU
    private int texture;
    private boolean textureRequested;
    private ImageRegionStruct uploadImageRegionStruct;

    // Stroke
    private boolean stroking;
    private int strokeX;
    private int strokeY;

    // History
    private Int2ObjectOpenHashMap<PixmapTileStruct> stepBeforeTiles;
    private ImageRegionStruct stepImageRegionStruct;
    private ObjectArrayList<ImageHistoryStruct> undoSteps;
    private ObjectArrayList<ImageHistoryStruct> redoSteps;
    private long historyBytes;

    // State
    private ImageRegionStruct unsavedImageRegionStruct;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // GPU
        this.uploadImageRegionStruct = new ImageRegionStruct();

        // Cube
        this.globeTexelStruct = new GlobeTexelStruct();
        this.cubeDirection = new Vector3Double();

        // History
        this.stepBeforeTiles = new Int2ObjectOpenHashMap<>();
        this.stepImageRegionStruct = new ImageRegionStruct();
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();

        // State
        this.unsavedImageRegionStruct = new ImageRegionStruct();
    }

    // Constructor \\

    public void constructor(String imageName, File[] files, Pixmap pixmap, boolean wrapping) {

        // Identity
        this.imageName = imageName;
        this.files = files;

        // Pixels
        this.pixmap = pixmap;
        this.wrapping = wrapping;
        this.cubeFaceTexels = 0;
        this.anchorFace = 0;
    }

    // Cube \\

    public void setCubeFaces(int faceTexels) {

        this.cubeFaceTexels = faceTexels;
        this.wrapping = false;
    }

    public void anchorCube(int imageX) {
        if (cubeFaceTexels > 0)
            this.anchorFace = Math.max(0, Math.min(WorldSetting.GLOBE_FACE_COUNT - 1,
                    Math.floorDiv(imageX, cubeFaceTexels)));
    }

    // GPU \\

    public void requestTexture() {
        this.textureRequested = true;
    }

    public void setTexture(int texture) {
        this.texture = texture;
    }

    public void queueUpload(ImageRegionStruct imageRegionStruct) {
        uploadImageRegionStruct.include(imageRegionStruct);
    }

    // Stroke \\

    public void beginStroke(int x, int y) {

        this.stroking = true;
        moveStroke(x, y);
    }

    public void moveStroke(int x, int y) {

        this.strokeX = x;
        this.strokeY = y;
    }

    public void endStroke() {
        this.stroking = false;
    }

    // History \\

    public void adjustHistoryBytes(long delta) {
        this.historyBytes += delta;
    }

    // State \\

    public void markEdited(ImageRegionStruct imageRegionStruct) {

        unsavedImageRegionStruct.include(imageRegionStruct);
        this.revision++;
    }

    public void markSaved() {

        unsavedImageRegionStruct.clear();
        this.revision++;
    }

    // Accessible \\

    public String getImageName() {
        return imageName;
    }

    public File[] getFiles() {
        return files;
    }

    public Pixmap getPixmap() {
        return pixmap;
    }

    public int getWidth() {
        return pixmap.getWidth();
    }

    public int getHeight() {
        return pixmap.getHeight();
    }

    public boolean isWrapping() {
        return wrapping;
    }

    public boolean isCube() {
        return cubeFaceTexels > 0;
    }

    public int getCubeFaceTexels() {
        return cubeFaceTexels;
    }

    public int getAnchorFace() {
        return anchorFace;
    }

    public GlobeTexelStruct getCubeTexel() {
        return globeTexelStruct;
    }

    public Vector3Double getCubeDirection() {
        return cubeDirection;
    }

    public int getTexture() {
        return texture;
    }

    public boolean isTextureRequested() {
        return textureRequested;
    }

    public ImageRegionStruct getUploadRegion() {
        return uploadImageRegionStruct;
    }

    public boolean isStroking() {
        return stroking;
    }

    public int getStrokeX() {
        return strokeX;
    }

    public int getStrokeY() {
        return strokeY;
    }

    public Int2ObjectOpenHashMap<PixmapTileStruct> getStepBeforeTiles() {
        return stepBeforeTiles;
    }

    public ImageRegionStruct getStepRegion() {
        return stepImageRegionStruct;
    }

    public ObjectArrayList<ImageHistoryStruct> getUndoSteps() {
        return undoSteps;
    }

    public ObjectArrayList<ImageHistoryStruct> getRedoSteps() {
        return redoSteps;
    }

    public long getHistoryBytes() {
        return historyBytes;
    }

    public boolean isDirty() {
        return !unsavedImageRegionStruct.isEmpty();
    }

    public ImageRegionStruct getUnsavedRegion() {
        return unsavedImageRegionStruct;
    }

    public int getRevision() {
        return revision;
    }
}

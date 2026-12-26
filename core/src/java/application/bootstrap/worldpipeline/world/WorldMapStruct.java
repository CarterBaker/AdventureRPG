package application.bootstrap.worldpipeline.world;

import java.io.File;
import java.util.concurrent.Future;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.assets.image.Pixmap;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMapStruct extends StructPackage {

    /*
     * The images a planet is painted on: its map and its height layer, each
     * one square image per cube face read side by side as one, or one image
     * for a world that is no globe. Neither is in memory until the planet is
     * visited or edited; until then only the overview is, a small image of the
     * same faces with the height in its alpha, which shows the planet from
     * afar. A virtual world's images were never files, so it is always open
     * and has no overview. WorldMapBranch opens and closes it.
     */

    // Files
    private final File[] mapFiles;
    private final File[] heightFiles;
    private final File overviewFile;

    // Images
    private final Pixmap world;
    private final Pixmap heightLayer;
    private final Pixmap overview;

    // State
    private final ObjectArrayList<Future<?>> loadFutures;
    private boolean open;
    private int revision;
    private boolean asked;
    private float idleSeconds;

    // Constructor \\

    public WorldMapStruct(Pixmap world, Pixmap heightLayer) {
        this(null, null, null, world, heightLayer, null);
    }

    public WorldMapStruct(
            File[] mapFiles,
            File[] heightFiles,
            File overviewFile,
            Pixmap world,
            Pixmap heightLayer,
            Pixmap overview) {

        // Files
        this.mapFiles = mapFiles;
        this.heightFiles = heightFiles;
        this.overviewFile = overviewFile;

        // Images
        this.world = world;
        this.heightLayer = heightLayer;
        this.overview = overview;

        // State
        this.loadFutures = new ObjectArrayList<>();
        this.open = isVirtual();
    }

    // State \\

    public void setOpen(boolean open) {
        this.open = open;
    }

    public void advanceRevision() {
        this.revision++;
    }

    public void ask() {
        this.asked = true;
    }

    public float settleIdle(float deltaTime) {

        this.idleSeconds = asked ? 0f : idleSeconds + deltaTime;
        this.asked = false;

        return idleSeconds;
    }

    // Utility \\

    private boolean isVirtual() {
        return mapFiles == null;
    }

    // Accessible \\

    public File[] getMapFiles() {
        return mapFiles;
    }

    public File[] getHeightFiles() {
        return heightFiles;
    }

    public File getOverviewFile() {
        return overviewFile;
    }

    public Pixmap getWorld() {
        return world;
    }

    public Pixmap getHeightLayer() {
        return heightLayer;
    }

    public Pixmap getOverview() {
        return overview;
    }

    public int getFaceCount() {
        return isVirtual() ? 1 : mapFiles.length;
    }

    public ObjectArrayList<Future<?>> getLoadFutures() {
        return loadFutures;
    }

    public int getRevision() {
        return revision;
    }

    public boolean isGlobe() {
        return getFaceCount() == WorldSetting.GLOBE_FACE_COUNT;
    }

    public boolean isOpen() {
        return open;
    }
}

package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.WorldMapPageUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldMapStruct;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.assets.image.Pixmap;
import engine.assets.image.PngUtility;
import engine.assets.image.TilePixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorldMapBranch extends BranchPackage {

    /*
     * Holds planets' maps in memory only while someone wants them. Whoever
     * reads one asks for it every frame: the first ask reads its face images,
     * each on its own thread, and the ask answers yes once all of them are in.
     * A map nobody has asked for in a while, however long a single frame
     * takes, is dropped again, unless it holds edits not yet saved. Whoever
     * cannot wait opens it at once. An overview that no longer shows its map,
     * or was never made, is redrawn from it and written beside it.
     */

    // Internal
    private ImageManager imageManager;
    private ThreadHandle threadHandle;

    // Maps
    private ObjectArrayList<WorldHandle> wantedWorldHandles;

    // Internal \\

    @Override
    protected void create() {
        this.wantedWorldHandles = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.imageManager = get(ImageManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
    }

    @Override
    protected void update() {
        for (int i = wantedWorldHandles.size() - 1; i >= 0; i--) {

            WorldMapStruct worldMapStruct = wantedWorldHandles.get(i).getMap();

            if (!worldMapStruct.isOpen() && isRead(worldMapStruct))
                open(worldMapStruct);

            if (worldMapStruct.settleIdle(internal.getDeltaTime()) > WorldSetting.WORLD_MAP_IDLE_SECONDS
                    && worldMapStruct.isOpen()
                    && !isModified(worldMapStruct))
                close(i);
        }
    }

    // Open \\

    boolean request(WorldHandle worldHandle) {

        WorldMapStruct worldMapStruct = worldHandle.getMap();

        worldMapStruct.ask();

        if (!worldMapStruct.isOpen() && worldMapStruct.getLoadFutures().isEmpty())
            read(worldHandle);

        return worldMapStruct.isOpen();
    }

    void openNow(WorldHandle worldHandle) {

        if (request(worldHandle))
            return;

        WorldMapStruct worldMapStruct = worldHandle.getMap();

        for (int i = 0; i < worldMapStruct.getLoadFutures().size(); i++)
            await(worldMapStruct.getLoadFutures().get(i));

        open(worldMapStruct);
    }

    private void read(WorldHandle worldHandle) {

        WorldMapStruct worldMapStruct = worldHandle.getMap();

        readLayer(worldMapStruct, worldMapStruct.getMapFiles(), worldMapStruct.getWorld());

        if (worldMapStruct.getHeightFiles()[0].exists())
            readLayer(worldMapStruct, worldMapStruct.getHeightFiles(), worldMapStruct.getHeightLayer());

        wantedWorldHandles.add(worldHandle);
    }

    private void readLayer(WorldMapStruct worldMapStruct, File[] files, Pixmap pixmap) {
        for (int face = 0; face < files.length; face++) {

            File file = files[face];
            int originX = face * pixmap.getHeight();

            worldMapStruct.getLoadFutures().add(
                    executeAsync(threadHandle, () -> readFace(file, (TilePixmap) pixmap, originX)));
        }
    }

    private void readFace(File file, TilePixmap tilePixmap, int originX) {
        try {
            PngUtility.readTiles(file, tilePixmap, originX, 0);
        } catch (IOException e) {
            throwException("Planet image \"" + file.getPath() + "\" could not be read: " + e.getMessage(), e);
        }
    }

    private boolean isRead(WorldMapStruct worldMapStruct) {

        for (int i = 0; i < worldMapStruct.getLoadFutures().size(); i++)
            if (!worldMapStruct.getLoadFutures().get(i).isDone())
                return false;

        return true;
    }

    private void await(Future<?> future) {
        try {
            future.get();
        } catch (InterruptedException | ExecutionException e) {
            throwException("A planet's map could not be read", e);
        }
    }

    private void open(WorldMapStruct worldMapStruct) {

        worldMapStruct.getLoadFutures().clear();
        ((TilePixmap) worldMapStruct.getWorld()).markSaved();
        ((TilePixmap) worldMapStruct.getHeightLayer()).markSaved();
        worldMapStruct.setOpen(true);
        refreshOverview(worldMapStruct);
    }

    void refreshOverview(WorldMapStruct worldMapStruct) {

        if (!worldMapStruct.isGlobe() || !WorldMapPageUtility.refreshOverview(worldMapStruct))
            return;

        worldMapStruct.advanceRevision();
        imageManager.writeImage(worldMapStruct.getOverviewFile(), worldMapStruct.getOverview());
    }

    // Close \\

    private boolean isModified(WorldMapStruct worldMapStruct) {
        return ((TilePixmap) worldMapStruct.getWorld()).isModified()
                || ((TilePixmap) worldMapStruct.getHeightLayer()).isModified();
    }

    private void close(int index) {

        WorldMapStruct worldMapStruct = wantedWorldHandles.remove(index).getMap();

        worldMapStruct.setOpen(false);
        ((TilePixmap) worldMapStruct.getWorld()).release();
        ((TilePixmap) worldMapStruct.getHeightLayer()).release();
    }
}

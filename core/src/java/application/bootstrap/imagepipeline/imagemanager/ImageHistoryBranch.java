package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagehistory.ImageHistoryStruct;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapTileStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class ImageHistoryBranch extends BranchPackage {

    /*
     * Records undo steps. While a step is open each tile keeps how it stood
     * before the step's first change to it; committing pairs those with how
     * the tiles ended, clears the redo history, and drops the oldest steps
     * once the history holds too many or too much. Undo and redo put one side
     * of a step back and move it to the other stack.
     */

    // Management \\

    void clear(ImageDocumentInstance imageDocumentInstance) {

        clearSteps(imageDocumentInstance, imageDocumentInstance.getUndoSteps());
        clearSteps(imageDocumentInstance, imageDocumentInstance.getRedoSteps());
        beginStep(imageDocumentInstance);
    }

    private void pushStep(
            ImageDocumentInstance imageDocumentInstance,
            ObjectArrayList<ImageHistoryStruct> steps,
            ImageHistoryStruct imageHistoryStruct) {

        steps.push(imageHistoryStruct);
        imageDocumentInstance.adjustHistoryBytes(imageHistoryStruct.getRetainedBytes());
    }

    private void clearSteps(ImageDocumentInstance imageDocumentInstance, ObjectArrayList<ImageHistoryStruct> steps) {

        for (int i = 0; i < steps.size(); i++)
            imageDocumentInstance.adjustHistoryBytes(-steps.get(i).getRetainedBytes());

        steps.clear();
    }

    private void trim(ImageDocumentInstance imageDocumentInstance) {

        ObjectArrayList<ImageHistoryStruct> undoSteps = imageDocumentInstance.getUndoSteps();

        while (undoSteps.size() > 1
                && (undoSteps.size() > ImageSetting.IMAGE_HISTORY_MAX_STEPS
                        || imageDocumentInstance.getHistoryBytes() > ImageSetting.IMAGE_HISTORY_MAX_BYTES))
            imageDocumentInstance.adjustHistoryBytes(-undoSteps.remove(0).getRetainedBytes());
    }

    // Step \\

    void beginStep(ImageDocumentInstance imageDocumentInstance) {

        imageDocumentInstance.getStepBeforeTiles().clear();
        imageDocumentInstance.getStepRegion().clear();
    }

    void record(ImageDocumentInstance imageDocumentInstance, int x, int y) {

        recordTile(imageDocumentInstance, imageDocumentInstance.getPixmap().getTileIndex(x, y));
        imageDocumentInstance.getStepRegion().include(x, y);
    }

    void recordTile(ImageDocumentInstance imageDocumentInstance, int tileIndex) {

        Int2ObjectOpenHashMap<PixmapTileStruct> stepBeforeTiles = imageDocumentInstance.getStepBeforeTiles();

        if (!stepBeforeTiles.containsKey(tileIndex))
            stepBeforeTiles.put(tileIndex, imageDocumentInstance.getPixmap().captureTile(tileIndex));
    }

    void commitStep(ImageDocumentInstance imageDocumentInstance) {

        int count = imageDocumentInstance.getStepBeforeTiles().size();

        if (count == 0)
            return;

        int[] tileIndices = new int[count];
        PixmapTileStruct[] beforeTiles = new PixmapTileStruct[count];
        PixmapTileStruct[] afterTiles = new PixmapTileStruct[count];
        Pixmap pixmap = imageDocumentInstance.getPixmap();

        ObjectIterator<Int2ObjectMap.Entry<PixmapTileStruct>> iterator
                = imageDocumentInstance.getStepBeforeTiles().int2ObjectEntrySet().fastIterator();

        for (int i = 0; iterator.hasNext(); i++) {

            Int2ObjectMap.Entry<PixmapTileStruct> entry = iterator.next();

            tileIndices[i] = entry.getIntKey();
            beforeTiles[i] = entry.getValue();
            afterTiles[i] = pixmap.captureTile(tileIndices[i]);
        }

        clearSteps(imageDocumentInstance, imageDocumentInstance.getRedoSteps());
        pushStep(imageDocumentInstance, imageDocumentInstance.getUndoSteps(),
                new ImageHistoryStruct(tileIndices, beforeTiles, afterTiles, imageDocumentInstance.getStepRegion()));
        trim(imageDocumentInstance);
        beginStep(imageDocumentInstance);
    }

    // Undo \\

    ImageRegionStruct undo(ImageDocumentInstance imageDocumentInstance) {
        return moveStep(
                imageDocumentInstance,
                imageDocumentInstance.getUndoSteps(),
                imageDocumentInstance.getRedoSteps(),
                true);
    }

    ImageRegionStruct redo(ImageDocumentInstance imageDocumentInstance) {
        return moveStep(
                imageDocumentInstance,
                imageDocumentInstance.getRedoSteps(),
                imageDocumentInstance.getUndoSteps(),
                false);
    }

    private ImageRegionStruct moveStep(
            ImageDocumentInstance imageDocumentInstance,
            ObjectArrayList<ImageHistoryStruct> from,
            ObjectArrayList<ImageHistoryStruct> to,
            boolean before) {

        if (from.isEmpty())
            return null;

        ImageHistoryStruct imageHistoryStruct = from.pop();
        Pixmap pixmap = imageDocumentInstance.getPixmap();

        for (int i = 0; i < imageHistoryStruct.getTileCount(); i++)
            pixmap.restoreTile(
                    imageHistoryStruct.getTileIndex(i),
                    before ? imageHistoryStruct.getBeforeTile(i) : imageHistoryStruct.getAfterTile(i));

        to.push(imageHistoryStruct);

        return imageHistoryStruct.getRegion();
    }
}

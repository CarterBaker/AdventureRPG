package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagehistory.ImageHistoryStruct;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class ImageHistoryBranch extends BranchPackage {

    /*
     * Records undo steps. While a step is open each pixel keeps the color it
     * had before its first change; committing turns them into one step with
     * the colors they ended on, clears the redo history, and drops the oldest
     * steps once the history holds too many or too many pixels. Undo and redo
     * write one side of a step back and move it to the other stack.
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
        imageDocumentInstance.adjustHistoryPixels(imageHistoryStruct.getPixelCount());
    }

    private void clearSteps(ImageDocumentInstance imageDocumentInstance, ObjectArrayList<ImageHistoryStruct> steps) {

        for (int i = 0; i < steps.size(); i++)
            imageDocumentInstance.adjustHistoryPixels(-steps.get(i).getPixelCount());

        steps.clear();
    }

    private void trim(ImageDocumentInstance imageDocumentInstance) {

        ObjectArrayList<ImageHistoryStruct> undoSteps = imageDocumentInstance.getUndoSteps();

        while (undoSteps.size() > 1
                && (undoSteps.size() > ImageSetting.IMAGE_HISTORY_MAX_STEPS
                        || imageDocumentInstance.getHistoryPixels() > ImageSetting.IMAGE_HISTORY_MAX_PIXELS))
            imageDocumentInstance.adjustHistoryPixels(-undoSteps.remove(0).getPixelCount());
    }

    // Step \\

    void beginStep(ImageDocumentInstance imageDocumentInstance) {

        imageDocumentInstance.getStepBeforeColors().clear();
        imageDocumentInstance.getStepRegion().clear();
    }

    void record(ImageDocumentInstance imageDocumentInstance, int pixelIndex, int beforeColor) {

        Int2IntOpenHashMap stepBeforeColors = imageDocumentInstance.getStepBeforeColors();

        if (stepBeforeColors.containsKey(pixelIndex))
            return;

        stepBeforeColors.put(pixelIndex, beforeColor);

        int width = imageDocumentInstance.getWidth();

        imageDocumentInstance.getStepRegion().include(pixelIndex % width, pixelIndex / width);
    }

    void commitStep(ImageDocumentInstance imageDocumentInstance) {

        int count = imageDocumentInstance.getStepBeforeColors().size();

        if (count == 0)
            return;

        int[] pixelIndices = new int[count];
        int[] beforeColors = new int[count];
        int[] afterColors = new int[count];
        int width = imageDocumentInstance.getWidth();
        Pixmap pixmap = imageDocumentInstance.getPixmap();

        ObjectIterator<Int2IntMap.Entry> iterator
                = imageDocumentInstance.getStepBeforeColors().int2IntEntrySet().fastIterator();

        for (int i = 0; iterator.hasNext(); i++) {

            Int2IntMap.Entry entry = iterator.next();
            int pixelIndex = entry.getIntKey();

            pixelIndices[i] = pixelIndex;
            beforeColors[i] = entry.getIntValue();
            afterColors[i] = pixmap.getPixel(pixelIndex % width, pixelIndex / width);
        }

        clearSteps(imageDocumentInstance, imageDocumentInstance.getRedoSteps());
        pushStep(imageDocumentInstance, imageDocumentInstance.getUndoSteps(),
                new ImageHistoryStruct(pixelIndices, beforeColors, afterColors, imageDocumentInstance.getStepRegion()));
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
        int width = imageDocumentInstance.getWidth();
        Pixmap pixmap = imageDocumentInstance.getPixmap();

        for (int i = 0; i < imageHistoryStruct.getPixelCount(); i++) {

            int pixelIndex = imageHistoryStruct.getPixelIndex(i);

            pixmap.drawPixel(
                    pixelIndex % width,
                    pixelIndex / width,
                    before ? imageHistoryStruct.getBeforeColor(i) : imageHistoryStruct.getAfterColor(i));
        }

        to.push(imageHistoryStruct);

        return imageHistoryStruct.getRegion();
    }
}

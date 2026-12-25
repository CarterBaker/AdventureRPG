package application.bootstrap.imagepipeline.imagemanager;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapUtility;
import engine.assets.image.PngHeaderStruct;
import engine.assets.image.PngUtility;
import engine.assets.image.TilePixmap;
import engine.root.BranchPackage;

class ImageLibraryBranch extends BranchPackage {

    /*
     * Reads and writes images on disk. Saving writes a temporary file beside
     * the image and moves it into place, so a failed save never leaves a
     * broken image, and the same write serves any pixels its owner flattens
     * into a file; reloading reads the file back into the document's own
     * pixels, which only works while the file keeps the image's size. A tiled
     * image goes a band of rows at a time, each face to and from its own file
     * and only the faces changed since the last save. An image held inside
     * another file is encoded to and decoded from the same format's bytes. All
     * of them report failure instead of stopping the editor.
     */

    // Save \\

    boolean save(ImageDocumentInstance imageDocumentInstance) {

        if (!(imageDocumentInstance.getPixmap() instanceof TilePixmap tilePixmap))
            return write(imageDocumentInstance.getFiles()[0], imageDocumentInstance.getPixmap());

        File[] files = imageDocumentInstance.getFiles();

        for (int face = 0; face < files.length; face++)
            if (isFaceUnsaved(imageDocumentInstance, face) && !writeFace(files[face], tilePixmap, face, files.length))
                return false;

        tilePixmap.markSaved();

        return true;
    }

    private boolean isFaceUnsaved(ImageDocumentInstance imageDocumentInstance, int face) {

        ImageRegionStruct imageRegionStruct = imageDocumentInstance.getUnsavedRegion();
        int faceWidth = imageDocumentInstance.getWidth() / imageDocumentInstance.getFiles().length;

        if (imageRegionStruct.isEmpty())
            return false;

        return !imageDocumentInstance.getFiles()[face].exists()
                || imageRegionStruct.getMinX() < (face + 1) * faceWidth
                && imageRegionStruct.getMaxX() >= face * faceWidth;
    }

    private boolean writeFace(File file, TilePixmap tilePixmap, int face, int faceCount) {

        File temporary = toTemporary(file);
        int faceWidth = tilePixmap.getWidth() / faceCount;

        try {
            PngUtility.writeTiles(temporary, tilePixmap, face * faceWidth, 0, faceWidth, tilePixmap.getHeight());
            replace(temporary, file);
            return true;
        } catch (IOException e) {
            errorLog("Failed to save image: " + file.getAbsolutePath(), e);
            return false;
        }
    }

    boolean write(File file, Pixmap pixmap) {

        File temporary = toTemporary(file);

        try {

            if (!ImageIO.write(
                    PixmapUtility.toBufferedImage(pixmap), ImageSetting.IMAGE_FORMAT, temporary)) {
                errorLog("No image writer for format '" + ImageSetting.IMAGE_FORMAT + "': " + file.getAbsolutePath());
                return false;
            }

            replace(temporary, file);
            return true;
        } catch (IOException e) {
            errorLog("Failed to save image: " + file.getAbsolutePath(), e);
            return false;
        }
    }

    private File toTemporary(File file) {
        return new File(file.getPath() + ImageSetting.IMAGE_TEMP_SUFFIX);
    }

    private void replace(File temporary, File file) throws IOException {
        Files.move(
                temporary.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);
    }

    // Reload \\

    boolean reload(ImageDocumentInstance imageDocumentInstance) {

        if (imageDocumentInstance.getPixmap() instanceof TilePixmap tilePixmap)
            return reloadFaces(imageDocumentInstance.getFiles(), tilePixmap);

        File file = imageDocumentInstance.getFiles()[0];
        BufferedImage image;

        try {
            image = ImageIO.read(file);
        } catch (IOException e) {
            errorLog("Failed to read image: " + file.getAbsolutePath(), e);
            return false;
        }

        if (image == null
                || image.getWidth() != imageDocumentInstance.getWidth()
                || image.getHeight() != imageDocumentInstance.getHeight()) {
            errorLog("Image no longer matches the open image's size: " + file.getAbsolutePath());
            return false;
        }

        PixmapUtility.copyPixels(PixmapUtility.fromBufferedImage(image, false), imageDocumentInstance.getPixmap());

        return true;
    }

    private boolean reloadFaces(File[] files, TilePixmap tilePixmap) {

        int faceWidth = tilePixmap.getWidth() / files.length;

        for (int face = 0; face < files.length; face++) {
            try {

                PngHeaderStruct pngHeaderStruct = PngUtility.readHeader(files[face]);

                if (pngHeaderStruct.getWidth() != faceWidth || pngHeaderStruct.getHeight() != tilePixmap.getHeight()) {
                    errorLog("Image no longer matches the open image's size: " + files[face].getAbsolutePath());
                    return false;
                }

                PngUtility.readTiles(files[face], tilePixmap, face * faceWidth, 0);
            } catch (IOException e) {
                errorLog("Failed to read image: " + files[face].getAbsolutePath(), e);
                return false;
            }
        }

        tilePixmap.markSaved();

        return true;
    }

    // Bytes \\

    byte[] encode(Pixmap pixmap) {

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try {

            if (!ImageIO.write(PixmapUtility.toBufferedImage(pixmap), ImageSetting.IMAGE_FORMAT, bytes)) {
                errorLog("No image writer for format '" + ImageSetting.IMAGE_FORMAT + "'");
                return null;
            }

            return bytes.toByteArray();
        } catch (IOException e) {
            errorLog("Failed to encode an image", e);
            return null;
        }
    }

    Pixmap decode(byte[] bytes) {
        try {

            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));

            return image != null ? PixmapUtility.fromBufferedImage(image, false) : null;
        } catch (IOException e) {
            errorLog("Failed to decode an image", e);
            return null;
        }
    }
}

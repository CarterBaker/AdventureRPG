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
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapUtility;
import engine.root.BranchPackage;

class ImageLibraryBranch extends BranchPackage {

    /*
     * Reads and writes images on disk. Saving writes a temporary file beside
     * the image and moves it into place, so a failed save never leaves a
     * broken image, and the same write serves any pixels its owner flattens
     * into a file; reloading reads the file back into the document's own
     * pixels, which only works while the file keeps the image's size. An
     * image held inside another file is encoded to and decoded from the same
     * format's bytes. All of them report failure instead of stopping the
     * editor.
     */

    // Save \\

    boolean save(ImageDocumentInstance imageDocumentInstance) {
        return write(imageDocumentInstance.getFile(), imageDocumentInstance.getPixmap());
    }

    boolean write(File file, Pixmap pixmap) {

        File temporary = new File(file.getPath() + ImageSetting.IMAGE_TEMP_SUFFIX);

        try {

            if (!ImageIO.write(
                    PixmapUtility.toBufferedImage(pixmap), ImageSetting.IMAGE_FORMAT, temporary)) {
                errorLog("No image writer for format '" + ImageSetting.IMAGE_FORMAT + "': " + file.getAbsolutePath());
                return false;
            }

            Files.move(
                    temporary.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            errorLog("Failed to save image: " + file.getAbsolutePath(), e);
            return false;
        }
    }

    // Reload \\

    boolean reload(ImageDocumentInstance imageDocumentInstance) {

        File file = imageDocumentInstance.getFile();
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

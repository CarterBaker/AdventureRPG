package application.bootstrap.bookpipeline.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import engine.root.EngineUtility;

public class BookTextUtility extends EngineUtility {

    /*
     * Inflates the text of one section of a book, and deflates one written in the game.
     */

    // Inflate \\

    public static String inflate(byte[] deflatedText, String bookName) {
        try (InputStream inputStream = new InflaterInputStream(new ByteArrayInputStream(deflatedText))) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return throwException("Book \"" + bookName + "\" holds a section that cannot be read.", e);
        }
    }

    // Deflate \\

    public static byte[] deflate(String text) {

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();

        try (DeflaterOutputStream deflaterOutputStream = new DeflaterOutputStream(byteArrayOutputStream)) {
            deflaterOutputStream.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throwException("A written text could not be kept.", e);
        }

        return byteArrayOutputStream.toByteArray();
    }
}

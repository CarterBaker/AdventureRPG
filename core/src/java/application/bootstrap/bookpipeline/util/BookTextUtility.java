package application.bootstrap.bookpipeline.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.InflaterInputStream;

import engine.root.EngineUtility;

public class BookTextUtility extends EngineUtility {

    /*
     * Inflates the text of one section of a book.
     */

    // Inflate \\

    public static String inflate(byte[] deflatedText, String bookName) {
        try (InputStream inputStream = new InflaterInputStream(new ByteArrayInputStream(deflatedText))) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return throwException("Book \"" + bookName + "\" holds a section that cannot be read.", e);
        }
    }
}

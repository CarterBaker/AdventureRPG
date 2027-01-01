package application.bootstrap.bookpipeline.book;

import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import engine.root.EngineUtility;
import engine.root.StructPackage;

public class BookBuildStruct extends StructPackage {

    /*
     * One book on its way into the palette: its ID, its name and the file it is read from, then what was read, on a
     * worker. The main thread hands that to the palette and lets this go.
     */

    // Identity
    private final int bookID;
    private final String bookName;
    private final File file;

    // Reading
    private BookData bookData;
    private Future<?> readFuture;

    // Constructor \\

    public BookBuildStruct(int bookID, String bookName, File file) {

        // Identity
        this.bookID = bookID;
        this.bookName = bookName;
        this.file = file;
    }

    // Reading \\

    public void setBookData(BookData bookData) {
        this.bookData = bookData;
    }

    public void setReadFuture(Future<?> readFuture) {
        this.readFuture = readFuture;
    }

    public boolean isRead() {
        return readFuture.isDone();
    }

    public BookData takeBookData() {

        try {
            readFuture.get();
        } catch (InterruptedException | ExecutionException e) {
            EngineUtility.throwException("Book \"" + bookName + "\" failed to load: " + file.getAbsolutePath(), e);
        }

        return bookData;
    }

    // Accessible \\

    public int getBookID() {
        return bookID;
    }

    public String getBookName() {
        return bookName;
    }

    public File getFile() {
        return file;
    }
}

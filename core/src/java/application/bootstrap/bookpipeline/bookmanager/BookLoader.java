package application.bootstrap.bookpipeline.bookmanager;

import java.io.File;

import application.bootstrap.bookpipeline.book.BookBuildStruct;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BookLoader extends LoaderPackage {

    /*
     * Scans the book directory and registers every book by its name. Nothing is read at bootstrap: a book is read on
     * the general thread when somebody opens it, and joins the palette the frame it is in. The loader persists for
     * that.
     */

    // Internal
    private BookManager bookManager;
    private BookBuilder bookBuilder;
    private ThreadHandle threadHandle;

    // File Registry
    private Int2ObjectOpenHashMap<File> bookID2File;

    // Pending
    private ObjectArrayList<BookBuildStruct> pendingBuilds;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.bookBuilder = create(BookBuilder.class);

        // File Registry
        this.bookID2File = new Int2ObjectOpenHashMap<>();

        // Pending
        this.pendingBuilds = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.bookManager = get(BookManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);

        registerBooks();
    }

    @Override
    protected boolean persists() {
        return true;
    }

    // On-Demand \\

    void requestAsync(int bookID) {

        for (int i = 0; i < pendingBuilds.size(); i++)
            if (pendingBuilds.get(i).getBookID() == bookID)
                return;

        BookBuildStruct bookBuildStruct = new BookBuildStruct(
                bookID, bookManager.getBookNameFromBookID(bookID), bookID2File.get(bookID));

        pendingBuilds.add(bookBuildStruct);
        bookBuildStruct.setReadFuture(executeAsync(threadHandle, () -> bookBuilder.read(bookBuildStruct)));
    }

    // Scan \\

    private void registerBooks() {

        File root = new File(EngineSetting.BOOK_PATH);

        FileUtility.verifyDirectory(root, "Book directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            bookID2File.put(
                    bookManager.registerBookName(FileUtility.getPathWithFileNameWithoutExtension(root, file)), file);
    }

    // Update \\

    @Override
    protected void update() {
        for (int i = pendingBuilds.size() - 1; i >= 0; i--)
            if (pendingBuilds.get(i).isRead())
                bookManager.addBookHandle(bookBuilder.finish(pendingBuilds.remove(i)));
    }
}

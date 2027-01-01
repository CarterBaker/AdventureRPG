package application.bootstrap.bookpipeline.bookmanager;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.book.BookData;
import application.bootstrap.bookpipeline.book.BookHandle;
import application.bootstrap.bookpipeline.book.BookInstance;
import application.bootstrap.bookpipeline.book.BookmarkInstance;
import application.bootstrap.bookpipeline.util.BookTextUtility;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BookManager extends ManagerPackage {

    /*
     * Owns the book palette and the bookmarks of every reader, by identity. Every book is known by name from the
     * start and holds no text until somebody opens it: open() lays it before the reader and asks for it, createBook()
     * gives the open copy once it is in, and releaseBook() lets the text go when it is closed.
     */

    // Internal
    private BookLoader bookLoader;

    // Palette
    private Object2IntOpenHashMap<String> bookName2BookID;
    private ObjectArrayList<BookHandle> bookID2BookHandle;
    private ObjectArrayList<String> bookID2BookName;

    // Bookmarks
    private Long2ObjectOpenHashMap<BookmarkInstance> identity2Bookmark;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.bookName2BookID = RegistryUtility.createNameIndex();
        this.bookID2BookHandle = RegistryUtility.createPalette();
        this.bookID2BookName = RegistryUtility.createPalette();

        // Bookmarks
        this.identity2Bookmark = new Long2ObjectOpenHashMap<>();

        // Internal
        this.bookLoader = create(BookLoader.class);
    }

    // Management \\

    int registerBookName(String bookName) {

        int bookID = RegistryUtility.registerID(
                bookName2BookID, bookID2BookHandle, bookName, EngineSetting.REGISTRY_SHORT_ID_COUNT);

        bookID2BookName.add(bookName);

        return bookID;
    }

    void addBookHandle(BookHandle bookHandle) {
        bookID2BookHandle.set(bookHandle.getBookID(), bookHandle);
    }

    // On-Demand \\

    public void open(long readerIdentity, ItemInstance itemInstance) {

        int bookID = itemInstance.getItemDefinitionHandle().getBookID();

        resolveBookmark(readerIdentity).open(itemInstance);

        if (bookID != BookSetting.BOOK_NONE && bookID2BookHandle.get(bookID) == null)
            bookLoader.requestAsync(bookID);
    }

    public BookInstance createBook(int bookID) {

        BookHandle bookHandle = bookID2BookHandle.get(bookID);

        if (bookHandle == null)
            return null;

        BookInstance bookInstance = create(BookInstance.class);

        bookInstance.constructor(bookHandle);

        return bookInstance;
    }

    public BookInstance createWrittenBook(
            String title,
            String note,
            String[] sectionTitles,
            String[] sectionTexts) {

        int[] sectionLengths = new int[sectionTexts.length];
        byte[][] deflatedTexts = new byte[sectionTexts.length][];

        for (int i = 0; i < sectionTexts.length; i++) {
            sectionLengths[i] = sectionTexts[i].length();
            deflatedTexts[i] = BookTextUtility.deflate(sectionTexts[i]);
        }

        BookHandle bookHandle = create(BookHandle.class);
        BookInstance bookInstance = create(BookInstance.class);

        bookHandle.constructor(new BookData(
                BookSetting.BOOK_NONE, title, title, note, "", sectionTitles, sectionLengths, deflatedTexts));
        bookInstance.constructor(bookHandle);

        return bookInstance;
    }

    public void releaseBook(int bookID) {
        bookID2BookHandle.set(bookID, null);
    }

    // Accessible \\

    public boolean hasBook(String bookName) {
        return bookName2BookID.containsKey(bookName);
    }

    public int getBookIDFromBookName(String bookName) {

        if (!hasBook(bookName))
            throwException("Book not found: \"" + bookName + "\"");

        return bookName2BookID.getInt(bookName);
    }

    public String getBookNameFromBookID(int bookID) {
        return bookID2BookName.get(bookID);
    }

    public BookmarkInstance resolveBookmark(long readerIdentity) {

        BookmarkInstance bookmarkInstance = identity2Bookmark.get(readerIdentity);

        if (bookmarkInstance == null) {
            bookmarkInstance = create(BookmarkInstance.class);
            identity2Bookmark.put(readerIdentity, bookmarkInstance);
        }

        return bookmarkInstance;
    }
}

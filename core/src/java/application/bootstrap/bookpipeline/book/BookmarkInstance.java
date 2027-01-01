package application.bootstrap.bookpipeline.book;

import application.bootstrap.bookpipeline.BookSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.Int2LongLinkedOpenHashMap;

public class BookmarkInstance extends InstancePackage {

    /*
     * The bookmarks of one reader: the section and the character it had reached in every book it ever put down part
     * way, by the book's ID, so it reads on from there whichever copy it picks up. open() lays a book before the
     * reader, and takeOpened() hands out once which one that was, for whoever shows it.
     */

    // Places
    private Int2LongLinkedOpenHashMap bookID2Place;

    // State
    private int openedBookID;

    // Internal \\

    @Override
    protected void create() {

        // Places
        this.bookID2Place = new Int2LongLinkedOpenHashMap();
        bookID2Place.defaultReturnValue(BookSetting.BOOK_PLACE_START);
    }

    // Management \\

    public void open(int bookID) {
        this.openedBookID = bookID;
    }

    public int takeOpened() {

        int bookID = openedBookID;

        this.openedBookID = BookSetting.BOOK_NONE;

        return bookID;
    }

    public void mark(int bookID, int section, int character) {
        if (section == BookSetting.BOOK_SECTION_TITLE_PAGE)
            bookID2Place.remove(bookID);
        else
            bookID2Place.put(bookID, (long) section << BookSetting.BOOK_PLACE_SECTION_SHIFT | character);
    }

    public void clear() {

        bookID2Place.clear();
        this.openedBookID = BookSetting.BOOK_NONE;
    }

    // Accessible \\

    public int getSection(int bookID) {
        return (int) (bookID2Place.get(bookID) >>> BookSetting.BOOK_PLACE_SECTION_SHIFT);
    }

    public int getCharacter(int bookID) {
        return (int) bookID2Place.get(bookID);
    }

    public Int2LongLinkedOpenHashMap getBookID2Place() {
        return bookID2Place;
    }
}

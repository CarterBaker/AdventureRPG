package application.bootstrap.bookpipeline;

public class BookSetting {

    /*
     * Every constant the book pipeline owns: the keys of book files, the section every book opens on, and how a place
     * in a book is packed.
     */

    // Book Builder
    public static final String BOOK_KEY_TITLE = "title";
    public static final String BOOK_KEY_AUTHOR = "author";
    public static final String BOOK_KEY_CREDIT = "credit";
    public static final String BOOK_KEY_SECTIONS = "sections";
    public static final String BOOK_KEY_LENGTH = "length";
    public static final String BOOK_KEY_TEXT = "text";

    // Book Instance
    public static final int BOOK_SECTION_TITLE_PAGE = 0;
    public static final int BOOK_SECTION_FIRST = 1;
    public static final String BOOK_TITLE_PAGE_FORMAT = "\n\n#%s\n\n^%s\n\n^%s";

    // Bookmark Instance
    public static final int BOOK_NONE = 0;
    public static final int BOOK_PLACE_SECTION_SHIFT = 32;
    public static final long BOOK_PLACE_START = 0L;
}

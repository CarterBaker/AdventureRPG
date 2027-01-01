package application.bootstrap.bookpipeline.book;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.util.BookTextUtility;
import engine.root.InstancePackage;

public class BookInstance extends InstancePackage {

    /*
     * One book lying open before a reader: the section it is open at, and that section's text, the only one held
     * inflated. The section before the first is the title page, made up from what the book says of itself.
     */

    // Internal
    private BookHandle bookHandle;

    // State
    private int section;
    private String text;

    // Constructor \\

    public void constructor(BookHandle bookHandle) {

        // Internal
        this.bookHandle = bookHandle;

        // State
        turnTo(BookSetting.BOOK_SECTION_TITLE_PAGE);
    }

    // Management \\

    public void turnTo(int section) {

        this.section = section;
        this.text = isTitlePage()
                ? String.format(BookSetting.BOOK_TITLE_PAGE_FORMAT, bookHandle.getTitle(), bookHandle.getAuthor(),
                        bookHandle.getCredit())
                : BookTextUtility.inflate(
                        bookHandle.getSectionText(section - BookSetting.BOOK_SECTION_FIRST), bookHandle.getBookName());
    }

    // Accessible \\

    public BookHandle getBookHandle() {
        return bookHandle;
    }

    public int getSection() {
        return section;
    }

    public int getLastSection() {
        return bookHandle.getSectionCount();
    }

    public boolean isTitlePage() {
        return section == BookSetting.BOOK_SECTION_TITLE_PAGE;
    }

    public String getText() {
        return text;
    }

    public String getSectionTitle() {
        return isTitlePage() ? "" : bookHandle.getSectionTitle(section - BookSetting.BOOK_SECTION_FIRST);
    }

    public float resolveShareRead(int character) {
        return isTitlePage() ? 0f
                : (float) (bookHandle.getSectionStart(section - BookSetting.BOOK_SECTION_FIRST) + character)
                        / bookHandle.getLength();
    }
}

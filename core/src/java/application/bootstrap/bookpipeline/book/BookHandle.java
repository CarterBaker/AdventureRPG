package application.bootstrap.bookpipeline.book;

import engine.root.HandlePackage;

public class BookHandle extends HandlePackage {

    /*
     * Reference to one loaded book, registered and owned by BookManager for as long as somebody reads it. Delegates
     * all accessors through BookData.
     */

    // Internal
    private BookData bookData;

    // Constructor \\

    public void constructor(BookData bookData) {

        // Internal
        this.bookData = bookData;
    }

    // Accessible \\

    public int getBookID() {
        return bookData.getBookID();
    }

    public String getBookName() {
        return bookData.getBookName();
    }

    public String getTitle() {
        return bookData.getTitle();
    }

    public String getAuthor() {
        return bookData.getAuthor();
    }

    public String getCredit() {
        return bookData.getCredit();
    }

    public int getSectionCount() {
        return bookData.getSectionCount();
    }

    public String getSectionTitle(int index) {
        return bookData.getSectionTitle(index);
    }

    public int getSectionLength(int index) {
        return bookData.getSectionLength(index);
    }

    public int getSectionStart(int index) {
        return bookData.getSectionStart(index);
    }

    public byte[] getSectionText(int index) {
        return bookData.getSectionText(index);
    }

    public int getLength() {
        return bookData.getLength();
    }
}

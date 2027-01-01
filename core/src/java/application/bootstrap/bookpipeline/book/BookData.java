package application.bootstrap.bookpipeline.book;

import engine.root.DataPackage;

public class BookData extends DataPackage {

    /*
     * One whole book: what it is called, who wrote it, who put it into English, and its sections in order, each with a
     * title of its own, how many characters it runs to, how many came before it, and its text, kept deflated until
     * somebody turns to it.
     */

    // Identity
    private final int bookID;
    private final String bookName;
    private final String title;
    private final String author;
    private final String credit;

    // Sections
    private final String[] sectionTitles;
    private final int[] sectionLengths;
    private final int[] sectionStarts;
    private final byte[][] sectionTexts;
    private final int length;

    // Constructor \\

    public BookData(
            int bookID,
            String bookName,
            String title,
            String author,
            String credit,
            String[] sectionTitles,
            int[] sectionLengths,
            byte[][] sectionTexts) {

        // Identity
        this.bookID = bookID;
        this.bookName = bookName;
        this.title = title;
        this.author = author;
        this.credit = credit;

        // Sections
        this.sectionTitles = sectionTitles;
        this.sectionLengths = sectionLengths;
        this.sectionStarts = new int[sectionLengths.length];
        this.sectionTexts = sectionTexts;

        int start = 0;

        for (int i = 0; i < sectionLengths.length; i++) {
            sectionStarts[i] = start;
            start += sectionLengths[i];
        }

        this.length = start;
    }

    // Accessible \\

    public int getBookID() {
        return bookID;
    }

    public String getBookName() {
        return bookName;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getCredit() {
        return credit;
    }

    public int getSectionCount() {
        return sectionTitles.length;
    }

    public String getSectionTitle(int index) {
        return sectionTitles[index];
    }

    public int getSectionLength(int index) {
        return sectionLengths[index];
    }

    public int getSectionStart(int index) {
        return sectionStarts[index];
    }

    public byte[] getSectionText(int index) {
        return sectionTexts[index];
    }

    public int getLength() {
        return length;
    }
}

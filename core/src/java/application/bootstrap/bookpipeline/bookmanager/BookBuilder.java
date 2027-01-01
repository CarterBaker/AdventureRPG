package application.bootstrap.bookpipeline.bookmanager;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.book.BookBuildStruct;
import application.bootstrap.bookpipeline.book.BookData;
import application.bootstrap.bookpipeline.book.BookHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class BookBuilder extends BuilderPackage {

    /*
     * Reads book ARPG files. A book has its "title", its "author", the "credit" of whoever put it into English, and its
     * "sections", each with a "title", the "length" of its text in characters and the "text" itself, UTF-8 and
     * deflated, written in the marks TypesetUtility sets. read() is the whole of the work and runs on a worker;
     * finish() makes the handle on the main thread.
     */

    // Build \\

    void read(BookBuildStruct bookBuildStruct) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(bookBuildStruct.getFile());
        ArpgArrayStruct sectionsArpg = ArpgUtility.validateArray(arpg, BookSetting.BOOK_KEY_SECTIONS);
        String[] sectionTitles = new String[sectionsArpg.size()];
        int[] sectionLengths = new int[sectionTitles.length];
        byte[][] sectionTexts = new byte[sectionTitles.length][];

        for (int i = 0; i < sectionTitles.length; i++) {

            ArpgObjectStruct sectionArpg = sectionsArpg.get(i).getAsObject();

            sectionTitles[i] = ArpgUtility.validateString(sectionArpg, BookSetting.BOOK_KEY_TITLE);
            sectionLengths[i] = ArpgUtility.validateInt(sectionArpg, BookSetting.BOOK_KEY_LENGTH);
            sectionTexts[i] = ArpgUtility.validateBytes(sectionArpg, BookSetting.BOOK_KEY_TEXT);
        }

        bookBuildStruct.setBookData(new BookData(
                bookBuildStruct.getBookID(),
                bookBuildStruct.getBookName(),
                ArpgUtility.validateString(arpg, BookSetting.BOOK_KEY_TITLE),
                ArpgUtility.validateString(arpg, BookSetting.BOOK_KEY_AUTHOR),
                ArpgUtility.validateString(arpg, BookSetting.BOOK_KEY_CREDIT),
                sectionTitles,
                sectionLengths,
                sectionTexts));
    }

    BookHandle finish(BookBuildStruct bookBuildStruct) {

        BookHandle bookHandle = create(BookHandle.class);

        bookHandle.constructor(bookBuildStruct.takeBookData());

        return bookHandle;
    }
}

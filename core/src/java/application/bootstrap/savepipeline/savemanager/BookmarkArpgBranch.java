package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.bookpipeline.book.BookmarkInstance;
import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class BookmarkArpgBranch extends BranchPackage {

    /*
     * Turns a player's bookmarks into ARPG and back, for the save and the restore of a character: for every book left
     * part way, its name, the section and the character it was left at. A bookmark in a book that no longer exists is
     * left out.
     */

    // Internal
    private BookManager bookManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.bookManager = get(BookManager.class);
    }

    // Build \\

    ArpgArrayStruct build(EntityInstance playerEntityInstance) {

        ArpgArrayStruct bookmarksArpg = new ArpgArrayStruct();
        BookmarkInstance bookmarkInstance = resolveBookmark(playerEntityInstance);

        for (int bookID : bookmarkInstance.getBookID2Place().keySet()) {

            ArpgObjectStruct bookmarkArpg = new ArpgObjectStruct();

            bookmarkArpg.addProperty(SaveSetting.BOOKMARK_ARPG_KEY_BOOK, bookManager.getBookNameFromBookID(bookID));
            bookmarkArpg.addProperty(SaveSetting.BOOKMARK_ARPG_KEY_SECTION, bookmarkInstance.getSection(bookID));
            bookmarkArpg.addProperty(SaveSetting.BOOKMARK_ARPG_KEY_CHARACTER, bookmarkInstance.getCharacter(bookID));
            bookmarksArpg.add(bookmarkArpg);
        }

        return bookmarksArpg;
    }

    // Restore \\

    void restore(ArpgObjectStruct playerArpg, EntityInstance playerEntityInstance) {

        BookmarkInstance bookmarkInstance = resolveBookmark(playerEntityInstance);
        ArpgArrayStruct bookmarksArpg = playerArpg.getAsArray(SaveSetting.PLAYER_SAVE_KEY_BOOKMARKS);

        bookmarkInstance.clear();

        for (int i = 0; i < bookmarksArpg.size(); i++) {

            ArpgObjectStruct bookmarkArpg = bookmarksArpg.get(i).getAsObject();
            String bookName = ArpgUtility.validateString(bookmarkArpg, SaveSetting.BOOKMARK_ARPG_KEY_BOOK);

            if (bookManager.hasBook(bookName))
                bookmarkInstance.mark(
                        bookManager.getBookIDFromBookName(bookName),
                        ArpgUtility.validateInt(bookmarkArpg, SaveSetting.BOOKMARK_ARPG_KEY_SECTION),
                        ArpgUtility.validateInt(bookmarkArpg, SaveSetting.BOOKMARK_ARPG_KEY_CHARACTER));
        }
    }

    // Utility \\

    private BookmarkInstance resolveBookmark(EntityInstance playerEntityInstance) {
        return bookManager.resolveBookmark(playerEntityInstance.getConductHandle().getIdentity());
    }
}

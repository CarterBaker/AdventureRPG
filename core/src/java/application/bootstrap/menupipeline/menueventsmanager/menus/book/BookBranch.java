package application.bootstrap.menupipeline.menueventsmanager.menus.book;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.book.BookInstance;
import application.bootstrap.bookpipeline.book.BookmarkInstance;
import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.font.FontHandle;
import application.bootstrap.menupipeline.font.TextFlowStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.TypesetUtility;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;

public class BookBranch extends BranchPackage {

    /*
     * Handles the book the player has open, a spread of two pages at a time. It opens once the book the player's
     * bookmark was handed is in memory, at the place the bookmark keeps, and lets the text go when it closes. A
     * section is set in lines once, for the size the pages have on the screen, and set again only when that size
     * changes, staying at the same words. The first spread is the title page, with the contents beside it, each of
     * which leads to its section. Every turn of the page moves the bookmark.
     */

    // Internal
    private BookManager bookManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;

    // Session
    private int openingBookID;
    private MenuInstance bookMenuInstance;
    private BookInstance bookInstance;
    private BookmarkInstance bookmarkInstance;

    // Pages
    private TextFlowStruct textFlowStruct;
    private float setWidth;
    private float setHeight;
    private int setTextSize;
    private int character;
    private int page;

    // Internal \\

    @Override
    protected void create() {

        // Session
        this.openingBookID = BookSetting.BOOK_NONE;

        // Pages
        this.textFlowStruct = new TextFlowStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.bookManager = get(BookManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (bookMenuInstance == null) {
            awaitBook(windowInstance);
            return;
        }

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)
                || inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance)) {
            closeMenu();
            return;
        }

        if (isResized())
            setPages();

        if (inputManager.bindingClicked(KeyBindings.PAGE_BACK, windowInstance))
            turnBack();
        else if (inputManager.bindingClicked(KeyBindings.PAGE_FORWARD, windowInstance))
            turnForward();
    }

    // Open / Close \\

    private void awaitBook(WindowInstance windowInstance) {

        if (!playerManager.isPlayingForWindow(windowInstance.getWindowID()))
            return;

        if (openingBookID == BookSetting.BOOK_NONE) {
            this.bookmarkInstance = bookManager.resolveBookmark(playerManager.getPlayerForWindow(
                    windowInstance.getWindowID()).getConductHandle().getIdentity());
            this.openingBookID = bookmarkInstance.takeOpened();
        }

        if (openingBookID == BookSetting.BOOK_NONE)
            return;

        this.bookInstance = bookManager.createBook(openingBookID);

        if (bookInstance != null)
            openMenu(windowInstance);
    }

    private void openMenu(WindowInstance windowInstance) {

        this.bookMenuInstance = menuManager.openMenu(MenuSetting.MENU_BOOK, windowInstance);

        int section = bookmarkInstance.getSection(openingBookID);

        openSection(
                section <= bookInstance.getLastSection() ? section : BookSetting.BOOK_SECTION_TITLE_PAGE,
                bookmarkInstance.getCharacter(openingBookID));
    }

    public void closeMenu() {

        this.bookMenuInstance = menuManager.closeMenu(bookMenuInstance);
        bookManager.releaseBook(openingBookID);
        this.bookInstance = null;
        this.openingBookID = BookSetting.BOOK_NONE;
        textFlowStruct.release();
    }

    // Sections \\

    public void chooseSection(String section) {
        openSection(Integer.parseInt(section), 0);
    }

    public void openContents() {
        openSection(BookSetting.BOOK_SECTION_TITLE_PAGE, 0);
    }

    private void openSection(int section, int character) {

        menuManager.ejectAll(bookMenuInstance, MenuSetting.ENTRY_BOOK_CONTENTS);
        bookInstance.turnTo(section);
        this.character = character;

        if (bookInstance.isTitlePage())
            populateContents();

        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_SECTION).setFontText(bookInstance.getSectionTitle());
        setPages();
    }

    private void populateContents() {

        menuManager.inject(
                bookMenuInstance, MenuSetting.ENTRY_BOOK_CONTENTS, MenuSetting.MENU_BOOK_CONTENTS_TITLE);

        for (int i = 0; i < bookInstance.getBookHandle().getSectionCount(); i++) {

            ElementInstance rowElementInstance = menuManager.inject(
                    bookMenuInstance, MenuSetting.ENTRY_BOOK_CONTENTS, MenuSetting.MENU_BOOK_CONTENTS_ROW);

            rowElementInstance.setActionArgOverride(Integer.toString(i + BookSetting.BOOK_SECTION_FIRST));
            rowElementInstance.findChildById(MenuSetting.ELEMENT_BOOK_CONTENTS_ROW_LABEL)
                    .setFontText(bookInstance.getBookHandle().getSectionTitle(i));
        }
    }

    // Pages \\

    public void turnBack() {
        if (page > 0)
            showPages(page - MenuSetting.BOOK_SPREAD_PAGES);
        else if (!bookInstance.isTitlePage())
            openSection(bookInstance.getSection() - 1, Integer.MAX_VALUE);
    }

    public void turnForward() {
        if (page + MenuSetting.BOOK_SPREAD_PAGES < textFlowStruct.getPageCount())
            showPages(page + MenuSetting.BOOK_SPREAD_PAGES);
        else if (bookInstance.getSection() < bookInstance.getLastSection())
            openSection(bookInstance.getSection() + 1, 0);
    }

    private boolean isResized() {

        ElementInstance pageElementInstance = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT);

        return pageElementInstance.getComputedW() != setWidth || pageElementInstance.getComputedH() != setHeight
                || settings.minTextSize != setTextSize;
    }

    private void setPages() {

        ElementInstance pageElementInstance = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT);
        FontHandle fontHandle = pageElementInstance.getFontInstance().getHandle();

        this.setWidth = pageElementInstance.getComputedW();
        this.setHeight = pageElementInstance.getComputedH();
        this.setTextSize = settings.minTextSize;

        if (setWidth <= 0f || setHeight <= 0f)
            return;

        int linesPerPage = Math.clamp(
                (int) (setHeight / (setTextSize * MenuSetting.TYPESET_LINE_SPACING)),
                MenuSetting.BOOK_LINES_MIN, MenuSetting.BOOK_LINES_MAX);
        float fontSize = setHeight / (linesPerPage * MenuSetting.TYPESET_LINE_SPACING);

        TypesetUtility.flow(
                fontHandle, bookInstance.getText(), setWidth * fontHandle.getRasterPixelSize() / fontSize,
                linesPerPage, textFlowStruct);

        int characterPage = textFlowStruct.findPage(character);

        showPages(characterPage - characterPage % MenuSetting.BOOK_SPREAD_PAGES);
    }

    private void showPages(int page) {

        int linesPerPage = textFlowStruct.getLinesPerPage();
        int lastLine = Math.min(
                (page + MenuSetting.BOOK_SPREAD_PAGES) * linesPerPage, textFlowStruct.getLineCount()) - 1;

        this.page = page;
        this.character = textFlowStruct.getStart(page * linesPerPage);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT).setPage(textFlowStruct, page);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_RIGHT).setPage(textFlowStruct, page + 1);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_PROGRESS).setFontText(
                bookInstance.isTitlePage() ? "" : String.format(
                        MenuSetting.BOOK_PROGRESS_FORMAT, page + 1, textFlowStruct.getPageCount(),
                        Math.round(bookInstance.resolveShareRead(textFlowStruct.getEnd(lastLine))
                                * EngineSetting.PERCENT_MAX)));
        bookmarkInstance.mark(openingBookID, bookInstance.getSection(), character);
    }
}

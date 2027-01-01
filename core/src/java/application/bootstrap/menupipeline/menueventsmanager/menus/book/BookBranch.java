package application.bootstrap.menupipeline.menueventsmanager.menus.book;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.book.BookInstance;
import application.bootstrap.bookpipeline.book.BookmarkInstance;
import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.font.FontHandle;
import application.bootstrap.menupipeline.font.TextFlowStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.notebook.NotebookBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.TypesetUtility;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.KeyBindings;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.registry.RegistryUtility;

public class BookBranch extends BranchPackage {

    /*
     * Handles the book the player has open, a spread of two pages at a time. It opens once the book laid before the
     * player is in memory, at the place the bookmark keeps, and lets the text go when it closes; a journal is written
     * out anew each time by NotebookBranch, and opens at what was just written in it. A section is set in lines once,
     * for the size the pages have on the screen, and set again only when that size changes, staying at the same words.
     * The first spread is the title page, with the contents beside it, each of which leads to its section. Every turn
     * of the page moves the bookmark; BookPageBranch draws the pages and turns them.
     */

    // Internal
    private BookManager bookManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private NotebookBranch notebookBranch;
    private BookPageBranch bookPageBranch;

    // Session
    private ItemDefinitionHandle openItemDefinitionHandle;
    private MenuInstance bookMenuInstance;
    private BookInstance bookInstance;
    private BookmarkInstance bookmarkInstance;
    private long lookSeed;

    // Pages
    private TextFlowStruct textFlowStruct;
    private TextFlowStruct otherTextFlowStruct;
    private BookSpreadStruct bookSpreadStruct;
    private float setWidth;
    private float setHeight;
    private int setTextSize;
    private int character;
    private int page;

    // Internal \\

    @Override
    protected void create() {

        // Pages
        this.textFlowStruct = new TextFlowStruct();
        this.otherTextFlowStruct = new TextFlowStruct();
        this.bookSpreadStruct = new BookSpreadStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.bookManager = get(BookManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.notebookBranch = get(NotebookBranch.class);
        this.bookPageBranch = get(BookPageBranch.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (bookMenuInstance == null) {
            awaitBook(windowInstance);
            return;
        }

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)
                || inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance)
                || inputManager.bindingClicked(KeyBindings.NOTEBOOK, windowInstance)) {
            closeMenu();
            return;
        }

        bookPageBranch.advanceTurn();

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

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowInstance.getWindowID());

        if (openItemDefinitionHandle == null) {

            if (inputManager.bindingClicked(KeyBindings.NOTEBOOK, windowInstance))
                notebookBranch.takeUp(playerEntityInstance);

            this.bookmarkInstance = bookManager.resolveBookmark(playerEntityInstance.getConductHandle().getIdentity());
            takeOpened(playerEntityInstance, bookmarkInstance.takeOpened());
        }

        if (openItemDefinitionHandle == null)
            return;

        if (openItemDefinitionHandle.isBook())
            this.bookInstance = bookManager.createBook(openItemDefinitionHandle.getBookID());

        if (bookInstance != null)
            openMenu(windowInstance);
    }

    private void takeOpened(EntityInstance playerEntityInstance, ItemInstance itemInstance) {

        if (itemInstance == null)
            return;

        this.openItemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        if (openItemDefinitionHandle.isJournal()) {
            this.bookInstance = notebookBranch.writeOut(playerEntityInstance, itemInstance.getJournalIdentity());
            this.lookSeed = itemInstance.getJournalIdentity();
        }
        else
            this.lookSeed = RegistryUtility.toNameSeed(openItemDefinitionHandle.getItemName());
    }

    private void openMenu(WindowInstance windowInstance) {

        this.bookMenuInstance = menuManager.openMenu(MenuSetting.MENU_BOOK, windowInstance);
        this.setWidth = 0f;
        bookPageBranch.lay(
                bookMenuInstance, bookInstance.getBookHandle(), lookSeed, openItemDefinitionHandle.getCoverColor());

        boolean journal = openItemDefinitionHandle.isJournal();
        int bookID = openItemDefinitionHandle.getBookID();
        int section = journal
                ? notebookBranch.takeWritten() ? BookSetting.BOOK_SECTION_FIRST : BookSetting.BOOK_SECTION_TITLE_PAGE
                : bookmarkInstance.getSection(bookID);

        bookInstance.turnTo(section <= bookInstance.getLastSection() ? section : BookSetting.BOOK_SECTION_TITLE_PAGE);
        this.character = journal ? 0 : bookmarkInstance.getCharacter(bookID);
        setPages();
    }

    public void closeMenu() {

        this.bookMenuInstance = menuManager.closeMenu(bookMenuInstance);

        if (openItemDefinitionHandle.isBook())
            bookManager.releaseBook(openItemDefinitionHandle.getBookID());

        this.bookInstance = null;
        this.openItemDefinitionHandle = null;
        textFlowStruct.release();
        otherTextFlowStruct.release();
    }

    // Sections \\

    public void chooseSection(String section) {
        openSection(Integer.parseInt(section), 0);
    }

    public void openContents() {
        if (!bookInstance.isTitlePage())
            openSection(BookSetting.BOOK_SECTION_TITLE_PAGE, 0);
    }

    private void openSection(int section, int character) {

        boolean forward = section > bookInstance.getSection();
        TextFlowStruct leftTextFlowStruct = textFlowStruct;

        this.textFlowStruct = otherTextFlowStruct;
        this.otherTextFlowStruct = leftTextFlowStruct;
        this.character = character;
        bookInstance.turnTo(section);

        if (flowPages())
            turnTo(findSpread(), forward);
    }

    // Pages \\

    public void turnBack() {
        if (page > 0)
            turnTo(page - MenuSetting.BOOK_SPREAD_PAGES, false);
        else if (!bookInstance.isTitlePage())
            openSection(bookInstance.getSection() - 1, Integer.MAX_VALUE);
    }

    public void turnForward() {
        if (page + MenuSetting.BOOK_SPREAD_PAGES < textFlowStruct.getPageCount())
            turnTo(page + MenuSetting.BOOK_SPREAD_PAGES, true);
        else if (bookInstance.getSection() < bookInstance.getLastSection())
            openSection(bookInstance.getSection() + 1, 0);
    }

    private boolean isResized() {

        ElementInstance textElementInstance = findText();

        return textElementInstance.getComputedW() != setWidth || textElementInstance.getComputedH() != setHeight
                || settings.minTextSize != setTextSize;
    }

    private ElementInstance findText() {
        return bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT)
                .findChildById(MenuSetting.ELEMENT_BOOK_TEXT);
    }

    private void setPages() {

        if (!flowPages())
            return;

        setSpread(findSpread());
        bookPageBranch.show(bookSpreadStruct);
    }

    private boolean flowPages() {

        ElementInstance textElementInstance = findText();
        FontHandle fontHandle = textElementInstance.getFontInstance().getHandle();

        this.setWidth = textElementInstance.getComputedW();
        this.setHeight = textElementInstance.getComputedH();
        this.setTextSize = settings.minTextSize;

        if (setWidth <= 0f || setHeight <= 0f)
            return false;

        int linesPerPage = Math.clamp(
                (int) (setHeight / (setTextSize * MenuSetting.TYPESET_LINE_SPACING)),
                MenuSetting.BOOK_LINES_MIN, MenuSetting.BOOK_LINES_MAX);
        float fontSize = setHeight / (linesPerPage * MenuSetting.TYPESET_LINE_SPACING);

        TypesetUtility.flow(
                fontHandle, bookInstance.getText(), setWidth * fontHandle.getRasterPixelSize() / fontSize,
                linesPerPage, textFlowStruct);

        return true;
    }

    private int findSpread() {

        int characterPage = textFlowStruct.findPage(character);

        return characterPage - characterPage % MenuSetting.BOOK_SPREAD_PAGES;
    }

    private void turnTo(int page, boolean forward) {

        setSpread(page);
        bookPageBranch.turn(bookSpreadStruct, forward);
    }

    private void setSpread(int page) {

        int linesPerPage = textFlowStruct.getLinesPerPage();
        int lastLine = Math.min(
                (page + MenuSetting.BOOK_SPREAD_PAGES) * linesPerPage, textFlowStruct.getLineCount()) - 1;
        long spreadSeed = RandomUtility.mix64(lookSeed + bookInstance.getSection()) + page;

        this.page = page;
        this.character = textFlowStruct.getStart(page * linesPerPage);
        bookSpreadStruct.textFlowStruct = textFlowStruct;
        bookSpreadStruct.page = page;
        bookSpreadStruct.contents = bookInstance.isTitlePage();
        bookSpreadStruct.sectionTitle = bookInstance.getSectionTitle();
        bookSpreadStruct.shareRead = bookInstance.resolveShareRead(textFlowStruct.getEnd(lastLine));
        bookSpreadStruct.progress = bookInstance.isTitlePage() ? "" : String.format(
                MenuSetting.BOOK_PROGRESS_FORMAT, page + 1, textFlowStruct.getPageCount(),
                Math.round(bookSpreadStruct.shareRead * EngineSetting.PERCENT_MAX));
        bookSpreadStruct.leftSheet = RandomUtility.toUnitFloat(RandomUtility.mix64(spreadSeed));
        bookSpreadStruct.rightSheet = RandomUtility.toUnitFloat(RandomUtility.mix64(spreadSeed + 1));

        if (openItemDefinitionHandle.isBook())
            bookmarkInstance.mark(openItemDefinitionHandle.getBookID(), bookInstance.getSection(), character);
    }
}

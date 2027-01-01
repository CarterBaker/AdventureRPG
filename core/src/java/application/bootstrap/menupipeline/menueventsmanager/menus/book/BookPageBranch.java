package application.bootstrap.menupipeline.menueventsmanager.menus.book;

import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.bookpipeline.book.BookHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.PageTurnStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector4;

public class BookPageBranch extends BranchPackage {

    /*
     * Shows the pages of the open book and turns them. lay() puts a book on the menu, its paper as old and tinted as
     * its seed says and its cover in the color it is bound in. show() lays two pages open at once, and turn() carries
     * one leaf over from those that were open: the page it is lifted from goes with it on its front or back, the page
     * it comes to lie on is covered, and the one it uncovers shows as far as the leaf has left it. A turn asked for
     * while another runs begins from where that one would have ended.
     */

    // Internal
    private MenuManager menuManager;

    // Session
    private MenuInstance bookMenuInstance;
    private BookHandle bookHandle;
    private MaterialInstance spreadMaterialInstance;
    private ElementInstance[] faces;
    private ElementInstance[] faceTexts;
    private ElementInstance[] faceFooters;

    // Turn
    private BookSpreadStruct shownBookSpreadStruct;
    private PageTurnStruct frontPageTurnStruct;
    private PageTurnStruct backPageTurnStruct;
    private boolean turning;
    private boolean forward;
    private float turnedSeconds;

    // Uniforms
    private Vector4 coverVector4;
    private Vector4 lookVector4;
    private Vector4 sheetsVector4;
    private Vector4 turnVector4;

    // Internal \\

    @Override
    protected void create() {

        // Session
        this.faces = new ElementInstance[MenuSetting.BOOK_PAGE_FACES];
        this.faceTexts = new ElementInstance[MenuSetting.BOOK_PAGE_FACES];
        this.faceFooters = new ElementInstance[MenuSetting.BOOK_PAGE_FACES];

        // Turn
        this.shownBookSpreadStruct = new BookSpreadStruct();
        this.frontPageTurnStruct = new PageTurnStruct(true);
        this.backPageTurnStruct = new PageTurnStruct(false);

        // Uniforms
        this.coverVector4 = new Vector4();
        this.lookVector4 = new Vector4();
        this.sheetsVector4 = new Vector4();
        this.turnVector4 = new Vector4();
    }

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
    }

    // Lay \\

    void lay(MenuInstance bookMenuInstance, BookHandle bookHandle, long lookSeed, Color coverColor) {

        this.bookMenuInstance = bookMenuInstance;
        this.bookHandle = bookHandle;
        this.spreadMaterialInstance = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_SPREAD)
                .getSpriteInstance().getModelInstance().getMaterial();

        for (int i = 0; i < MenuSetting.BOOK_PAGE_FACES; i++) {
            faces[i] = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT + i);
            faceTexts[i] = faces[i].findChildById(MenuSetting.ELEMENT_BOOK_TEXT);
            faceFooters[i] = faces[i].findChildById(MenuSetting.ELEMENT_BOOK_FOOTER);
        }

        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_FRONT).setPageTurn(frontPageTurnStruct);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_BACK).setPageTurn(backPageTurnStruct);
        coverVector4.set(coverColor.r, coverColor.g, coverColor.b, EngineSetting.COLOR_CHANNEL_MAX);
        lookVector4.set(
                RandomUtility.toUnitFloat(RandomUtility.mix64(lookSeed + MenuSetting.BOOK_AGE_SALT)),
                RandomUtility.toUnitFloat(RandomUtility.mix64(lookSeed + MenuSetting.BOOK_TINT_SALT)), 0f, 0f);
        spreadMaterialInstance.setUniform(MenuSetting.BOOK_COVER_UNIFORM, coverVector4);
    }

    // Show \\

    void show(BookSpreadStruct bookSpreadStruct) {

        shownBookSpreadStruct.set(bookSpreadStruct);
        settle();
    }

    void turn(BookSpreadStruct bookSpreadStruct, boolean forward) {

        BookSpreadStruct leftBookSpreadStruct = forward ? shownBookSpreadStruct : bookSpreadStruct;
        BookSpreadStruct rightBookSpreadStruct = forward ? bookSpreadStruct : shownBookSpreadStruct;

        setLeft(MenuSetting.ENTRY_BOOK_LEFT, leftBookSpreadStruct);
        setRight(MenuSetting.ENTRY_BOOK_RIGHT, MenuSetting.ENTRY_BOOK_RIGHT_CONTENTS, rightBookSpreadStruct);
        setRight(MenuSetting.ENTRY_BOOK_FRONT, MenuSetting.ENTRY_BOOK_FRONT_CONTENTS, leftBookSpreadStruct);
        setLeft(MenuSetting.ENTRY_BOOK_BACK, rightBookSpreadStruct);
        sheetsVector4.set(
                leftBookSpreadStruct.leftSheet, rightBookSpreadStruct.rightSheet,
                leftBookSpreadStruct.rightSheet, rightBookSpreadStruct.leftSheet);
        shownBookSpreadStruct.set(bookSpreadStruct);

        this.turning = true;
        this.forward = forward;
        this.turnedSeconds = 0f;
        advance();
    }

    private void settle() {

        this.turning = false;
        frontPageTurnStruct.settle();
        backPageTurnStruct.settle();
        setLeft(MenuSetting.ENTRY_BOOK_LEFT, shownBookSpreadStruct);
        setRight(MenuSetting.ENTRY_BOOK_RIGHT, MenuSetting.ENTRY_BOOK_RIGHT_CONTENTS, shownBookSpreadStruct);
        menuManager.ejectAll(bookMenuInstance, MenuSetting.ENTRY_BOOK_FRONT_CONTENTS);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT).setMaskInsets(0f, 0f);
        bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_RIGHT).setMaskInsets(0f, 0f);
        sheetsVector4.set(shownBookSpreadStruct.leftSheet, shownBookSpreadStruct.rightSheet, 0f, 0f);
        turnVector4.set(0f, 1f, 0f, 0f);
        pushUniforms();
    }

    private void setLeft(int face, BookSpreadStruct bookSpreadStruct) {
        setFace(face, bookSpreadStruct, bookSpreadStruct.page, bookSpreadStruct.sectionTitle);
    }

    private void setRight(int face, int contentsEntry, BookSpreadStruct bookSpreadStruct) {

        setFace(face, bookSpreadStruct, bookSpreadStruct.page + 1, bookSpreadStruct.progress);
        menuManager.ejectAll(bookMenuInstance, contentsEntry);

        if (bookSpreadStruct.contents)
            populateContents(contentsEntry);
    }

    private void setFace(int face, BookSpreadStruct bookSpreadStruct, int page, String footer) {

        int index = face - MenuSetting.ENTRY_BOOK_LEFT;

        faceTexts[index].setPage(bookSpreadStruct.textFlowStruct, page);
        faceFooters[index].setFontText(footer);
    }

    // Contents \\

    private void populateContents(int contentsEntry) {

        if (bookHandle.getSectionCount() == 0)
            return;

        boolean lying = contentsEntry == MenuSetting.ENTRY_BOOK_RIGHT_CONTENTS;

        menuManager.inject(bookMenuInstance, contentsEntry, MenuSetting.MENU_BOOK_CONTENTS_TITLE);

        for (int i = 0; i < bookHandle.getSectionCount(); i++) {

            ElementInstance rowElementInstance = menuManager.inject(
                    bookMenuInstance, contentsEntry,
                    lying ? MenuSetting.MENU_BOOK_CONTENTS_ROW : MenuSetting.MENU_BOOK_CONTENTS_LINE);

            if (lying)
                rowElementInstance.setActionArgOverride(Integer.toString(i + BookSetting.BOOK_SECTION_FIRST));

            rowElementInstance.findChildById(MenuSetting.ELEMENT_BOOK_CONTENTS_ROW_LABEL)
                    .setFontText(bookHandle.getSectionTitle(i));
        }
    }

    // Turn \\

    void advanceTurn() {

        if (!turning)
            return;

        this.turnedSeconds += internal.getDeltaTime();

        if (turnedSeconds >= MenuSetting.BOOK_TURN_SECONDS)
            settle();
        else
            advance();
    }

    private void advance() {

        ElementInstance leftElementInstance = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_LEFT);
        ElementInstance rightElementInstance = bookMenuInstance.getEntryPoint(MenuSetting.ENTRY_BOOK_RIGHT);
        float share = CurveUtility.smoothstep(turnedSeconds / MenuSetting.BOOK_TURN_SECONDS);

        turnSide(frontPageTurnStruct, rightElementInstance, share);
        turnSide(backPageTurnStruct, rightElementInstance, share);
        leftElementInstance.setMaskInsets(0f, frontPageTurnStruct.resolveCovered(false));
        rightElementInstance.setMaskInsets(frontPageTurnStruct.resolveCovered(true), 0f);
        turnVector4.set(frontPageTurnStruct.getStartAngle(), frontPageTurnStruct.getBend(), 1f, 0f);
        pushUniforms();
    }

    private void turnSide(PageTurnStruct pageTurnStruct, ElementInstance rightElementInstance, float share) {

        pageTurnStruct.lay(
                rightElementInstance.getComputedLeft(), rightElementInstance.getComputedW(),
                rightElementInstance.getComputedTop() + rightElementInstance.getComputedH() * EngineSetting.HALF);
        pageTurnStruct.turn(share, forward);
    }

    private void pushUniforms() {

        lookVector4.z = shownBookSpreadStruct.shareRead;
        spreadMaterialInstance.setUniform(MenuSetting.BOOK_LOOK_UNIFORM, lookVector4);
        spreadMaterialInstance.setUniform(MenuSetting.BOOK_SHEETS_UNIFORM, sheetsVector4);
        spreadMaterialInstance.setUniform(MenuSetting.BOOK_TURN_UNIFORM, turnVector4);
    }
}

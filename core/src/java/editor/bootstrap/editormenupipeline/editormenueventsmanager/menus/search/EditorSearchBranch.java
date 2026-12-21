package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menu.MenuNodeStruct;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.runtime.EditorSetting;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EditorSearchBranch extends BranchPackage implements InputListener {

    /*
     * The search box centred in the main window's toolbar, between the menus
     * and Layouts, as an IDE's search everywhere: it finds every item of every
     * toolbar menu by its name, its menu or the section it stands under, read
     * from the menus' own data the first time it is used, so a menu item added
     * is found with nothing more to write. A click focuses it; typing lists
     * the matches below it, those whose names open with the query first, Up
     * and Down move the one marked, Enter or a click runs it through the menu
     * item's own action, and Escape or a click elsewhere puts the box down.
     * While it is focused the shortcuts hold off, as they do for every dialog
     * that takes typing.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private ElementHitSystem elementHitSystem;

    // Index
    private ObjectArrayList<EditorSearchEntryStruct> entries;
    private String walkSection;

    // Field
    private SearchFieldStruct searchFieldStruct;
    private MenuInstance menuInstance;
    private Input textInput;

    // Results
    private IntArrayList shownEntries;
    private int markedResult;
    private ElementInstance elementInstance;
    private ObjectArrayList<ElementInstance> resultRows;

    // Colors
    private MenuColorStruct menuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Index
        this.entries = new ObjectArrayList<>();

        // Field
        this.searchFieldStruct = new SearchFieldStruct(EditorMenuSetting.SEARCH_EDITOR_PLACEHOLDER);

        // Results
        this.shownEntries = new IntArrayList();
        this.resultRows = new ObjectArrayList<>();

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.CONTROL_HOVER, MenuSetting.MENU_THEME_ALPHA_DEFAULT);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
    }

    @Override
    protected void update() {

        if (!searchFieldStruct.isFocused())
            return;

        if (!menuInstance.getWindow().hasCompositeTarget()) {
            blur();
            return;
        }

        Input rawInput = inputManager.getRawInput(menuInstance.getWindow());

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            blur();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            runEntry(markedResult);
            return;
        }

        if (rawInput.isKeyClicked(Keys.DOWN))
            markResult(markedResult + 1);
        else if (rawInput.isKeyClicked(Keys.UP))
            markResult(markedResult - 1);

        if (rawInput.isKeyClicked(Keys.BACKSPACE) && searchFieldStruct.erase())
            showResults();

        if (rawInput.isMouseClicked(Buttons.LEFT) && !isPointerOverSearch())
            blur();
    }

    // Field \\

    public void focus(MenuInstance menuMenuInstance) {

        if (searchFieldStruct.isFocused())
            return;

        this.menuInstance = menuMenuInstance;

        if (entries.isEmpty())
            indexMenus(menuMenuInstance);

        searchFieldStruct.bind(findElement(menuMenuInstance, EditorMenuSetting.ELEMENT_SEARCH_LABEL));
        searchFieldStruct.focus();

        this.textInput = inputManager.getRawInput(menuMenuInstance.getWindow());
        textInput.addListener(this);

        showResults();
    }

    private void blur() {

        if (textInput != null) {
            textInput.removeListener(this);
            textInput = null;
        }

        searchFieldStruct.clear();
        searchFieldStruct.blur();
        hideResults();
    }

    @Override
    public void onChar(char character) {
        if (searchFieldStruct.type(character))
            showResults();
    }

    public boolean isFocused() {
        return searchFieldStruct.isFocused();
    }

    public boolean isShowingResults(MenuInstance menuMenuInstance) {
        return elementInstance != null && menuMenuInstance == menuInstance;
    }

    // Index \\

    private void indexMenus(MenuInstance menuInstance) {
        for (String menuElement : EditorSetting.MENU_BAR_MENU_ELEMENTS) {

            ElementInstance elementInstance = findElement(menuInstance, menuElement);

            if (elementInstance == null)
                continue;

            ElementHandle elementHandle = findDropdown(elementInstance);

            if (elementHandle == null)
                continue;

            this.walkSection = null;
            indexNodes(elementHandle.getChildren(), findText(elementInstance));
        }
    }

    private ElementHandle findDropdown(ElementInstance elementInstance) {

        ElementHandle elementHandle = elementInstance.getHandle();

        if (elementHandle.hasHoverEnterState() && elementHandle.getHoverEnterState().hasMaster())
            return elementHandle.getHoverEnterState().getMaster();

        ObjectArrayList<ElementInstance> children = elementInstance.getChildren();

        for (int i = 0; i < children.size(); i++) {

            ElementHandle foundElementHandle = findDropdown(children.get(i));

            if (foundElementHandle != null)
                return foundElementHandle;
        }

        return null;
    }

    private void indexNodes(ObjectArrayList<MenuNodeStruct> nodes, String menuTitle) {
        for (int i = 0; i < nodes.size(); i++) {

            MenuNodeStruct menuNodeStruct = nodes.get(i);
            ElementHandle elementHandle = menuNodeStruct.getMaster();
            String actionClass = menuNodeStruct.getActionClassOverride() != null
                    ? menuNodeStruct.getActionClassOverride()
                    : elementHandle.getElementData().getActionClass();
            String actionMethod = menuNodeStruct.getActionMethodOverride() != null
                    ? menuNodeStruct.getActionMethodOverride()
                    : elementHandle.getElementData().getActionMethod();

            if (elementHandle.getId().endsWith(EditorMenuSetting.SEARCH_SECTION_SUFFIX)) {
                this.walkSection = findText(menuNodeStruct);
                continue;
            }

            String label = actionClass != null && actionMethod != null ? findText(menuNodeStruct) : null;

            if (label == null) {
                indexNodes(menuNodeStruct.getChildren(), menuTitle);
                continue;
            }

            String actionArg = menuNodeStruct.getActionArgOverride() != null
                    ? menuNodeStruct.getActionArgOverride()
                    : elementHandle.getElementData().getActionArg();
            String path = walkSection != null
                    ? menuTitle + EditorMenuSetting.SEARCH_PATH_SEPARATOR + walkSection
                    : menuTitle;

            entries.add(new EditorSearchEntryStruct(label, path, actionClass, actionMethod, actionArg));
        }
    }

    private String findText(MenuNodeStruct menuNodeStruct) {

        String text =
                menuNodeStruct.getTextOverride() != null ? menuNodeStruct.getTextOverride()
                : menuNodeStruct.getMaster().getText();

        if (text != null && !text.isEmpty())
            return text;

        ObjectArrayList<MenuNodeStruct> children = menuNodeStruct.getChildren();

        for (int i = 0; i < children.size(); i++) {

            String found = findText(children.get(i));

            if (found != null)
                return found;
        }

        return null;
    }

    private String findText(ElementInstance elementInstance) {

        String text = elementInstance.getText();

        if (text != null && !text.isEmpty())
            return text;

        ObjectArrayList<ElementInstance> children = elementInstance.getChildren();

        for (int i = 0; i < children.size(); i++) {

            String found = findText(children.get(i));

            if (found != null)
                return found;
        }

        return null;
    }

    // Results \\

    private void showResults() {

        shownEntries.clear();

        if (!searchFieldStruct.isEmpty()) {
            collectResults(EditorMenuSetting.SEARCH_RANK_OPENS);
            collectResults(EditorMenuSetting.SEARCH_RANK_LABEL);
            collectResults(EditorMenuSetting.SEARCH_RANK_PATH);
        }

        this.markedResult = 0;
        layoutResults();
    }

    private void collectResults(int rank) {
        for (int i = 0; i < entries.size() && shownEntries.size() < EditorMenuSetting.SEARCH_RESULTS_MAX; i++) {

            EditorSearchEntryStruct editorSearchEntryStruct = entries.get(i);

            if (rankOf(editorSearchEntryStruct) == rank)
                shownEntries.add(i);
        }
    }

    private int rankOf(EditorSearchEntryStruct editorSearchEntryStruct) {

        if (searchFieldStruct.opens(editorSearchEntryStruct.getLabel()))
            return EditorMenuSetting.SEARCH_RANK_OPENS;

        if (searchFieldStruct.matches(editorSearchEntryStruct.getLabel()))
            return EditorMenuSetting.SEARCH_RANK_LABEL;

        return searchFieldStruct.matches(editorSearchEntryStruct.getPath())
                ? EditorMenuSetting.SEARCH_RANK_PATH
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private void layoutResults() {

        hideResults();

        if (shownEntries.isEmpty())
            return;

        ElementInstance anchorElementInstance = menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_SEARCH_RESULTS);

        this.elementInstance = menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_SEARCH_RESULTS,
                EditorMenuSetting.MENU_EDITOR_SEARCH_RESULTS_PANEL);
        elementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(
                        Math.max(
                        anchorElementInstance.getComputedW(), EditorMenuSetting.SEARCH_RESULTS_MIN_WIDTH_PIXELS)),
                DimensionValueStruct.ofAbsolute(shownEntries.size() * EditorMenuSetting.SEARCH_RESULT_ROW_PIXELS
                        + EditorMenuSetting.SEARCH_RESULTS_PADDING_PIXELS)));

        ElementInstance listElementInstance =
                elementInstance.findChildById(EditorMenuSetting.ELEMENT_SEARCH_RESULTS_LIST);

        for (int i = 0; i < shownEntries.size(); i++)
            resultRows.add(injectResult(listElementInstance, i, entries.get(shownEntries.getInt(i))));

        markResult(0);
    }

    private ElementInstance injectResult(
            ElementInstance elementInstance,
            int result,
            EditorSearchEntryStruct editorSearchEntryStruct) {
        return menuManager.inject(
                elementInstance, EditorMenuSetting.MENU_EDITOR_SEARCH_RESULT_TEMPLATE,
                row -> {
                    row.setActionArgOverride(Integer.toString(result));
                    row.findChildById(EditorMenuSetting.ELEMENT_SEARCH_RESULT_LABEL).setFontText(
                            editorSearchEntryStruct.getLabel());
                    row.findChildById(EditorMenuSetting.ELEMENT_SEARCH_RESULT_PATH).setFontText(
                            editorSearchEntryStruct.getPath());
                });
    }

    private void hideResults() {

        resultRows.clear();

        if (elementInstance == null)
            return;

        menuManager.eject(menuInstance, EditorMenuSetting.ENTRY_SEARCH_RESULTS, elementInstance);
        this.elementInstance = null;
    }

    private void markResult(int result) {

        if (resultRows.isEmpty())
            return;

        int marked = Math.floorMod(result, resultRows.size());

        if (markedResult < resultRows.size())
            resultRows.get(markedResult).setColorOverride(null);

        this.markedResult = marked;
        resultRows.get(marked).setColorOverride(menuColorStruct);
    }

    public void runResult(String result) {
        runEntry(Integer.parseInt(result));
    }

    private void runEntry(int result) {

        if (result < 0 || result >= shownEntries.size())
            return;

        EditorSearchEntryStruct editorSearchEntryStruct = entries.get(shownEntries.getInt(result));
        MenuInstance menuMenuInstance = menuInstance;

        blur();
        elementHitSystem.executeAction(
                editorSearchEntryStruct.getActionClass(),
                editorSearchEntryStruct.getActionMethod(),
                editorSearchEntryStruct.getActionArg(),
                menuMenuInstance.getWindow());
    }

    // Utility \\

    private boolean isPointerOverSearch() {

        float x = inputManager.getHoverMouseX(menuInstance.getWindow());
        float y = inputManager.getHoverMouseY(menuInstance.getWindow());

        return contains(findElement(menuInstance, EditorSetting.ELEMENT_SEARCH_MENU), x, y)
                || elementInstance != null && contains(
                        elementInstance.findChildById(EditorMenuSetting.ELEMENT_SEARCH_RESULTS_CONTENT), x, y);
    }

    private boolean contains(ElementInstance elementInstance, float x, float y) {
        return elementInstance != null
                && x >= elementInstance.getComputedLeft()
                && x <= elementInstance.getComputedLeft() + elementInstance.getComputedW()
                && y >= elementInstance.getComputedTop()
                && y <= elementInstance.getComputedTop() + elementInstance.getComputedH();
    }

    private ElementInstance findElement(MenuInstance menuInstance, String id) {

        ObjectArrayList<ElementInstance> elements = menuInstance.getElements();

        for (int i = 0; i < elements.size(); i++) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.getElementData().getId().equals(id))
                return elementInstance;

            ElementInstance foundElementInstance = elementInstance.findChildById(id);

            if (foundElementInstance != null)
                return foundElementInstance;
        }

        return null;
    }
}

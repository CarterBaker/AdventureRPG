package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import editor.runtime.EditorSetting;
import engine.input.Input;
import engine.input.Keys;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InfoDialogBranch extends BranchPackage {

    /*
     * The dialog New, Duplicate and Delete open for any content entry, as an
     * import dialog lays out everything it needs before it acts. New and
     * Duplicate show the entry's name and every plain field it starts with,
     * each with the control that fits it (a slider with step buttons and a
     * typed value for a number, a choice stepped through for a switch, an
     * enum or a name of other content, a typed value otherwise), and the
     * status line says what still stands in the way; Create makes the entry
     * only once nothing does. Delete lists every place the entry is named,
     * each with what becomes of it, removed or replaced by a name chosen, and
     * Delete carries the plan out. Cancel or Escape closes with nothing done.
     * The draft and the plan are InfoManager's; this only shows them.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private InfoManager infoManager;
    private NameDialogBranch nameDialogBranch;

    // Dialog
    private MenuInstance menuInstance;
    private boolean deleting;
    private String draftName;

    // Rows
    private ObjectArrayList<String> rowFields;
    private ObjectArrayList<ElementInstance> rows;
    private IntArrayList rowSliderSteps;

    // Internal \\

    @Override
    protected void create() {

        // Rows
        this.rowFields = new ObjectArrayList<>();
        this.rows = new ObjectArrayList<>();
        this.rowSliderSteps = new IntArrayList();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.infoManager = get(InfoManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    @Override
    protected void update() {

        if (menuInstance == null)
            return;

        WindowInstance windowInstance = menuInstance.getWindow();

        if (!windowInstance.hasCompositeTarget()) {
            cancel();
            return;
        }

        fitToWindow(windowInstance);

        Input rawInput = inputManager.getRawInput(windowInstance);

        if (!nameDialogBranch.isOpen() && rawInput.isKeyClicked(Keys.ESCAPE))
            cancel();
    }

    // Dialog \\

    public void openNew(WindowInstance windowInstance) {
        if (menuInstance == null && infoManager.beginNewDraft())
            open(windowInstance, false);
    }

    public void openCopy(WindowInstance windowInstance) {
        if (menuInstance == null && infoManager.beginCopyDraft())
            open(windowInstance, false);
    }

    public void openDelete(WindowInstance windowInstance) {
        if (menuInstance == null && infoManager.beginDeletePlan())
            open(windowInstance, true);
    }

    private void open(WindowInstance windowInstance, boolean deletePlan) {

        this.deleting = deletePlan;
        this.draftName = "";
        this.menuInstance =
                menuManager.openMenuWindow(EditorMenuSetting.MENU_INFO_DIALOG, windowInstance.getGLWindow());

        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_INFO_DIALOG_TITLE)
                .setFontText(deletePlan ? infoManager.getDeleteTitle() : infoManager.getDraftTitle());
        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_INFO_DIALOG_CONFIRM).setFontText(deletePlan
                ? EditorMenuSetting.INFO_DIALOG_CONFIRM_DELETE
                : EditorMenuSetting.INFO_DIALOG_CONFIRM_CREATE);

        if (deletePlan)
            injectPlanRows();
        else
            injectDraftRows();

        refreshRows();
    }

    private void close() {

        if (menuInstance == null)
            return;

        menuManager.closeMenuWindow(menuInstance);
        this.menuInstance = null;
        rowFields.clear();
        rows.clear();
        rowSliderSteps.clear();
    }

    private void fitToWindow(WindowInstance windowInstance) {

        WindowInstance osWindowInstance = windowInstance.getGLWindow();

        if (!windowInstance.isPlacedAt(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight()))
            windowInstance.place(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight());
    }

    // Rows \\

    private void injectDraftRows() {

        injectHeader(EditorMenuSetting.INFO_DIALOG_HEADER_NAME);
        injectRow(EditorMenuSetting.MENU_INFO_DIALOG_TEXT_ROW,
                EditorMenuSetting.INFO_DIALOG_LABEL_NAME, EditorMenuSetting.INFO_DIALOG_FIELD_NAME);

        ObjectArrayList<String> keys = infoManager.getDraftKeys();

        if (!keys.isEmpty())
            injectHeader(EditorMenuSetting.INFO_DIALOG_HEADER_FIELDS);

        for (int i = 0; i < keys.size(); i++)
            injectRow(resolveTemplate(keys.get(i)), LabelUtility.toWords(keys.get(i)), keys.get(i));
    }

    private String resolveTemplate(String key) {

        InfoFieldType type = infoManager.getDraftType(key);

        if (type == InfoFieldType.INT || type == InfoFieldType.FLOAT)
            return EditorMenuSetting.MENU_INFO_DIALOG_SLIDER_ROW;

        return infoManager.isDraftChoice(key)
                ? EditorMenuSetting.MENU_INFO_DIALOG_OPTION_ROW
                : EditorMenuSetting.MENU_INFO_DIALOG_TEXT_ROW;
    }

    private void injectPlanRows() {

        int linkCount = infoManager.getDeleteLinkCount();

        if (linkCount > 0)
            injectHeader(EditorMenuSetting.INFO_DIALOG_HEADER_USES);

        for (int i = 0; i < linkCount; i++)
            injectRow(EditorMenuSetting.MENU_INFO_DIALOG_OPTION_ROW,
                    infoManager.describeDeleteLink(i), Integer.toString(i));
    }

    private void injectHeader(String label) {
        menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_INFO_DIALOG_OPTIONS,
                EditorMenuSetting.MENU_INFO_DIALOG_HEADER_ROW,
                row -> row.findChildById(EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_LABEL).setFontText(label));
    }

    private void injectRow(String template, String label, String field) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, EditorMenuSetting.ENTRY_INFO_DIALOG_OPTIONS, template, row -> {
                    row.findChildById(EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_LABEL).setFontText(label);
                    bind(row, EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_VALUE_BUTTON, field);
                    bind(row, EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_PREVIOUS, field);
                    bind(row, EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_NEXT, field);

                    ElementInstance trackElementInstance =
                            row.findChildById(EditorMenuSetting.ELEMENT_INFO_DIALOG_SLIDER_TRACK);

                    if (trackElementInstance != null)
                        trackElementInstance.setOnDragArgOverride(field);
                });

        rowFields.add(field);
        rows.add(elementInstance);
        rowSliderSteps.add(0);
    }

    private void bind(ElementInstance elementInstance, String elementID, String field) {

        ElementInstance elementElementInstance = elementInstance.findChildById(elementID);

        if (elementElementInstance != null)
            elementElementInstance.setActionArgOverride(field);
    }

    private void refreshRows() {

        for (int i = 0; i < rows.size(); i++)
            refreshRow(i);

        menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_INFO_DIALOG_STATUS).setFontText(resolveStatus());
    }

    private void refreshRow(int index) {

        String field = rowFields.get(index);
        ElementInstance elementInstance = rows.get(index);

        if (deleting) {
            setValue(elementInstance, infoManager.getDeleteChoiceText(Integer.parseInt(field)));
            return;
        }

        if (field.equals(EditorMenuSetting.INFO_DIALOG_FIELD_NAME)) {
            setValue(elementInstance, draftName);
            return;
        }

        String text = infoManager.getDraftValueText(field);

        setValue(elementInstance, text.isEmpty() ? InfoSetting.INFO_VALUE_NONE : text);

        ElementInstance trackElementInstance =
                elementInstance.findChildById(EditorMenuSetting.ELEMENT_INFO_DIALOG_SLIDER_TRACK);

        if (trackElementInstance != null)
            SliderUtility.placeKnob(
            trackElementInstance, EditorMenuSetting.ELEMENT_INFO_DIALOG_SLIDER_KNOB, SliderUtility.resolveStep(
                    infoManager.hasDraftRange(field)
                            ? infoManager.getDraftFraction(field)
                            : PropertiesSetting.SLIDER_REST_FRACTION
                            + rowSliderSteps.getInt(index) / (float) EditorSetting.INFO_SLIDER_STEPS));
    }

    private void setValue(ElementInstance elementInstance, String value) {
        elementInstance.findChildById(EditorMenuSetting.ELEMENT_INFO_DIALOG_ROW_VALUE).setFontText(value);
    }

    private String resolveStatus() {

        String problem = findProblem();

        if (!problem.isEmpty())
            return problem;

        if (!deleting)
            return EditorMenuSetting.INFO_DIALOG_READY_CREATE;

        return infoManager.getDeleteLinkCount() > 0
                ? EditorMenuSetting.INFO_DIALOG_READY_DELETE_PLAN
                : EditorMenuSetting.INFO_DIALOG_READY_DELETE;
    }

    private String findProblem() {
        return deleting ? infoManager.findDeleteProblem() : infoManager.findDraftProblem(draftName);
    }

    // Fields \\

    public void dragSlider(String field, WindowInstance windowInstance, ElementInstance elementInstance) {

        int index = rowFields.indexOf(field);

        if (menuInstance == null || deleting || index < 0)
            return;

        float fraction = SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance);

        if (infoManager.hasDraftRange(field)) {
            infoManager.setDraftFraction(field, fraction);
            refreshRows();
            return;
        }

        int steps = Math.round((fraction - PropertiesSetting.SLIDER_REST_FRACTION) * EditorSetting.INFO_SLIDER_STEPS);
        int moved = steps - rowSliderSteps.getInt(index);

        if (moved == 0)
            return;

        rowSliderSteps.set(index, steps);
        infoManager.stepDraftValue(field, moved);
        refreshRows();
    }

    public void previousOption(String field) {
        stepField(field, -1);
    }

    public void nextOption(String field) {
        stepField(field, 1);
    }

    private void stepField(String field, int direction) {

        if (menuInstance == null || field.equals(EditorMenuSetting.INFO_DIALOG_FIELD_NAME))
            return;

        if (deleting)
            infoManager.stepDeleteChoice(Integer.parseInt(field), direction);
        else
            infoManager.stepDraftValue(field, direction);

        refreshRows();
    }

    public void typeOption(String field, WindowInstance windowInstance) {

        if (menuInstance == null || deleting)
            return;

        if (field.equals(EditorMenuSetting.INFO_DIALOG_FIELD_NAME)) {
            nameDialogBranch.openText(windowInstance, EditorMenuSetting.INFO_DIALOG_LABEL_NAME, draftName,
                    typed -> !typed.isEmpty(), typed -> {
                        this.draftName = typed;
                        refreshRows();
                    });
            return;
        }

        nameDialogBranch.openText(
                windowInstance, EditorMenuSetting.DIALOG_TITLE_EDIT_PREFIX + LabelUtility.toWords(field),
                infoManager.getDraftValueText(field),
                typed -> infoManager.isDraftValueValid(field, typed),
                typed -> {
                    infoManager.editDraftValue(field, typed);
                    refreshRows();
                });
    }

    // Buttons \\

    public void confirm() {

        if (menuInstance == null)
            return;

        if (!findProblem().isEmpty()) {
            refreshRows();
            return;
        }

        boolean done = deleting ? infoManager.applyDeletePlan() : infoManager.createFromDraft(draftName);

        if (done || !isHeld())
            close();
        else
            menuInstance.getEntryPoint(EditorMenuSetting.ENTRY_INFO_DIALOG_STATUS).setFontText(
            infoManager.getRefusal());
    }

    private boolean isHeld() {
        return deleting ? infoManager.isPlanningDelete() : infoManager.isDrafting();
    }

    public void cancel() {

        if (deleting)
            infoManager.endDeletePlan();
        else
            infoManager.endDraft();

        close();
    }
}

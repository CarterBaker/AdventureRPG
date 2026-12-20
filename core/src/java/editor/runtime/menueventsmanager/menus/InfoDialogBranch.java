package editor.runtime.menueventsmanager.menus;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.runtime.EditorSetting;
import editor.runtime.label.LabelUtility;
import editor.runtime.slider.SliderUtility;
import engine.input.Input;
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
    private MenuInstance dialog;
    private boolean deleting;
    private String draftName;

    // Rows — the field each row sets (a draft's key, the name, or a link's index), and its slider's steps moved
    private ObjectArrayList<String> rowFields;
    private ObjectArrayList<ElementInstance> rows;
    private IntArrayList rowSliderSteps;

    // Base \\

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

        if (dialog == null)
            return;

        WindowInstance window = dialog.getWindow();

        if (!window.hasCompositeTarget()) {
            cancel();
            return;
        }

        fitToWindow(window);

        Input rawInput = inputManager.getRawInput(window);

        if (!nameDialogBranch.isOpen() && rawInput.isKeyClicked(EditorSetting.KEY_ESCAPE))
            cancel();
    }

    // Dialog \\

    // A blank entry of the schema selected in the Hierarchy, made where New would make it
    public void openNew(WindowInstance window) {
        if (dialog == null && infoManager.beginNewDraft())
            open(window, false);
    }

    // A copy of the entry selected, under a name of its own
    public void openCopy(WindowInstance window) {
        if (dialog == null && infoManager.beginCopyDraft())
            open(window, false);
    }

    // The entry selected, with what becomes of every place it is named
    public void openDelete(WindowInstance window) {
        if (dialog == null && infoManager.beginDeletePlan())
            open(window, true);
    }

    private void open(WindowInstance window, boolean deletePlan) {

        this.deleting = deletePlan;
        this.draftName = "";
        this.dialog = menuManager.openMenuWindow(EditorSetting.MENU_INFO_DIALOG, window.getGLWindow());

        dialog.getEntryPoint(EditorSetting.ENTRY_INFO_DIALOG_TITLE)
                .setFontText(deletePlan ? infoManager.getDeleteTitle() : infoManager.getDraftTitle());
        dialog.getEntryPoint(EditorSetting.ENTRY_INFO_DIALOG_CONFIRM).setFontText(deletePlan
                ? EditorSetting.INFO_DIALOG_CONFIRM_DELETE
                : EditorSetting.INFO_DIALOG_CONFIRM_CREATE);

        if (deletePlan)
            injectPlanRows();
        else
            injectDraftRows();

        refreshRows();
    }

    private void close() {

        if (dialog == null)
            return;

        menuManager.closeMenuWindow(dialog);
        this.dialog = null;
        rowFields.clear();
        rows.clear();
        rowSliderSteps.clear();
    }

    private void fitToWindow(WindowInstance window) {

        WindowInstance osWindow = window.getGLWindow();

        if (!window.isPlacedAt(0f, 0f, osWindow.getWidth(), osWindow.getHeight()))
            window.place(0f, 0f, osWindow.getWidth(), osWindow.getHeight());
    }

    // Rows \\

    private void injectDraftRows() {

        injectHeader(EditorSetting.INFO_DIALOG_HEADER_NAME);
        injectRow(EditorSetting.MENU_INFO_DIALOG_TEXT_ROW,
                EditorSetting.INFO_DIALOG_LABEL_NAME, EditorSetting.INFO_DIALOG_FIELD_NAME);

        ObjectArrayList<String> keys = infoManager.getDraftKeys();

        if (!keys.isEmpty())
            injectHeader(EditorSetting.INFO_DIALOG_HEADER_FIELDS);

        for (int i = 0; i < keys.size(); i++)
            injectRow(resolveTemplate(keys.get(i)), LabelUtility.toWords(keys.get(i)), keys.get(i));
    }

    // A number takes a slider, a value stepped through its choices an option row, any other a typed value
    private String resolveTemplate(String key) {

        InfoFieldType type = infoManager.getDraftType(key);

        if (type == InfoFieldType.INT || type == InfoFieldType.FLOAT)
            return EditorSetting.MENU_INFO_DIALOG_SLIDER_ROW;

        return infoManager.isDraftChoice(key)
                ? EditorSetting.MENU_INFO_DIALOG_OPTION_ROW
                : EditorSetting.MENU_INFO_DIALOG_TEXT_ROW;
    }

    private void injectPlanRows() {

        int linkCount = infoManager.getDeleteLinkCount();

        if (linkCount > 0)
            injectHeader(EditorSetting.INFO_DIALOG_HEADER_USES);

        for (int i = 0; i < linkCount; i++)
            injectRow(EditorSetting.MENU_INFO_DIALOG_OPTION_ROW,
                    infoManager.describeDeleteLink(i), Integer.toString(i));
    }

    private void injectHeader(String label) {
        menuManager.inject(dialog, EditorSetting.ENTRY_INFO_DIALOG_OPTIONS, EditorSetting.MENU_INFO_DIALOG_HEADER_ROW,
                row -> row.findChildById(EditorSetting.ELEMENT_INFO_DIALOG_ROW_LABEL).setFontText(label));
    }

    // A row whose every button hands back the field it sets
    private void injectRow(String template, String label, String field) {

        ElementInstance injected = menuManager.inject(
                dialog, EditorSetting.ENTRY_INFO_DIALOG_OPTIONS, template, row -> {
                    row.findChildById(EditorSetting.ELEMENT_INFO_DIALOG_ROW_LABEL).setFontText(label);
                    bind(row, EditorSetting.ELEMENT_INFO_DIALOG_ROW_VALUE_BUTTON, field);
                    bind(row, EditorSetting.ELEMENT_INFO_DIALOG_ROW_PREVIOUS, field);
                    bind(row, EditorSetting.ELEMENT_INFO_DIALOG_ROW_NEXT, field);

                    ElementInstance track = row.findChildById(EditorSetting.ELEMENT_INFO_DIALOG_SLIDER_TRACK);

                    if (track != null)
                        track.setOnDragArgOverride(field);
                });

        rowFields.add(field);
        rows.add(injected);
        rowSliderSteps.add(0);
    }

    private void bind(ElementInstance row, String elementID, String field) {

        ElementInstance element = row.findChildById(elementID);

        if (element != null)
            element.setActionArgOverride(field);
    }

    // Every row's value, each ranged slider's knob where its value stands, and what still stands in the way
    private void refreshRows() {

        for (int i = 0; i < rows.size(); i++)
            refreshRow(i);

        dialog.getEntryPoint(EditorSetting.ENTRY_INFO_DIALOG_STATUS).setFontText(resolveStatus());
    }

    private void refreshRow(int index) {

        String field = rowFields.get(index);
        ElementInstance row = rows.get(index);

        if (deleting) {
            setValue(row, infoManager.getDeleteChoiceText(Integer.parseInt(field)));
            return;
        }

        if (field.equals(EditorSetting.INFO_DIALOG_FIELD_NAME)) {
            setValue(row, draftName);
            return;
        }

        String text = infoManager.getDraftValueText(field);

        setValue(row, text.isEmpty() ? InfoSetting.INFO_VALUE_NONE : text);

        ElementInstance track = row.findChildById(EditorSetting.ELEMENT_INFO_DIALOG_SLIDER_TRACK);

        if (track != null)
            SliderUtility.placeKnob(track, EditorSetting.ELEMENT_INFO_DIALOG_SLIDER_KNOB, SliderUtility.resolveStep(
                    infoManager.hasDraftRange(field)
                            ? infoManager.getDraftFraction(field)
                            : 0.5f + rowSliderSteps.getInt(index) / (float) EditorSetting.INFO_SLIDER_STEPS));
    }

    private void setValue(ElementInstance row, String value) {
        row.findChildById(EditorSetting.ELEMENT_INFO_DIALOG_ROW_VALUE).setFontText(value);
    }

    private String resolveStatus() {

        String problem = findProblem();

        if (!problem.isEmpty())
            return problem;

        if (!deleting)
            return EditorSetting.INFO_DIALOG_READY_CREATE;

        return infoManager.getDeleteLinkCount() > 0
                ? EditorSetting.INFO_DIALOG_READY_DELETE_PLAN
                : EditorSetting.INFO_DIALOG_READY_DELETE;
    }

    private String findProblem() {
        return deleting ? infoManager.findDeleteProblem() : infoManager.findDraftProblem(draftName);
    }

    // Fields \\

    // A ranged number set at a share of its range; any other moved by its steps from where it stood when listed
    public void dragSlider(String field, WindowInstance window, ElementInstance track) {

        int index = rowFields.indexOf(field);

        if (dialog == null || deleting || index < 0)
            return;

        float fraction = SliderUtility.resolveFraction(inputManager.getHoverMouseX(window), track);

        if (infoManager.hasDraftRange(field)) {
            infoManager.setDraftFraction(field, fraction);
            refreshRows();
            return;
        }

        int steps = Math.round((fraction - 0.5f) * EditorSetting.INFO_SLIDER_STEPS);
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

        if (dialog == null || field.equals(EditorSetting.INFO_DIALOG_FIELD_NAME))
            return;

        if (deleting)
            infoManager.stepDeleteChoice(Integer.parseInt(field), direction);
        else
            infoManager.stepDraftValue(field, direction);

        refreshRows();
    }

    // The name, or any field's value, opened for typing; a delete's choices are only stepped
    public void typeOption(String field, WindowInstance window) {

        if (dialog == null || deleting)
            return;

        if (field.equals(EditorSetting.INFO_DIALOG_FIELD_NAME)) {
            nameDialogBranch.openText(window, EditorSetting.INFO_DIALOG_LABEL_NAME, draftName,
                    typed -> !typed.isEmpty(), typed -> {
                        this.draftName = typed;
                        refreshRows();
                    });
            return;
        }

        nameDialogBranch.openText(window, EditorSetting.DIALOG_TITLE_EDIT_PREFIX + LabelUtility.toWords(field),
                infoManager.getDraftValueText(field),
                typed -> infoManager.isDraftValueValid(field, typed),
                typed -> {
                    infoManager.editDraftValue(field, typed);
                    refreshRows();
                });
    }

    // Buttons \\

    // Creates the draft or carries the delete plan out, only once nothing stands in the way
    public void confirm() {

        if (dialog == null)
            return;

        if (!findProblem().isEmpty()) {
            refreshRows();
            return;
        }

        boolean done = deleting ? infoManager.applyDeletePlan() : infoManager.createFromDraft(draftName);

        if (done || !isHeld())
            close();
        else
            dialog.getEntryPoint(EditorSetting.ENTRY_INFO_DIALOG_STATUS).setFontText(infoManager.getRefusal());
    }

    // Whether the draft or plan shown is still InfoManager's, as it no longer is once carried out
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

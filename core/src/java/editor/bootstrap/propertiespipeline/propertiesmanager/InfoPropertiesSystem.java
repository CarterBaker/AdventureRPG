package editor.bootstrap.propertiespipeline.propertiesmanager;

import java.util.function.Consumer;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.infopipeline.inforow.InfoRowStruct;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesView;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InfoPropertiesSystem extends SystemPackage implements PropertiesView {

    /*
     * The Properties tab's view of the content entry selected in the
     * Hierarchy, the editor's Info Panel. Whenever InfoManager's revision
     * moves while it shows, it lists the entry's rows again: when they are
     * laid out as before it sets the moved values and knobs in place, so a
     * slider being dragged keeps its row; otherwise it injects one row per
     * value, group, and missing optional field, indented by depth, with every
     * button carrying its row's path and the add, remove and duplicate
     * buttons kept only where allowed. A number slides across its declared
     * range, or by steps about where it stood when listed; a choice steps
     * through what it may name; both still open for typing. A row holding an
     * error is drawn in the danger color; a row the game ignores is drawn
     * muted. The title is the entry's; the status line is the tab's own.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private InfoManager infoManager;
    private PropertiesSystem propertiesSystem;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct ignoredColorMenuColorStruct;

    // Rows
    private ObjectArrayList<InfoRowStruct> rows;
    private ObjectArrayList<InfoRowStruct> listedRows;
    private ObjectArrayList<ElementInstance> rowElements;
    private IntArrayList sliderSteps;
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.DANGER, EngineSetting.COLOR_CHANNEL_MAX);
        this.ignoredColorMenuColorStruct = new MenuColorStruct(ThemeColor.TEXT_MUTED, EngineSetting.COLOR_CHANNEL_MAX);

        // Rows
        this.rows = new ObjectArrayList<>();
        this.listedRows = new ObjectArrayList<>();
        this.rowElements = new ObjectArrayList<>();
        this.sliderSteps = new IntArrayList();
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.infoManager = get(InfoManager.class);
        this.propertiesSystem = get(PropertiesSystem.class);
    }

    // View \\

    @Override
    public boolean refresh(PropertiesProvider propertiesProvider, boolean force) {

        if (!force && infoManager.getRevision() == shownRevision)
            return false;

        this.shownRevision = infoManager.getRevision();
        listedRows.clear();
        infoManager.buildRows(listedRows);

        if (!force && isLaidOutAsShown()) {
            refreshInPlace();
            return true;
        }

        clear();
        rows.addAll(listedRows);

        for (int i = 0; i < rows.size(); i++) {
            rowElements.add(injectRow(rows.get(i)));
            sliderSteps.add(0);
        }

        return true;
    }

    @Override
    public String getTitle(PropertiesProvider propertiesProvider) {
        return infoManager.getTitleText();
    }

    @Override
    public void clear() {

        MenuInstance menuInstance = propertiesSystem.getMenu();

        for (int i = 0; i < rowElements.size(); i++)
            menuManager.eject(menuInstance, PropertiesSetting.ENTRY_ROWS, rowElements.get(i));

        rowElements.clear();
        rows.clear();
        sliderSteps.clear();
    }

    // Refresh \\

    private boolean isLaidOutAsShown() {

        if (listedRows.size() != rows.size())
            return false;

        for (int i = 0; i < rows.size(); i++)
            if (!rows.get(i).isLaidOutAs(listedRows.get(i)))
                return false;

        return true;
    }

    private void refreshInPlace() {
        for (int i = 0; i < rows.size(); i++) {

            InfoRowStruct infoRowStruct = listedRows.get(i);
            ElementInstance elementInstance = rowElements.get(i);

            rows.set(i, infoRowStruct);
            setChildText(elementInstance, PropertiesSetting.ELEMENT_VALUE_LABEL, infoRowStruct.getValueText());

            if (infoRowStruct.hasRange())
                placeRangedKnob(elementInstance, infoRowStruct);
        }
    }

    // Rows \\

    private ElementInstance injectRow(InfoRowStruct infoRowStruct) {
        return switch (infoRowStruct.getKind()) {
            case VALUE -> inject(PropertiesSetting.TEMPLATE_VALUE_ROW, element -> fillValueRow(element, infoRowStruct));
            case NUMBER -> inject(
                    PropertiesSetting.TEMPLATE_NUMBER_ROW, element -> fillNumberRow(element, infoRowStruct));
            case CHOICE -> inject(
                    PropertiesSetting.TEMPLATE_CHOICE_ROW, element -> fillChoiceRow(element, infoRowStruct));
            case GROUP -> inject(PropertiesSetting.TEMPLATE_GROUP_ROW, element -> fillGroupRow(element, infoRowStruct));
            case MISSING -> inject(
                    PropertiesSetting.TEMPLATE_MISSING_ROW, element -> fillMissingRow(element, infoRowStruct));
        };
    }

    private ElementInstance inject(String template, Consumer<ElementInstance> filler) {
        return menuManager.inject(propertiesSystem.getMenu(), PropertiesSetting.ENTRY_ROWS, template, filler);
    }

    private void fillValueRow(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        fillKeyLabel(elementInstance, infoRowStruct);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_VALUE_BUTTON, infoRowStruct.getPath(), true);
        bindChild(
                elementInstance, PropertiesSetting.ELEMENT_REMOVE_BUTTON, infoRowStruct.getPath(),
                infoRowStruct.isRemovable());
        setChildText(elementInstance, PropertiesSetting.ELEMENT_VALUE_LABEL, infoRowStruct.getValueText());
        markIssue(elementInstance, PropertiesSetting.ELEMENT_VALUE_LABEL, infoRowStruct);
    }

    private void fillNumberRow(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        fillValueRow(elementInstance, infoRowStruct);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_DECREASE_BUTTON, infoRowStruct.getPath(), true);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_INCREASE_BUTTON, infoRowStruct.getPath(), true);

        ElementInstance trackElementInstance = elementInstance.findChildById(PropertiesSetting.ELEMENT_TRACK);

        if (trackElementInstance == null)
            return;

        trackElementInstance.setOnDragArgOverride(infoRowStruct.getPath());
        SliderUtility.placeKnob(
                trackElementInstance,
                PropertiesSetting.ELEMENT_KNOB,
                SliderUtility.resolveStep(
                infoRowStruct.hasRange() ? infoRowStruct.getFraction() : PropertiesSetting.SLIDER_REST_FRACTION));
    }

    private void fillChoiceRow(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        fillValueRow(elementInstance, infoRowStruct);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_DECREASE_BUTTON, infoRowStruct.getPath(), true);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_INCREASE_BUTTON, infoRowStruct.getPath(), true);
    }

    private void fillGroupRow(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        elementInstance.setActionArgOverride(infoRowStruct.getPath());
        fillKeyLabel(elementInstance, infoRowStruct);
        bindChild(
                elementInstance, PropertiesSetting.ELEMENT_ADD_BUTTON, infoRowStruct.getPath(),
                infoRowStruct.isAddable());
        bindChild(
                elementInstance, PropertiesSetting.ELEMENT_DUPLICATE_BUTTON, infoRowStruct.getPath(),
                infoRowStruct.isDuplicable());
        bindChild(
                elementInstance, PropertiesSetting.ELEMENT_REMOVE_BUTTON, infoRowStruct.getPath(),
                infoRowStruct.isRemovable());

        ElementInstance toggleLabelElementInstance =
                elementInstance.findChildById(PropertiesSetting.ELEMENT_TOGGLE_LABEL);

        if (toggleLabelElementInstance == null)
            return;

        toggleLabelElementInstance.setPositionOverride(toOffset(toIndent(infoRowStruct)));
        toggleLabelElementInstance.setFontText(infoRowStruct.isExpanded()
                ? MenuSetting.HIERARCHY_EXPANDED_MARKER
                : MenuSetting.HIERARCHY_COLLAPSED_MARKER);
    }

    private void fillMissingRow(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        fillKeyLabel(elementInstance, infoRowStruct);
        bindChild(elementInstance, PropertiesSetting.ELEMENT_ADD_BUTTON, infoRowStruct.getPath(), true);
    }

    private void fillKeyLabel(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        ElementInstance keyLabelElementInstance = elementInstance.findChildById(PropertiesSetting.ELEMENT_KEY_LABEL);

        if (keyLabelElementInstance == null)
            return;

        keyLabelElementInstance.setPositionOverride(
                toOffset(toIndent(infoRowStruct) + PropertiesSetting.TOGGLE_WIDTH_PIXELS));
        keyLabelElementInstance.setFontText(infoRowStruct.getLabel());
        markIssue(elementInstance, PropertiesSetting.ELEMENT_KEY_LABEL, infoRowStruct);
    }

    // Sliders \\

    public void dragNumber(String path, WindowInstance windowInstance, ElementInstance elementInstance) {

        int index = findRow(path);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return;

        float fraction = SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance);

        if (rows.get(index).hasRange()) {
            infoManager.setValueFraction(path, fraction);
            return;
        }

        int span = EditorSetting.INFO_SLIDER_STEPS;
        int steps = Math.round((fraction - PropertiesSetting.SLIDER_REST_FRACTION) * span);
        int moved = steps - sliderSteps.getInt(index);

        if (moved == 0)
            return;

        sliderSteps.set(index, steps);
        SliderUtility.placeKnob(
                elementInstance,
                PropertiesSetting.ELEMENT_KNOB,
                SliderUtility.resolveStep(PropertiesSetting.SLIDER_REST_FRACTION + steps / (float) span));
        infoManager.stepValue(path, moved);
    }

    private void placeRangedKnob(ElementInstance elementInstance, InfoRowStruct infoRowStruct) {

        ElementInstance trackElementInstance = elementInstance.findChildById(PropertiesSetting.ELEMENT_TRACK);

        if (trackElementInstance != null)
            SliderUtility.placeKnob(
                    trackElementInstance,
                    PropertiesSetting.ELEMENT_KNOB,
                    SliderUtility.resolveStep(infoRowStruct.getFraction()));
    }

    private int findRow(String path) {

        for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).getPath().equals(path))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private void bindChild(ElementInstance elementInstance, String childId, String path, boolean kept) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance == null)
            return;

        if (kept)
            childElementInstance.setActionArgOverride(path);
        else
            menuManager.eject(elementInstance, childElementInstance);
    }

    private void setChildText(ElementInstance elementInstance, String childId, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }

    private void markIssue(ElementInstance elementInstance, String childId, InfoRowStruct infoRowStruct) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance == null)
            return;

        if (infoRowStruct.hasProblem())
            childElementInstance.setColorOverride(menuColorStruct);
        else if (infoRowStruct.isIgnored())
            childElementInstance.setColorOverride(ignoredColorMenuColorStruct);
    }

    private float toIndent(InfoRowStruct infoRowStruct) {
        return PropertiesSetting.ROW_OFFSET_PIXELS + infoRowStruct.getDepth() * PropertiesSetting.INDENT_PIXELS;
    }

    private DimensionVector2Struct toOffset(float x) {
        return new DimensionVector2Struct(DimensionValueStruct.ofAbsolute(x), DimensionValueStruct.ofAbsolute(0f));
    }
}

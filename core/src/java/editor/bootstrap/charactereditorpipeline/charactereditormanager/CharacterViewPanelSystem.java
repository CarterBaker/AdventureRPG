package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewPanelStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowKind;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewStepTarget;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterViewPanelSystem extends SystemPackage {

    /*
     * Fills a character tool's side panels from the rows the tool lists, one
     * injected template per row, with the row's key handed to every button
     * inside it and to the row's own press and drag, so a click or a row
     * carried away names the row it came from. A panel is emptied
     * and refilled only when what it lists changes; while the same rows are
     * listed, only the values that moved are set in place, so a slider being
     * dragged keeps its row. A number row's slider spans a fixed count of
     * its value's steps centred where the value stood when the row was
     * listed: dragging it hands the tool the steps between where its knob
     * was and where it now is, through the context's step target, the path
     * the step buttons take. A ranged row's slider spans the range it
     * declares instead, its knob standing where its value does and following
     * it whenever the value or the range moves. A pair row hands each of its
     * two value buttons its own key, and an eye item its eye the row's key,
     * the eye drawn faint while what it names is hidden. A header pressed folds the rows under it
     * shut, or opens them again, its marker saying which; the panel keeps
     * what it was handed, so a fold lays it out again without asking the
     * tool. Tools refill a panel only when their state has moved, never per
     * frame.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;

    // Target
    private CharacterViewStepTarget characterViewStepTarget;

    // Panels
    private ObjectArrayList<CharacterViewPanelStruct> panels;

    // Scratch
    private ObjectArrayList<CharacterViewRowStruct> shownRows;

    // Colors
    private MenuColorStruct menuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Panels
        this.panels = new ObjectArrayList<>();

        // Scratch
        this.shownRows = new ObjectArrayList<>();

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.TEXT, EditorSetting.LAYERS_EYE_HIDDEN_ALPHA);
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void awake() {

        if (!(context instanceof CharacterViewStepTarget))
            throwException("A character panel's context must take the steps its sliders ask for.");

        this.characterViewStepTarget = (CharacterViewStepTarget) context;
    }

    // Panel \\

    public void fill(
            MenuInstance menuInstance,
            int entryPoint,
            ObjectArrayList<CharacterViewRowStruct> rows,
            CharacterViewTemplateStruct characterViewTemplateStruct) {

        CharacterViewPanelStruct characterViewPanelStruct = resolvePanel(menuInstance, entryPoint);

        characterViewPanelStruct.keep(rows);
        layout(characterViewPanelStruct, characterViewTemplateStruct);
    }

    public void clear(MenuInstance menuInstance, int entryPoint) {

        menuManager.ejectAll(menuInstance, entryPoint);
        resolvePanel(menuInstance, entryPoint).forget();
    }

    private void layout(
            CharacterViewPanelStruct characterViewPanelStruct,
            CharacterViewTemplateStruct characterViewTemplateStruct) {

        resolveShownRows(characterViewPanelStruct);

        if (characterViewPanelStruct.lists(shownRows, characterViewTemplateStruct)) {
            refreshValues(characterViewPanelStruct, shownRows);
            return;
        }

        menuManager.ejectAll(characterViewPanelStruct.getMenu(), characterViewPanelStruct.getEntryPoint());
        characterViewPanelStruct.clear(characterViewTemplateStruct);

        for (int i = 0; i < shownRows.size(); i++) {
            CharacterViewRowStruct characterViewRowStruct = shownRows.get(i);

            characterViewPanelStruct.add(
                    characterViewRowStruct, injectRow(
                            characterViewPanelStruct,
                            characterViewRowStruct,
                            characterViewTemplateStruct));
            placeRangedKnob(characterViewPanelStruct, i);
        }
    }

    private void resolveShownRows(CharacterViewPanelStruct characterViewPanelStruct) {

        ObjectArrayList<CharacterViewRowStruct> listed = characterViewPanelStruct.getListed();
        boolean folded = false;

        shownRows.clear();

        for (int i = 0; i < listed.size(); i++) {

            CharacterViewRowStruct characterViewRowStruct = listed.get(i);

            if (characterViewRowStruct.getKind() == CharacterViewRowKind.HEADER)
                folded = characterViewPanelStruct.isFolded(characterViewRowStruct.getLabel());
            else if (folded)
                continue;

            shownRows.add(characterViewRowStruct);
        }
    }

    // Fold \\

    public void toggleHeader(String headerLabel, ElementInstance elementInstance) {
        for (int i = 0; i < panels.size(); i++) {

            CharacterViewPanelStruct characterViewPanelStruct = panels.get(i);

            if (characterViewPanelStruct.holds(elementInstance)) {
                characterViewPanelStruct.toggleFolded(headerLabel);
                layout(characterViewPanelStruct, characterViewPanelStruct.getTemplates());
                return;
            }
        }
    }

    private CharacterViewPanelStruct resolvePanel(MenuInstance menuInstance, int entryPoint) {

        for (int i = 0; i < panels.size(); i++)
            if (panels.get(i).getMenu() == menuInstance && panels.get(i).getEntryPoint() == entryPoint)
                return panels.get(i);

        CharacterViewPanelStruct characterViewPanelStruct = new CharacterViewPanelStruct(menuInstance, entryPoint);

        panels.add(characterViewPanelStruct);

        return characterViewPanelStruct;
    }

    private ElementInstance injectRow(
            CharacterViewPanelStruct characterViewPanelStruct,
            CharacterViewRowStruct characterViewRowStruct,
            CharacterViewTemplateStruct characterViewTemplateStruct) {

        boolean header = characterViewRowStruct.getKind() == CharacterViewRowKind.HEADER;

        return menuManager.inject(
                characterViewPanelStruct.getMenu(), characterViewPanelStruct.getEntryPoint(),
                resolveTemplate(characterViewRowStruct, characterViewTemplateStruct), element -> {

            element.setActionArgOverride(header ? characterViewRowStruct.getLabel() : characterViewRowStruct.getKey());
            element.setOnDragArgOverride(header ? characterViewRowStruct.getLabel() : characterViewRowStruct.getKey());
            setText(element, characterViewTemplateStruct.getLabelElement(), characterViewRowStruct.getLabel());
            setText(element, characterViewTemplateStruct.getValueElement(), characterViewRowStruct.getValue());
            setKey(element, characterViewTemplateStruct.getValueButtonElement(), characterViewRowStruct.getKey());
            setKey(element, characterViewTemplateStruct.getDecreaseElement(), characterViewRowStruct.getKey());
            setKey(element, characterViewTemplateStruct.getIncreaseElement(), characterViewRowStruct.getKey());
            setText(element, characterViewTemplateStruct.getPairLabelElement(), characterViewRowStruct.getPairLabel());
            setText(element, characterViewTemplateStruct.getPairValueElement(), characterViewRowStruct.getPairValue());
            setKey(
                    element, characterViewTemplateStruct.getPairValueButtonElement(),
                    characterViewRowStruct.getPairKey());
            setKey(element, characterViewTemplateStruct.getEyeElement(), characterViewRowStruct.getKey());

            ElementInstance eyeIconElementInstance =
                    element.findChildById(characterViewTemplateStruct.getEyeIconElement());

            if (eyeIconElementInstance != null && !characterViewRowStruct.isShown())
                eyeIconElementInstance.setColorOverride(menuColorStruct);

            ElementInstance trackElementInstance = element.findChildById(characterViewTemplateStruct.getTrackElement());

            if (trackElementInstance != null)
                trackElementInstance.setOnDragArgOverride(characterViewRowStruct.getKey());

            if (header)
                setText(
                        element, CharacterEditorSetting.CHARACTER_VIEW_FOLD_ELEMENT,
                        resolveFoldMarker(characterViewPanelStruct, characterViewRowStruct));
        });
    }

    private String resolveFoldMarker(
            CharacterViewPanelStruct characterViewPanelStruct,
            CharacterViewRowStruct characterViewRowStruct) {

        if (!characterViewPanelStruct.holdsRowsUnder(characterViewRowStruct))
            return "";

        return characterViewPanelStruct.isFolded(characterViewRowStruct.getLabel())
                ? MenuSetting.HIERARCHY_COLLAPSED_MARKER
                : MenuSetting.HIERARCHY_EXPANDED_MARKER;
    }

    private void refreshValues(
            CharacterViewPanelStruct characterViewPanelStruct,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        String valueElement = characterViewPanelStruct.getTemplates().getValueElement();
        String pairValueElement = characterViewPanelStruct.getTemplates().getPairValueElement();

        for (int i = 0; i < rows.size(); i++) {

            CharacterViewRowStruct characterViewRowStruct = rows.get(i);

            if (!characterViewRowStruct.getValue().equals(characterViewPanelStruct.getRow(i).getValue()))
                setText(characterViewPanelStruct.getElement(i), valueElement, characterViewRowStruct.getValue());

            if (!characterViewRowStruct.getPairValue().equals(characterViewPanelStruct.getRow(i).getPairValue()))
                setText(
                characterViewPanelStruct.getElement(i), pairValueElement, characterViewRowStruct.getPairValue());

            characterViewPanelStruct.setRow(i, characterViewRowStruct);
            placeRangedKnob(characterViewPanelStruct, i);
        }
    }

    private String resolveTemplate(
            CharacterViewRowStruct characterViewRowStruct,
            CharacterViewTemplateStruct characterViewTemplateStruct) {
        return switch (characterViewRowStruct.getKind()) {
            case HEADER -> characterViewTemplateStruct.getHeaderTemplate();
            case ITEM -> characterViewRowStruct.isSelected() ? characterViewTemplateStruct.getSelectedItemTemplate()
                    : characterViewTemplateStruct.getItemTemplate();
            case EYE_ITEM -> resolveEyeItemTemplate(characterViewRowStruct, characterViewTemplateStruct);
            case NUMBER -> characterViewTemplateStruct.getNumberTemplate();
            case TEXT -> resolveTextTemplate(characterViewTemplateStruct);
            case CHOICE -> characterViewTemplateStruct.getChoiceTemplate();
            case ACTION -> characterViewTemplateStruct.getActionTemplate();
            case PAIR -> resolvePairTemplate(characterViewTemplateStruct);
        };
    }

    private String resolveTextTemplate(CharacterViewTemplateStruct characterViewTemplateStruct) {

        if (characterViewTemplateStruct.getTextTemplate() == null)
            throwException("A character tool listed a text row but its menu declares no text row template.");

        return characterViewTemplateStruct.getTextTemplate();
    }

    private String resolveEyeItemTemplate(
            CharacterViewRowStruct characterViewRowStruct,
            CharacterViewTemplateStruct characterViewTemplateStruct) {

        if (characterViewTemplateStruct.getEyeItemTemplate() == null)
            throwException("A character tool listed an eye item row but its menu declares no eye item row template.");

        return characterViewRowStruct.isSelected() ? characterViewTemplateStruct.getSelectedEyeItemTemplate()
                : characterViewTemplateStruct.getEyeItemTemplate();
    }

    private String resolvePairTemplate(CharacterViewTemplateStruct characterViewTemplateStruct) {

        if (characterViewTemplateStruct.getPairTemplate() == null)
            throwException("A character tool listed a pair row but its menu declares no pair row template.");

        return characterViewTemplateStruct.getPairTemplate();
    }

    // Slider \\

    public void dragNumber(String key, WindowInstance windowInstance, ElementInstance elementInstance) {
        for (int i = 0; i < panels.size(); i++) {

            CharacterViewPanelStruct characterViewPanelStruct = panels.get(i);
            int index = findTrackRow(characterViewPanelStruct, elementInstance);

            if (index != EngineSetting.INDEX_NOT_FOUND) {
                slide(
                        characterViewPanelStruct, index, key,
                        SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance));
                return;
            }
        }
    }

    private int findTrackRow(CharacterViewPanelStruct characterViewPanelStruct, ElementInstance elementInstance) {

        String trackElement =
                characterViewPanelStruct.getTemplates() != null
                ? characterViewPanelStruct.getTemplates().getTrackElement() : null;

        for (int i = 0; i < characterViewPanelStruct.getRowCount(); i++)
            if (characterViewPanelStruct.getRow(i).getKind() == CharacterViewRowKind.NUMBER
                    && characterViewPanelStruct.getElement(i).findChildById(trackElement) == elementInstance)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void slide(CharacterViewPanelStruct characterViewPanelStruct, int index, String key, float fraction) {

        if (characterViewPanelStruct.getRow(index).hasRange()) {
            slideRanged(characterViewPanelStruct, index, key, fraction);
            return;
        }

        int span = CharacterEditorSetting.CHARACTER_VIEW_SLIDER_STEPS;
        int steps = Math.round((fraction - PropertiesSetting.SLIDER_REST_FRACTION) * span);
        int moved = steps - characterViewPanelStruct.getSliderSteps(index);

        if (moved == 0)
            return;

        characterViewPanelStruct.setSliderSteps(index, steps);
        SliderUtility.placeKnob(
                characterViewPanelStruct.getElement(index).findChildById(
                characterViewPanelStruct.getTemplates().getTrackElement()),
                characterViewPanelStruct.getTemplates().getKnobElement(),
                SliderUtility.resolveStep(PropertiesSetting.SLIDER_REST_FRACTION + steps / (float) span));
        characterViewStepTarget.stepRow(key, moved);
    }

    private void slideRanged(CharacterViewPanelStruct characterViewPanelStruct, int index, String key, float fraction) {

        CharacterViewRowStruct characterViewRowStruct = characterViewPanelStruct.getRow(index);
        int steps = characterViewRowStruct.toRangeSteps(fraction);
        int moved = steps - characterViewPanelStruct.getSliderSteps(index);

        if (moved == 0)
            return;

        characterViewPanelStruct.setSliderSteps(index, steps);
        SliderUtility.placeKnob(
                characterViewPanelStruct.getElement(index).findChildById(
                characterViewPanelStruct.getTemplates().getTrackElement()),
                characterViewPanelStruct.getTemplates().getKnobElement(),
                SliderUtility.resolveStep(characterViewRowStruct.toRangeFraction(steps)));
        characterViewStepTarget.stepRow(key, moved);
    }

    private void placeRangedKnob(CharacterViewPanelStruct characterViewPanelStruct, int index) {

        CharacterViewRowStruct characterViewRowStruct = characterViewPanelStruct.getRow(index);

        if (!characterViewRowStruct.hasRange())
            return;

        ElementInstance elementInstance =
                characterViewPanelStruct.getElement(index).findChildById(
                characterViewPanelStruct.getTemplates().getTrackElement());

        characterViewPanelStruct.setSliderSteps(index, characterViewRowStruct.getAmountSteps());

        if (elementInstance != null)
            SliderUtility.placeKnob(
            elementInstance, characterViewPanelStruct.getTemplates().getKnobElement(), SliderUtility.resolveStep(
                    characterViewRowStruct.getFraction()));
    }

    // Utility \\

    private void setText(ElementInstance elementInstance, String elementID, String text) {

        ElementInstance elementElementInstance = elementInstance.findChildById(elementID);

        if (elementElementInstance != null)
            elementElementInstance.setFontText(text);
    }

    private void setKey(ElementInstance elementInstance, String elementID, String key) {

        ElementInstance elementElementInstance = elementInstance.findChildById(elementID);

        if (elementElementInstance != null)
            elementElementInstance.setActionArgOverride(key);
    }
}

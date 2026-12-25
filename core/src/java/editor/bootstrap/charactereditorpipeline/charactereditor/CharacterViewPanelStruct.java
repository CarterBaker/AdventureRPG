package editor.bootstrap.charactereditorpipeline.charactereditor;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class CharacterViewPanelStruct extends StructPackage {

    /*
     * One side panel as it is shown: the menu and entry point it fills, the
     * templates it was filled with, every row it was last handed and the
     * headers opened (every header starts folded), the rows it lists (those
     * under no folded header), the element injected for each, and for each
     * the steps its slider has moved its value since the row was listed.
     * Owned by CharacterViewPanelSystem.
     */

    // Target
    private final MenuInstance menuInstance;
    private final int entryPoint;
    private CharacterViewTemplateStruct characterViewTemplateStruct;

    // Listed
    private final ObjectArrayList<CharacterViewRowStruct> listed;
    private final ObjectOpenHashSet<String> openedHeaders;

    // Rows
    private final ObjectArrayList<CharacterViewRowStruct> rows;
    private final ObjectArrayList<ElementInstance> elements;
    private final IntArrayList sliderSteps;

    // Constructor \\

    public CharacterViewPanelStruct(MenuInstance menuInstance, int entryPoint) {

        // Target
        this.menuInstance = menuInstance;
        this.entryPoint = entryPoint;

        // Listed
        this.listed = new ObjectArrayList<>();
        this.openedHeaders = new ObjectOpenHashSet<>();

        // Rows
        this.rows = new ObjectArrayList<>();
        this.elements = new ObjectArrayList<>();
        this.sliderSteps = new IntArrayList();
    }

    // Listed \\

    public void keep(ObjectArrayList<CharacterViewRowStruct> handed) {

        listed.clear();
        listed.addAll(handed);
    }

    public ObjectArrayList<CharacterViewRowStruct> getListed() {
        return listed;
    }

    public boolean isFolded(String headerLabel) {
        return !openedHeaders.contains(headerLabel);
    }

    public boolean holdsRowsUnder(CharacterViewRowStruct characterViewRowStruct) {

        int next = listed.indexOf(characterViewRowStruct) + 1;

        return next < listed.size() && listed.get(next).getKind() != CharacterViewRowKind.HEADER;
    }

    public void toggleFolded(String headerLabel) {
        if (!openedHeaders.remove(headerLabel))
            openedHeaders.add(headerLabel);
    }

    // Rows \\

    public boolean lists(
            ObjectArrayList<CharacterViewRowStruct> listed,
            CharacterViewTemplateStruct listedTemplatesCharacterViewTemplateStruct) {

        if (listedTemplatesCharacterViewTemplateStruct != characterViewTemplateStruct || listed.size() != rows.size())
            return false;

        for (int i = 0; i < rows.size(); i++) {

            CharacterViewRowStruct characterViewRowStruct = rows.get(i);
            CharacterViewRowStruct rowCharacterViewRowStruct = listed.get(i);

            if (characterViewRowStruct.getKind() != rowCharacterViewRowStruct.getKind()
                    || characterViewRowStruct.isSelected() != rowCharacterViewRowStruct.isSelected()
                    || characterViewRowStruct.isShown() != rowCharacterViewRowStruct.isShown()
                    || !characterViewRowStruct.getKey().equals(rowCharacterViewRowStruct.getKey())
                    || !characterViewRowStruct.getLabel().equals(rowCharacterViewRowStruct.getLabel())
                    || !characterViewRowStruct.getPairKey().equals(rowCharacterViewRowStruct.getPairKey())
                    || !characterViewRowStruct.getPairLabel().equals(rowCharacterViewRowStruct.getPairLabel()))
                return false;
        }

        return true;
    }

    public void forget() {

        clear(null);
        listed.clear();
    }

    public void clear(CharacterViewTemplateStruct listedTemplatesCharacterViewTemplateStruct) {

        this.characterViewTemplateStruct = listedTemplatesCharacterViewTemplateStruct;
        rows.clear();
        elements.clear();
        sliderSteps.clear();
    }

    public void add(CharacterViewRowStruct characterViewRowStruct, ElementInstance elementInstance) {

        rows.add(characterViewRowStruct);
        elements.add(elementInstance);
        sliderSteps.add(0);
    }

    public void setRow(int index, CharacterViewRowStruct characterViewRowStruct) {
        rows.set(index, characterViewRowStruct);
    }

    public void setSliderSteps(int index, int steps) {
        sliderSteps.set(index, steps);
    }

    // Accessible \\

    public MenuInstance getMenu() {
        return menuInstance;
    }

    public int getEntryPoint() {
        return entryPoint;
    }

    public CharacterViewTemplateStruct getTemplates() {
        return characterViewTemplateStruct;
    }

    public int getRowCount() {
        return rows.size();
    }

    public CharacterViewRowStruct getRow(int index) {
        return rows.get(index);
    }

    public ElementInstance getElement(int index) {
        return elements.get(index);
    }

    public boolean holds(ElementInstance elementInstance) {
        return elements.contains(elementInstance);
    }

    public int getSliderSteps(int index) {
        return sliderSteps.getInt(index);
    }
}

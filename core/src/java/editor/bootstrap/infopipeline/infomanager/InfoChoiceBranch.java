package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infoschema.InfoReferenceStruct;
import editor.bootstrap.infopipeline.infotarget.InfoTargetStruct;
import editor.bootstrap.infopipeline.util.InfoReferenceKind;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoChoiceBranch extends BranchPackage {

    /*
     * Lists every value a field may take, for the Properties tab to step
     * through: false and true, an enum's values in the schema's order, or for
     * a string naming other content the values its reference allows (such as
     * none) followed by every entry of the schema it names, or every file of
     * the directory it names, as the game would find them, in alphabetical
     * order. A keyed reference names the schema its sibling picks. A field
     * naming something inside its own entry is typed, not stepped.
     */

    // Internal
    private InfoEditBranch infoEditBranch;
    private InfoReferenceBranch infoReferenceBranch;

    // Choices
    private ObjectArrayList<String> choices;
    private ObjectArrayList<String> names;

    // Internal \\

    @Override
    protected void create() {

        // Choices
        this.choices = new ObjectArrayList<>();
        this.names = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.infoEditBranch = get(InfoEditBranch.class);
        this.infoReferenceBranch = get(InfoReferenceBranch.class);
    }

    // Choices \\

    boolean isChoice(InfoFieldStruct infoFieldStruct) {

        if (infoFieldStruct == null)
            return false;

        return switch (infoFieldStruct.getType()) {
            case BOOLEAN, ENUM -> true;
            case STRING ->
                    infoFieldStruct.hasReference()
                    && infoFieldStruct.getReference().getKind() != InfoReferenceKind.LOCAL;
            default -> false;
        };
    }

    void cycle(InfoTargetStruct infoTargetStruct, int direction) {

        collectChoices(infoTargetStruct);

        if (choices.isEmpty())
            return;

        int current =
                findChoice(infoEditBranch.formatValue(infoTargetStruct.getValue(), infoTargetStruct.resolveType()));
        int next = current != EngineSetting.INDEX_NOT_FOUND
                ? Math.floorMod(current + direction, choices.size())
                : direction > 0 ? 0 : choices.size() - 1;
        ArpgElementStruct value = infoEditBranch.parse(infoTargetStruct, choices.get(next));

        if (value != null)
            infoTargetStruct.write(value);
    }

    void collectChoices(InfoTargetStruct infoTargetStruct, ObjectArrayList<String> outChoices) {

        collectChoices(infoTargetStruct);
        outChoices.addAll(choices);
    }

    private void collectChoices(InfoTargetStruct infoTargetStruct) {

        choices.clear();

        InfoFieldStruct infoFieldStruct = infoTargetStruct.getField();

        switch (infoTargetStruct.resolveType()) {
            case BOOLEAN -> {
                choices.add(Boolean.FALSE.toString());
                choices.add(Boolean.TRUE.toString());
            }
            case ENUM -> choices.addAll(infoFieldStruct.getValues());
            case STRING -> collectReferenceChoices(infoFieldStruct.getReference(), infoTargetStruct.getContainer());
            default -> {
            }
        }
    }

    private void collectReferenceChoices(InfoReferenceStruct infoReferenceStruct, ArpgElementStruct container) {

        if (infoReferenceStruct == null)
            return;

        choices.addAll(infoReferenceStruct.getAllowedValues());
        names.clear();

        switch (infoReferenceStruct.getKind()) {
            case SCHEMA -> collectSchemaNames(infoReferenceStruct, container);
            case RESOURCE -> infoReferenceBranch.collectResources(
                    infoReferenceStruct.getDirectory(), infoReferenceStruct.getNaming(), names);
            case LOCAL -> {
            }
        }

        names.sort(String.CASE_INSENSITIVE_ORDER);

        for (int i = 0; i < names.size(); i++)
            if (!choices.contains(names.get(i)))
                choices.add(names.get(i));
    }

    private void collectSchemaNames(InfoReferenceStruct infoReferenceStruct, ArpgElementStruct container) {

        String schemaName = resolveSchemaName(infoReferenceStruct, container);

        if (schemaName != null)
            infoReferenceBranch.collectNames(schemaName, names);
    }

    private String resolveSchemaName(InfoReferenceStruct infoReferenceStruct, ArpgElementStruct container) {

        if (!infoReferenceStruct.isKeyed())
            return infoReferenceStruct.getSchemaName();

        if (container == null || !container.isObject())
            return null;

        ArpgObjectStruct sibling = container.getAsObject();

        return ArpgUtility.hasString(sibling, infoReferenceStruct.getKeyField())
                ? infoReferenceStruct.resolveSchemaName(sibling.get(infoReferenceStruct.getKeyField()).getAsString())
                : null;
    }

    private int findChoice(String text) {

        for (int i = 0; i < choices.size(); i++)
            if (choices.get(i).equalsIgnoreCase(text))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

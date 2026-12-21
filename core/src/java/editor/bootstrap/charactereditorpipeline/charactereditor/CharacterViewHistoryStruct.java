package editor.bootstrap.charactereditorpipeline.charactereditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterViewHistoryStruct extends StructPackage {

    /*
     * The undo history of one ARPG entry a character tool edits through
     * InfoManager, kept as whole copies of the entry. An edit records the
     * entry as it stood before it; a gesture that edits on every frame —
     * a drag in the viewport — opens one step as it starts and commits it as
     * it ends, so the whole drag undoes at once, or hands the entry back as
     * it stood when the drag is cancelled. Recording clears the redo steps
     * and drops the oldest past the limit. Undo and redo hand back the copy
     * to put in place and keep the entry as it stood on the other stack.
     */

    // Steps
    private final ObjectArrayList<ArpgObjectStruct> undoSteps;
    private final ObjectArrayList<ArpgObjectStruct> redoSteps;
    private ArpgObjectStruct openStep;

    // Constructor \\

    public CharacterViewHistoryStruct() {

        // Steps
        this.undoSteps = new ObjectArrayList<>();
        this.redoSteps = new ObjectArrayList<>();
    }

    // Record \\

    public void record(ArpgObjectStruct entryArpg) {
        if (openStep == null)
            push(entryArpg.deepCopy());
    }

    public void begin(ArpgObjectStruct entryArpg) {
        if (openStep == null)
            this.openStep = entryArpg.deepCopy();
    }

    public void commit(ArpgObjectStruct entryArpg) {

        ArpgObjectStruct step = openStep;

        this.openStep = null;

        if (step != null && !step.equals(entryArpg))
            push(step);
    }

    public ArpgObjectStruct cancel() {

        ArpgObjectStruct step = openStep;

        this.openStep = null;

        return step;
    }

    private void push(ArpgObjectStruct stepArpg) {

        redoSteps.clear();
        undoSteps.push(stepArpg);

        while (undoSteps.size() > CharacterEditorSetting.CHARACTER_VIEW_HISTORY_MAX_STEPS)
            undoSteps.remove(0);
    }

    // Undo \\

    public ArpgObjectStruct undo(ArpgObjectStruct entryArpg) {
        return swap(undoSteps, redoSteps, entryArpg);
    }

    public ArpgObjectStruct redo(ArpgObjectStruct entryArpg) {
        return swap(redoSteps, undoSteps, entryArpg);
    }

    private ArpgObjectStruct swap(
            ObjectArrayList<ArpgObjectStruct> from,
            ObjectArrayList<ArpgObjectStruct> to,
            ArpgObjectStruct entryArpg) {

        if (openStep != null || from.isEmpty())
            return null;

        to.push(entryArpg.deepCopy());

        return from.pop();
    }

    // Accessible \\

    public void clear() {

        this.openStep = null;
        undoSteps.clear();
        redoSteps.clear();
    }

    public boolean isOpen() {
        return openStep != null;
    }
}

package editor.bootstrap.constructeditorpipeline.constructeditor;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructEditorStepStruct extends StructPackage {

    /*
     * One step of the Construct Editor's history: a copy of every layer, its cells,
     * furniture and NPCs, and the origin as they stood before the step, so
     * undoing a stroke that shifted the construct off its corner, or a layer
     * added, removed, moved or renamed, puts everything back together.
     */

    // Snapshot
    private final ObjectArrayList<ConstructEditorPartInstance> parts;
    private final int[] origin;
    private final int partIndex;

    // Constructor \\

    public ConstructEditorStepStruct(ObjectArrayList<ConstructEditorPartInstance> parts, int[] origin, int partIndex) {

        // Snapshot
        this.parts = parts;
        this.origin = origin.clone();
        this.partIndex = partIndex;
    }

    // Accessible \\

    public ObjectArrayList<ConstructEditorPartInstance> getParts() {
        return parts;
    }

    public int[] getOrigin() {
        return origin;
    }

    public int getPartIndex() {
        return partIndex;
    }
}

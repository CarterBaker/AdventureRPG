package editor.bootstrap.constructeditorpipeline.constructeditor;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.runtime.EditorSetting;

public enum ConstructEditorLayer {

    /*
     * The jobs of the Construct Editor's canvas, each a fixed layer within
     * every layer of the construct: laying blocks, painting the coverings
     * grown over them, painting the contents whole blocks hold, standing
     * furniture and placing the NPCs who live there. Each names the field of
     * the entry it paints and the Info schema the Palette lists its choices
     * from, both empty for the blocks themselves, which come from the block
     * registry.
     */

    BLOCKS(EditorSetting.CONSTRUCT_EDITOR_LAYER_BLOCKS, "", ""),
    COVERAGE(EditorSetting.CONSTRUCT_EDITOR_LAYER_COVERAGE, "covering", InfoSetting.INFO_SCHEMA_COVERINGS),
    CONTENTS(EditorSetting.CONSTRUCT_EDITOR_LAYER_CONTENTS, "content", InfoSetting.INFO_SCHEMA_CONTENTS),
    FURNITURE(EditorSetting.CONSTRUCT_EDITOR_LAYER_FURNITURE, "furnishing", InfoSetting.INFO_SCHEMA_FURNISHINGS),
    ENTITIES(EditorSetting.CONSTRUCT_EDITOR_LAYER_ENTITIES, "npc", InfoSetting.INFO_SCHEMA_NPCS);

    // Identity
    public final String label;
    public final String field;
    public final String schemaName;

    // Constructor \\

    ConstructEditorLayer(String label, String field, String schemaName) {

        // Identity
        this.label = label;
        this.field = field;
        this.schemaName = schemaName;
    }
}

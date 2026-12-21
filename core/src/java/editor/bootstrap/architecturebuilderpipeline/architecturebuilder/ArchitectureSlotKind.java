package editor.bootstrap.architecturebuilderpipeline.architecturebuilder;

import editor.bootstrap.architecturebuilderpipeline.ArchitectureBuilderSetting;

public enum ArchitectureSlotKind {

    /*
     * The two kinds of slot an architecture fills, each a root of the
     * Architecture Builder's layers: block slots, kept in an architecture's
     * "blocks" as a map of groups to their places, and furniture slots, the
     * furnishing tables kept in its "furniture" by their full name, grouped
     * by the table's folder.
     */

    BLOCKS(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_BLOCKS, "blocks", true),
    FURNITURE(ArchitectureBuilderSetting.ARCHITECTURE_BUILDER_LAYER_FURNITURE, "furniture", false);

    // Identity
    public final String label;
    public final String field;

    // Layout
    public final boolean nested;

    // Constructor \\

    ArchitectureSlotKind(String label, String field, boolean nested) {

        // Identity
        this.label = label;
        this.field = field;

        // Layout
        this.nested = nested;
    }
}

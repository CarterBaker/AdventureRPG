package application.bootstrap.worldpipeline.layout;

import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public enum LayoutKind {

    /*
     * What a layout shapes and so which formula plans it: a village grows
     * around a centre role ringed by a round street, its streets, lots,
     * overpasses, wall and outposts laid with simple and road constructs, and
     * is what a free settlement site grows; a dungeon grows from a start
     * piece outward, partial constructs drawn by tag and joined exit to
     * entrance through their connectors, branching as it goes and closed off
     * by its end and cap pieces, and stands only where a world places it. A
     * layout's ARPG names its kind, village when it names none.
     */

    VILLAGE,
    DUNGEON;

    // Utility \\

    // The kind a layout's ARPG names, the one read the builder and every editor share
    public static LayoutKind read(ArpgObjectStruct layoutArpg) {
        return ArpgUtility.getEnum(layoutArpg, "kind", LayoutKind.class, VILLAGE);
    }
}

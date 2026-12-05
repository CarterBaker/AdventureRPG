package application.bootstrap.worldpipeline.construct;

import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public enum ConstructType {

    /*
     * What a construct is and so how it is placed: a simple construct stands
     * whole on its own, scattered by its frequency or set on a layout's lot;
     * a partial construct is one piece of a larger whole and is only ever
     * placed by a layout; a road construct lays no blocks of its own and is
     * run along a planned centreline instead. A construct's ARPG names its
     * type, simple when it names none.
     */

    SIMPLE,
    PARTIAL,
    ROAD;

    // Utility \\

    // The type a construct's ARPG names, the one read the builder and every editor share
    public static ConstructType read(ArpgObjectStruct constructArpg) {
        return ArpgUtility.getEnum(constructArpg, "type", ConstructType.class, SIMPLE);
    }
}

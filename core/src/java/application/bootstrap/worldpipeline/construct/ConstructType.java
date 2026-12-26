package application.bootstrap.worldpipeline.construct;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public enum ConstructType {

    /*
     * What a construct is and so how it is placed: a simple construct stands
     * whole on its own, scattered by its frequency or set on a layout's lot;
     * a partial construct is one piece of a larger whole and is only ever
     * placed by a layout; a road construct is run along a planned centreline,
     * and a passage construct is cut along one, open to the sky or under the
     * ground, as the winding part of a dungeon; neither lays blocks of its
     * own. A construct's ARPG names its type, simple when it names none.
     */

    SIMPLE,
    PARTIAL,
    ROAD,
    PASSAGE;

    // Utility \\

    public static ConstructType read(ArpgObjectStruct constructArpg) {
        return ArpgUtility.getEnum(constructArpg, WorldSetting.CONSTRUCT_KEY_TYPE, ConstructType.class, SIMPLE);
    }

    // Accessible \\

    public boolean isLaidAlongLine() {
        return this == ROAD || this == PASSAGE;
    }
}

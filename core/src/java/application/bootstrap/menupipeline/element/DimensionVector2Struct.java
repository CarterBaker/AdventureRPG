package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.root.StructPackage;
import engine.util.arpg.ArpgObjectStruct;

public class DimensionVector2Struct extends StructPackage {

    /*
     * A pair of DimensionValues for a 2D layout field. Used in layout resolution hot paths via getX() and getY().
     */

    // Internal
    private final DimensionValueStruct xDimensionValueStruct;
    private final DimensionValueStruct yDimensionValueStruct;

    // Constructor \\

    public DimensionVector2Struct(
            DimensionValueStruct xDimensionValueStruct,
            DimensionValueStruct yDimensionValueStruct) {

        this.xDimensionValueStruct = xDimensionValueStruct;
        this.yDimensionValueStruct = yDimensionValueStruct;
    }

    // Parse \\

    public static DimensionVector2Struct parse(
            ArpgObjectStruct arpg,
            String key,
            String defaultX,
            String defaultY) {

        if (!arpg.has(key))
            return new DimensionVector2Struct(
                    DimensionValueStruct.parse(defaultX),
                    DimensionValueStruct.parse(defaultY));

        ArpgObjectStruct vectorArpg = arpg.getAsObject(key);

        DimensionValueStruct xDimensionValueStruct = vectorArpg.has(MenuSetting.DIMENSION_VECTOR2_KEY_X)
                ? DimensionValueStruct.parse(vectorArpg.get(MenuSetting.DIMENSION_VECTOR2_KEY_X).getAsString())
                : DimensionValueStruct.parse(defaultX);

        DimensionValueStruct yDimensionValueStruct = vectorArpg.has(MenuSetting.DIMENSION_VECTOR2_KEY_Y)
                ? DimensionValueStruct.parse(vectorArpg.get(MenuSetting.DIMENSION_VECTOR2_KEY_Y).getAsString())
                : DimensionValueStruct.parse(defaultY);

        return new DimensionVector2Struct(xDimensionValueStruct, yDimensionValueStruct);
    }

    // Accessible \\

    public DimensionValueStruct getX() {
        return xDimensionValueStruct;
    }

    public DimensionValueStruct getY() {
        return yDimensionValueStruct;
    }
}
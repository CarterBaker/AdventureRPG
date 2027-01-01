package application.bootstrap.worldpipeline.construct;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.StructPackage;

public class ConstructStageStruct extends StructPackage {

    /*
     * One stage a structure goes up in and what belongs to it: everything at or under the ground, blocks of a kind
     * with a side of its own, such as roofs, blocks by name, or its furniture, each piece for a share of its own
     * weight. One that names nothing takes whatever no other stage claims.
     */

    // Identity
    private final String title;

    // Members
    private final boolean grounded;
    private final String[] sidedNames;
    private final String[] blockNames;
    private final float furnitureShare;

    // Constructor \\

    public ConstructStageStruct(
            String title,
            boolean grounded,
            String[] sidedNames,
            String[] blockNames,
            float furnitureShare) {

        // Identity
        this.title = title;

        // Members
        this.grounded = grounded;
        this.sidedNames = sidedNames;
        this.blockNames = blockNames;
        this.furnitureShare = furnitureShare;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public float getFurnitureShare() {
        return furnitureShare;
    }

    public boolean isFurnishing() {
        return furnitureShare > 0f;
    }

    public boolean isOpen() {
        return !grounded && !isFurnishing() && sidedNames.length == 0 && blockNames.length == 0;
    }

    public boolean takes(String blockName, int offsetY) {

        if (grounded && offsetY <= 0)
            return true;

        for (String sidedName : sidedNames)
            if (blockName.contains(sidedName + WorldSetting.BLOCK_SIDED_LINING_SEPARATOR))
                return true;

        for (String name : blockNames)
            if (blockName.equals(name))
                return true;

        return false;
    }
}

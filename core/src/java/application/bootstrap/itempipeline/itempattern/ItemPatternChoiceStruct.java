package application.bootstrap.itempipeline.itempattern;

import application.bootstrap.kingdompipeline.heraldry.ArmsPart;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ItemPatternChoiceStruct extends StructPackage {

    /*
     * One thing an item pattern leaves open, by name: which mesh a part is, or which texture a finish puts in place of
     * the one its parts were painted with (the painted texture, null for a part). It may show one part of a coat of
     * arms, which then picks its option by name (null where it shows none). A finish also keeps the tile of its painted
     * texture, for worn models drawn with it. The first option is the one an item takes when nothing was rolled for it.
     */

    // Identity
    private final String choiceName;
    private final String paintedTextureName;
    private final int paintedTile;

    // Arms
    private final ArmsPart shownArmsPart;

    // Options
    private final ItemPatternOptionStruct[] options;

    // Constructor \\

    public ItemPatternChoiceStruct(
            String choiceName,
            String paintedTextureName,
            int paintedTile,
            ArmsPart shownArmsPart,
            ItemPatternOptionStruct[] options) {

        // Identity
        this.choiceName = choiceName;
        this.paintedTextureName = paintedTextureName;
        this.paintedTile = paintedTile;

        // Arms
        this.shownArmsPart = shownArmsPart;

        // Options
        this.options = options;
    }

    // Roll \\

    int rollOption(float roll, short tierID) {

        float total = 0f;

        for (int i = 0; i < options.length; i++)
            total += options[i].getWeight(tierID);

        float pick = roll * total;

        for (int i = 0; i < options.length; i++) {

            pick -= options[i].getWeight(tierID);

            if (pick < 0f)
                return i;
        }

        return 0;
    }

    // Accessible \\

    public String getChoiceName() {
        return choiceName;
    }

    public String getPaintedTextureName() {
        return paintedTextureName;
    }

    public int getPaintedTile() {
        return paintedTile;
    }

    public ArmsPart getShownArmsPart() {
        return shownArmsPart;
    }

    public ItemPatternOptionStruct getOption(int optionIndex) {
        return options[optionIndex];
    }

    public int getOptionCount() {
        return options.length;
    }

    public int findArmsOption(String armsName) {

        for (int i = 0; i < options.length; i++)
            if (options[i].getArmsName().equals(armsName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public int findOption(String resourceName) {

        for (int i = 0; i < options.length; i++)
            if (options[i].getResourceName().equals(resourceName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

package application.bootstrap.itempipeline.itempattern;

import application.bootstrap.kingdompipeline.heraldry.ArmsPart;
import application.bootstrap.reputepipeline.repute.PortraitPart;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ItemPatternChoiceStruct extends StructPackage {

    /*
     * One thing an item pattern leaves open, by name: which mesh a part is, or which texture a finish puts in place of
     * the one its parts were painted with (the painted texture, null for a part). It may show one part of a coat of
     * arms or of somebody wanted, which then picks its option by name (null where it shows neither). A finish also
     * keeps the tile of its painted texture, for worn models drawn with it. The first option is the one an item takes
     * when nothing was rolled for it.
     */

    // Identity
    private final String choiceName;
    private final String paintedTextureName;
    private final int paintedTile;

    // Shown
    private final ArmsPart shownArmsPart;
    private final PortraitPart shownPortraitPart;

    // Options
    private final ItemPatternOptionStruct[] options;

    // Constructor \\

    public ItemPatternChoiceStruct(
            String choiceName,
            String paintedTextureName,
            int paintedTile,
            ArmsPart shownArmsPart,
            PortraitPart shownPortraitPart,
            ItemPatternOptionStruct[] options) {

        // Identity
        this.choiceName = choiceName;
        this.paintedTextureName = paintedTextureName;
        this.paintedTile = paintedTile;

        // Shown
        this.shownArmsPart = shownArmsPart;
        this.shownPortraitPart = shownPortraitPart;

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

    public PortraitPart getShownPortraitPart() {
        return shownPortraitPart;
    }

    public ItemPatternOptionStruct getOption(int optionIndex) {
        return options[optionIndex];
    }

    public int getOptionCount() {
        return options.length;
    }

    public int findShownOption(String shownName) {

        for (int i = 0; i < options.length; i++)
            if (options[i].getShownName().equals(shownName))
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

package application.bootstrap.itempipeline.itempattern;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ItemPatternChoiceStruct extends StructPackage {

    /*
     * One thing an item pattern leaves open, by name: which mesh a part is, or which texture a finish puts in place
     * of the one its parts were painted with (the painted texture, null for a part). The first option is the one an
     * item takes when nothing was rolled for it.
     */

    // Identity
    private final String choiceName;
    private final String paintedTextureName;

    // Options
    private final ItemPatternOptionStruct[] options;

    // Constructor \\

    public ItemPatternChoiceStruct(
            String choiceName,
            String paintedTextureName,
            ItemPatternOptionStruct[] options) {

        // Identity
        this.choiceName = choiceName;
        this.paintedTextureName = paintedTextureName;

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

    public ItemPatternOptionStruct getOption(int optionIndex) {
        return options[optionIndex];
    }

    public int getOptionCount() {
        return options.length;
    }

    public int findOption(String resourceName) {

        for (int i = 0; i < options.length; i++)
            if (options[i].getResourceName().equals(resourceName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }
}

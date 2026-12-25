package application.bootstrap.itempipeline.itempattern;

import engine.root.DataPackage;
import engine.util.mathematics.matrices.Matrix4;

public class ItemPatternData extends DataPackage {

    /*
     * Immutable item pattern loaded from ARPG: how one kind of held item is put together. Its grip
     * matrix brings the point held to the middle of the hand and turns the item about its handle. Its choices are the parts first,
     * every one modelled in the item's own space so they meet without being placed, then the finishes, the textures
     * the whole item swaps together. Owned by ItemPatternHandle for the engine lifetime.
     */

    // Identity
    private final String itemPatternName;

    // Grip
    private final Matrix4 gripMatrix;

    // Choices
    private final ItemPatternChoiceStruct[] choices;
    private final int partCount;

    // Constructor \\

    public ItemPatternData(
            String itemPatternName,
            Matrix4 gripMatrix,
            ItemPatternChoiceStruct[] choices,
            int partCount) {

        // Identity
        this.itemPatternName = itemPatternName;

        // Grip
        this.gripMatrix = gripMatrix;

        // Choices
        this.choices = choices;
        this.partCount = partCount;
    }

    // Accessible \\

    public String getItemPatternName() {
        return itemPatternName;
    }

    public Matrix4 getGripMatrix() {
        return gripMatrix;
    }

    public ItemPatternChoiceStruct getChoice(int choiceIndex) {
        return choices[choiceIndex];
    }

    public int getChoiceCount() {
        return choices.length;
    }

    public int getPartCount() {
        return partCount;
    }
}

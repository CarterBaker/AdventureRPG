package application.bootstrap.itempipeline.fit;

import engine.root.HandlePackage;

public class FitHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded fit, owned by FitManager, or by the one
     * item that gives its own. findOption() is the one answer to how a piece
     * is worn in an equipment box: the first option that takes up every slot
     * the box stands for, or null when none does.
     */

    // Internal
    private FitData fitData;

    // Constructor \\

    public void constructor(FitData fitData) {

        // Internal
        this.fitData = fitData;
    }

    // Options \\

    public FitOptionStruct findOption(long boxSlotMask) {

        FitOptionStruct[] options = fitData.getOptions();

        for (int i = 0; i < options.length; i++)
            if ((options[i].getSlotMask() & boxSlotMask) == boxSlotMask)
                return options[i];

        return null;
    }

    // Accessible \\

    public String getFitName() {
        return fitData.getFitName();
    }

    public String getDisplayName() {
        return fitData.getDisplayName();
    }

    public boolean isWorn() {
        return fitData.isWorn();
    }

    public boolean isGear() {
        return fitData.isGear();
    }

    public FitOptionStruct[] getOptions() {
        return fitData.getOptions();
    }
}

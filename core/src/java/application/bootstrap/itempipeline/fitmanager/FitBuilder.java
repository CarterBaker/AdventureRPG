package application.bootstrap.itempipeline.fitmanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.bodyslotmanager.BodySlotManager;
import application.bootstrap.itempipeline.fit.FitData;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.fit.FitOptionStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FitBuilder extends BuilderPackage {

    /*
     * Parses fit ARPG files into FitHandle instances. Each entry of the "fits"
     * array names a fit, the words an item's details describe it by, whether
     * it is "worn" (bends with the body; fixed to a point when false), whether
     * it is "gear" (true unless it says otherwise) and its "options": each
     * the "slots" it takes up together and the slots it "hides". An option
     * that takes up no slot is rejected, since a box could never tell it from
     * another. Bootstrap-only.
     */

    // Internal
    private BodySlotManager bodySlotManager;

    // Internal \\

    @Override
    protected void get() {
        this.bodySlotManager = get(BodySlotManager.class);
    }

    // Build \\

    ObjectArrayList<FitHandle> build(File arpgFile) {

        ArpgArrayStruct fitArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), ItemSetting.FIT_KEY_FITS);
        ObjectArrayList<FitHandle> fits = new ObjectArrayList<>();

        for (int i = 0; i < fitArray.size(); i++) {

            ArpgObjectStruct fitArpg = fitArray.get(i).getAsObject();

            fits.add(parseFit(fitArpg, ArpgUtility.validateString(fitArpg, ItemSetting.FIT_KEY_NAME)));
        }

        return fits;
    }

    // Parse \\

    private FitHandle parseFit(ArpgObjectStruct fitArpg, String fitName) {

        ArpgArrayStruct optionArray = ArpgUtility.validateArray(fitArpg, ItemSetting.FIT_KEY_OPTIONS);
        FitOptionStruct[] options = new FitOptionStruct[optionArray.size()];

        if (options.length == 0)
            throwException("Fit '" + fitName + "' gives no options — a fit is worn one of its options at a time.");

        for (int i = 0; i < options.length; i++)
            options[i] = parseOption(optionArray.get(i).getAsObject(), fitName);

        FitHandle fitHandle = create(FitHandle.class);

        fitHandle.constructor(new FitData(
                fitName,
                ArpgUtility.getString(fitArpg, ItemSetting.FIT_KEY_DISPLAY_NAME, ""),
                ArpgUtility.getBoolean(fitArpg, ItemSetting.FIT_KEY_WORN, false),
                ArpgUtility.getBoolean(fitArpg, ItemSetting.FIT_KEY_GEAR, true),
                options));

        return fitHandle;
    }

    private FitOptionStruct parseOption(ArpgObjectStruct optionArpg, String fitName) {

        long slotMask = bodySlotManager.resolveMask(
                ArpgUtility.validateArray(optionArpg, ItemSetting.FIT_KEY_SLOTS), fitName);
        long hideMask = ArpgUtility.hasArray(optionArpg, ItemSetting.FIT_KEY_HIDES)
                ? bodySlotManager.resolveMask(optionArpg.getAsArray(ItemSetting.FIT_KEY_HIDES), fitName)
                : 0L;

        if (slotMask == 0L)
            throwException("Fit '" + fitName + "' has an option that takes up no body slot.");

        return new FitOptionStruct(slotMask, hideMask);
    }
}

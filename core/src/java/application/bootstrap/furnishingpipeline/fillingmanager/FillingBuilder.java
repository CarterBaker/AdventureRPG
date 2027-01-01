package application.bootstrap.furnishingpipeline.fillingmanager;

import java.io.File;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.filling.FillingArrangement;
import application.bootstrap.furnishingpipeline.filling.FillingData;
import application.bootstrap.furnishingpipeline.filling.FillingHandle;
import application.bootstrap.furnishingpipeline.filling.FillingLineStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FillingBuilder extends BuilderPackage {

    /*
     * Parses one filling ARPG file into a FillingData and wraps it in a FillingHandle. Each of its "lines" names the
     * "furnishing" table it draws from and the "arrangement" it lays the things in, and may name the kind of "surface"
     * it goes on, the "rows" things are spread in, the "gap" in sub-voxels between them, whether each is "turned" at
     * random, the "chance" a surface gets any, the "min" and "max" it gets, and after how many days others take their
     * place, as "renews_days". Every table is resolved here, so a filling naming an unknown one fails at boot.
     */

    // Internal
    private FillingManager fillingManager;
    private FurnishingManager furnishingManager;

    // Internal \\

    @Override
    protected void get() {

        this.fillingManager = get(FillingManager.class);
        this.furnishingManager = get(FurnishingManager.class);
    }

    // Build \\

    FillingHandle build(File file, String fillingName) {

        short fillingID = fillingManager.registerFillingName(fillingName);
        ArpgArrayStruct linesArpg = ArpgUtility.validateArray(
                ArpgUtility.loadObject(file), FurnishingSetting.FILLING_KEY_LINES);
        ObjectArrayList<FillingLineStruct> lines = new ObjectArrayList<>(linesArpg.size());

        for (int i = 0; i < linesArpg.size(); i++)
            addLine(parseLine(linesArpg.get(i).getAsObject(), fillingName), lines);

        FillingHandle fillingHandle = create(FillingHandle.class);

        fillingHandle.constructor(new FillingData(fillingName, fillingID, lines));

        return fillingHandle;
    }

    private FillingLineStruct parseLine(ArpgObjectStruct lineArpg, String fillingName) {

        int rows = ArpgUtility.getInt(lineArpg, FurnishingSetting.FILLING_KEY_ROWS, 1);
        int gap = ArpgUtility.getInt(lineArpg, FurnishingSetting.FILLING_KEY_GAP, 0);
        float chance = ArpgUtility.getFloat(lineArpg, FurnishingSetting.FURNISHING_KEY_CHANCE, 1f);
        int minCount = ArpgUtility.getInt(lineArpg, FurnishingSetting.FILLING_KEY_MIN, 1);
        int maxCount = ArpgUtility.getInt(lineArpg, FurnishingSetting.FILLING_KEY_MAX, minCount);
        float renewsDays = ArpgUtility.getFloat(lineArpg, FurnishingSetting.FILLING_KEY_RENEWS_DAYS, 0f);

        if (rows < 1 || gap < 0 || minCount < 0 || maxCount < minCount || renewsDays < 0f)
            throwException("Filling \"" + fillingName + "\" has a line of " + rows + " rows, a gap of " + gap + ", "
                    + minCount + " to " + maxCount + " things and " + renewsDays + " days: a line has at least one "
                    + "row, a \"max\" no less than its \"min\", and nothing below zero.");

        if (chance < 0f || chance > 1f)
            throwException("Filling \"" + fillingName + "\" has a line with a chance outside 0 to 1.");

        return new FillingLineStruct(
                furnishingManager.getFurnishingIDFromFurnishingName(ArpgUtility.validateString(
                        lineArpg, FurnishingSetting.FURNISHING_KEY_FURNISHING)),
                ArpgUtility.getString(lineArpg, FurnishingSetting.FILLING_KEY_SURFACE,
                        FurnishingSetting.FILLING_SURFACE_ANY),
                ArpgUtility.toEnum(ArpgUtility.validateString(lineArpg, FurnishingSetting.FILLING_KEY_ARRANGEMENT),
                        FillingArrangement.class),
                rows,
                gap,
                ArpgUtility.getBoolean(lineArpg, FurnishingSetting.FILLING_KEY_TURNED, false),
                chance,
                minCount,
                maxCount,
                renewsDays);
    }

    private static void addLine(FillingLineStruct fillingLineStruct, ObjectArrayList<FillingLineStruct> lines) {

        int place = lines.size();

        while (place > 0 && liesLonger(fillingLineStruct, lines.get(place - 1)))
            place--;

        lines.add(place, fillingLineStruct);
    }

    private static boolean liesLonger(FillingLineStruct fillingLineStruct, FillingLineStruct otherFillingLineStruct) {
        return otherFillingLineStruct.renews() && (!fillingLineStruct.renews()
                || fillingLineStruct.getRenewsDays() > otherFillingLineStruct.getRenewsDays());
    }
}

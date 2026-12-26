package application.bootstrap.lawpipeline.crimemanager;

import java.io.File;

import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeData;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CrimeBuilder extends BuilderPackage {

    /*
     * Parses crime ARPG files and builds CrimeHandle instances. Each file lists its crimes under a "crimes" array, each
     * named by its "name": the "charge" it is spoken of by, the "fine" in silver and the "worth_share" of whatever was
     * taken it adds, the "reach_blocks" word of it travels, the "remembered_days" it is remembered where it happened,
     * and the "regard" whoever sees it loses for the one who did it. Bootstrap-only.
     */

    // Internal
    private CrimeManager crimeManager;

    // Internal \\

    @Override
    protected void get() {
        this.crimeManager = get(CrimeManager.class);
    }

    // Build \\

    ObjectArrayList<CrimeHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct crimeArray = ArpgUtility.validateArray(rootArpg, LawSetting.CRIME_KEY_CRIMES);
        ObjectArrayList<CrimeHandle> crimes = new ObjectArrayList<>();

        for (int i = 0; i < crimeArray.size(); i++)
            crimes.add(parseCrime(crimeArray.get(i).getAsObject(), arpgFile));

        return crimes;
    }

    // Parse \\

    private CrimeHandle parseCrime(ArpgObjectStruct crimeArpg, File arpgFile) {

        String crimeName = ArpgUtility.validateString(crimeArpg, LawSetting.CRIME_KEY_NAME);
        String owner = "Crime '" + crimeName + "' in " + arpgFile.getPath();
        int fine = ArpgUtility.validateInt(crimeArpg, LawSetting.CRIME_KEY_FINE);
        float worthShare = ArpgUtility.getFloat(crimeArpg, LawSetting.CRIME_KEY_WORTH_SHARE, 0f);
        float reachBlocks = ArpgUtility.validateFloat(crimeArpg, LawSetting.CRIME_KEY_REACH_BLOCKS);
        float rememberedDays = ArpgUtility.validateFloat(crimeArpg, LawSetting.CRIME_KEY_REMEMBERED_DAYS);

        if (fine < 1 || worthShare < 0f)
            throwException(owner + " is fined " + fine + " silver and " + worthShare
                    + " of what was taken — a fine is at least 1 silver and never gives any back.");

        if (reachBlocks < LawSetting.LAW_PLACE_BLOCKS || rememberedDays <= 0f)
            throwException(owner + " is heard of for " + reachBlocks + " blocks and " + rememberedDays
                    + " days — word reaches the whole place it happened in, at least " + LawSetting.LAW_PLACE_BLOCKS
                    + " blocks, for longer than no time.");

        CrimeHandle crimeHandle = create(CrimeHandle.class);

        crimeHandle.constructor(new CrimeData(
                crimeName,
                crimeManager.registerCrimeName(crimeName),
                ArpgUtility.validateString(crimeArpg, LawSetting.CRIME_KEY_CHARGE),
                fine,
                worthShare,
                reachBlocks,
                rememberedDays,
                ArpgUtility.getFloat(crimeArpg, LawSetting.CRIME_KEY_REGARD, 0f)));

        return crimeHandle;
    }
}

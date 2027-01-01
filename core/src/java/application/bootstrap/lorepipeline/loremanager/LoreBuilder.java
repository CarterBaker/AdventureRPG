package application.bootstrap.lorepipeline.loremanager;

import java.io.File;

import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreData;
import application.bootstrap.lorepipeline.lore.LoreHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LoreBuilder extends BuilderPackage {

    /*
     * Parses lore ARPG files and builds LoreHandle instances. Each file lists what is known under a "lores" array,
     * each named by its "name": the words it is "raised_by", the "professions" that know it, everybody when it lists
     * none, the "crime" whose law belongs to it, and its "facts", each a "fact" under the "aspect" it answers.
     */

    // Internal
    private LoreManager loreManager;
    private AspectManager aspectManager;
    private ProfessionManager professionManager;
    private CrimeManager crimeManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.loreManager = get(LoreManager.class);
        this.aspectManager = get(AspectManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.crimeManager = get(CrimeManager.class);
    }

    // Build \\

    ObjectArrayList<LoreHandle> build(File arpgFile) {

        ArpgArrayStruct loreArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), LoreSetting.LORE_KEY_LORES);
        ObjectArrayList<LoreHandle> lores = new ObjectArrayList<>();

        for (int i = 0; i < loreArray.size(); i++)
            lores.add(parseLore(loreArray.get(i).getAsObject()));

        return lores;
    }

    // Parse \\

    LoreHandle parseLore(ArpgObjectStruct loreArpg) {

        String loreName = ArpgUtility.validateString(loreArpg, LoreSetting.LORE_KEY_NAME);
        ArpgArrayStruct raisedByArray = ArpgUtility.validateArray(loreArpg, LoreSetting.LORE_KEY_RAISED_BY);
        ArpgArrayStruct factArray = ArpgUtility.validateArray(loreArpg, LoreSetting.LORE_KEY_FACTS);
        String[] raisedBy = new String[raisedByArray.size()];
        short[] factAspectIDs = new short[factArray.size()];
        String[] facts = new String[factArray.size()];
        short loreID = loreManager.registerLoreName(loreName);
        LoreHandle loreHandle = create(LoreHandle.class);

        for (int i = 0; i < raisedBy.length; i++)
            raisedBy[i] = raisedByArray.get(i).getAsString();

        for (int i = 0; i < facts.length; i++) {

            ArpgObjectStruct factArpg = factArray.get(i).getAsObject();

            factAspectIDs[i] = aspectManager.getAspectIDFromAspectName(
                    ArpgUtility.validateString(factArpg, LoreSetting.LORE_KEY_ASPECT));
            facts[i] = ArpgUtility.validateString(factArpg, LoreSetting.LORE_KEY_FACT);
        }

        loreHandle.constructor(new LoreData(
                loreName, loreID, raisedBy, parseProfessions(loreArpg), parseCrime(loreArpg), factAspectIDs, facts));

        return loreHandle;
    }

    private short[] parseProfessions(ArpgObjectStruct loreArpg) {

        if (!loreArpg.has(LoreSetting.LORE_KEY_PROFESSIONS))
            return new short[0];

        ArpgArrayStruct professionArray = ArpgUtility.validateArray(loreArpg, LoreSetting.LORE_KEY_PROFESSIONS);
        short[] professionIDs = new short[professionArray.size()];

        for (int i = 0; i < professionIDs.length; i++)
            professionIDs[i] =
                    professionManager.getProfessionIDFromProfessionName(professionArray.get(i).getAsString());

        return professionIDs;
    }

    private CrimeHandle parseCrime(ArpgObjectStruct loreArpg) {

        if (!loreArpg.has(LoreSetting.LORE_KEY_CRIME))
            return null;

        return crimeManager.getCrimeHandleFromCrimeID(crimeManager.getCrimeIDFromCrimeName(
                ArpgUtility.validateString(loreArpg, LoreSetting.LORE_KEY_CRIME)));
    }
}

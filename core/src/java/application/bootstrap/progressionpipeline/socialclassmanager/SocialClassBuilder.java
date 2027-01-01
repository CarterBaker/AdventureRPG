package application.bootstrap.progressionpipeline.socialclassmanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.socialclass.SocialClassData;
import application.bootstrap.progressionpipeline.socialclass.SocialClassDressStruct;
import application.bootstrap.progressionpipeline.socialclass.SocialClassHandle;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SocialClassBuilder extends BuilderPackage {

    /*
     * Parses social class ARPG files and builds SocialClassHandle instances. Each file lists its classes under a
     * "classes" array, each named by its "name": how high it is "standing", what each gender of it is "called", the
     * "deeds" that lift somebody into it with how often each must have been done, its "regards" for other classes and
     * the ways it "dresses", poorest first, each with the "means_min" it takes and the "gear" tables it is drawn from.
     * A class named by another is given its ID when first named. Bootstrap-only.
     */

    // Internal
    private SocialClassManager socialClassManager;
    private GenderManager genderManager;
    private DeedManager deedManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.socialClassManager = get(SocialClassManager.class);
        this.genderManager = get(GenderManager.class);
        this.deedManager = get(DeedManager.class);
    }

    // Build \\

    ObjectArrayList<SocialClassHandle> build(File arpgFile) {

        ArpgArrayStruct socialClassArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), ProgressionSetting.SOCIAL_CLASS_KEY_CLASSES);
        ObjectArrayList<SocialClassHandle> socialClasses = new ObjectArrayList<>(socialClassArray.size());

        for (int i = 0; i < socialClassArray.size(); i++)
            socialClasses.add(parseSocialClass(socialClassArray.get(i).getAsObject(), arpgFile));

        return socialClasses;
    }

    // Parse \\

    private SocialClassHandle parseSocialClass(ArpgObjectStruct socialClassArpg, File arpgFile) {

        String socialClassName = ArpgUtility.validateString(
                socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_NAME);
        String owner = "Social class '" + socialClassName + "' in " + arpgFile.getPath();
        ArpgObjectStruct calledArpg = ArpgUtility.hasObject(
                socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_CALLED)
                ? socialClassArpg.getAsObject(ProgressionSetting.SOCIAL_CLASS_KEY_CALLED)
                : new ArpgObjectStruct();
        short[] callingGenderIDs = new short[calledArpg.size()];
        String[] callings = new String[calledArpg.size()];
        int calling = 0;

        for (String genderName : calledArpg.keySet()) {
            callingGenderIDs[calling] = genderManager.getGenderIDFromGenderName(genderName);
            callings[calling] = calledArpg.get(genderName).getAsString();
            calling++;
        }

        SocialClassHandle socialClassHandle = create(SocialClassHandle.class);

        socialClassHandle.constructor(new SocialClassData(
                socialClassName,
                socialClassManager.registerSocialClassName(socialClassName),
                ArpgUtility.getString(
                        socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_DISPLAY_NAME, socialClassName),
                callingGenderIDs,
                callings,
                ArpgUtility.validateInt(socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_STANDING),
                ProgressionArpgUtility.parseValueMap(
                        socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_DEEDS,
                        deedManager::getDeedIDFromDeedName, owner),
                ProgressionArpgUtility.parseValueMap(
                        socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_REGARDS,
                        socialClassManager::registerSocialClassName, owner),
                parseDresses(socialClassArpg, owner)));

        return socialClassHandle;
    }

    private SocialClassDressStruct[] parseDresses(ArpgObjectStruct socialClassArpg, String owner) {

        ArpgArrayStruct dressArray = ArpgUtility.validateArray(
                socialClassArpg, ProgressionSetting.SOCIAL_CLASS_KEY_DRESSES);

        if (dressArray.isEmpty())
            throwException(owner + " has nothing to wear — it needs at least one way to dress under \"dresses\".");

        SocialClassDressStruct[] dresses = new SocialClassDressStruct[dressArray.size()];

        for (int i = 0; i < dresses.length; i++) {

            ArpgObjectStruct dressArpg = dressArray.get(i).getAsObject();
            ArpgArrayStruct gearArray = ArpgUtility.validateArray(
                    dressArpg, ProgressionSetting.SOCIAL_CLASS_KEY_GEAR);
            String[] gearTableNames = new String[gearArray.size()];

            for (int j = 0; j < gearTableNames.length; j++)
                gearTableNames[j] = gearArray.get(j).getAsString();

            dresses[i] = new SocialClassDressStruct(
                    ArpgUtility.getFloat(dressArpg, ProgressionSetting.SOCIAL_CLASS_KEY_MEANS_MIN, 0f),
                    gearTableNames);

            if (i > 0 && dresses[i].getMeansMin() <= dresses[i - 1].getMeansMin())
                throwException(owner + " lists its dresses out of order — each needs more means than the one before.");
        }

        return dresses;
    }
}

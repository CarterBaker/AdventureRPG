package application.bootstrap.questpipeline.landmarkmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.util.DialogueTextUtility;
import application.bootstrap.questpipeline.QuestSetting;
import application.bootstrap.questpipeline.landmark.LandmarkData;
import application.bootstrap.questpipeline.landmark.LandmarkHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LandmarkBuilder extends BuilderPackage {

    /*
     * Parses landmark ARPG files and builds LandmarkHandle instances. Each file lists its landmarks under a "landmarks"
     * array, each named by its "name": what it is "called", the words it is "asked" after by, and the "constructs" it
     * stands for, which are mapped to it here. Bootstrap-only.
     */

    // Internal
    private LandmarkManager landmarkManager;

    // Internal \\

    @Override
    protected void get() {
        this.landmarkManager = get(LandmarkManager.class);
    }

    // Build \\

    ObjectArrayList<LandmarkHandle> build(File arpgFile) {

        ArpgArrayStruct landmarkArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), QuestSetting.LANDMARK_KEY_LANDMARKS);
        ObjectArrayList<LandmarkHandle> landmarks = new ObjectArrayList<>();

        for (int i = 0; i < landmarkArray.size(); i++)
            landmarks.add(parseLandmark(landmarkArray.get(i).getAsObject()));

        return landmarks;
    }

    // Parse \\

    private LandmarkHandle parseLandmark(ArpgObjectStruct landmarkArpg) {

        String landmarkName = ArpgUtility.validateString(landmarkArpg, QuestSetting.LANDMARK_KEY_NAME);
        ArpgArrayStruct askedArray = ArpgUtility.validateArray(landmarkArpg, QuestSetting.LANDMARK_KEY_ASKED);
        ArpgArrayStruct constructArray = ArpgUtility.validateArray(landmarkArpg, QuestSetting.LANDMARK_KEY_CONSTRUCTS);
        LandmarkHandle landmarkHandle = create(LandmarkHandle.class);

        landmarkHandle.constructor(new LandmarkData(
                landmarkName,
                landmarkManager.registerLandmarkName(landmarkName),
                ArpgUtility.validateString(landmarkArpg, QuestSetting.LANDMARK_KEY_CALLED)));

        for (int i = 0; i < askedArray.size(); i++) {

            String asked = askedArray.get(i).getAsString();

            landmarkManager.mapAsked(DialogueTextUtility.hashWord(asked, 0, asked.length()), landmarkHandle);
        }

        for (int i = 0; i < constructArray.size(); i++)
            landmarkManager.mapConstruct(constructArray.get(i).getAsString(), landmarkHandle);

        return landmarkHandle;
    }
}

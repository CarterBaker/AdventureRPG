package application.bootstrap.worldpipeline.constructmanager;

import java.io.File;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructStageStruct;
import application.bootstrap.worldpipeline.construct.ConstructStagesData;
import application.bootstrap.worldpipeline.construct.ConstructStagesHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ConstructStageBuilder extends BuilderPackage {

    /*
     * Parses the order structures are built in into its handle. Exactly one stage names nothing, taking what is left,
     * and exactly one takes the furniture.
     */

    // Build \\

    ConstructStagesHandle build(File file) {

        ArpgArrayStruct stagesArpg = ArpgUtility.validateArray(
                ArpgUtility.loadObject(file), WorldSetting.CONSTRUCT_STAGES_KEY_STAGES);
        ConstructStageStruct[] stages = new ConstructStageStruct[stagesArpg.size()];
        int openCount = 0;
        int furnishingCount = 0;

        for (int i = 0; i < stages.length; i++) {

            stages[i] = parseStage(stagesArpg.get(i).getAsObject());

            if (stages[i].isOpen())
                openCount++;

            if (stages[i].isFurnishing())
                furnishingCount++;
        }

        if (openCount != 1 || furnishingCount != 1)
            throwException("Construct stages \"" + file.getName() + "\" need one stage that names nothing and one that "
                    + "takes the furniture, and have " + openCount + " and " + furnishingCount + ".");

        ConstructStagesHandle constructStagesHandle = create(ConstructStagesHandle.class);

        constructStagesHandle.constructor(new ConstructStagesData(stages));

        return constructStagesHandle;
    }

    private ConstructStageStruct parseStage(ArpgObjectStruct stageArpg) {
        return new ConstructStageStruct(
                ArpgUtility.validateString(stageArpg, WorldSetting.CONSTRUCT_STAGES_KEY_TITLE),
                ArpgUtility.getBoolean(stageArpg, WorldSetting.CONSTRUCT_STAGES_KEY_GROUND, false),
                parseNames(stageArpg, WorldSetting.CONSTRUCT_STAGES_KEY_SIDED),
                parseNames(stageArpg, WorldSetting.CONSTRUCT_STAGES_KEY_BLOCKS),
                ArpgUtility.getFloat(stageArpg, WorldSetting.CONSTRUCT_STAGES_KEY_FURNITURE_SHARE, 0f));
    }

    private static String[] parseNames(ArpgObjectStruct stageArpg, String key) {

        if (!ArpgUtility.hasArray(stageArpg, key))
            return new String[0];

        ArpgArrayStruct namesArpg = stageArpg.getAsArray(key);
        String[] names = new String[namesArpg.size()];

        for (int i = 0; i < names.length; i++)
            names[i] = namesArpg.get(i).getAsString();

        return names;
    }
}

package application.bootstrap.worldpipeline.awaylifemanager;

import java.io.File;
import java.util.Map;

import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.awaylife.AwayLifeData;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylife.AwayLifeStageStruct;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.WeightedTableUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class AwayLifeBuilder extends BuilderPackage {

    /*
     * Parses one away life ARPG file into an AwayLifeData and wraps it in an
     * AwayLifeHandle. "peril_per_day" is the chance, from 0 up to 1, that a
     * game day spent there is the last, and "warning" what the player is told
     * before leaving the game there. "stages" are lived by any race the
     * "races" map does not name, each race it names living its own; a stage
     * takes its "days" away to reach, rising from one stage to the next, and
     * stands one of its "builds", each a construct and an optional "weight",
     * in place of what the stage before stood when it "replaces" it, beside it
     * otherwise. A character away there "set_down_days" or more sets down
     * what it carries in the "set_down" equipment slots at the structure it
     * is found at. Every construct and race is resolved here, so an away life
     * naming an unknown one fails at boot.
     */

    // Internal
    private AwayLifeManager awayLifeManager;
    private ConstructManager constructManager;
    private RaceManager raceManager;

    // Internal \\

    @Override
    protected void get() {

        this.awayLifeManager = get(AwayLifeManager.class);
        this.constructManager = get(ConstructManager.class);
        this.raceManager = get(RaceManager.class);
    }

    // Build \\

    AwayLifeHandle build(File file, String awayLifeName) {

        short awayLifeID = awayLifeManager.registerAwayLifeName(awayLifeName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        float perilPerDay = ArpgUtility.getFloat(arpg, WorldSetting.AWAY_LIFE_KEY_PERIL_PER_DAY, 0f);

        if (perilPerDay < 0f || perilPerDay > 1f)
            throwException("Away life \"" + awayLifeName + "\" peril_per_day " + perilPerDay
                    + " is out of range — must be from 0 to 1.");

        AwayLifeStageStruct[] stages = parseStages(arpg.getAsArray(WorldSetting.AWAY_LIFE_KEY_STAGES), awayLifeName,
                awayLifeName);
        Object2ObjectOpenHashMap<String, AwayLifeStageStruct[]> raceName2Stages = new Object2ObjectOpenHashMap<>();

        if (ArpgUtility.hasObject(arpg, WorldSetting.AWAY_LIFE_KEY_RACES))
            for (Map.Entry<String, ArpgElementStruct> entry
                    : arpg.getAsObject(WorldSetting.AWAY_LIFE_KEY_RACES).entrySet()) {

                String raceName = entry.getKey();

                raceManager.getRaceHandleFromRaceName(raceName);
                raceName2Stages.put(raceName, parseStages(
                        entry.getValue().getAsArray(), awayLifeName, awayLifeName
                        + WorldSetting.AWAY_LIFE_RACE_NAME_OPEN + raceName
                                + WorldSetting.AWAY_LIFE_RACE_NAME_CLOSE));
            }

        AwayLifeData awayLifeData = new AwayLifeData(
                awayLifeName,
                awayLifeID,
                perilPerDay,
                ArpgUtility.getString(arpg, WorldSetting.AWAY_LIFE_KEY_WARNING, ""),
                stages,
                raceName2Stages,
                parseSetDownSlots(arpg),
                ArpgUtility.getFloat(arpg, WorldSetting.AWAY_LIFE_KEY_SET_DOWN_DAYS,
                WorldSetting.DEFAULT_AWAY_LIFE_SET_DOWN_DAYS));

        AwayLifeHandle awayLifeHandle = create(AwayLifeHandle.class);

        awayLifeHandle.constructor(awayLifeData);

        return awayLifeHandle;
    }

    private static EquipmentSlot[] parseSetDownSlots(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, WorldSetting.AWAY_LIFE_KEY_SET_DOWN))
            return new EquipmentSlot[0];

        ArpgArrayStruct slotsArpg = arpg.getAsArray(WorldSetting.AWAY_LIFE_KEY_SET_DOWN);
        EquipmentSlot[] slots = new EquipmentSlot[slotsArpg.size()];

        for (int i = 0; i < slots.length; i++)
            slots[i] = ArpgUtility.toEnum(slotsArpg.get(i).getAsString(), EquipmentSlot.class);

        return slots;
    }

    private AwayLifeStageStruct[] parseStages(ArpgArrayStruct stagesArpg, String awayLifeName, String ownerName) {

        if (stagesArpg == null)
            return new AwayLifeStageStruct[0];

        AwayLifeStageStruct[] stages = new AwayLifeStageStruct[stagesArpg.size()];
        float lastDays = 0f;

        for (int i = 0; i < stagesArpg.size(); i++) {

            ArpgObjectStruct stageArpg = stagesArpg.get(i).getAsObject();
            float days = ArpgUtility.validateFloat(stageArpg, WorldSetting.AWAY_LIFE_KEY_DAYS);

            if (days <= lastDays)
                throwException("Away life \"" + ownerName + "\" stage " + i + " takes " + days
                        + " days — each stage must take more days than the one before it, and more than 0.");

            stages[i] = parseStage(stageArpg, days, awayLifeName, ownerName + " stage " + i);
            lastDays = days;
        }

        return stages;
    }

    private AwayLifeStageStruct parseStage(
            ArpgObjectStruct stageArpg,
            float days,
            String awayLifeName,
            String ownerName) {

        ArpgArrayStruct buildsArpg = ArpgUtility.validateArray(stageArpg, WorldSetting.AWAY_LIFE_KEY_BUILDS);
        String[] constructNames = new String[buildsArpg.size()];
        FloatArrayList weights = new FloatArrayList(buildsArpg.size());

        for (int i = 0; i < buildsArpg.size(); i++) {

            ArpgObjectStruct buildArpg = buildsArpg.get(i).getAsObject();
            String constructName = ArpgUtility.validateString(buildArpg, WorldSetting.AWAY_LIFE_KEY_CONSTRUCT);

            if (!constructManager.hasConstruct(constructName))
                throwException("Away life \"" + awayLifeName + "\" builds construct \"" + constructName
                        + "\", which no construct file declares.");

            constructNames[i] = constructName;
            weights.add(ArpgUtility.getFloat(buildArpg, WorldSetting.AWAY_LIFE_KEY_WEIGHT, 1f));
        }

        return new AwayLifeStageStruct(
                days,
                constructNames,
                WeightedTableUtility.buildCumulative(weights, ownerName),
                ArpgUtility.getBoolean(stageArpg, WorldSetting.AWAY_LIFE_KEY_REPLACES, false));
    }
}

package application.bootstrap.craftingpipeline.worktypemanager;

import java.io.File;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.worktype.WorkTypeData;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.universepipeline.atommanager.AtomManager;
import application.bootstrap.universepipeline.particlemanager.ParticleManager;
import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import engine.graphics.color.Color;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorkTypeBuilder extends BuilderPackage {

    /*
     * Parses a work ARPG file into WorkTypeHandle instances, one for each entry under its "works" array: its "name",
     * the "display_name" and the "hint" a being reads, the "tool" it takes, none when bare hands or the station itself
     * do it, the "skill" it trains, its "strokes" and the "seconds" it then goes on by itself, whether it "burns", the
     * atom it "draws" out of the air around, "heats" what is worked or needs it "hot", the "cue" and the "effect" of
     * every stroke, its "color", "glow", "gravity", "life", "flakes" and "speed", and the "stations" it is done at,
     * each an item that is a workshop station. A kind of work with neither strokes nor seconds is refused.
     * Bootstrap-only.
     */

    // Internal
    private WorkTypeManager workTypeManager;
    private ToolTypeManager toolTypeManager;
    private SkillManager skillManager;
    private SoundCueManager soundCueManager;
    private ItemDefinitionManager itemDefinitionManager;
    private AtomManager atomManager;
    private ParticleManager particleManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.workTypeManager = get(WorkTypeManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.skillManager = get(SkillManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.atomManager = get(AtomManager.class);
        this.particleManager = get(ParticleManager.class);
    }

    // Build \\

    ObjectArrayList<WorkTypeHandle> build(File file) {

        ArpgArrayStruct worksArpg =
                ArpgUtility.validateArray(ArpgUtility.loadObject(file), CraftingSetting.WORK_TYPE_KEY_WORKS);
        ObjectArrayList<WorkTypeHandle> workTypeHandles = new ObjectArrayList<>();

        for (int i = 0; i < worksArpg.size(); i++)
            workTypeHandles.add(parseWorkType(worksArpg.get(i).getAsObject()));

        return workTypeHandles;
    }

    // Parse \\

    private WorkTypeHandle parseWorkType(ArpgObjectStruct workArpg) {

        String workTypeName = ArpgUtility.validateString(workArpg, CraftingSetting.WORK_TYPE_KEY_NAME);
        short workTypeID = workTypeManager.registerWorkTypeName(workTypeName);
        String toolTypeName =
                ArpgUtility.getString(workArpg, CraftingSetting.WORK_TYPE_KEY_TOOL, ItemSetting.ITEM_TOOL_NONE);
        int strokeCount = ArpgUtility.getInt(workArpg, CraftingSetting.WORK_TYPE_KEY_STROKES, 0);
        float seconds = ArpgUtility.getFloat(workArpg, CraftingSetting.WORK_TYPE_KEY_SECONDS, 0f);

        if (strokeCount < 0 || seconds < 0f || strokeCount == 0 && seconds == 0f)
            throwException("Work '" + workTypeName + "' takes " + strokeCount + " \"strokes\" and " + seconds
                    + " \"seconds\" — it must take some of one.");

        ArpgObjectStruct effectArpg = ArpgUtility.validateObject(workArpg, CraftingSetting.WORK_TYPE_KEY_EFFECT);
        WorkTypeHandle workTypeHandle = create(WorkTypeHandle.class);

        workTypeHandle.constructor(new WorkTypeData(
                workTypeName,
                workTypeID,
                ArpgUtility.validateString(workArpg, CraftingSetting.WORK_TYPE_KEY_DISPLAY_NAME),
                ArpgUtility.validateString(workArpg, CraftingSetting.WORK_TYPE_KEY_HINT),
                toolTypeName.isEmpty()
                        ? ItemSetting.TOOL_NONE
                        : toolTypeManager.getToolTypeIDFromToolTypeName(toolTypeName),
                skillManager.getSkillIDFromSkillName(
                        ArpgUtility.validateString(workArpg, CraftingSetting.WORK_TYPE_KEY_SKILL)),
                strokeCount,
                seconds,
                ArpgUtility.getBoolean(workArpg, CraftingSetting.WORK_TYPE_KEY_BURNS, false),
                parseDrawn(workArpg),
                ArpgUtility.getBoolean(workArpg, CraftingSetting.WORK_TYPE_KEY_HEATS, false),
                ArpgUtility.getBoolean(workArpg, CraftingSetting.WORK_TYPE_KEY_HOT, false),
                soundCueManager.getCueIDFromCueName(
                        ArpgUtility.validateString(workArpg, CraftingSetting.WORK_TYPE_KEY_CUE)),
                parseStyle(effectArpg),
                ArpgUtility.validateInt(effectArpg, CraftingSetting.WORK_TYPE_KEY_FLAKES),
                ArpgUtility.validateFloat(effectArpg, CraftingSetting.WORK_TYPE_KEY_SPEED),
                parseStations(workArpg, workTypeName)));

        return workTypeHandle;
    }

    private short[] parseDrawn(ArpgObjectStruct workArpg) {

        String atomName = ArpgUtility.getString(
                workArpg, CraftingSetting.WORK_TYPE_KEY_DRAWS, CraftingSetting.WORK_TYPE_DRAWS_NONE);

        return atomName.isEmpty()
                ? new short[0]
                : particleManager.collectParticleIDsHoldingAtom(atomManager.getAtomIDFromAtomName(atomName));
    }

    private PuffStyleStruct parseStyle(ArpgObjectStruct effectArpg) {

        ArpgArrayStruct colorArpg = ArpgUtility.validateArray(
                effectArpg, CraftingSetting.WORK_TYPE_KEY_COLOR, EngineSetting.COLOR_RGB_CHANNEL_COUNT);

        return new PuffStyleStruct(
                new Color(
                        colorArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                        colorArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                        colorArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat()),
                ArpgUtility.getFloat(effectArpg, CraftingSetting.WORK_TYPE_KEY_GLOW, 0f),
                ArpgUtility.validateFloat(effectArpg, CraftingSetting.WORK_TYPE_KEY_GRAVITY),
                ArpgUtility.getFloat(effectArpg, CraftingSetting.WORK_TYPE_KEY_LIFE, 1f),
                1f);
    }

    private String[] parseStations(ArpgObjectStruct workArpg, String workTypeName) {

        ArpgArrayStruct stationsArpg = ArpgUtility.validateArray(workArpg, CraftingSetting.WORK_TYPE_KEY_STATIONS);
        String[] stationNames = new String[stationsArpg.size()];

        for (int i = 0; i < stationNames.length; i++) {

            stationNames[i] = stationsArpg.get(i).getAsString();

            if (itemDefinitionManager.getItemHandleFromItemName(stationNames[i]).getStation() != ItemStation.WORKSHOP)
                throwException("Work '" + workTypeName + "' is done at \"" + stationNames[i]
                        + "\", which is no workshop station.");
        }

        return stationNames;
    }
}

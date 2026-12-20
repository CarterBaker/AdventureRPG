package application.bootstrap.progressionpipeline.tiermanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.tier.TierData;
import application.bootstrap.progressionpipeline.tier.TierHandle;
import engine.graphics.color.Color;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TierBuilder extends BuilderPackage {

    /*
     * Parses tier ARPG files and builds TierHandle instances. Each file lists
     * its tiers under a "tiers" array, lowest first, each named by its "name"
     * field: its "color" as red, green and blue, the "multiplier" it lends
     * gear stats, the "bonuses" it rolls, the "weight" it is drawn by, and a
     * "frame" object of glow, pulse, sweep, motes and sheen. A tier's rank is
     * its place in the list. Bootstrap-only.
     */

    // Internal
    private TierManager tierManager;

    // Internal \\

    @Override
    protected void get() {
        this.tierManager = get(TierManager.class);
    }

    // Build \\

    ObjectArrayList<TierHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct tierArray = ArpgUtility.validateArray(rootArpg, ProgressionSetting.TIER_KEY_TIERS);
        ObjectArrayList<TierHandle> tiers = new ObjectArrayList<>();

        for (int i = 0; i < tierArray.size(); i++)
            tiers.add(parseTier(tierArray.get(i).getAsObject(), arpgFile));

        return tiers;
    }

    // Parse \\

    private TierHandle parseTier(ArpgObjectStruct tierArpg, File arpgFile) {

        String tierName = ArpgUtility.validateString(tierArpg, ProgressionSetting.TIER_KEY_NAME);
        String owner = "Tier '" + tierName + "' in " + arpgFile.getPath();
        short tierID = tierManager.registerTierName(tierName);
        float multiplier = ArpgUtility.getFloat(tierArpg, ProgressionSetting.TIER_KEY_MULTIPLIER,
                ProgressionSetting.TIER_DEFAULT_MULTIPLIER);
        int bonusCount = ArpgUtility.getInt(tierArpg, ProgressionSetting.TIER_KEY_BONUSES,
                ProgressionSetting.TIER_DEFAULT_BONUS_COUNT);
        float weight = ArpgUtility.getFloat(tierArpg, ProgressionSetting.TIER_KEY_WEIGHT,
                ProgressionSetting.TIER_DEFAULT_WEIGHT);
        ArpgObjectStruct frameArpg = ArpgUtility.hasObject(tierArpg, ProgressionSetting.TIER_KEY_FRAME)
                ? tierArpg.getAsObject(ProgressionSetting.TIER_KEY_FRAME)
                : new ArpgObjectStruct();

        if (multiplier <= 0f || bonusCount < 0 || weight < 0f)
            throwException(owner + " needs a positive \"multiplier\", and \"bonuses\" and \"weight\" "
                    + "of at least 0.");

        TierData tierData = new TierData(
                tierName,
                tierID,
                tierID - 1,
                ArpgUtility.getString(tierArpg, ProgressionSetting.TIER_KEY_DISPLAY_NAME, tierName),
                parseColor(tierArpg, owner),
                multiplier,
                bonusCount,
                weight,
                parseFrame(frameArpg, ProgressionSetting.TIER_KEY_GLOW),
                parseFrame(frameArpg, ProgressionSetting.TIER_KEY_PULSE),
                parseFrame(frameArpg, ProgressionSetting.TIER_KEY_SWEEP),
                parseFrame(frameArpg, ProgressionSetting.TIER_KEY_MOTES),
                parseFrame(frameArpg, ProgressionSetting.TIER_KEY_SHEEN));

        TierHandle tierHandle = create(TierHandle.class);

        tierHandle.constructor(tierData);

        return tierHandle;
    }

    private Color parseColor(ArpgObjectStruct tierArpg, String owner) {

        if (!ArpgUtility.hasArray(tierArpg, ProgressionSetting.TIER_KEY_COLOR))
            throwException(owner + " needs a \"color\" of red, green and blue.");

        ArpgArrayStruct colorArpg = ArpgUtility.validateArray(
                tierArpg, ProgressionSetting.TIER_KEY_COLOR, ProgressionSetting.TIER_COLOR_CHANNEL_COUNT);

        return new Color(
                colorArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                colorArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                colorArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat());
    }

    private float parseFrame(ArpgObjectStruct frameArpg, String key) {
        return Math.max(0f, Math.min(1f, ArpgUtility.getFloat(frameArpg, key, 0f)));
    }
}

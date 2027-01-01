package application.bootstrap.itempipeline.itempatternmanager;

import java.io.File;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itempattern.ItemPatternChoiceStruct;
import application.bootstrap.itempipeline.itempattern.ItemPatternData;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.itempipeline.itempattern.ItemPatternOptionStruct;
import application.bootstrap.kingdompipeline.heraldry.ArmsPart;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.reputepipeline.repute.PortraitPart;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ItemPatternBuilder extends BuilderPackage {

    /*
     * Parses an item pattern ARPG file into an ItemPatternHandle. "grip" is the point held, in metres, and may "turn"
     * the item about its handle, in degrees. Each of the "parts" has a name and "options", the meshes it may be; each
     * of the "finishes" a name, the "texture" its parts were painted with and "options", the textures that may stand in
     * for it. An option may give a "weight", and the lowest ("tier") and highest ("last_tier") gear tier it is open to.
     * A choice that "shows" a part of a coat of arms names the one each of its options stands for under "arms", and one
     * that "portrays" a part of somebody wanted the one each stands for under "feature". The first option of a choice
     * is the look of an item nothing was rolled for. A choice's name is what a save keeps, so no two share one, and a
     * look holds only so many choices and options.
     */

    // Internal
    private TextureManager textureManager;
    private TierManager tierManager;

    // Internal \\

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.tierManager = get(TierManager.class);
    }

    // Build \\

    ItemPatternHandle build(File arpgFile, String itemPatternName) {

        ArpgObjectStruct itemPatternArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct partArray = ArpgUtility.validateArray(itemPatternArpg, ItemSetting.ITEM_PATTERN_KEY_PARTS);
        ObjectArrayList<ItemPatternChoiceStruct> choices = new ObjectArrayList<>();

        if (partArray.isEmpty())
            throwException("Item pattern '" + itemPatternName + "' has no parts.");

        for (int i = 0; i < partArray.size(); i++)
            addChoice(choices, partArray.get(i).getAsObject(), null, ItemSetting.ITEM_PATTERN_KEY_MESH,
                    itemPatternName);

        if (ArpgUtility.hasArray(itemPatternArpg, ItemSetting.ITEM_PATTERN_KEY_FINISHES))
            parseFinishes(choices, itemPatternArpg.getAsArray(ItemSetting.ITEM_PATTERN_KEY_FINISHES),
                    itemPatternName);

        if (choices.size() > ItemSetting.ITEM_LOOK_CHOICE_MAX)
            throwException("Item pattern '" + itemPatternName + "' has " + choices.size()
                    + " parts and finishes — a look holds up to " + ItemSetting.ITEM_LOOK_CHOICE_MAX + ".");

        ItemPatternHandle itemPatternHandle = create(ItemPatternHandle.class);

        itemPatternHandle.constructor(new ItemPatternData(
                itemPatternName,
                parseGripMatrix(ArpgUtility.validateObject(itemPatternArpg, ItemSetting.ITEM_PATTERN_KEY_GRIP)),
                choices.toArray(new ItemPatternChoiceStruct[0]),
                partArray.size(),
                showsArms(choices),
                showsPortrait(choices)));

        return itemPatternHandle;
    }

    // Parse \\

    private Matrix4 parseGripMatrix(ArpgObjectStruct gripArpg) {

        float x = ArpgUtility.validateFloat(gripArpg, ItemSetting.ITEM_PATTERN_KEY_X);
        float y = ArpgUtility.validateFloat(gripArpg, ItemSetting.ITEM_PATTERN_KEY_Y);
        float z = ArpgUtility.validateFloat(gripArpg, ItemSetting.ITEM_PATTERN_KEY_Z);
        double turn = Math.toRadians(ArpgUtility.getFloat(gripArpg, ItemSetting.ITEM_PATTERN_KEY_TURN, 0f));
        float sin = (float) Math.sin(turn);
        float cos = (float) Math.cos(turn);

        return new Matrix4(
                cos, -sin, 0, sin * y - cos * x,
                sin, cos, 0, -sin * x - cos * y,
                0, 0, 1, -z,
                0, 0, 0, 1);
    }

    private void parseFinishes(
            ObjectArrayList<ItemPatternChoiceStruct> choices,
            ArpgArrayStruct finishArray,
            String itemPatternName) {
        for (int i = 0; i < finishArray.size(); i++) {

            ArpgObjectStruct finishArpg = finishArray.get(i).getAsObject();

            addChoice(choices, finishArpg,
                    ArpgUtility.validateString(finishArpg, ItemSetting.ITEM_PATTERN_KEY_TEXTURE),
                    ItemSetting.ITEM_PATTERN_KEY_TEXTURE, itemPatternName);
        }
    }

    private boolean showsArms(ObjectArrayList<ItemPatternChoiceStruct> choices) {

        for (int i = 0; i < choices.size(); i++)
            if (choices.get(i).getShownArmsPart() != null)
                return true;

        return false;
    }

    private boolean showsPortrait(ObjectArrayList<ItemPatternChoiceStruct> choices) {

        for (int i = 0; i < choices.size(); i++)
            if (choices.get(i).getShownPortraitPart() != null)
                return true;

        return false;
    }

    private void addChoice(
            ObjectArrayList<ItemPatternChoiceStruct> choices,
            ArpgObjectStruct choiceArpg,
            String paintedTextureName,
            String resourceKey,
            String itemPatternName) {

        String choiceName = ArpgUtility.validateString(choiceArpg, ItemSetting.ITEM_PATTERN_KEY_NAME);
        ArpgArrayStruct optionArray = ArpgUtility.validateArray(choiceArpg, ItemSetting.ITEM_PATTERN_KEY_OPTIONS);
        String owner = itemPatternName + " " + choiceName;

        for (int i = 0; i < choices.size(); i++)
            if (choices.get(i).getChoiceName().equals(choiceName))
                throwException("Item pattern choice " + owner + " is declared twice.");

        if (optionArray.isEmpty() || optionArray.size() > ItemSetting.ITEM_LOOK_OPTION_MAX)
            throwException("Item pattern choice " + owner + " has " + optionArray.size() + " options — it needs 1 to "
                    + ItemSetting.ITEM_LOOK_OPTION_MAX + ".");

        ItemPatternOptionStruct[] options = new ItemPatternOptionStruct[optionArray.size()];

        for (int i = 0; i < options.length; i++)
            options[i] = parseOption(optionArray.get(i).getAsObject(), resourceKey, owner);

        choices.add(new ItemPatternChoiceStruct(
                choiceName,
                paintedTextureName,
                paintedTextureName != null ? textureManager.getTileIDFromTextureName(paintedTextureName)
                        : EngineSetting.INDEX_NOT_FOUND,
                ArpgUtility.getEnum(choiceArpg, ItemSetting.ITEM_PATTERN_KEY_SHOWS, ArmsPart.class, null),
                ArpgUtility.getEnum(
                        choiceArpg, ItemSetting.ITEM_PATTERN_KEY_PORTRAYS, PortraitPart.class, null),
                options));
    }

    private ItemPatternOptionStruct parseOption(ArpgObjectStruct optionArpg, String resourceKey, String owner) {

        float weight = ArpgUtility.getFloat(optionArpg, ItemSetting.ITEM_PATTERN_KEY_WEIGHT,
                ItemSetting.ITEM_PATTERN_WEIGHT_DEFAULT);

        if (weight < 0f)
            throwException("Item pattern choice " + owner + " has an option with a negative \"weight\".");

        String resourceName = ArpgUtility.validateString(optionArpg, resourceKey);

        return new ItemPatternOptionStruct(
                resourceName,
                resourceKey.equals(ItemSetting.ITEM_PATTERN_KEY_TEXTURE)
                        ? textureManager.getTileIDFromTextureName(resourceName)
                        : EngineSetting.INDEX_NOT_FOUND,
                ArpgUtility.getString(
                        optionArpg, ItemSetting.ITEM_PATTERN_KEY_ARMS, ArpgUtility.getString(
                                optionArpg, ItemSetting.ITEM_PATTERN_KEY_FEATURE,
                                ItemSetting.ITEM_PATTERN_SHOWN_NONE)),
                weight,
                parseTier(optionArpg, ItemSetting.ITEM_PATTERN_KEY_TIER, Short.MIN_VALUE),
                parseTier(optionArpg, ItemSetting.ITEM_PATTERN_KEY_LAST_TIER, Short.MAX_VALUE));
    }

    private short parseTier(ArpgObjectStruct optionArpg, String key, short openTierID) {

        String tierName = ArpgUtility.getString(optionArpg, key, ItemSetting.ITEM_PATTERN_TIER_ANY);

        return tierName.isEmpty() ? openTierID : tierManager.getTierIDFromTierName(tierName);
    }
}

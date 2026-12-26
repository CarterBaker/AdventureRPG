package application.bootstrap.questpipeline.needmanager;

import java.io.File;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.questpipeline.QuestSetting;
import application.bootstrap.questpipeline.need.NeedData;
import application.bootstrap.questpipeline.need.NeedHandle;
import application.bootstrap.questpipeline.need.NeedSource;
import application.bootstrap.questpipeline.need.NeedThingStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NeedBuilder extends BuilderPackage {

    /*
     * Parses need ARPG files and builds NeedHandle instances. Each file lists its needs under a "needs" array, each
     * named by its "name": the "source" it comes from, the "chance" of it in every "days" days, which are also how long
     * it waits, the "reach_blocks" whatever it is about may be away, the "regard_min" below which nobody is asked, what
     * whoever it is about is called ("subject_called", their own name when it has one), the "things" it may be about,
     * each "called" something and, unless it is a message, an "item", and what is given for it: "pay" in silver, a
     * "worth_share" of the thing's worth and the "regard" it earns. Bootstrap-only.
     */

    // Internal
    private NeedManager needManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.needManager = get(NeedManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
    }

    // Build \\

    ObjectArrayList<NeedHandle> build(File arpgFile) {

        ArpgArrayStruct needArray = ArpgUtility.validateArray(
                ArpgUtility.loadObject(arpgFile), QuestSetting.NEED_KEY_NEEDS);
        ObjectArrayList<NeedHandle> needs = new ObjectArrayList<>();

        for (int i = 0; i < needArray.size(); i++)
            needs.add(parseNeed(needArray.get(i).getAsObject(), arpgFile));

        return needs;
    }

    // Parse \\

    private NeedHandle parseNeed(ArpgObjectStruct needArpg, File arpgFile) {

        String needName = ArpgUtility.validateString(needArpg, QuestSetting.NEED_KEY_NAME);
        String owner = "Need '" + needName + "' in " + arpgFile.getPath();
        NeedSource source = ArpgUtility.toEnum(
                ArpgUtility.validateString(needArpg, QuestSetting.NEED_KEY_SOURCE), NeedSource.class);
        float chance = ArpgUtility.validateFloat(needArpg, QuestSetting.NEED_KEY_CHANCE);
        float days = ArpgUtility.validateFloat(needArpg, QuestSetting.NEED_KEY_DAYS);
        double reachBlocks = ArpgUtility.getFloat(needArpg, QuestSetting.NEED_KEY_REACH_BLOCKS, 0f);
        NeedThingStruct[] things = parseThings(needArpg, source, owner);

        if (chance <= 0f || chance > 1f || days <= 0f)
            throwException(owner + " has chance " + chance + " in every " + days
                    + " days — the chance lies above 0 and up to 1, and the days are more than none.");

        if ((source.isAboutOutlaw() || source == NeedSource.MESSAGE) && reachBlocks <= 0.0)
            throwException(owner + " is about somebody elsewhere, but names no \"" + QuestSetting.NEED_KEY_REACH_BLOCKS
                    + "\" to look for them in.");

        if (source.drawsThing() != things.length > 0)
            throwException(owner + " comes from \"" + ArpgUtility.toEnumName(source) + "\" and lists " + things.length
                    + " things — only what was stolen, is craved or is to be told is listed.");

        NeedHandle needHandle = create(NeedHandle.class);

        needHandle.constructor(new NeedData(
                needName,
                needManager.registerNeedName(needName),
                RegistryUtility.toNameSeed(needName),
                source,
                chance,
                days,
                reachBlocks,
                ArpgUtility.getFloat(needArpg, QuestSetting.NEED_KEY_REGARD_MIN, QuestSetting.NEED_DEFAULT_REGARD_MIN),
                ArpgUtility.getString(
                        needArpg, QuestSetting.NEED_KEY_SUBJECT_CALLED, QuestSetting.NEED_DEFAULT_SUBJECT_CALLED),
                things,
                ArpgUtility.getInt(needArpg, QuestSetting.NEED_KEY_PAY, 0),
                ArpgUtility.getFloat(needArpg, QuestSetting.NEED_KEY_WORTH_SHARE, 0f),
                ArpgUtility.getFloat(needArpg, QuestSetting.NEED_KEY_REGARD, 0f)));

        return needHandle;
    }

    private NeedThingStruct[] parseThings(ArpgObjectStruct needArpg, NeedSource source, String owner) {

        if (!ArpgUtility.hasArray(needArpg, QuestSetting.NEED_KEY_THINGS))
            return new NeedThingStruct[0];

        ArpgArrayStruct thingArray = needArpg.getAsArray(QuestSetting.NEED_KEY_THINGS);
        NeedThingStruct[] things = new NeedThingStruct[thingArray.size()];

        for (int i = 0; i < things.length; i++) {

            ArpgObjectStruct thingArpg = thingArray.get(i).getAsObject();
            String called = ArpgUtility.validateString(thingArpg, QuestSetting.NEED_KEY_CALLED);
            boolean isItem = ArpgUtility.hasString(thingArpg, QuestSetting.NEED_KEY_ITEM);

            if (isItem != (source != NeedSource.MESSAGE))
                throwException(owner + " lists \"" + called
                        + "\" — a message is only words, and everything else is an item.");

            things[i] = new NeedThingStruct(
                    called,
                    isItem ? resolveItem(thingArpg.get(QuestSetting.NEED_KEY_ITEM).getAsString(), owner) : null);
        }

        return things;
    }

    private ItemDefinitionHandle resolveItem(String itemName, String owner) {

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemName(itemName);

        if (itemDefinitionHandle == null)
            throwException(owner + " is about the item \"" + itemName + "\", which no item file defines.");

        return itemDefinitionHandle;
    }
}

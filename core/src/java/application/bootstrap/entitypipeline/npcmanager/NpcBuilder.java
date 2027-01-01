package application.bootstrap.entitypipeline.npcmanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.npc.NpcBondStruct;
import application.bootstrap.entitypipeline.npc.NpcData;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcTemperamentStruct;
import application.bootstrap.entitypipeline.possessionmanager.PossessionManager;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import application.bootstrap.rankpipeline.rankmanager.RankManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class NpcBuilder extends BuilderPackage {

    /*
     * Parses one NPC ARPG file into an NpcData and wraps it in an NpcHandle, under the short NPC ID NpcManager assigns
     * its name. An NPC names the "entity" template it walks as, the optional "gear" loot tables it is dressed and armed
     * from, each drawn once as it comes into the world, the optional "loot" table it drops when it falls, the
     * "wander_blocks" it strays from its spot, the "profession" it holds, and the "level_min" and "level_max" each
     * resident of it is drawn between. Its temper is optional too: the "sight_blocks" it notices a foe within and the
     * "leash_blocks" it may be led from where its day has it chasing one, the "hostility" its opinion of a being must
     * fall to before it turns on it, the "flee_health" share it runs at, whether it "defends" those it likes, and how
     * it fights — the "reaction_seconds" it answers a blow in, the "guard_chance" it reads the blow's side, its
     * "aggression", and its "combo_chance" and "feint_chance". Its nature is optional as well: the "traits" every
     * resident of it has, the "trait_pool" more are drawn from and the "trait_draws" each resident takes from it, and
     * the "bonds" it holds residents of other NPCs by — each the "npc" it names, the "relation" a resident of that NPC
     * is to one of this, the "blocks" apart their homes may stand and the two still be bound, and the "chance" any two
     * living that near are. Its days are optional: the "schedule" its residents keep and the "workplaces", tags of the
     * constructs they work at, whether it "mends" what storms and age bring down of its town, and so are the
     * "possessions" a household of it keeps and the "shop" a peddler of it carries in a pack. Standing is optional too:
     * "grants" lists the ranks it can raise others to, "rules" is how strongly it rules the land about it, the stronger
     * over the weaker, "vassal" is the NPC that holds its seat where no kingdom has its crown, "wears_arms" whether it
     * serves in the arms of whoever holds its land, and "slain_unseen" is the deed that killing it unseen is. Every
     * template, table, schedule, possession, shop, profession, trait and relation is resolved here, so an NPC naming an
     * unknown one fails at boot; an NPC a bond names is registered by name as it is read, so two NPCs may name each
     * other.
     */

    // Internal
    private NpcManager npcManager;
    private EntityManager entityManager;
    private LootTableManager lootTableManager;
    private ProfessionManager professionManager;
    private TraitManager traitManager;
    private RelationManager relationManager;
    private ScheduleManager scheduleManager;
    private PossessionManager possessionManager;
    private ShopManager shopManager;
    private RankManager rankManager;
    private DeedManager deedManager;

    // Internal \\

    @Override
    protected void get() {

        this.npcManager = get(NpcManager.class);
        this.entityManager = get(EntityManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.traitManager = get(TraitManager.class);
        this.relationManager = get(RelationManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.possessionManager = get(PossessionManager.class);
        this.shopManager = get(ShopManager.class);
        this.rankManager = get(RankManager.class);
        this.deedManager = get(DeedManager.class);
    }

    // Build \\

    NpcHandle build(File file, String npcName) {

        short npcID = npcManager.registerNpcName(npcName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        int entityTemplateID = entityManager.getTemplateIDFromTemplateName(ArpgUtility.validateString(arpg,
                EntitySetting.NPC_KEY_ENTITY));
        short[] gearTableIDs = parseGear(arpg);
        String lootTableName = ArpgUtility.getString(arpg, EntitySetting.NPC_KEY_LOOT,
                LootSetting.LOOT_TABLE_NAME_NONE);
        short lootTableID = lootTableName.isEmpty()
                ? LootSetting.LOOT_TABLE_NONE
                : lootTableManager.getLootTableIDFromLootTableName(lootTableName);
        float wanderBlocks = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_WANDER_BLOCKS,
                EntitySetting.DEFAULT_NPC_WANDER_BLOCKS);
        NpcTemperamentStruct npcTemperamentStruct = parseTemperament(arpg, npcName, file);

        short professionID = professionManager.getProfessionIDFromProfessionName(
                ArpgUtility.getString(arpg, EntitySetting.NPC_KEY_PROFESSION, EntitySetting.NPC_DEFAULT_PROFESSION));
        int levelMin = ArpgUtility.getInt(arpg, EntitySetting.NPC_KEY_LEVEL_MIN, ProgressionSetting.LEVEL_START);
        int levelMax = ArpgUtility.getInt(arpg, EntitySetting.NPC_KEY_LEVEL_MAX, levelMin);
        short[] traitIDs = ProgressionArpgUtility.parseNames(arpg, EntitySetting.NPC_KEY_TRAITS,
                traitManager::getTraitIDFromTraitName);
        short[] traitPoolIDs = ProgressionArpgUtility.parseNames(
                arpg, EntitySetting.NPC_KEY_TRAIT_POOL, traitManager::getTraitIDFromTraitName);
        int traitDraws = ArpgUtility.getInt(arpg, EntitySetting.NPC_KEY_TRAIT_DRAWS,
                EntitySetting.DEFAULT_NPC_TRAIT_DRAWS);

        if (wanderBlocks < 0f)
            throwException("NPC \"" + npcName + "\" must wander 0 blocks or more. File: " + file.getName());

        if (levelMin < ProgressionSetting.LEVEL_START || levelMax < levelMin)
            throwException("NPC \"" + npcName + "\" is drawn from level " + levelMin + " to " + levelMax
                    + " — levels must start at " + ProgressionSetting.LEVEL_START + " or more and never fall. File: "
                    + file.getName());

        if (traitDraws < 0 || traitDraws > traitPoolIDs.length
                || traitIDs.length + traitDraws > DialogueSetting.DIALOGUE_TRAIT_MAX)
            throwException("NPC \"" + npcName + "\" draws " + traitDraws + " traits from a pool of "
                    + traitPoolIDs.length + " beside " + traitIDs.length + " of its own — it may draw no more than "
                    + "its pool holds and hold no more than " + DialogueSetting.DIALOGUE_TRAIT_MAX + " in all. File: "
                    + file.getName());

        String shopName = ArpgUtility.getString(arpg, EntitySetting.NPC_KEY_SHOP, ShopSetting.SHOP_NAME_NONE);
        NpcData npcData = new NpcData(
                npcName, npcID, entityTemplateID, gearTableIDs, lootTableID, wanderBlocks, npcTemperamentStruct,
                professionID, levelMin, levelMax, traitIDs, traitPoolIDs, traitDraws,
                parseBonds(arpg, npcName, file),
                parseSchedule(arpg),
                parseWorkTags(arpg),
                ArpgUtility.getBoolean(arpg, EntitySetting.NPC_KEY_MENDS, false),
                ProgressionArpgUtility.parseNames(
                        arpg, EntitySetting.NPC_KEY_POSSESSIONS, possessionManager::getPossessionIDFromPossessionName),
                shopName.isEmpty() ? ShopSetting.SHOP_NONE : shopManager.getShopIDFromShopName(shopName),
                ProgressionArpgUtility.parseNames(
                        arpg, EntitySetting.NPC_KEY_GRANTS, rankManager::getRankIDFromRankName),
                ArpgUtility.getInt(arpg, EntitySetting.NPC_KEY_RULES, EntitySetting.NPC_RULING_NONE),
                ArpgUtility.hasString(arpg, EntitySetting.NPC_KEY_VASSAL)
                        ? npcManager.registerNpcName(arpg.get(EntitySetting.NPC_KEY_VASSAL).getAsString())
                        : EngineSetting.REGISTRY_RESERVED_ID,
                ArpgUtility.getBoolean(arpg, EntitySetting.NPC_KEY_WEARS_ARMS, false),
                ArpgUtility.hasString(arpg, EntitySetting.NPC_KEY_SLAIN_UNSEEN)
                        ? deedManager.getDeedIDFromDeedName(
                                arpg.get(EntitySetting.NPC_KEY_SLAIN_UNSEEN).getAsString())
                        : EngineSetting.REGISTRY_RESERVED_ID);

        NpcHandle npcHandle = create(NpcHandle.class);

        npcHandle.constructor(npcData);

        return npcHandle;
    }

    // Parse \\

    private NpcTemperamentStruct parseTemperament(ArpgObjectStruct arpg, String npcName, File file) {

        float sightBlocks = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_SIGHT_BLOCKS,
                EntitySetting.DEFAULT_NPC_SIGHT_BLOCKS);
        float leashBlocks = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_LEASH_BLOCKS,
                EntitySetting.DEFAULT_NPC_LEASH_BLOCKS);
        float hostility = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_HOSTILITY,
                EntitySetting.DEFAULT_NPC_HOSTILITY);
        float fleeHealth = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_FLEE_HEALTH,
                EntitySetting.DEFAULT_NPC_FLEE_HEALTH);
        boolean defends = ArpgUtility.getBoolean(arpg, EntitySetting.NPC_KEY_DEFENDS,
                EntitySetting.DEFAULT_NPC_DEFENDS);
        boolean lawless = ArpgUtility.getBoolean(arpg, EntitySetting.NPC_KEY_LAWLESS, false);
        float reactionSeconds = ArpgUtility.getFloat(
                arpg, EntitySetting.NPC_KEY_REACTION_SECONDS, EntitySetting.DEFAULT_NPC_REACTION_SECONDS);
        float guardChance = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_GUARD_CHANCE,
                EntitySetting.DEFAULT_NPC_GUARD_CHANCE);
        float aggression = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_AGGRESSION,
                EntitySetting.DEFAULT_NPC_AGGRESSION);
        float comboChance = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_COMBO_CHANCE,
                EntitySetting.DEFAULT_NPC_COMBO_CHANCE);
        float feintChance = ArpgUtility.getFloat(arpg, EntitySetting.NPC_KEY_FEINT_CHANCE,
                EntitySetting.DEFAULT_NPC_FEINT_CHANCE);

        if (sightBlocks < 0f || leashBlocks < 0f)
            throwException("NPC \"" + npcName + "\" must see and chase 0 blocks or more. File: " + file.getName());

        if (Math.abs(hostility) > ProgressionSetting.AFFINITY_MAX)
            throwException("NPC \"" + npcName + "\" has a \"hostility\" of " + hostility + " — opinions run from -"
                    + ProgressionSetting.AFFINITY_MAX + " to " + ProgressionSetting.AFFINITY_MAX + ". File: "
                    + file.getName());

        if (!isShare(fleeHealth) || !isShare(guardChance) || !isShare(comboChance) || !isShare(feintChance))
            throwException("NPC \"" + npcName + "\" must give \"flee_health\", \"guard_chance\", \"combo_chance\" "
                    + "and \"feint_chance\" between 0 and 1. File: " + file.getName());

        if (reactionSeconds < 0f || aggression <= 0f)
            throwException("NPC \"" + npcName + "\" must react in 0 seconds or more and have a positive "
                    + "\"aggression\". File: " + file.getName());

        return new NpcTemperamentStruct(
                sightBlocks, leashBlocks, hostility, fleeHealth, defends, lawless,
                reactionSeconds, guardChance, aggression, comboChance, feintChance);
    }

    private NpcBondStruct[] parseBonds(ArpgObjectStruct arpg, String npcName, File file) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.NPC_KEY_BONDS))
            return new NpcBondStruct[0];

        ArpgArrayStruct bondsArpg = arpg.getAsArray(EntitySetting.NPC_KEY_BONDS);
        NpcBondStruct[] bonds = new NpcBondStruct[bondsArpg.size()];

        for (int i = 0; i < bonds.length; i++) {

            ArpgObjectStruct bondArpg = bondsArpg.get(i).getAsObject();
            float blocks = ArpgUtility.getFloat(bondArpg, EntitySetting.NPC_KEY_BLOCKS,
                    EntitySetting.DEFAULT_NPC_BOND_BLOCKS);
            float chance = ArpgUtility.getFloat(bondArpg, EntitySetting.NPC_KEY_CHANCE,
                    EntitySetting.DEFAULT_NPC_BOND_CHANCE);

            if (blocks <= 0f)
                throwException("NPC \"" + npcName + "\" must bind within more than 0 blocks. File: "
                        + file.getName());

            if (chance < 0f || chance > 1f)
                throwException("NPC \"" + npcName + "\" binds at a \"chance\" of " + chance
                        + ", which must lie from 0 to 1. File: " + file.getName());

            bonds[i] = new NpcBondStruct(
                    npcManager.registerNpcName(ArpgUtility.validateString(bondArpg, EntitySetting.NPC_KEY_NPC)),
                    relationManager.getRelationIDFromRelationName(ArpgUtility.validateString(bondArpg,
                    EntitySetting.NPC_KEY_RELATION)),
                    blocks,
                    chance);
        }

        return bonds;
    }

    private short parseSchedule(ArpgObjectStruct arpg) {

        String scheduleName = ArpgUtility.getString(arpg, EntitySetting.NPC_KEY_SCHEDULE,
                EntitySetting.NPC_SCHEDULE_NONE);

        return scheduleName.equals(EntitySetting.NPC_SCHEDULE_NONE)
                ? EngineSetting.REGISTRY_RESERVED_ID
                : scheduleManager.getScheduleIDFromScheduleName(scheduleName);
    }

    private String[] parseWorkTags(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.NPC_KEY_WORKPLACES))
            return new String[0];

        ArpgArrayStruct workArpg = arpg.getAsArray(EntitySetting.NPC_KEY_WORKPLACES);
        String[] workTags = new String[workArpg.size()];

        for (int i = 0; i < workTags.length; i++)
            workTags[i] = workArpg.get(i).getAsString();

        return workTags;
    }

    private boolean isShare(float value) {
        return value >= 0f && value <= 1f;
    }

    private short[] parseGear(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.NPC_KEY_GEAR))
            return new short[0];

        return lootTableManager.getLootTableIDsFromLootTableNames(arpg.getAsArray(EntitySetting.NPC_KEY_GEAR));
    }
}

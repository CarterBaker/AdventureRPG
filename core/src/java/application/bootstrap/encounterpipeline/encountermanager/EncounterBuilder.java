package application.bootstrap.encounterpipeline.encountermanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.dialoguepipeline.replymanager.ReplyManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.dialoguepipeline.util.DialogueArpgUtility;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.effectmanager.EffectManager;
import application.bootstrap.encounterpipeline.encounter.EncounterAge;
import application.bootstrap.encounterpipeline.encounter.EncounterAnswerStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterBegin;
import application.bootstrap.encounterpipeline.encounter.EncounterData;
import application.bootstrap.encounterpipeline.encounter.EncounterEffectStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterFactStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.encounter.EncounterWhoStruct;
import application.bootstrap.encounterpipeline.factmanager.FactManager;
import application.bootstrap.progressionpipeline.util.ProgressionArpgUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;

class EncounterBuilder extends BuilderPackage {

    /*
     * Parses encounter ARPG files and builds EncounterHandle instances, one to a file. "begins" says how it comes up
     * and "who" whom it comes of; "chance" is how likely a being is minded to in any stretch of "days", times what each
     * of its traits under "leans" makes of it; "rest_days" pass before it comes up again between the same two, and it
     * is remembered for "remembered_days"; the one of most "rank" comes first, and an "urgent" one waits for no other.
     * "facts" lists what must be so. "reach_blocks", "approach" and "patience_seconds" are how the being goes about a
     * meeting. "opening" is what it says and brings about, "answers" each thing it may be answered, and "ignored" what
     * comes of answering nothing. The opening and every answer are read as replies and kept with all others.
     * Bootstrap-only.
     */

    // Internal
    private EncounterManager encounterManager;
    private FactManager factManager;
    private EffectManager effectManager;
    private ReplyManager replyManager;
    private IntentManager intentManager;
    private TraitManager traitManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.factManager = get(FactManager.class);
        this.effectManager = get(EffectManager.class);
        this.replyManager = get(ReplyManager.class);
        this.intentManager = get(IntentManager.class);
        this.traitManager = get(TraitManager.class);
    }

    // Build \\

    EncounterHandle build(File arpgFile, String encounterName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(arpgFile);
        String owner = "Encounter '" + encounterName + "' in " + arpgFile.getPath();
        EncounterBegin encounterBegin = ArpgUtility.toEnum(
                ArpgUtility.validateString(arpg, EncounterSetting.ENCOUNTER_KEY_BEGINS), EncounterBegin.class);
        float chance = ArpgUtility.getFloat(arpg, EncounterSetting.ENCOUNTER_KEY_CHANCE, 1f);
        float days = ArpgUtility.getFloat(arpg, EncounterSetting.ENCOUNTER_KEY_DAYS, 1f);
        float restDays = ArpgUtility.getFloat(arpg, EncounterSetting.ENCOUNTER_KEY_REST_DAYS, 0f);

        if (chance < 0f || chance > 1f || days <= 0f || restDays < 0f)
            throwException(owner + " comes up with a chance of " + chance + " every " + days + " days and rests for "
                    + restDays
                    + " — a chance runs from 0 to 1, a stretch is longer than no time, and a rest is no less.");

        boolean opening = ArpgUtility.hasObject(arpg, EncounterSetting.ENCOUNTER_KEY_OPENING);

        if (encounterBegin == EncounterBegin.MEETING && !opening)
            throwException(owner
                    + " has a being come to a player with nothing to say — a meeting needs an \"opening\".");

        EncounterHandle encounterHandle = create(EncounterHandle.class);

        encounterHandle.constructor(new EncounterData(
                encounterName,
                encounterManager.registerEncounterName(encounterName),
                RegistryUtility.toNameSeed(encounterName) * EngineSetting.FNV64_PRIME,
                encounterBegin,
                parseWho(arpg),
                chance,
                days,
                restDays,
                Math.max(restDays, ArpgUtility.getFloat(
                        arpg, EncounterSetting.ENCOUNTER_KEY_REMEMBERED_DAYS, restDays)),
                ArpgUtility.getFloat(arpg, EncounterSetting.ENCOUNTER_KEY_RANK, 0f),
                ArpgUtility.getBoolean(arpg, EncounterSetting.ENCOUNTER_KEY_URGENT, false),
                ProgressionArpgUtility.parseValueMap(
                        arpg, EncounterSetting.ENCOUNTER_KEY_LEANS, traitManager::getTraitIDFromTraitName, owner),
                parseFacts(arpg, owner),
                ArpgUtility.getFloat(
                        arpg, EncounterSetting.ENCOUNTER_KEY_REACH_BLOCKS, EncounterSetting.ENCOUNTER_REACH_BLOCKS),
                ArpgUtility.getBoolean(arpg, EncounterSetting.ENCOUNTER_KEY_APPROACH, true),
                ArpgUtility.getFloat(
                        arpg, EncounterSetting.ENCOUNTER_KEY_PATIENCE_SECONDS,
                        EncounterSetting.ENCOUNTER_PATIENCE_SECONDS),
                opening ? buildReply(arpg.getAsObject(EncounterSetting.ENCOUNTER_KEY_OPENING), encounterName,
                        EncounterSetting.ENCOUNTER_KEY_OPENING, DialogueAction.NONE, owner)
                        : EngineSetting.REGISTRY_RESERVED_ID,
                opening ? parseEffects(arpg.getAsObject(EncounterSetting.ENCOUNTER_KEY_OPENING), owner)
                        : new EncounterEffectStruct[0],
                parseAnswers(arpg, encounterName, owner),
                ArpgUtility.hasObject(arpg, EncounterSetting.ENCOUNTER_KEY_IGNORED)
                        ? parseEffects(arpg.getAsObject(EncounterSetting.ENCOUNTER_KEY_IGNORED), owner)
                        : new EncounterEffectStruct[0]));

        return encounterHandle;
    }

    // Parse \\

    private EncounterWhoStruct parseWho(ArpgObjectStruct arpg) {

        ArpgObjectStruct whoArpg = ArpgUtility.hasObject(arpg, EncounterSetting.ENCOUNTER_KEY_WHO)
                ? arpg.getAsObject(EncounterSetting.ENCOUNTER_KEY_WHO) : new ArpgObjectStruct();

        return new EncounterWhoStruct(
                DialogueArpgUtility.parseStrings(whoArpg, EncounterSetting.ENCOUNTER_KEY_NPCS),
                DialogueArpgUtility.parseStrings(whoArpg, EncounterSetting.ENCOUNTER_KEY_NOT_NPCS),
                DialogueArpgUtility.parseStrings(whoArpg, EncounterSetting.ENCOUNTER_KEY_PROFESSIONS),
                ArpgUtility.getEnum(whoArpg, EncounterSetting.ENCOUNTER_KEY_AGE, EncounterAge.class,
                        EncounterAge.GROWN));
    }

    private EncounterFactStruct[] parseFacts(ArpgObjectStruct ownerArpg, String owner) {

        if (!ArpgUtility.hasArray(ownerArpg, EncounterSetting.ENCOUNTER_KEY_FACTS))
            return new EncounterFactStruct[0];

        ArpgArrayStruct factsArpg = ownerArpg.getAsArray(EncounterSetting.ENCOUNTER_KEY_FACTS);
        EncounterFactStruct[] facts = new EncounterFactStruct[factsArpg.size()];

        for (int i = 0; i < facts.length; i++)
            facts[i] = parseFact(factsArpg.get(i).getAsObject(), owner);

        return facts;
    }

    private EncounterFactStruct parseFact(ArpgObjectStruct factArpg, String owner) {

        String factName = ArpgUtility.validateString(factArpg, EncounterSetting.ENCOUNTER_KEY_FACT);
        int factID = factManager.getFactIDFromFactName(factName);
        String referenceName = ArpgUtility.getString(
                factArpg, EncounterSetting.ENCOUNTER_KEY_OF, EncounterSetting.ENCOUNTER_NONE);

        if (referenceName.isEmpty() == factManager.isOfSomething(factID))
            throwException(owner + " asks about the fact '" + factName + "' of \"" + referenceName + "\" — "
                    + (referenceName.isEmpty() ? "it needs to be told what it is of." : "it is of nothing."));

        boolean settled = ArpgUtility.hasBoolean(factArpg, EncounterSetting.ENCOUNTER_KEY_IS);
        boolean is = settled && ArpgUtility.validateBoolean(factArpg, EncounterSetting.ENCOUNTER_KEY_IS);

        return new EncounterFactStruct(
                factID,
                referenceName,
                settled ? (is ? EncounterSetting.ENCOUNTER_FACT_SO_MIN : Float.NEGATIVE_INFINITY)
                        : ArpgUtility.getFloat(
                                factArpg, EncounterSetting.ENCOUNTER_KEY_MIN, Float.NEGATIVE_INFINITY),
                settled ? (is ? Float.POSITIVE_INFINITY : EncounterSetting.ENCOUNTER_FACT_NOT_SO_MAX)
                        : ArpgUtility.getFloat(
                                factArpg, EncounterSetting.ENCOUNTER_KEY_MAX, Float.POSITIVE_INFINITY));
    }

    private EncounterEffectStruct[] parseEffects(ArpgObjectStruct ownerArpg, String owner) {

        if (!ArpgUtility.hasArray(ownerArpg, EncounterSetting.ENCOUNTER_KEY_EFFECTS))
            return new EncounterEffectStruct[0];

        ArpgArrayStruct effectsArpg = ownerArpg.getAsArray(EncounterSetting.ENCOUNTER_KEY_EFFECTS);
        EncounterEffectStruct[] effects = new EncounterEffectStruct[effectsArpg.size()];

        for (int i = 0; i < effects.length; i++) {

            ArpgObjectStruct effectArpg = effectsArpg.get(i).getAsObject();
            String effectName = ArpgUtility.validateString(effectArpg, EncounterSetting.ENCOUNTER_KEY_EFFECT);
            int effectID = effectManager.getEffectIDFromEffectName(effectName);
            String referenceName = ArpgUtility.getString(
                    effectArpg, EncounterSetting.ENCOUNTER_KEY_OF, EncounterSetting.ENCOUNTER_NONE);

            if (referenceName.isEmpty() == effectManager.isOfSomething(effectID))
                throwException(owner + " brings about the effect '" + effectName + "' of \"" + referenceName + "\" — "
                        + (referenceName.isEmpty() ? "it needs to be told what it is of." : "it is of nothing."));

            effects[i] = new EncounterEffectStruct(
                    effectID, referenceName,
                    ArpgUtility.getFloat(effectArpg, EncounterSetting.ENCOUNTER_KEY_AMOUNT, 1f));
        }

        return effects;
    }

    private EncounterAnswerStruct[] parseAnswers(ArpgObjectStruct arpg, String encounterName, String owner) {

        if (!ArpgUtility.hasArray(arpg, EncounterSetting.ENCOUNTER_KEY_ANSWERS))
            return new EncounterAnswerStruct[0];

        ArpgArrayStruct answersArpg = arpg.getAsArray(EncounterSetting.ENCOUNTER_KEY_ANSWERS);
        EncounterAnswerStruct[] answers = new EncounterAnswerStruct[answersArpg.size()];

        for (int i = 0; i < answers.length; i++)
            answers[i] = parseAnswer(answersArpg.get(i).getAsObject(), encounterName, owner);

        return answers;
    }

    private EncounterAnswerStruct parseAnswer(ArpgObjectStruct answerArpg, String encounterName, String owner) {

        String answerName = ArpgUtility.validateString(answerArpg, EncounterSetting.ENCOUNTER_KEY_NAME);
        String[] lines = DialogueArpgUtility.parseStrings(answerArpg, EncounterSetting.ENCOUNTER_KEY_SAYS);
        short[] intentIDs = ProgressionArpgUtility.parseNames(
                answerArpg, EncounterSetting.ENCOUNTER_KEY_INTENTS, intentManager::getIntentIDFromIntentName);

        if (lines.length == 0 && intentIDs.length == 0)
            throwException(owner + " has an answer '" + answerName + "' nobody can give — it needs a line under "
                    + "\"says\" or an intent under \"intents\".");

        return new EncounterAnswerStruct(
                answerName,
                new DialogueStandingStruct(
                        lines, intentIDs,
                        buildReply(answerArpg, encounterName, answerName, DialogueAction.ENCOUNTER, owner)),
                parseFacts(answerArpg, owner),
                parseEffects(answerArpg, owner),
                ArpgUtility.getBoolean(answerArpg, EncounterSetting.ENCOUNTER_KEY_ENDS, false),
                ArpgUtility.getBoolean(answerArpg, EncounterSetting.ENCOUNTER_KEY_STAYS, false),
                ArpgUtility.getString(
                        answerArpg, EncounterSetting.ENCOUNTER_KEY_NEXT, EncounterSetting.ENCOUNTER_NONE));
    }

    private short buildReply(
            ArpgObjectStruct replyArpg,
            String encounterName,
            String partName,
            DialogueAction dialogueAction,
            String owner) {
        return replyManager.buildReply(
                replyArpg, encounterName + EncounterSetting.ENCOUNTER_REPLY_SEPARATOR + partName, dialogueAction,
                owner);
    }
}

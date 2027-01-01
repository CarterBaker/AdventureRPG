package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.dialoguepipeline.traitmanager.TraitManager;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.util.arpg.ArpgUtility;

class PersonFactBranch extends FactBranch {

    /*
     * Facts of the being an encounter comes of: how it thinks of the player, its nature, its mood, its bonds, its
     * place in its household, how many days ago its mate or its parent was killed, never being less than none, and how
     * it is faring.
     */

    // Internal
    private ProgressionManager progressionManager;
    private NpcManager npcManager;
    private TraitManager traitManager;
    private MoodManager moodManager;
    private RelationManager relationManager;
    private ClockManager clockManager;
    private SaveManager saveManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.npcManager = get(NpcManager.class);
        this.traitManager = get(TraitManager.class);
        this.moodManager = get(MoodManager.class);
        this.relationManager = get(RelationManager.class);
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_REGARD, this::readRegard);
        declare(EncounterSetting.FACT_OPINION, this::readOpinion);
        declare(EncounterSetting.FACT_TRAIT, this::readTrait, traitManager::getTraitIDFromTraitName);
        declare(EncounterSetting.FACT_MOOD, this::readMood, moodManager::getMoodIDFromMoodName);
        declare(EncounterSetting.FACT_RELATION, this::readRelation, relationManager::getRelationIDFromRelationName);
        declare(EncounterSetting.FACT_LEVEL, this::readLevel);
        declare(EncounterSetting.FACT_AGE_YEARS, this::readAgeYears);
        declare(EncounterSetting.FACT_BEING_HEALTH, this::readBeingHealth);
        declare(EncounterSetting.FACT_BEING_MORALITY, this::readBeingMorality);
        declare(EncounterSetting.FACT_HAS_MATE, this::readHasMate);
        declare(EncounterSetting.FACT_MOURNED_DAYS, this::readMournedDays);
        declare(EncounterSetting.FACT_ROLE, this::readRole, roleName -> ArpgUtility.toEnum(roleName,
                NpcHouseholdRole.class).ordinal());
        declare(EncounterSetting.FACT_HAS_HOME, this::readHasHome);
        declare(EncounterSetting.FACT_ROAMING, this::readRoaming);
        declare(EncounterSetting.FACT_SAME_GENDER, this::readSameGender);
    }

    // Read \\

    private float readRegard(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getBeing().getConductHandle().getAffinity(encounterTurnStruct.getPlayerIdentity());
    }

    private float readOpinion(EncounterTurnStruct encounterTurnStruct, int reference) {
        return progressionManager.getOpinion(encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayer());
    }

    private float readTrait(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getBeing().getDispositionHandle().hasTrait((short) reference));
    }

    private float readMood(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getBeing().getDispositionHandle().getMoodLevel((short) reference);
    }

    private float readRelation(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getBeing().getDispositionHandle()
                .getRelationID(encounterTurnStruct.getPlayerIdentity()) == reference);
    }

    private float readLevel(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getBeing().getLevel();
    }

    private float readAgeYears(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getBeing().getLifeHandle().resolveAgeYears(
                clockManager.getCalendarDay(), clockManager.getDaysPerYear());
    }

    private float readBeingHealth(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getBeing().getStatisticsHandle().getHealth();
    }

    private float readBeingMorality(EncounterTurnStruct encounterTurnStruct, int reference) {
        return progressionManager.getMoralityShade(encounterTurnStruct.getBeing());
    }

    private float readHasMate(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(npcManager.getResidents().getMateIdentity(encounterTurnStruct.getResident())
                != ProgressionSetting.IDENTITY_NONE);
    }

    private float readMournedDays(EncounterTurnStruct encounterTurnStruct, int reference) {

        int resident = encounterTurnStruct.getResident();
        WorldHandle worldHandle = encounterTurnStruct.getBeing().getWorldHandle();
        double fallenDay = Math.min(
                saveManager.getFallenDay(worldHandle, npcManager.getResidents().getMateIdentity(resident)),
                saveManager.getFallenDay(worldHandle, npcManager.getResidents().getParentIdentity(resident)));

        return fallenDay == SaveSetting.WORLD_MEMORY_NEVER_FALLEN
                ? (float) EncounterSetting.ENCOUNTER_NEVER_DAYS
                : (float) (clockManager.getCalendarDay() - fallenDay);
    }

    private float readRole(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(npcManager.getResidents().getRole(encounterTurnStruct.getResident()).ordinal() == reference);
    }

    private float readHasHome(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(npcManager.getResidents().getHomeIdentity(encounterTurnStruct.getResident())
                != ProgressionSetting.IDENTITY_NONE);
    }

    private float readRoaming(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(npcManager.getResidents().isRoaming(encounterTurnStruct.getResident()));
    }

    private float readSameGender(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getBeing().getGenderID() == encounterTurnStruct.getPlayer().getGenderID());
    }
}

package application.bootstrap.entitypipeline.entitymanager;

import java.io.File;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.weaponmanager.WeaponManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityHandle;
import application.bootstrap.entitypipeline.race.RaceHandle;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;

class EntityBuilder extends BuilderPackage {

    /*
     * Parses entity template ARPG into EntityData wrapped in an EntityHandle,
     * defaulting size, weight and eye level. "race" is required and names the
     * race the entity is made of, which holds the genders it may be made as
     * and the character model each requires. "weapon" names what its own body
     * fights with, bare hands unless it names another, and must be made for
     * the race's rig. Bootstrap only, apart from the unregistered preview
     * builds an editor makes of a template it is changing.
     */

    // Internal
    private RaceManager raceManager;
    private WeaponManager weaponManager;
    private LootTableManager lootTableManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.raceManager = get(RaceManager.class);
        this.weaponManager = get(WeaponManager.class);
        this.lootTableManager = get(LootTableManager.class);
    }

    // Build \\

    EntityHandle build(File file) {
        return build(ArpgUtility.loadObject(file), file.getName());
    }

    EntityHandle build(ArpgObjectStruct arpg, String sourceName) {

        RaceHandle raceHandle = raceManager.getRaceHandleFromRaceName(ArpgUtility.validateString(arpg,
                EntitySetting.ENTITY_KEY_RACE));
        EntityData entityData = new EntityData(
                parseSizeMin(arpg),
                parseSizeMax(arpg),
                parseWeightMin(arpg),
                parseWeightMax(arpg),
                parseEyeLevel(arpg),
                parseBehaviorName(arpg, sourceName),
                parseWeapon(arpg, raceHandle, sourceName),
                raceHandle,
                parseOutfit(arpg));

        EntityHandle entityHandle = create(EntityHandle.class);

        entityHandle.constructor(entityData);

        return entityHandle;
    }

    // Outfit Parsing \\

    private short[] parseOutfit(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, EntitySetting.ENTITY_KEY_OUTFIT))
            return new short[0];

        return lootTableManager.getLootTableIDsFromLootTableNames(arpg.getAsArray(EntitySetting.ENTITY_KEY_OUTFIT));
    }

    // Combat Parsing \\

    private short parseWeapon(ArpgObjectStruct arpg, RaceHandle raceHandle, String sourceName) {

        String weaponName = ArpgUtility.getString(arpg, EntitySetting.ENTITY_KEY_WEAPON,
                CombatSetting.DEFAULT_ENTITY_WEAPON);
        short weaponID = weaponManager.getWeaponIDFromWeaponName(weaponName);

        if (!weaponManager.getWeaponHandleFromWeaponID(weaponID).hasRig(raceHandle.getRaceData().getRigHandle()))
            throwException("Entity weapon \"" + weaponName
                    + "\" has no animation for the rig of race \"" + raceHandle.getRaceName() + "\". Source: "
                    + sourceName);

        return weaponID;
    }

    // Parse \\

    private Vector3 parseSizeMin(ArpgObjectStruct arpg) {

        if (!arpg.has(EntitySetting.ENTITY_KEY_SIZE_MIN))
            return new Vector3(
                    EntitySetting.DEFAULT_ENTITY_SIZE,
                    EntitySetting.DEFAULT_ENTITY_SIZE,
                    EntitySetting.DEFAULT_ENTITY_SIZE);

        ArpgObjectStruct o = arpg.getAsObject(EntitySetting.ENTITY_KEY_SIZE_MIN);

        return new Vector3(
                o.has(EntitySetting.ENTITY_KEY_X) ? o.get(EntitySetting.ENTITY_KEY_X).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE,
                o.has(EntitySetting.ENTITY_KEY_Y) ? o.get(EntitySetting.ENTITY_KEY_Y).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE,
                o.has(EntitySetting.ENTITY_KEY_Z) ? o.get(EntitySetting.ENTITY_KEY_Z).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE);
    }

    private Vector3 parseSizeMax(ArpgObjectStruct arpg) {

        if (!arpg.has(EntitySetting.ENTITY_KEY_SIZE_MAX))
            return new Vector3(
                    EntitySetting.DEFAULT_ENTITY_SIZE,
                    EntitySetting.DEFAULT_ENTITY_SIZE,
                    EntitySetting.DEFAULT_ENTITY_SIZE);

        ArpgObjectStruct o = arpg.getAsObject(EntitySetting.ENTITY_KEY_SIZE_MAX);

        return new Vector3(
                o.has(EntitySetting.ENTITY_KEY_X) ? o.get(EntitySetting.ENTITY_KEY_X).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE,
                o.has(EntitySetting.ENTITY_KEY_Y) ? o.get(EntitySetting.ENTITY_KEY_Y).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE,
                o.has(EntitySetting.ENTITY_KEY_Z) ? o.get(EntitySetting.ENTITY_KEY_Z).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_SIZE);
    }

    private float parseWeightMin(ArpgObjectStruct arpg) {
        return arpg.has(EntitySetting.ENTITY_KEY_WEIGHT_MIN)
                ? arpg.get(EntitySetting.ENTITY_KEY_WEIGHT_MIN).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_WEIGHT;
    }

    private float parseWeightMax(ArpgObjectStruct arpg) {
        return arpg.has(EntitySetting.ENTITY_KEY_WEIGHT_MAX)
                ? arpg.get(EntitySetting.ENTITY_KEY_WEIGHT_MAX).getAsFloat()
                : EntitySetting.DEFAULT_ENTITY_WEIGHT;
    }

    private float parseEyeLevel(ArpgObjectStruct arpg) {
        return arpg.has(EntitySetting.ENTITY_KEY_EYE_LEVEL)
                ? arpg.get(EntitySetting.ENTITY_KEY_EYE_LEVEL).getAsFloat()
                : EntitySetting.DEFAULT_EYE_LEVEL;
    }

    private String parseBehaviorName(ArpgObjectStruct arpg, String sourceName) {

        if (!arpg.has(EntitySetting.ENTITY_KEY_BEHAVIOR))
            throwException("Entity ARPG missing 'behavior' field: " + sourceName);

        return arpg.get(EntitySetting.ENTITY_KEY_BEHAVIOR).getAsString();
    }
}
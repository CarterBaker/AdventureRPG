package application.bootstrap.progressionpipeline.damagetypemanager;

import java.io.File;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.damagetype.DamageTypeData;
import application.bootstrap.progressionpipeline.damagetype.DamageTypeHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class DamageTypeBuilder extends BuilderPackage {

    /*
     * Parses damage type ARPG files and builds DamageTypeHandle instances. Each
     * file lists its types under a "damage_types" array, each named by its
     * "name" field: whether "armor" meets it, whether a "guard" can catch it,
     * whether it "bleeds", and how well it "severs", the part of a blow that
     * goes into taking a dead body apart (none unless it says so).
     * Bootstrap-only.
     */

    // Internal
    private DamageTypeManager damageTypeManager;

    // Internal \\

    @Override
    protected void get() {
        this.damageTypeManager = get(DamageTypeManager.class);
    }

    // Build \\

    ObjectArrayList<DamageTypeHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct damageTypeArray = ArpgUtility.validateArray(rootArpg,
                ProgressionSetting.DAMAGE_TYPE_KEY_DAMAGE_TYPES);
        ObjectArrayList<DamageTypeHandle> damageTypes = new ObjectArrayList<>();

        for (int i = 0; i < damageTypeArray.size(); i++)
            damageTypes.add(parseDamageType(damageTypeArray.get(i).getAsObject()));

        return damageTypes;
    }

    // Parse \\

    private DamageTypeHandle parseDamageType(ArpgObjectStruct damageTypeArpg) {

        String damageTypeName = ArpgUtility.validateString(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_NAME);
        short damageTypeID = damageTypeManager.registerDamageTypeName(damageTypeName);

        DamageTypeData damageTypeData = new DamageTypeData(
                damageTypeName,
                damageTypeID,
                ArpgUtility.getString(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_DISPLAY_NAME, damageTypeName),
                ArpgUtility.getBoolean(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_ARMOR, true),
                ArpgUtility.getBoolean(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_GUARD, true),
                ArpgUtility.getBoolean(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_BLEEDS, false),
                ArpgUtility.getFloat(damageTypeArpg, ProgressionSetting.DAMAGE_TYPE_KEY_SEVERS,
                        ProgressionSetting.DAMAGE_TYPE_SEVERS_NONE));

        DamageTypeHandle damageTypeHandle = create(DamageTypeHandle.class);

        damageTypeHandle.constructor(damageTypeData);

        return damageTypeHandle;
    }
}

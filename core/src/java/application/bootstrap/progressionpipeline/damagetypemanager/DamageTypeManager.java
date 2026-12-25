package application.bootstrap.progressionpipeline.damagetypemanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.progressionpipeline.damagetype.DamageTypeHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DamageTypeManager extends ManagerPackage {

    /*
     * Owns the damage type palette: whether armor meets a blow of each kind,
     * whether a guard can catch it, and whether it bleeds. IDs are assigned in
     * registration order, and a name declared twice is rejected. Every damage
     * type is resolved in awake(), before any weapon names one.
     */

    // Palette
    private Object2IntOpenHashMap<String> damageTypeName2DamageTypeID;
    private ObjectArrayList<DamageTypeHandle> damageTypeID2DamageTypeHandle;

    // Engine Damage Types
    private short bluntDamageTypeID;
    private short fallDamageTypeID;
    private short drowningDamageTypeID;
    private short asphyxiationDamageTypeID;
    private short coldDamageTypeID;
    private short heatDamageTypeID;
    private short pressureDamageTypeID;
    private short poisonDamageTypeID;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.damageTypeName2DamageTypeID = RegistryUtility.createNameIndex();
        this.damageTypeID2DamageTypeHandle = RegistryUtility.createPalette();
        create(DamageTypeLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Engine Damage Types
        this.bluntDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_BLUNT);
        this.fallDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_FALL);
        this.drowningDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_DROWNING);
        this.asphyxiationDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_ASPHYXIATION);
        this.coldDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_COLD);
        this.heatDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_HEAT);
        this.pressureDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_PRESSURE);
        this.poisonDamageTypeID = getDamageTypeIDFromDamageTypeName(CombatSetting.DAMAGE_TYPE_POISON);
    }

    // Management \\

    short registerDamageTypeName(String damageTypeName) {
        return (short) RegistryUtility.registerID(
                damageTypeName2DamageTypeID, damageTypeID2DamageTypeHandle, damageTypeName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addDamageTypeHandle(DamageTypeHandle damageTypeHandle) {

        short damageTypeID = damageTypeHandle.getDamageTypeID();

        if (damageTypeID2DamageTypeHandle.get(damageTypeID) != null)
            throwException("Duplicate damage type name: '" + damageTypeHandle.getDamageTypeName()
                    + "' is declared more than once — every damage type name must be unique");

        damageTypeID2DamageTypeHandle.set(damageTypeID, damageTypeHandle);
    }

    // Engine Damage Types \\

    public short getBluntDamageTypeID() {
        return bluntDamageTypeID;
    }

    public short getFallDamageTypeID() {
        return fallDamageTypeID;
    }

    public short getDrowningDamageTypeID() {
        return drowningDamageTypeID;
    }

    public short getAsphyxiationDamageTypeID() {
        return asphyxiationDamageTypeID;
    }

    public short getColdDamageTypeID() {
        return coldDamageTypeID;
    }

    public short getHeatDamageTypeID() {
        return heatDamageTypeID;
    }

    public short getPressureDamageTypeID() {
        return pressureDamageTypeID;
    }

    public short getPoisonDamageTypeID() {
        return poisonDamageTypeID;
    }

    // Accessible \\

    public boolean hasDamageType(String damageTypeName) {
        return RegistryUtility.getHandle(
                damageTypeName2DamageTypeID, damageTypeID2DamageTypeHandle, damageTypeName) != null;
    }

    public short getDamageTypeIDFromDamageTypeName(String damageTypeName) {

        if (!hasDamageType(damageTypeName) && internalLoader != null)
            ((DamageTypeLoader) internalLoader).request(damageTypeName);

        if (!hasDamageType(damageTypeName))
            throwException("Damage type not found after load: \"" + damageTypeName + "\"");

        return (short) damageTypeName2DamageTypeID.getInt(damageTypeName);
    }

    public DamageTypeHandle getDamageTypeHandleFromDamageTypeID(short damageTypeID) {

        DamageTypeHandle damageTypeHandle = RegistryUtility.getHandle(damageTypeID2DamageTypeHandle, damageTypeID);

        if (damageTypeHandle == null)
            throwException("Damage type ID not found: " + damageTypeID);

        return damageTypeHandle;
    }
}

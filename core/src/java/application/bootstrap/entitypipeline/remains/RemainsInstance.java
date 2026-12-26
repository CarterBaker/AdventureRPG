package application.bootstrap.entitypipeline.remains;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;

public class RemainsInstance extends InstancePackage {

    /*
     * One dead body lying in the world, or one piece of it that has come off: the figure it is drawn as, which still
     * wears what nobody has taken, the ragdoll it lies as, the parts of the body it is made of, and the vessel, a
     * container item, everything on it is searched and taken from. Its bones are held to the parts they belong to; a
     * bone of a part that is no longer here is held to the nearest that is, so the flesh about a cut never stretches
     * after what was cut away. The wounds count what blows have spent on each part's joint. It remembers whose body it
     * is, how strong it was in life, the day it died and who killed it, whether it may come apart, and what the people
     * about know of it.
     */

    // Record
    private long identity;
    private long killerIdentity;
    private boolean lawful;
    private boolean divisible;
    private double day;
    private int level;
    private float health;

    // Body
    private EntityInstance entityInstance;
    private BodyPartStruct[] bodyParts;
    private RagdollStruct ragdollStruct;
    private Matrix4[] restMatrices;
    private Matrix4[] partMatrices;
    private int[] bone2Part;
    private float[] wounds;

    // Shape
    private boolean whole;
    private SkinnedBoneMaskStruct skinnedBoneMaskStruct;

    // Contents
    private ItemInstance vesselItemInstance;
    private int shownRevision;

    // Known
    private boolean found;
    private double clearDay;

    // Internal \\

    @Override
    protected void create() {

        // Shape
        this.skinnedBoneMaskStruct = new SkinnedBoneMaskStruct();

        // Contents
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;

        // Known
        this.clearDay = Double.MAX_VALUE;
    }

    // Constructor \\

    public void constructor(
            EntityInstance entityInstance,
            RagdollStruct ragdollStruct,
            Matrix4[] restMatrices,
            ItemInstance vesselItemInstance) {

        // Body
        this.entityInstance = entityInstance;
        this.bodyParts = entityInstance.getRaceData().getBodyParts();
        this.ragdollStruct = ragdollStruct;
        this.restMatrices = restMatrices;
        this.partMatrices = new Matrix4[bodyParts.length];
        this.bone2Part = new int[restMatrices.length];
        this.wounds = new float[bodyParts.length];

        for (int i = 0; i < partMatrices.length; i++)
            partMatrices[i] = new Matrix4();

        // Contents
        this.vesselItemInstance = vesselItemInstance;
    }

    // Record \\

    public void remember(
            long identity,
            long killerIdentity,
            boolean lawful,
            boolean divisible,
            double day,
            int level,
            float health) {

        this.identity = identity;
        this.killerIdentity = killerIdentity;
        this.lawful = lawful;
        this.divisible = divisible;
        this.day = day;
        this.level = level;
        this.health = health;
    }

    public void copyRecord(RemainsInstance sourceRemainsInstance) {

        remember(
                sourceRemainsInstance.identity,
                sourceRemainsInstance.killerIdentity,
                sourceRemainsInstance.lawful,
                sourceRemainsInstance.divisible,
                sourceRemainsInstance.day,
                sourceRemainsInstance.level,
                sourceRemainsInstance.health);
        System.arraycopy(sourceRemainsInstance.wounds, 0, wounds, 0, wounds.length);
        this.found = sourceRemainsInstance.found;
        this.clearDay = sourceRemainsInstance.clearDay;
    }

    public long getIdentity() {
        return identity;
    }

    public long getKillerIdentity() {
        return killerIdentity;
    }

    public boolean isLawful() {
        return lawful;
    }

    public boolean isDivisible() {
        return divisible;
    }

    public double getDay() {
        return day;
    }

    public int getLevel() {
        return level;
    }

    public float getHealth() {
        return health;
    }

    // Known \\

    public void setFound(boolean found, double clearDay) {

        this.found = found;
        this.clearDay = clearDay;
    }

    public boolean isFound() {
        return found;
    }

    public double getClearDay() {
        return clearDay;
    }

    // Shape \\

    public void setWhole(boolean whole) {
        this.whole = whole;
    }

    public boolean isWhole() {
        return whole;
    }

    public SkinnedBoneMaskStruct getBoneMask() {
        return skinnedBoneMaskStruct;
    }

    public int[] getBoneParts() {
        return bone2Part;
    }

    public Matrix4[] getRestMatrices() {
        return restMatrices;
    }

    public Matrix4[] getPartMatrices() {
        return partMatrices;
    }

    public BodyPartStruct[] getBodyParts() {
        return bodyParts;
    }

    public BodyPartStruct getRootPart() {
        return bodyParts[ragdollStruct.getRootPart()];
    }

    public boolean hasPart(int part) {
        return ragdollStruct.getPresent()[part];
    }

    public float[] getWounds() {
        return wounds;
    }

    // Contents \\

    public void setVessel(ItemInstance vesselItemInstance) {
        this.vesselItemInstance = vesselItemInstance;
    }

    public ItemInstance getVessel() {
        return vesselItemInstance;
    }

    public boolean isContentChanged() {
        return vesselItemInstance.getContainerInstance().getRevision() != shownRevision;
    }

    public void markContentShown() {
        this.shownRevision = vesselItemInstance.getContainerInstance().getRevision();
    }

    // Accessible \\

    public EntityInstance getFigure() {
        return entityInstance;
    }

    public RagdollStruct getRagdoll() {
        return ragdollStruct;
    }

    public long getChunkCoordinate() {
        return entityInstance.getWorldPositionStruct().getChunkCoordinate();
    }
}

package application.bootstrap.entitypipeline.race;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.DataPackage;
import engine.root.EngineSetting;

public class RaceData extends DataPackage {

    /*
     * Immutable race loaded from ARPG: the genders it may be made as, at least
     * one, each with the character model it requires, the first the one a new
     * being of it starts as. Every gender is on the race's one rig, so its
     * equipment boxes and their anchors, its optional appearance — sliders,
     * colors, features and the starting look of each gender — and every clip it
     * plays are laid out by one set of bones. The model height is the default
     * gender's mesh's, the height every gender is scaled against. A playable
     * race is one the game's creator offers the player. Its species is what a
     * body of it breathes and bears. A being of the race lives about its
     * lifespan in calendar years, a life straying as far as its spread either
     * way, and comes of age at its adult age; a newborn stands its child scale
     * of a grown one's height and grows to it as it comes of age, its age
     * shape, when the race names one, weighed in full at birth and not at all
     * once grown. Its body parts say how a body of it lies once dead and where
     * it can be taken apart, each after the part it hangs on.
     */

    // Identity
    private final String raceName;
    private final boolean playable;

    // Species
    private final SpeciesHandle speciesHandle;

    // Rig
    private final RigHandle rigHandle;
    private final float modelHeight;

    // Genders
    private final RaceGenderStruct[] genders;

    // Appearance
    private final AppearanceData appearanceData;

    // Equipment
    private final EquipmentBoxStruct[] equipmentBoxes;

    // Body
    private final BodyPartStruct[] bodyParts;

    // Life
    private final float lifespanYears;
    private final float lifespanSpreadYears;
    private final float adultYears;
    private final float childScale;
    private final int ageShapeIndex;

    // Constructor \\

    public RaceData(
            String raceName,
            boolean playable,
            SpeciesHandle speciesHandle,
            RigHandle rigHandle,
            RaceGenderStruct[] genders,
            AppearanceData appearanceData,
            EquipmentBoxStruct[] equipmentBoxes,
            BodyPartStruct[] bodyParts,
            float lifespanYears,
            float lifespanSpreadYears,
            float adultYears,
            float childScale,
            int ageShapeIndex) {

        // Identity
        this.raceName = raceName;
        this.playable = playable;

        // Species
        this.speciesHandle = speciesHandle;

        // Rig
        this.rigHandle = rigHandle;
        this.modelHeight = genders[0].getMeshHandle().getHeight();

        // Genders
        this.genders = genders;

        // Appearance
        this.appearanceData = appearanceData;

        // Equipment
        this.equipmentBoxes = equipmentBoxes;

        // Body
        this.bodyParts = bodyParts;

        // Life
        this.lifespanYears = lifespanYears;
        this.lifespanSpreadYears = lifespanSpreadYears;
        this.adultYears = adultYears;
        this.childScale = childScale;
        this.ageShapeIndex = ageShapeIndex;
    }

    // Genders \\

    public int getGenderCount() {
        return genders.length;
    }

    public short getGenderID(int index) {
        return genders[index].getGenderID();
    }

    public short getDefaultGenderID() {
        return genders[0].getGenderID();
    }

    public boolean allowsGender(short genderID) {
        return findGender(genderID) != null;
    }

    public RaceGenderStruct getGender(short genderID) {

        RaceGenderStruct raceGenderStruct = findGender(genderID);

        return raceGenderStruct != null ? raceGenderStruct : genders[0];
    }

    public RaceGenderStruct getGenderAt(int index) {
        return genders[index];
    }

    private RaceGenderStruct findGender(short genderID) {

        for (int i = 0; i < genders.length; i++)
            if (genders[i].getGenderID() == genderID)
                return genders[i];

        return null;
    }

    // Accessible \\

    public String getRaceName() {
        return raceName;
    }

    public boolean isPlayable() {
        return playable;
    }

    public SpeciesHandle getSpeciesHandle() {
        return speciesHandle;
    }

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public float getModelHeight() {
        return modelHeight;
    }

    public boolean hasAppearance() {
        return appearanceData != null;
    }

    public AppearanceData getAppearanceData() {
        return appearanceData;
    }

    public EquipmentBoxStruct[] getEquipmentBoxes() {
        return equipmentBoxes;
    }

    public BodyPartStruct[] getBodyParts() {
        return bodyParts;
    }

    public float getLifespanYears() {
        return lifespanYears;
    }

    public float getLifespanSpreadYears() {
        return lifespanSpreadYears;
    }

    public float getAdultYears() {
        return adultYears;
    }

    public float getChildScale() {
        return childScale;
    }

    public int getAgeShapeIndex() {
        return ageShapeIndex;
    }

    public boolean hasAgeShape() {
        return ageShapeIndex != EngineSetting.INDEX_NOT_FOUND;
    }
}

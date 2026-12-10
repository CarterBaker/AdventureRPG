package application.bootstrap.entitypipeline.race;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RaceData extends DataPackage {

    /*
     * Immutable race loaded from ARPG: the genders it may be made as, at
     * least one, each with the character model it requires, the first the
     * one a new being of it starts as. Every gender is on the race's one rig,
     * so its equipment anchors, its optional appearance — sliders, colors,
     * features and the starting look of each gender — and every clip it plays
     * are laid out by one set of bones. The model height is the default
     * gender's mesh's, the height every gender is scaled against. A
     * playable race is one the game's creator offers the player. A being of
     * the race lives about its lifespan in calendar years, a life straying
     * as far as its spread either way, and comes of age at its adult age; a
     * newborn stands its child scale of a grown one's height and grows to it
     * as it comes of age, its age shape, when the race names one, weighed in
     * full at birth and not at all once grown.
     */

    // Identity
    private final String raceName;
    private final boolean playable;

    // Rig
    private final RigHandle rigHandle;
    private final float modelHeight;

    // Genders — in the order the race lists them, the default first
    private final RaceGenderStruct[] genders;

    // Appearance — optional
    private final AppearanceData appearanceData;

    // Equipment
    private final ObjectArrayList<EquipmentAnchorStruct> equipmentAnchors;

    // Life — in calendar years
    private final float lifespanYears;
    private final float lifespanSpreadYears;
    private final float adultYears;
    private final float childScale;
    private final int ageShapeIndex;

    // Constructor \\

    public RaceData(
            String raceName,
            boolean playable,
            RigHandle rigHandle,
            RaceGenderStruct[] genders,
            AppearanceData appearanceData,
            ObjectArrayList<EquipmentAnchorStruct> equipmentAnchors,
            float lifespanYears,
            float lifespanSpreadYears,
            float adultYears,
            float childScale,
            int ageShapeIndex) {

        // Identity
        this.raceName = raceName;
        this.playable = playable;

        // Rig
        this.rigHandle = rigHandle;
        this.modelHeight = genders[0].getMeshHandle().getHeight();

        // Genders
        this.genders = genders;

        // Appearance
        this.appearanceData = appearanceData;

        // Equipment
        this.equipmentAnchors = equipmentAnchors;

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

    // The model a gender requires, the default gender's for one the race does not allow
    public RaceGenderStruct getGender(short genderID) {

        RaceGenderStruct gender = findGender(genderID);
        return gender != null ? gender : genders[0];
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

    public ObjectArrayList<EquipmentAnchorStruct> getEquipmentAnchors() {
        return equipmentAnchors;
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

    // The slider a child's youth is weighed on, INDEX_NOT_FOUND when the race names none
    public int getAgeShapeIndex() {
        return ageShapeIndex;
    }

    public boolean hasAgeShape() {
        return ageShapeIndex != EngineSetting.INDEX_NOT_FOUND;
    }
}

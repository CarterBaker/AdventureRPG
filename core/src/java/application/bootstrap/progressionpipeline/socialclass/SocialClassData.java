package application.bootstrap.progressionpipeline.socialclass;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class SocialClassData extends DataPackage {

    /*
     * Immutable record of one class of people: how high it stands, what each gender of it is called by those who mind
     * their manners, the deeds that lift whoever did them into it, what its people think of each other class before
     * they know anybody, and how they dress, from the poorest up. Owned by SocialClassHandle for the engine lifetime.
     */

    // Identity
    private final String socialClassName;
    private final short socialClassID;

    // Presentation
    private final String displayName;
    private final short[] callingGenderIDs;
    private final String[] callings;

    // Standing
    private final int standing;
    private final ValueMapStruct deedsValueMapStruct;
    private final ValueMapStruct regardsValueMapStruct;

    // Dress
    private final SocialClassDressStruct[] dresses;

    // Constructor \\

    public SocialClassData(
            String socialClassName,
            short socialClassID,
            String displayName,
            short[] callingGenderIDs,
            String[] callings,
            int standing,
            ValueMapStruct deedsValueMapStruct,
            ValueMapStruct regardsValueMapStruct,
            SocialClassDressStruct[] dresses) {

        // Identity
        this.socialClassName = socialClassName;
        this.socialClassID = socialClassID;

        // Presentation
        this.displayName = displayName;
        this.callingGenderIDs = callingGenderIDs;
        this.callings = callings;

        // Standing
        this.standing = standing;
        this.deedsValueMapStruct = deedsValueMapStruct;
        this.regardsValueMapStruct = regardsValueMapStruct;

        // Dress
        this.dresses = dresses;
    }

    // Accessible \\

    public String getSocialClassName() {
        return socialClassName;
    }

    public short getSocialClassID() {
        return socialClassID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCalling(short genderID) {

        for (int i = 0; i < callingGenderIDs.length; i++)
            if (callingGenderIDs[i] == genderID)
                return callings[i];

        return ProgressionSetting.PROGRESSION_TEXT_NONE;
    }

    public int getStanding() {
        return standing;
    }

    public ValueMapStruct getDeeds() {
        return deedsValueMapStruct;
    }

    public ValueMapStruct getRegards() {
        return regardsValueMapStruct;
    }

    public int getDressCount() {
        return dresses.length;
    }

    public SocialClassDressStruct getDress(int index) {
        return dresses[index];
    }
}

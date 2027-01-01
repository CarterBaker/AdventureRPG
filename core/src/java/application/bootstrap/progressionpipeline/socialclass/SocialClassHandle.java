package application.bootstrap.progressionpipeline.socialclass;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.HandlePackage;

public class SocialClassHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded class of people, owned by SocialClassManager. isEarnedBy() says whether a
     * being has done all that lifts somebody into it, and findDress() which of its ways to dress somebody that well off
     * goes about in.
     */

    // Internal
    private SocialClassData socialClassData;

    // Constructor \\

    public void constructor(SocialClassData socialClassData) {

        // Internal
        this.socialClassData = socialClassData;
    }

    // Standing \\

    public boolean isEarnable() {
        return !socialClassData.getDeeds().isEmpty();
    }

    public boolean isEarnedBy(EntityInstance entityInstance) {

        ValueMapStruct deedsValueMapStruct = socialClassData.getDeeds();

        for (int i = 0; i < deedsValueMapStruct.size(); i++)
            if (entityInstance.getConductHandle().getDeedCount(deedsValueMapStruct.getID(i))
                    < deedsValueMapStruct.getValue(i))
                return false;

        return true;
    }

    public float resolveRegard(short socialClassID) {
        return socialClassData.getRegards().find(socialClassID, 0f);
    }

    // Dress \\

    public int findDress(float means) {

        int dress = 0;

        for (int i = 1; i < socialClassData.getDressCount(); i++)
            if (means >= socialClassData.getDress(i).getMeansMin())
                dress = i;

        return dress;
    }

    // Accessible \\

    public String getSocialClassName() {
        return socialClassData.getSocialClassName();
    }

    public short getSocialClassID() {
        return socialClassData.getSocialClassID();
    }

    public String getDisplayName() {
        return socialClassData.getDisplayName();
    }

    public String getCalling(short genderID) {
        return socialClassData.getCalling(genderID);
    }

    public int getStanding() {
        return socialClassData.getStanding();
    }

    public int getDressCount() {
        return socialClassData.getDressCount();
    }

    public SocialClassDressStruct getDress(int index) {
        return socialClassData.getDress(index);
    }
}

package application.bootstrap.progressionpipeline.socialclassmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.socialclass.SocialClassHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SocialClassManager extends ManagerPackage {

    /*
     * Owns the social class palette for the engine lifetime: every class people are born to or rise into. Drives
     * SocialClassLoader at bootstrap. resolveSocialClassID() says which class a being is of: that of the profession it
     * follows, or a higher one that what it did has lifted it into, so buying a shop makes a merchant of a farmhand.
     * Somebody of no profession has no class until what it did lifts it into one. getRegard() is
     * what people of one class think of those of another before they know them.
     */

    // Internal
    private ProfessionManager professionManager;

    // Palette
    private Object2IntOpenHashMap<String> socialClassName2SocialClassID;
    private ObjectArrayList<SocialClassHandle> socialClassID2SocialClassHandle;
    private ObjectArrayList<SocialClassHandle> earnableSocialClassHandles;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.socialClassName2SocialClassID = RegistryUtility.createNameIndex();
        this.socialClassID2SocialClassHandle = RegistryUtility.createPalette();
        this.earnableSocialClassHandles = new ObjectArrayList<>();
        create(SocialClassLoader.class);
    }

    @Override
    protected void get() {

        // Internal
        this.professionManager = get(ProfessionManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        validateSocialClasses();
    }

    // Management \\

    short registerSocialClassName(String socialClassName) {
        return (short) RegistryUtility.registerID(
                socialClassName2SocialClassID, socialClassID2SocialClassHandle, socialClassName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSocialClassHandle(SocialClassHandle socialClassHandle) {

        short socialClassID = socialClassHandle.getSocialClassID();

        if (socialClassID2SocialClassHandle.get(socialClassID) != null)
            throwException("Duplicate social class name: '" + socialClassHandle.getSocialClassName()
                    + "' is declared more than once — every social class name must be unique");

        socialClassID2SocialClassHandle.set(socialClassID, socialClassHandle);

        if (socialClassHandle.isEarnable())
            earnableSocialClassHandles.add(socialClassHandle);
    }

    // Validation \\

    private void validateSocialClasses() {
        for (String socialClassName : socialClassName2SocialClassID.keySet())
            if (!hasSocialClass(socialClassName))
                throwException("A social class is named by another but never defined: \"" + socialClassName + "\"");
    }

    // Standing \\

    public short resolveSocialClassID(EntityInstance entityInstance) {

        short professionID = entityInstance.getCareerHandle().getActiveProfessionID();

        SocialClassHandle socialClassHandle = professionID == EngineSetting.REGISTRY_RESERVED_ID
                ? null
                : getSocialClassHandleFromSocialClassID(
                        professionManager.getProfessionHandleFromProfessionID(professionID).getSocialClassID());

        for (int i = 0; i < earnableSocialClassHandles.size(); i++)
            if ((socialClassHandle == null
                    || earnableSocialClassHandles.get(i).getStanding() > socialClassHandle.getStanding())
                    && earnableSocialClassHandles.get(i).isEarnedBy(entityInstance))
                socialClassHandle = earnableSocialClassHandles.get(i);

        return socialClassHandle == null ? EngineSetting.REGISTRY_RESERVED_ID : socialClassHandle.getSocialClassID();
    }

    public float getRegard(EntityInstance entityInstance, EntityInstance otherEntityInstance) {

        short socialClassID = resolveSocialClassID(entityInstance);

        return socialClassID == EngineSetting.REGISTRY_RESERVED_ID
                ? 0f
                : getSocialClassHandleFromSocialClassID(socialClassID)
                        .resolveRegard(resolveSocialClassID(otherEntityInstance));
    }

    // Accessible \\

    public boolean hasSocialClass(String socialClassName) {
        return RegistryUtility.getHandle(
                socialClassName2SocialClassID, socialClassID2SocialClassHandle, socialClassName) != null;
    }

    public short getSocialClassIDFromSocialClassName(String socialClassName) {

        if (!hasSocialClass(socialClassName))
            ((SocialClassLoader) internalLoader).request(socialClassName);

        if (!hasSocialClass(socialClassName))
            throwException("Social class not found after load: \"" + socialClassName + "\"");

        return (short) socialClassName2SocialClassID.getInt(socialClassName);
    }

    public SocialClassHandle getSocialClassHandleFromSocialClassID(short socialClassID) {

        SocialClassHandle socialClassHandle = RegistryUtility.getHandle(
                socialClassID2SocialClassHandle, socialClassID);

        if (socialClassHandle == null)
            throwException("No handle registered for social class ID: " + socialClassID);

        return socialClassHandle;
    }

    public int getSocialClassIDCount() {
        return socialClassID2SocialClassHandle.size();
    }
}

package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.DiscoveryHandle;
import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

class DiscoveryBranch extends BranchPackage {

    /*
     * Discoveries for ProgressionManager. discover() is the one door every
     * finding passes through, whatever found it: walking into a construct, a
     * room of a castle, a talk with an architect. A name is a path, and each
     * new one counts once toward itself and every path above it, so
     * layout/Castle counts the castle's constructs found, and the being's
     * requirements are checked again. discoverSite() names what stands on a
     * layout's lot: the construct itself and the construct within its layout.
     * Site names are made once for each construct and layout and kept, so a
     * being walking about allocates nothing.
     */

    // Internal
    private CareerBranch careerBranch;

    // Site Names
    private Short2ObjectOpenHashMap<String> constructID2Name;
    private Int2ObjectOpenHashMap<String> siteKey2Name;

    // Internal \\

    @Override
    protected void create() {

        // Site Names
        this.constructID2Name = new Short2ObjectOpenHashMap<>();
        this.siteKey2Name = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.careerBranch = get(CareerBranch.class);
    }

    // Discover \\

    boolean discover(EntityInstance entityInstance, String name) {

        DiscoveryHandle discoveryHandle = entityInstance.getDiscoveryHandle();

        if (!discoveryHandle.addDiscovery(name))
            return false;

        discoveryHandle.addToPath(name);

        for (int i = name.lastIndexOf(CraftingSetting.DISCOVERY_SEPARATOR);
                i > 0;
                i = name.lastIndexOf(CraftingSetting.DISCOVERY_SEPARATOR, i - 1))
            discoveryHandle.addToPath(name.substring(0, i));

        discoveryHandle.markChanged();
        careerBranch.markPending(entityInstance);

        return true;
    }

    void discoverSite(EntityInstance entityInstance, LayoutHandle layoutHandle, ConstructHandle constructHandle) {

        discover(entityInstance, resolveConstructName(constructHandle));

        if (layoutHandle != null)
            discover(entityInstance, resolveSiteName(layoutHandle, constructHandle));
    }

    void clear(EntityInstance entityInstance) {
        entityInstance.getDiscoveryHandle().reset();
    }

    // Names \\

    private String resolveConstructName(ConstructHandle constructHandle) {

        short constructID = constructHandle.getConstructID();
        String name = constructID2Name.get(constructID);

        if (name == null) {
            name = CraftingSetting.DISCOVERY_PREFIX_CONSTRUCT + constructHandle.getConstructName();
            constructID2Name.put(constructID, name);
        }

        return name;
    }

    private String resolveSiteName(LayoutHandle layoutHandle, ConstructHandle constructHandle) {

        int siteKey = (layoutHandle.getLayoutID() << Short.SIZE)
                | (constructHandle.getConstructID() & EngineSetting.UNSIGNED_SHORT_MASK);
        String name = siteKey2Name.get(siteKey);

        if (name == null) {
            name = CraftingSetting.DISCOVERY_PREFIX_LAYOUT + layoutHandle.getLayoutName()
                    + CraftingSetting.DISCOVERY_SEPARATOR + constructHandle.getConstructName();
            siteKey2Name.put(siteKey, name);
        }

        return name;
    }

    // Accessible \\

    int countUnder(EntityInstance entityInstance, String path) {
        return entityInstance.getDiscoveryHandle().getPathCount(path);
    }

    String describe(RequirementStruct requirementStruct) {
        return describe(requirementStruct.getTargetName(), (int) requirementStruct.getMin());
    }

    String describe(String path, int count) {

        if (path.startsWith(CraftingSetting.DISCOVERY_PREFIX_RECIPE))
            return CraftingSetting.REQUIREMENT_TEXT_PAPER;

        String shown = path.substring(path.lastIndexOf(CraftingSetting.DISCOVERY_SEPARATOR) + 1);

        return count > CraftingSetting.DISCOVERY_DEFAULT_COUNT
                ? String.format(CraftingSetting.REQUIREMENT_FORMAT_DISCOVERED_COUNT, shown, count)
                : String.format(CraftingSetting.REQUIREMENT_FORMAT_DISCOVERED, shown);
    }
}

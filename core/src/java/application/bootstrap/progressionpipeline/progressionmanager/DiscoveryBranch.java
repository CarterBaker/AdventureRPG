package application.bootstrap.progressionpipeline.progressionmanager;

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

    // Site Names — a construct's, and a construct's within a layout keyed by layout ID over construct ID
    private Short2ObjectOpenHashMap<String> constructID2Name;
    private Int2ObjectOpenHashMap<String> siteKey2Name;

    // Base \\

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

    // Records a name found and counts it toward every path above it — false when it was already found
    boolean discover(EntityInstance entity, String name) {

        DiscoveryHandle discoveryHandle = entity.getDiscoveryHandle();

        if (!discoveryHandle.addDiscovery(name))
            return false;

        discoveryHandle.addToPath(name);

        for (int i = name.lastIndexOf(EngineSetting.DISCOVERY_SEPARATOR);
                i > 0;
                i = name.lastIndexOf(EngineSetting.DISCOVERY_SEPARATOR, i - 1))
            discoveryHandle.addToPath(name.substring(0, i));

        discoveryHandle.markChanged();
        careerBranch.markPending(entity);

        return true;
    }

    // A construct stood in, and the same construct within the layout that laid it when one did
    void discoverSite(EntityInstance entity, LayoutHandle layoutHandle, ConstructHandle constructHandle) {

        discover(entity, resolveConstructName(constructHandle));

        if (layoutHandle != null)
            discover(entity, resolveSiteName(layoutHandle, constructHandle));
    }

    void clear(EntityInstance entity) {
        entity.getDiscoveryHandle().reset();
    }

    // Names \\

    private String resolveConstructName(ConstructHandle constructHandle) {

        short constructID = constructHandle.getConstructID();
        String name = constructID2Name.get(constructID);

        if (name == null) {
            name = EngineSetting.DISCOVERY_PREFIX_CONSTRUCT + constructHandle.getConstructName();
            constructID2Name.put(constructID, name);
        }

        return name;
    }

    private String resolveSiteName(LayoutHandle layoutHandle, ConstructHandle constructHandle) {

        int siteKey = (layoutHandle.getLayoutID() << Short.SIZE) | (constructHandle.getConstructID() & 0xFFFF);
        String name = siteKey2Name.get(siteKey);

        if (name == null) {
            name = EngineSetting.DISCOVERY_PREFIX_LAYOUT + layoutHandle.getLayoutName()
                    + EngineSetting.DISCOVERY_SEPARATOR + constructHandle.getConstructName();
            siteKey2Name.put(siteKey, name);
        }

        return name;
    }

    // Accessible \\

    int countUnder(EntityInstance entity, String path) {
        return entity.getDiscoveryHandle().getPathCount(path);
    }

    // What a discovery requirement asks, in words
    String describe(RequirementStruct requirement) {
        return describe(requirement.getTargetName(), (int) requirement.getMin());
    }

    // A discovery asked for, in words: the last part of its path, and how many when more than one
    String describe(String path, int count) {

        String shown = path.substring(path.lastIndexOf(EngineSetting.DISCOVERY_SEPARATOR) + 1);

        return count > EngineSetting.DISCOVERY_DEFAULT_COUNT
                ? String.format(EngineSetting.REQUIREMENT_FORMAT_DISCOVERED_COUNT, shown, count)
                : String.format(EngineSetting.REQUIREMENT_FORMAT_DISCOVERED, shown);
    }
}

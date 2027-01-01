package application.bootstrap.worldpipeline.worldmanager;

import java.io.File;

import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldManager extends ManagerPackage {

    /*
     * Owns the palette of planets' worlds, each loaded by WorldLoader when it
     * is first asked for. Tracks the active world, the planet being played on,
     * whose clock and weather run: the starting world until another is
     * activated. Also owns every world's live hand-picked placements, seeded
     * from its companion file on first use and changed only through here:
     * generation threads read an immutable snapshot, every change bumps the
     * placement revision, and a change to a placement generation stands up
     * bumps the generation revision too, so whatever was planned from the old
     * ones is planned again while a camera moving plans nothing anew.
     * Reloading reads them back from the companion file. The structures
     * players stand are kept apart, read by generation as the hand placements
     * are but kept in the world's saves through SaveManager, never in its
     * companion file, so a world's file holds only what was authored for it.
     * The editor can add a virtual world, built in memory over an image it
     * keeps painting, which streams like any other but is never saved.
     */

    // Internal
    private SaveManager saveManager;
    private WorldMapBranch worldMapBranch;

    // Palette
    private Object2IntOpenHashMap<String> worldName2WorldID;
    private ObjectArrayList<WorldHandle> worldID2WorldHandle;

    // Active
    private WorldHandle activeWorldHandle;

    // Placement
    private Int2ObjectOpenHashMap<WorldPlacementStruct[]> worldID2Placements;
    private WorldPlacementStruct[] noPlacements;
    private volatile int placementRevision;
    private volatile int generationRevision;

    // Structures
    private Int2ObjectOpenHashMap<WorldPlacementStruct[]> worldID2StructurePlacements;
    private volatile int structureRevision;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.worldName2WorldID = RegistryUtility.createNameIndex();
        this.worldID2WorldHandle = RegistryUtility.createPalette();

        // Placement
        this.worldID2Placements = new Int2ObjectOpenHashMap<>();
        this.noPlacements = new WorldPlacementStruct[0];

        // Structures
        this.worldID2StructurePlacements = new Int2ObjectOpenHashMap<>();

        create(WorldLoader.class);
        this.worldMapBranch = create(WorldMapBranch.class);
        create(WorldShapeBufferSystem.class);
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
    }

    // Management \\

    int registerWorldName(String worldName) {
        return RegistryUtility.registerID(
                worldName2WorldID, worldID2WorldHandle, worldName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addWorld(WorldHandle worldHandle) {
        worldID2WorldHandle.set(worldHandle.getWorldID(), worldHandle);
    }

    // On-Demand \\

    public void request(String worldName) {
        ((WorldLoader) internalLoader).request(worldName);
    }

    public boolean hasPlanetFile(String worldName) {
        return ((WorldLoader) internalLoader).hasFile(worldName);
    }

    public boolean hasPlanetImages(String worldName) {
        return ((WorldLoader) internalLoader).resolveMapFiles(worldName, 1)[0].isFile();
    }

    public File[] createPlanetImageFiles(String worldName, int faceCount) {

        File[] files = ((WorldLoader) internalLoader).resolveMapFiles(worldName, faceCount);

        if (!files[0].getParentFile().isDirectory() && !files[0].getParentFile().mkdirs())
            errorLog("Could not create the folder of the planet's images: " + files[0].getParentFile().getPath());

        return files;
    }

    public WorldHandle createVirtualWorld(String worldName, Pixmap world) {

        if (hasWorld(worldName))
            throwException("Cannot create virtual world \"" + worldName + "\": a world by that name exists.");

        return ((WorldLoader) internalLoader).buildVirtual(worldName, world);
    }

    // Maps \\

    public boolean requestMap(WorldHandle worldHandle) {
        return worldMapBranch.request(worldHandle);
    }

    public void openMap(WorldHandle worldHandle) {
        worldMapBranch.openNow(worldHandle);
    }

    public void refreshOverview(WorldHandle worldHandle) {
        worldMapBranch.refreshOverview(worldHandle.getMap());
    }

    // Placement \\

    // Any thread
    public WorldPlacementStruct[] getPlacements(WorldHandle worldHandle) {

        if (worldHandle == null)
            return noPlacements;

        synchronized (worldID2Placements) {

            WorldPlacementStruct[] placements = worldID2Placements.get(worldHandle.getWorldID());

            if (placements == null) {
                placements = worldHandle.getPlacements().toArray(new WorldPlacementStruct[0]);
                worldID2Placements.put(worldHandle.getWorldID(), placements);
            }

            return placements;
        }
    }

    public void addPlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        synchronized (worldID2Placements) {

            WorldPlacementStruct[] placements = getPlacements(worldHandle);
            WorldPlacementStruct[] grown = new WorldPlacementStruct[placements.length + 1];

            System.arraycopy(placements, 0, grown, 0, placements.length);
            grown[placements.length] = worldPlacementStruct;

            publishPlacements(worldHandle, grown, worldPlacementStruct.getKind().isGenerated());
        }
    }

    // One exact placement taken away
    public boolean removePlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        synchronized (worldID2Placements) {

            WorldPlacementStruct[] placements = getPlacements(worldHandle);

            for (int i = 0; i < placements.length; i++) {

                if (placements[i] != worldPlacementStruct)
                    continue;

                removePlacementAt(worldHandle, placements, i);
                return true;
            }

            return false;
        }
    }

    private void removePlacementAt(WorldHandle worldHandle, WorldPlacementStruct[] placements, int index) {

        WorldPlacementStruct[] shrunk = new WorldPlacementStruct[placements.length - 1];

        System.arraycopy(placements, 0, shrunk, 0, index);
        System.arraycopy(placements, index + 1, shrunk, index, placements.length - index - 1);

        publishPlacements(worldHandle, shrunk, placements[index].getKind().isGenerated());
    }

    public boolean replacePlacement(
            WorldHandle worldHandle,
            WorldPlacementStruct previousWorldPlacementStruct,
            WorldPlacementStruct replacementWorldPlacementStruct) {
        synchronized (worldID2Placements) {

            WorldPlacementStruct[] placements = getPlacements(worldHandle);

            for (int i = 0; i < placements.length; i++) {

                if (placements[i] != previousWorldPlacementStruct)
                    continue;

                WorldPlacementStruct[] replaced = placements.clone();

                replaced[i] = replacementWorldPlacementStruct;
                publishPlacements(
                        worldHandle,
                        replaced,
                        previousWorldPlacementStruct.getKind().isGenerated()
                        || replacementWorldPlacementStruct.getKind().isGenerated());
                return true;
            }

            return false;
        }
    }

    // Structures \\

    // Any thread
    public WorldPlacementStruct[] getStructurePlacements(WorldHandle worldHandle) {
        synchronized (worldID2StructurePlacements) {

            WorldPlacementStruct[] placements = worldID2StructurePlacements.get(worldHandle.getWorldID());

            if (placements == null) {
                placements = saveManager.readStructurePlacements(worldHandle);
                worldID2StructurePlacements.put(worldHandle.getWorldID(), placements);
            }

            return placements;
        }
    }

    public boolean addStructurePlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        synchronized (worldID2StructurePlacements) {

            WorldPlacementStruct[] placements = getStructurePlacements(worldHandle);
            WorldPlacementStruct[] grown = new WorldPlacementStruct[placements.length + 1];

            System.arraycopy(placements, 0, grown, 0, placements.length);
            grown[placements.length] = worldPlacementStruct;
            worldID2StructurePlacements.put(worldHandle.getWorldID(), grown);
            this.structureRevision++;
            return saveManager.writeStructurePlacements(worldHandle, grown);
        }
    }

    public boolean removeStructurePlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        synchronized (worldID2StructurePlacements) {

            WorldPlacementStruct[] placements = getStructurePlacements(worldHandle);

            for (int i = 0; i < placements.length; i++) {

                if (placements[i] != worldPlacementStruct)
                    continue;

                WorldPlacementStruct[] shrunk = new WorldPlacementStruct[placements.length - 1];

                System.arraycopy(placements, 0, shrunk, 0, i);
                System.arraycopy(placements, i + 1, shrunk, i, placements.length - i - 1);
                worldID2StructurePlacements.put(worldHandle.getWorldID(), shrunk);
                this.structureRevision++;
                return saveManager.writeStructurePlacements(worldHandle, shrunk);
            }

            return false;
        }
    }

    public void replaceStructurePlacement(
            WorldHandle worldHandle,
            WorldPlacementStruct previousWorldPlacementStruct,
            WorldPlacementStruct replacementWorldPlacementStruct) {
        synchronized (worldID2StructurePlacements) {

            WorldPlacementStruct[] replaced = getStructurePlacements(worldHandle).clone();

            for (int i = 0; i < replaced.length; i++)
                if (replaced[i] == previousWorldPlacementStruct)
                    replaced[i] = replacementWorldPlacementStruct;

            worldID2StructurePlacements.put(worldHandle.getWorldID(), replaced);
            this.structureRevision++;
            saveManager.writeStructurePlacements(worldHandle, replaced);
        }
    }

    public int getStructureRevision() {
        return structureRevision;
    }

    public boolean reloadPlacements(WorldHandle worldHandle) {

        ArpgObjectStruct worldArpg = ArpgUtility.tryLoadObject(worldHandle.getWorldFile());

        if (worldArpg == null)
            return false;

        synchronized (worldID2Placements) {
            publishPlacements(worldHandle, WorldPlacementArpgUtility.parsePlacements(
                    worldArpg, worldHandle.getWorldName()).toArray(new WorldPlacementStruct[0]), true);
        }

        return true;
    }

    private void publishPlacements(WorldHandle worldHandle, WorldPlacementStruct[] placements, boolean generated) {

        worldID2Placements.put(worldHandle.getWorldID(), placements);
        placementRevision++;

        if (generated)
            generationRevision++;
    }

    // Shape \\

    public void setCubeRotation(WorldHandle worldHandle, float degreesX, float degreesY, float degreesZ) {

        worldHandle.getCubeRotation().set(degreesX, degreesY, degreesZ);
        GlobeUtility.resolveGlobeFromCube(worldHandle.getCubeRotation(), worldHandle.getGlobeFromCube());
        generationRevision++;
    }

    public int getPlacementRevision() {
        return placementRevision;
    }

    public int getGenerationRevision() {
        return generationRevision;
    }

    // Accessible \\

    public boolean hasWorld(String worldName) {
        return RegistryUtility.getHandle(worldName2WorldID, worldID2WorldHandle, worldName) != null;
    }

    public int getWorldIDFromWorldName(String worldName) {

        if (!hasWorld(worldName))
            request(worldName);

        if (!hasWorld(worldName))
            throwException("World not found after load: \"" + worldName + "\"");

        return worldName2WorldID.getInt(worldName);
    }

    public WorldHandle getWorldHandleFromWorldID(int worldID) {

        WorldHandle worldHandle = RegistryUtility.getHandle(worldID2WorldHandle, worldID);

        if (worldHandle == null)
            throwException("World ID not found: " + worldID);

        return worldHandle;
    }

    public WorldHandle getWorldHandleFromWorldName(String worldName) {
        return getWorldHandleFromWorldID(getWorldIDFromWorldName(worldName));
    }

    public WorldHandle getActiveWorld() {

        if (activeWorldHandle == null)
            activeWorldHandle = getStartingWorld();

        return activeWorldHandle;
    }

    public WorldHandle getStartingWorld() {
        return getWorldHandleFromWorldName(WorldSetting.STARTING_WORLD);
    }

    public void activateWorld(WorldHandle worldHandle) {
        this.activeWorldHandle = worldHandle;
    }
}

package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.encounterpipeline.encounter.EncounterRecordStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.rankpipeline.holding.HoldingRecordStruct;
import application.bootstrap.reputepipeline.repute.BountyRecordStruct;
import application.bootstrap.reputepipeline.repute.RenownRecordStruct;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.savepipeline.util.SaveAxisUtility;
import application.bootstrap.savepipeline.worldmemory.BeingMemoryStruct;
import application.bootstrap.savepipeline.worldmemory.RemainsRecordStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryInstance;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
import application.bootstrap.worldpipeline.awaylifemanager.AwayLifeManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class SaveManager extends ManagerPackage {

    /*
     * Owns the character saves and the universe's. It wakes before every pipeline that reads a save, so stale ones are
     * cleared away first, and whatever is written under the saves keeps the universe's file beside it. The game has one
     * universe to a computer and every character is a player in it, so the moment of real time its clock counts from is
     * kept once for all its planets, letting time pass everywhere while no one plays, and a planet's own state, the
     * cells changed after generation and the structures players stood, is kept once in the world's saves and shared by
     * every character, apart from the characters' own saves, and written whenever a character is. So is the world's
     * memory, what the players changed that code would otherwise derive, and nothing else: each being's regard for
     * every character of the world and the name it calls one that asked, kept as the being leaves the world and laid
     * back over it as it comes in again, and the day each being fell that no trace of its life holds, which every trace
     * of its life then ends it on. What beings do among themselves is derived afresh every time and never kept. The
     * libraries a player keeps (ships, structures, designs) are kept beside them, shared by every character in the same
     * way. Creates, continues, loads and closes characters, writing the active one when it is created, replaced or its
     * context tears down. Only the main window writes saves, and an unreadable save is logged and left untouched. A
     * character is known to the world by the identity its name gives it; until saves carry progression, a loaded
     * character starts its progression afresh under that identity, alive and whole, and lives out the time since it was
     * last seen through AwayLifeManager: it may not have lived through it, or it is found where the life it made while
     * away stands, its record kept in its save. A being's look — its body, appearance and gear, without its place — is
     * captured and applied by the same branches, so a copy of any being looks just as it does.
     */

    // Internal
    private WindowManager windowManager;
    private PlayerManager playerManager;
    private ProgressionManager progressionManager;
    private DialogueManager dialogueManager;
    private PlayerSaveBranch playerSaveBranch;
    private PlayerRestoreBranch playerRestoreBranch;
    private ItemArpgBranch itemArpgBranch;
    private ChunkEditBranch chunkEditBranch;
    private PlacementSaveBranch placementSaveBranch;
    private LibrarySaveBranch librarySaveBranch;
    private WorldMemoryBranch worldMemoryBranch;
    private RemainsArpgBranch remainsArpgBranch;
    private VehicleSaveBranch vehicleSaveBranch;
    private UniverseSaveBranch universeSaveBranch;
    private StaleSaveBranch staleSaveBranch;
    private WorldItemBranch worldItemBranch;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;
    private WorldManager worldManager;
    private NpcManager npcManager;
    private RemainsManager remainsManager;
    private AwayLifeManager awayLifeManager;

    // Directory
    private File characterDirectory;
    private File worldDirectory;

    // Active
    private String activeCharacterName;
    private AwayLifeRecordInstance activeAwayLifeRecordInstance;
    private AwayLifeRecordInstance restoredAwayLifeRecordInstance;

    // Players
    private LongOpenHashSet playerIdentities;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.itemArpgBranch = create(ItemArpgBranch.class);
        create(BuildArpgBranch.class);
        create(ProgressionArpgBranch.class);
        create(NotebookArpgBranch.class);
        create(BookmarkArpgBranch.class);
        this.playerSaveBranch = create(PlayerSaveBranch.class);
        this.playerRestoreBranch = create(PlayerRestoreBranch.class);
        this.chunkEditBranch = create(ChunkEditBranch.class);
        this.placementSaveBranch = create(PlacementSaveBranch.class);
        this.librarySaveBranch = create(LibrarySaveBranch.class);
        this.worldMemoryBranch = create(WorldMemoryBranch.class);
        this.remainsArpgBranch = create(RemainsArpgBranch.class);
        create(EncounterArpgBranch.class);
        create(ReputeArpgBranch.class);
        create(VehicleArpgBranch.class);
        this.vehicleSaveBranch = create(VehicleSaveBranch.class);
        this.universeSaveBranch = create(UniverseSaveBranch.class);
        this.staleSaveBranch = create(StaleSaveBranch.class);
        this.worldItemBranch = create(WorldItemBranch.class);

        // Directory
        this.characterDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + EngineSetting.PATH_SEPARATOR + EngineSetting.CHARACTER_SAVE_DIRECTORY);
        this.worldDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + EngineSetting.PATH_SEPARATOR + EngineSetting.WORLD_SAVE_DIRECTORY);

        // Active
        this.activeAwayLifeRecordInstance = create(AwayLifeRecordInstance.class);
        this.activeAwayLifeRecordInstance.constructor();
        this.restoredAwayLifeRecordInstance = create(AwayLifeRecordInstance.class);
        this.restoredAwayLifeRecordInstance.constructor();

        // Players
        this.playerIdentities = new LongOpenHashSet();
    }

    @Override
    protected void get() {

        this.windowManager = get(WindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.clockManager = get(ClockManager.class);
        this.worldManager = get(WorldManager.class);
        this.npcManager = get(NpcManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.awayLifeManager = get(AwayLifeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void awake() {

        staleSaveBranch.clear();

        ObjectArrayList<String> characterNames = getCharacterNames();

        for (int i = 0; i < characterNames.size(); i++)
            playerIdentities.add(IdentityUtility.fromName(characterNames.get(i)));
    }

    // Management \\

    public void newCharacter(WindowInstance windowInstance) {

        closeCharacter(windowInstance);
        playerManager.enterWorld(
                playerManager.getPlayerForWindow(windowInstance.getWindowID()), worldManager.getStartingWorld());
        playerManager.rerollPlayerForWindow(windowInstance.getWindowID());
    }

    public void closeCharacter(WindowInstance windowInstance) {

        npcManager.partWitnesses(playerManager.getPlayerForWindow(windowInstance.getWindowID()));
        saveCharacter(windowInstance);

        if (!isSaveWindow(windowInstance))
            return;

        this.activeCharacterName = null;
        activeAwayLifeRecordInstance.reset();
    }

    public boolean createCharacter(WindowInstance windowInstance, String characterName) {

        if (!isSaveWindow(windowInstance))
            return true;

        if (!isCharacterNameAvailable(characterName))
            return false;

        activateCharacter(windowInstance, characterName);

        return true;
    }

    public boolean continueCharacter(WindowInstance windowInstance) {

        String characterName = getLatestCharacterName();

        return characterName != null && loadCharacter(windowInstance, characterName);
    }

    public boolean loadCharacter(WindowInstance windowInstance, String characterName) {

        File characterFile = getCharacterFile(characterName);

        if (!characterFile.isFile()) {
            errorLog("Character '" + characterName + "' no longer exists: " + characterFile.getAbsolutePath());
            return false;
        }

        npcManager.partWitnesses(playerManager.getPlayerForWindow(windowInstance.getWindowID()));
        saveCharacter(windowInstance);

        if (!restore(windowInstance, characterFile))
            return false;

        if (isSaveWindow(windowInstance)) {
            activeAwayLifeRecordInstance.copyFrom(restoredAwayLifeRecordInstance);
            activateCharacter(windowInstance, characterName);
        }

        return true;
    }

    public void saveCharacter(WindowInstance windowInstance) {

        if (!isSaveWindow(windowInstance))
            return;

        leaveWorld(worldManager.getActiveWorld());

        if (activeCharacterName == null)
            return;

        activeAwayLifeRecordInstance.see(clockManager.getCalendarDay());
        playerSaveBranch.save(
                getCharacterFile(activeCharacterName),
                playerManager.getPlayerForWindow(windowInstance.getWindowID()),
                activeAwayLifeRecordInstance);
    }

    private void activateCharacter(WindowInstance windowInstance, String characterName) {

        this.activeCharacterName = characterName;
        playerIdentities.add(IdentityUtility.fromName(characterName));

        progressionManager.identify(
                playerManager.getPlayerForWindow(windowInstance.getWindowID()),
                IdentityUtility.fromName(characterName));
        saveCharacter(windowInstance);
    }

    // Load \\

    private boolean restore(WindowInstance windowInstance, File characterFile) {

        int windowID = windowInstance.getWindowID();
        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        ArpgObjectStruct characterArpg = ArpgUtility.tryLoadObject(characterFile);

        progressionManager
                .resetBeing(playerEntityInstance, IdentityUtility.fromName(FileUtility.getFileName(characterFile)));
        dialogueManager.nameBeing(playerEntityInstance, FileUtility.getFileName(characterFile));

        if (characterArpg != null
                && playerRestoreBranch.restore(characterArpg, playerEntityInstance, restoredAwayLifeRecordInstance)) {

            if (isSaveWindow(windowInstance)
                    && !awayLifeManager.resume(playerEntityInstance, restoredAwayLifeRecordInstance))
                playerEntityInstance.getStatisticsHandle().setDefeated(true);

            playerManager.verifyPlayerPositionForWindow(windowID);
            return true;
        }

        errorLog("Character '" + FileUtility.getFileName(characterFile)
                + "' is unreadable, malformed, or no longer matches the game and was skipped: "
                + characterFile.getAbsolutePath());

        return false;
    }

    // Look \\

    public ArpgObjectStruct captureLook(EntityInstance entityInstance) {
        return playerSaveBranch.buildLook(entityInstance);
    }

    public boolean applyLook(ArpgObjectStruct lookArpg, EntityInstance entityInstance) {
        return playerRestoreBranch.restoreLook(lookArpg, entityInstance);
    }

    // World \\

    public void recordCell(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short priorBlockID,
            int priorMask,
            short priorOrientation,
            short priorCoverage) {
        chunkEditBranch.recordCell(chunkInstance, subChunkY, packedXYZ, priorBlockID, priorMask, priorOrientation,
                priorCoverage);
    }

    public boolean restoreCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {
        return chunkEditBranch.restoreCell(chunkInstance, subChunkY, packedXYZ);
    }

    public boolean isEdited(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {
        return chunkEditBranch.isEdited(chunkInstance, subChunkY, packedXYZ);
    }

    public double getEditDay(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {
        return chunkEditBranch.getEditDay(chunkInstance, subChunkY, packedXYZ);
    }

    public void collectRestorable(ChunkInstance chunkInstance, IntArrayList out) {
        chunkEditBranch.collectRestorable(chunkInstance, out);
    }

    public void applyEdits(WorldHandle worldHandle, GlobeFrameStruct globeFrameStruct, SubChunkInstance[] subChunks) {
        chunkEditBranch.applyEdits(worldHandle, globeFrameStruct, subChunks);
    }

    public void recordItemPlaced(WorldItemInstance worldItemInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunkInstance != null)
            worldItemBranch.keepPlaced(chunkInstance, worldItemInstance);
    }

    public void recordItemTaken(WorldItemInstance worldItemInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunkInstance != null)
            worldItemBranch.keepTaken(chunkInstance, worldItemInstance);
    }

    public void recordItemOpened(WorldItemInstance worldItemInstance) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate());

        if (chunkInstance != null)
            worldItemBranch.keepOpened(chunkInstance, worldItemInstance);
    }

    public void applyItems(WorldHandle worldHandle, GlobeFrameStruct globeFrameStruct, SubChunkInstance[] subChunks) {
        worldItemBranch.lay(worldHandle, globeFrameStruct, subChunks);
    }

    public boolean isItemTaken(ChunkInstance chunkInstance, WorldItemStruct worldItemStruct) {
        return worldItemBranch.isTaken(chunkInstance, worldItemStruct);
    }

    public void applyDerivedItem(ChunkInstance chunkInstance, WorldItemStruct worldItemStruct) {
        worldItemBranch.layDerived(chunkInstance, worldItemStruct);
    }

    public ArpgObjectStruct buildItem(ItemInstance itemInstance) {
        return itemArpgBranch.buildItem(itemInstance);
    }

    public ItemInstance restoreItem(ArpgObjectStruct itemArpg) {
        return itemArpgBranch.restoreItem(itemArpg);
    }

    public long restoreLook(ArpgObjectStruct itemArpg, ItemDefinitionHandle itemDefinitionHandle) {
        return itemArpgBranch.restoreLook(itemArpg, itemDefinitionHandle);
    }

    public WorldPlacementStruct[] readStructurePlacements(WorldHandle worldHandle) {
        return placementSaveBranch.read(worldHandle);
    }

    public boolean writeStructurePlacements(WorldHandle worldHandle, WorldPlacementStruct[] placements) {

        keepUniverse();

        return placementSaveBranch.write(worldHandle, placements);
    }

    File resolveWorldDirectory(WorldHandle worldHandle) {
        return new File(worldDirectory, worldHandle.getWorldName());
    }

    // Memory \\

    public AwayLifeRecordInstance getActiveAwayLife() {
        return activeAwayLifeRecordInstance;
    }

    public long getEpoch() {
        return universeSaveBranch.readEpoch();
    }

    public void openWorld(WorldHandle worldHandle) {

        worldItemBranch.resolve(worldHandle);
        worldMemoryBranch.resolve(worldHandle);
    }

    public void leaveWorld(WorldHandle worldHandle) {

        chunkEditBranch.flush();
        worldItemBranch.flush();
        placementSaveBranch.keepBuilds(worldHandle, worldManager.getStructurePlacements(worldHandle));
        keepWorld(worldHandle);
    }

    public ObjectArrayList<CrimeRecordStruct> getCrimes(WorldHandle worldHandle) {
        return worldMemoryBranch.resolve(worldHandle).getCrimes();
    }

    public ObjectArrayList<EncounterRecordStruct> getEncounters(WorldHandle worldHandle) {
        return worldMemoryBranch.resolve(worldHandle).getEncounters();
    }

    public ObjectArrayList<RenownRecordStruct> getRenowns(WorldHandle worldHandle) {
        return worldMemoryBranch.resolve(worldHandle).getRenowns();
    }

    public ObjectArrayList<BountyRecordStruct> getBounties(WorldHandle worldHandle) {
        return worldMemoryBranch.resolve(worldHandle).getBounties();
    }

    public ObjectArrayList<HoldingRecordStruct> getHoldings(WorldHandle worldHandle) {
        return worldMemoryBranch.resolve(worldHandle).getHoldings();
    }

    public void addHolding(WorldHandle worldHandle, HoldingRecordStruct holdingRecordStruct) {
        worldMemoryBranch.resolve(worldHandle).addHolding(holdingRecordStruct);
    }

    public boolean isPlaceOwned(WorldHandle worldHandle, long placeIdentity) {
        return worldMemoryBranch.resolve(worldHandle).isPlaceOwned(placeIdentity);
    }

    public void recallBeing(EntityInstance entityInstance) {

        BeingMemoryStruct beingMemoryStruct = worldMemoryBranch.resolve(entityInstance.getWorldHandle())
                .getBeing(entityInstance.getConductHandle().getIdentity());

        if (beingMemoryStruct == null)
            return;

        double day = clockManager.getCalendarDay();

        for (Long2FloatMap.Entry entry : beingMemoryStruct.getRegards().long2FloatEntrySet()) {

            float regard = resolveRemembered(beingMemoryStruct, entry.getFloatValue(), day);

            if (regard != 0f)
                progressionManager.recallAffinity(entityInstance, entry.getLongKey(), regard);
        }

        for (Long2ObjectMap.Entry<String> entry : beingMemoryStruct.getCalledNames().long2ObjectEntrySet())
            if (remembersName(beingMemoryStruct, entry.getLongKey(), day))
                dialogueManager.recallCalledName(entityInstance, entry.getLongKey(), entry.getValue());
    }

    public void keepBeing(EntityInstance entityInstance) {

        WorldMemoryInstance worldMemoryInstance = worldMemoryBranch.resolve(entityInstance.getWorldHandle());
        long identity = entityInstance.getConductHandle().getIdentity();
        BeingMemoryStruct beingMemoryStruct = worldMemoryInstance.takeBeing(identity);

        beingMemoryStruct.getRegards().clear();
        beingMemoryStruct.getCalledNames().clear();
        beingMemoryStruct.setKeptDay(clockManager.getCalendarDay());

        for (Long2FloatMap.Entry entry : entityInstance.getConductHandle().getAffinities().long2FloatEntrySet())
            if (playerIdentities.contains(entry.getLongKey())
                    && Math.abs(entry.getFloatValue()) >= SaveSetting.WORLD_MEMORY_REGARD_FORGOTTEN)
                beingMemoryStruct.getRegards().put(entry.getLongKey(), entry.getFloatValue());

        for (Long2ObjectMap.Entry<String> entry : entityInstance.getDispositionHandle().getCalledNames()
                .long2ObjectEntrySet())
            if (playerIdentities.contains(entry.getLongKey()))
                beingMemoryStruct.getCalledNames().put(entry.getLongKey(), entry.getValue());

        if (beingMemoryStruct.isEmpty())
            worldMemoryInstance.dropBeing(identity);
    }

    private float resolveRemembered(BeingMemoryStruct beingMemoryStruct, float kept, double day) {

        double years = Math.max(0.0, (day - beingMemoryStruct.getKeptDay()) / clockManager.getDaysPerYear());
        double halfLife = SaveSetting.WORLD_MEMORY_REGARD_HALF_LIFE_YEARS * (1.0 + Math.abs(kept)
                / ProgressionSetting.AFFINITY_MAX * SaveSetting.WORLD_MEMORY_REGARD_KNOWN_SCALE);
        float remembered = (float) (kept * Math.pow(EngineSetting.HALF_DOUBLE, years / halfLife));

        return Math.abs(remembered) < SaveSetting.WORLD_MEMORY_REGARD_FORGOTTEN ? 0f : remembered;
    }

    private boolean remembersName(BeingMemoryStruct beingMemoryStruct, long otherIdentity, double day) {

        if (resolveRemembered(beingMemoryStruct, beingMemoryStruct.getRegards().get(otherIdentity), day) != 0f)
            return true;

        return day
                - beingMemoryStruct.getKeptDay() < SaveSetting.WORLD_MEMORY_NAME_KEPT_YEARS
                * clockManager.getDaysPerYear();
    }

    private void forgetFaded(WorldMemoryInstance worldMemoryInstance, double day) {

        double givenBefore = day - SaveSetting.WORLD_MEMORY_GIVEN_KEPT_YEARS * clockManager.getDaysPerYear();

        worldMemoryInstance.getGivenDays().values().removeIf(givenDay -> givenDay < givenBefore);

        worldMemoryInstance.getRemains().values().removeIf(remains -> {
            remains.removeIf(remainsRecordStruct -> remainsRecordStruct.getClearDay() <= day);
            return remains.isEmpty();
        });

        ObjectIterator<Long2ObjectMap.Entry<BeingMemoryStruct>> beings =
                worldMemoryInstance.getBeings().long2ObjectEntrySet().iterator();

        while (beings.hasNext()) {

            BeingMemoryStruct beingMemoryStruct = beings.next().getValue();
            ObjectIterator<Long2ObjectMap.Entry<String>> names =
                    beingMemoryStruct.getCalledNames().long2ObjectEntrySet().iterator();

            while (names.hasNext())
                if (!remembersName(beingMemoryStruct, names.next().getLongKey(), day))
                    names.remove();

            ObjectIterator<Long2FloatMap.Entry> regards =
                    beingMemoryStruct.getRegards().long2FloatEntrySet().iterator();

            while (regards.hasNext())
                if (resolveRemembered(beingMemoryStruct, regards.next().getFloatValue(), day) == 0f)
                    regards.remove();

            if (beingMemoryStruct.isEmpty())
                beings.remove();
        }
    }

    public void recordFallen(WorldHandle worldHandle, long identity, double day) {
        worldMemoryBranch.resolve(worldHandle).fall(identity, day);
    }

    public double getFallenDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getFallenDay(identity);
    }

    public void recordTaken(WorldHandle worldHandle, long identity, double day, double replacedDay) {
        worldMemoryBranch.resolve(worldHandle).take(identity, day, replacedDay);
    }

    public void recordGiven(WorldHandle worldHandle, long identity, double day) {
        worldMemoryBranch.resolve(worldHandle).give(identity, day);
    }

    public double getGivenDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getGivenDay(identity);
    }

    public void forgetTaken(WorldHandle worldHandle, long identity) {
        worldMemoryBranch.resolve(worldHandle).forgetTaken(identity);
    }

    public int getTillChange(WorldHandle worldHandle, long identity, double day) {
        return worldMemoryBranch.resolve(worldHandle).getTillChange(identity, day);
    }

    public void recordTill(WorldHandle worldHandle, long identity, int change, double untilDay) {
        worldMemoryBranch.resolve(worldHandle).changeTill(identity, change, untilDay);
    }

    public double getTakenDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getTakenDay(identity);
    }

    public double getReplacedDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getReplacedDay(identity);
    }

    public void tallyMaterial(WorldHandle worldHandle, long settlement, MaterialSource source, int amount) {
        worldMemoryBranch.resolve(worldHandle).tally(settlement, source, amount);
    }

    public int getMaterialTally(WorldHandle worldHandle, long settlement, MaterialSource source) {
        return worldMemoryBranch.resolve(worldHandle).getTally(settlement, source);
    }

    public void keepRemains(RemainsInstance remainsInstance, ChunkInstance chunkInstance) {
        worldMemoryBranch.resolve(chunkInstance.getWorldHandle()).addRemains(
                remainsArpgBranch.build(remainsInstance, chunkInstance));
    }

    public void noteRemains(RemainsInstance remainsInstance, ChunkInstance chunkInstance) {
        worldMemoryBranch.resolve(chunkInstance.getWorldHandle()).getNearRemains().add(
                remainsArpgBranch.build(remainsInstance, chunkInstance));
    }

    public void restoreRemains(ChunkInstance chunkInstance, ObjectArrayList<RemainsInstance> out) {

        ObjectArrayList<RemainsRecordStruct> records = worldMemoryBranch.resolve(chunkInstance.getWorldHandle())
                .takeRemains(SaveAxisUtility.resolveChunk(chunkInstance));

        if (records == null)
            return;

        for (int i = 0; i < records.size(); i++) {

            RemainsInstance remainsInstance = clockManager.getCalendarDay() < records.get(i).getClearDay()
                    ? remainsArpgBranch.restore(records.get(i), chunkInstance)
                    : null;

            if (remainsInstance != null)
                out.add(remainsInstance);
        }
    }

    public void foldVehicles(ChunkInstance chunkInstance) {
        vehicleSaveBranch.fold(chunkInstance);
    }

    public void unfoldVehicles(ChunkInstance chunkInstance) {
        vehicleSaveBranch.unfold(chunkInstance);
    }

    private void keepWorld(WorldHandle worldHandle) {

        WorldMemoryInstance worldMemoryInstance = worldMemoryBranch.resolve(worldHandle);

        npcManager.keepResidents();
        worldMemoryInstance.getNearRemains().clear();
        remainsManager.keepRemains(worldHandle);
        vehicleSaveBranch.keep(worldHandle);
        worldMemoryInstance.getUntoldCrimes().clear();
        npcManager.keepWitnesses(worldHandle, worldMemoryInstance.getUntoldCrimes());
        forgetFaded(worldMemoryInstance, clockManager.getCalendarDay());
        worldMemoryBranch.write(worldHandle);
        keepUniverse();
    }

    private void keepUniverse() {
        universeSaveBranch.write(clockManager.getClockHandle().getEpochStart());
    }

    // Library \\

    public ObjectArrayList<String> listLibrary(SaveLibrary library) {
        return librarySaveBranch.list(library);
    }

    public boolean hasLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.has(library, name);
    }

    public ArpgObjectStruct readLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.read(library, name);
    }

    public boolean writeLibraryEntry(SaveLibrary library, String name, ArpgObjectStruct arpg) {

        keepUniverse();

        return librarySaveBranch.write(library, name, arpg);
    }

    public boolean deleteLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.delete(library, name);
    }

    public File resolveLibraryFile(SaveLibrary library, String name) {
        return librarySaveBranch.resolveFile(library, name);
    }

    public File resolveLibraryDirectory(SaveLibrary library) {
        return librarySaveBranch.resolveDirectory(library);
    }

    // Utility \\

    private File getCharacterFile(String characterName) {
        return ArpgUtility.resolveFile(characterDirectory, characterName);
    }

    private String createCharacterName() {

        int characterNumber = EngineSetting.CHARACTER_NAME_FIRST_NUMBER;

        while (getCharacterFile(EngineSetting.CHARACTER_NAME_PREFIX + characterNumber).exists())
            characterNumber++;

        return EngineSetting.CHARACTER_NAME_PREFIX + characterNumber;
    }

    private String getLatestCharacterName() {

        ObjectArrayList<String> characterNames = getCharacterNames();

        return characterNames.isEmpty() ? null : characterNames.get(0);
    }

    private boolean isSaveWindow(WindowInstance windowInstance) {
        return windowInstance == windowManager.getMainWindow();
    }

    // Accessible \\

    public boolean isCharacterNameAvailable(String characterName) {
        return !getCharacterFile(characterName).exists();
    }

    public String getDefaultCharacterName() {
        return createCharacterName();
    }

    public ObjectArrayList<String> getCharacterNames() {

        ObjectArrayList<File> characterFiles = new ObjectArrayList<>();
        File[] files = characterDirectory.listFiles();

        if (files != null)
            for (File file : files)
                if (ArpgUtility.isArpgFile(file))
                    characterFiles.add(file);

        characterFiles.sort((first, second) -> Long.compare(second.lastModified(), first.lastModified()));

        ObjectArrayList<String> characterNames = new ObjectArrayList<>(characterFiles.size());

        for (int i = 0; i < characterFiles.size(); i++)
            characterNames.add(FileUtility.getFileName(characterFiles.get(i)));

        return characterNames;
    }
}

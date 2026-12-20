package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.savepipeline.worldmemory.BeingMemoryStruct;
import application.bootstrap.savepipeline.worldmemory.WorldMemoryStruct;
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
     * Owns the character saves and the world's. The game has one world to a
     * computer and every character is a player in it, so a world's own state,
     * the cells changed after generation and the structures players stood, is
     * kept once in the world's saves and shared by every character, apart
     * from the characters' own saves, and written whenever a character is.
     * So is the world's memory, what the players changed that code would
     * otherwise derive, and nothing else: the moment of real time its clock
     * counts from, so time passes there while no one plays, each being's
     * regard for every character of the world and the name it calls one that
     * asked, kept as the being leaves the world and laid back over it as it
     * comes in again, and the day each being fell that no trace of its life
     * holds, which every trace of its life then ends it on. What beings do
     * among themselves is derived afresh every time and never kept. The libraries a player keeps
     * (ships, structures, designs) are kept beside them, shared by every
     * character in the same way.
     * Creates, continues, loads and closes characters, writing the active one
     * when it is created, replaced or its context tears down. Only the main
     * window writes saves, and an unreadable save is logged and left
     * untouched. A character is known to the world by the identity its name
     * gives it; until saves carry progression, a loaded character starts its
     * progression afresh under that identity, alive and whole, and lives out
     * the time since it was last seen through AwayLifeManager: it may not have
     * lived through it, or it is found where the life it made while away
     * stands, its record kept in its save. A being's look
     * — its body, appearance and gear, without its place — is captured and
     * applied by the same branches, so a copy of any being looks just as it
     * does.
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
    private WorldItemBranch worldItemBranch;
    private WorldStreamManager worldStreamManager;
    private ClockManager clockManager;
    private WorldManager worldManager;
    private NpcManager npcManager;
    private AwayLifeManager awayLifeManager;

    // Directory
    private File characterDirectory;
    private File worldDirectory;

    // Active
    private String activeCharacterName;
    private AwayLifeRecordInstance activeAwayLifeRecordInstance;
    private AwayLifeRecordInstance restoredAwayLifeRecordInstance;

    // Players — the identity of every character of the world, the only beings a being's regard is kept for
    private LongOpenHashSet playerIdentities;

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.itemArpgBranch = create(ItemArpgBranch.class);
        this.playerSaveBranch = create(PlayerSaveBranch.class);
        this.playerRestoreBranch = create(PlayerRestoreBranch.class);
        this.chunkEditBranch = create(ChunkEditBranch.class);
        this.placementSaveBranch = create(PlacementSaveBranch.class);
        this.librarySaveBranch = create(LibrarySaveBranch.class);
        this.worldMemoryBranch = create(WorldMemoryBranch.class);
        this.worldItemBranch = create(WorldItemBranch.class);

        // Directory
        this.characterDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + "/" + EngineSetting.CHARACTER_SAVE_DIRECTORY);
        this.worldDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + "/" + EngineSetting.WORLD_SAVE_DIRECTORY);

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
        this.awayLifeManager = get(AwayLifeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void awake() {

        ObjectArrayList<String> characterNames = getCharacterNames();

        for (int i = 0; i < characterNames.size(); i++)
            playerIdentities.add(IdentityUtility.fromName(characterNames.get(i)));
    }

    // Management \\

    public void newCharacter(WindowInstance window) {
        closeCharacter(window);
        playerManager.rerollPlayerForWindow(window.getWindowID());
    }

    public void closeCharacter(WindowInstance window) {

        saveCharacter(window);

        if (!isSaveWindow(window))
            return;

        this.activeCharacterName = null;
        activeAwayLifeRecordInstance.reset();
    }

    public boolean createCharacter(WindowInstance window, String characterName) {

        if (!isSaveWindow(window))
            return true;

        if (!isCharacterNameAvailable(characterName))
            return false;

        activateCharacter(window, characterName);
        return true;
    }

    public boolean continueCharacter(WindowInstance window) {

        String characterName = getLatestCharacterName();

        return characterName != null && loadCharacter(window, characterName);
    }

    public boolean loadCharacter(WindowInstance window, String characterName) {

        File characterFile = getCharacterFile(characterName);

        if (!characterFile.isFile()) {
            errorLog("Character '" + characterName + "' no longer exists: " + characterFile.getAbsolutePath());
            return false;
        }

        saveCharacter(window);

        if (!restore(window, characterFile))
            return false;

        if (isSaveWindow(window)) {
            activeAwayLifeRecordInstance.copyFrom(restoredAwayLifeRecordInstance);
            activateCharacter(window, characterName);
        }

        return true;
    }

    public void saveCharacter(WindowInstance window) {

        if (!isSaveWindow(window))
            return;

        chunkEditBranch.flush();
        worldItemBranch.flush();
        keepWorld(worldManager.getActiveWorld());

        if (activeCharacterName == null)
            return;

        activeAwayLifeRecordInstance.see(clockManager.getCalendarDay());
        playerSaveBranch.save(
                getCharacterFile(activeCharacterName),
                playerManager.getPlayerForWindow(window.getWindowID()),
                activeAwayLifeRecordInstance);
    }

    private void activateCharacter(WindowInstance window, String characterName) {

        this.activeCharacterName = characterName;
        playerIdentities.add(IdentityUtility.fromName(characterName));

        progressionManager.identify(
                playerManager.getPlayerForWindow(window.getWindowID()),
                IdentityUtility.fromName(characterName));
        saveCharacter(window);
    }

    // Load \\

    private boolean restore(WindowInstance window, File characterFile) {

        int windowID = window.getWindowID();
        EntityInstance player = playerManager.getPlayerForWindow(windowID);
        ArpgObjectStruct characterArpg = ArpgUtility.tryLoadObject(characterFile);

        progressionManager.resetBeing(player, IdentityUtility.fromName(FileUtility.getFileName(characterFile)));
        dialogueManager.nameBeing(player, FileUtility.getFileName(characterFile));

        if (characterArpg != null && playerRestoreBranch.restore(characterArpg, player, restoredAwayLifeRecordInstance)) {

            if (isSaveWindow(window) && !awayLifeManager.resume(player, restoredAwayLifeRecordInstance))
                player.getStatisticsHandle().setDefeated(true);

            playerManager.verifyPlayerPositionForWindow(windowID);
            return true;
        }

        errorLog("Character '" + FileUtility.getFileName(characterFile)
                + "' is unreadable, malformed, or no longer matches the game and was skipped: "
                + characterFile.getAbsolutePath());
        return false;
    }

    // Look \\

    public ArpgObjectStruct captureLook(EntityInstance entity) {
        return playerSaveBranch.buildLook(entity);
    }

    // False, changing nothing, when the look no longer matches the being or the game
    public boolean applyLook(ArpgObjectStruct lookArpg, EntityInstance entity) {
        return playerRestoreBranch.restoreLook(lookArpg, entity);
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

    private boolean isSaveWindow(WindowInstance window) {
        return window == windowManager.getMainWindow();
    }

    // World \\

    // Under the chunk's lock — a cell of a loaded chunk changed after generation, with what stood there before, kept
    // in its world's saves when the game next saves
    public void recordCell(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            short priorBlockID,
            int priorMask,
            short priorCoverage) {
        chunkEditBranch.recordCell(chunk, subChunkY, packedXYZ, priorBlockID, priorMask, priorCoverage);
    }

    // Under the chunk's lock — a changed cell of a loaded chunk given back as generation stood it; false when it is
    // not changed or what stood there is not known
    public boolean restoreCell(ChunkInstance chunk, int subChunkY, int packedXYZ) {
        return chunkEditBranch.restoreCell(chunk, subChunkY, packedXYZ);
    }

    // Every changed cell of a loaded chunk that can be given back, each packed through ChunkEditCellUtility in the
    // chunk's own axes
    public void collectRestorable(ChunkInstance chunk, IntArrayList out) {
        chunkEditBranch.collectRestorable(chunk, out);
    }

    // Any thread, under the chunk's lock — every cell the world's saves keep changed laid back over a chunk generated
    public void applyEdits(WorldHandle worldHandle, GlobeFrameStruct frame, SubChunkInstance[] subChunks) {
        chunkEditBranch.applyEdits(worldHandle, frame, subChunks);
    }

    // Main thread — an item set down in play kept in its world's saves until someone takes it, or set back where
    // generation stood it, its taking forgotten
    public void recordItemPlaced(WorldItemInstance item) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(item.getChunkCoordinate());

        if (chunk != null)
            worldItemBranch.keepPlaced(chunk, item);
    }

    // Main thread — an item a player took up out of the world: one generation stood kept as taken, one set down in
    // play forgotten
    public void recordItemTaken(WorldItemInstance item) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(item.getChunkCoordinate());

        if (chunk != null)
            worldItemBranch.keepTaken(chunk, item);
    }

    // Main thread — an item whose real item was just made, kept from it from now on as a player changes what it holds
    public void recordItemOpened(WorldItemInstance item) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(item.getChunkCoordinate());

        if (chunk != null)
            worldItemBranch.keepOpened(chunk, item);
    }

    // Any thread, under the chunk's lock — every item the world's saves keep changed laid back over a chunk generated
    public void applyItems(WorldHandle worldHandle, GlobeFrameStruct frame, SubChunkInstance[] subChunks) {
        worldItemBranch.lay(worldHandle, frame, subChunks);
    }

    // Main thread — what a player left changed in a thing a household stands laid over it as it comes to stand
    public void applyDerivedItem(ChunkInstance chunk, WorldItemStruct struct) {
        worldItemBranch.layDerived(chunk, struct);
    }

    // A real item as the saves keep it, the one way the world's items and a character's equipment are kept
    public ArpgObjectStruct buildItem(ItemInstance itemInstance) {
        return itemArpgBranch.buildItem(itemInstance);
    }

    // A real item made again as the saves kept it, none when it no longer exists
    public ItemInstance restoreItem(ArpgObjectStruct itemArpg) {
        return itemArpgBranch.restoreItem(itemArpg);
    }

    public WorldPlacementStruct[] readStructurePlacements(WorldHandle worldHandle) {
        return placementSaveBranch.read(worldHandle);
    }

    public boolean writeStructurePlacements(WorldHandle worldHandle, WorldPlacementStruct[] placements) {
        return placementSaveBranch.write(worldHandle, placements);
    }

    File resolveWorldDirectory(WorldHandle worldHandle) {
        return new File(worldDirectory, worldHandle.getWorldName());
    }

    // Memory \\

    // The life the character being played made while away, as its save keeps it
    public AwayLifeRecordInstance getActiveAwayLife() {
        return activeAwayLifeRecordInstance;
    }

    // The moment of real time a world's clock counts from, WORLD_EPOCH_NONE when its saves keep none
    public long getWorldEpoch(WorldHandle worldHandle) {
        worldItemBranch.resolve(worldHandle);
        return worldMemoryBranch.resolve(worldHandle).getEpoch();
    }

    // What play last left a being coming into its world at laid back over it, as much as it still remembers after
    // the time passed since: its regards and the names it calls others by
    public void recallBeing(EntityInstance entity) {

        BeingMemoryStruct being = worldMemoryBranch.resolve(entity.getWorldHandle())
                .getBeing(entity.getConductHandle().getIdentity());

        if (being == null)
            return;

        double day = clockManager.getCalendarDay();

        for (Long2FloatMap.Entry entry : being.getRegards().long2FloatEntrySet()) {

            float regard = resolveRemembered(being, entry.getFloatValue(), day);

            if (regard != 0f)
                progressionManager.recallAffinity(entity, entry.getLongKey(), regard);
        }

        for (Long2ObjectMap.Entry<String> entry : being.getCalledNames().long2ObjectEntrySet())
            if (remembersName(being, entry.getLongKey(), day))
                dialogueManager.recallCalledName(entity, entry.getLongKey(), entry.getValue());
    }

    // What the players have left a being at kept as it leaves the world, in place of whatever was kept before, with
    // the day: its regard for each character and the name it calls each that asked
    public void keepBeing(EntityInstance entity) {

        WorldMemoryStruct memory = worldMemoryBranch.resolve(entity.getWorldHandle());
        long identity = entity.getConductHandle().getIdentity();
        BeingMemoryStruct being = memory.takeBeing(identity);

        being.getRegards().clear();
        being.getCalledNames().clear();
        being.setKeptDay(clockManager.getCalendarDay());

        for (Long2FloatMap.Entry entry : entity.getConductHandle().getAffinities().long2FloatEntrySet())
            if (playerIdentities.contains(entry.getLongKey())
                    && Math.abs(entry.getFloatValue()) >= EngineSetting.WORLD_MEMORY_REGARD_FORGOTTEN)
                being.getRegards().put(entry.getLongKey(), entry.getFloatValue());

        for (Long2ObjectMap.Entry<String> entry : entity.getDispositionHandle().getCalledNames().long2ObjectEntrySet())
            if (playerIdentities.contains(entry.getLongKey()))
                being.getCalledNames().put(entry.getLongKey(), entry.getValue());

        if (being.isEmpty())
            memory.dropBeing(identity);
    }

    // How much of a regard kept on a day a being still holds on another, worked out from the years since: half gone
    // every half life, which the stronger the regard the longer it is, and none once below forgetting
    private float resolveRemembered(BeingMemoryStruct being, float kept, double day) {

        double years = Math.max(0.0, (day - being.getKeptDay()) / clockManager.getDaysPerYear());
        double halfLife = EngineSetting.WORLD_MEMORY_REGARD_HALF_LIFE_YEARS
                * (1.0 + Math.abs(kept) / ProgressionSetting.AFFINITY_MAX * EngineSetting.WORLD_MEMORY_REGARD_KNOWN_SCALE);
        float remembered = (float) (kept * Math.pow(0.5, years / halfLife));

        return Math.abs(remembered) < EngineSetting.WORLD_MEMORY_REGARD_FORGOTTEN ? 0f : remembered;
    }

    // True while a being still calls another by the name it was asked to on a day: while it remembers the other at
    // all, or for some years after
    private boolean remembersName(BeingMemoryStruct being, long otherIdentity, double day) {

        if (resolveRemembered(being, being.getRegards().get(otherIdentity), day) != 0f)
            return true;

        return day - being.getKeptDay() < EngineSetting.WORLD_MEMORY_NAME_KEPT_YEARS * clockManager.getDaysPerYear();
    }

    // Every regard and name kept that its being has forgotten by a day let go, and every being left with none
    private void forgetFaded(WorldMemoryStruct memory, double day) {

        ObjectIterator<Long2ObjectMap.Entry<BeingMemoryStruct>> beings =
                memory.getBeings().long2ObjectEntrySet().iterator();

        while (beings.hasNext()) {

            BeingMemoryStruct being = beings.next().getValue();
            ObjectIterator<Long2ObjectMap.Entry<String>> names =
                    being.getCalledNames().long2ObjectEntrySet().iterator();

            while (names.hasNext())
                if (!remembersName(being, names.next().getLongKey(), day))
                    names.remove();

            ObjectIterator<Long2FloatMap.Entry> regards = being.getRegards().long2FloatEntrySet().iterator();

            while (regards.hasNext())
                if (resolveRemembered(being, regards.next().getFloatValue(), day) == 0f)
                    regards.remove();

            if (being.isEmpty())
                beings.remove();
        }
    }

    // A being fallen on a day no trace of its life held, every trace of its life ending it then
    public void recordFallen(WorldHandle worldHandle, long identity, double day) {
        worldMemoryBranch.resolve(worldHandle).fall(identity, day);
    }

    // The day a being fell by a blow, WORLD_MEMORY_NEVER_FALLEN when it never did
    public double getFallenDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getFallenDay(identity);
    }

    // A thing a household keeps taken by a player on a day, its household having another in its place from a later
    // one — what the player did, kept until the later day has passed
    public void recordTaken(WorldHandle worldHandle, long identity, double day, double replacedDay) {
        worldMemoryBranch.resolve(worldHandle).take(identity, day, replacedDay);
    }

    // A taking whose replacement has come forgotten, the thing derived again as its household keeps it
    public void forgetTaken(WorldHandle worldHandle, long identity) {
        worldMemoryBranch.resolve(worldHandle).forgetTaken(identity);
    }

    // The day a player last took a thing, WORLD_MEMORY_NEVER_TAKEN when none ever did
    public double getTakenDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getTakenDay(identity);
    }

    // The day its household has another in its place, WORLD_MEMORY_NEVER_TAKEN when none was ever taken
    public double getReplacedDay(WorldHandle worldHandle, long identity) {
        return worldMemoryBranch.resolve(worldHandle).getReplacedDay(identity);
    }

    // Any thread — so many blocks' worth of a source of material a settlement used mending what players broke, kept in
    // its world's memory
    public void tallyMaterial(WorldHandle worldHandle, long settlement, MaterialSource source, int amount) {
        worldMemoryBranch.resolve(worldHandle).tally(settlement, source, amount);
    }

    // Any thread — how many blocks' worth of a source of material a settlement has used
    public int getMaterialTally(WorldHandle worldHandle, long settlement, MaterialSource source) {
        return worldMemoryBranch.resolve(worldHandle).getTally(settlement, source);
    }

    // Every being in the world kept, and the world's memory written with the moment its clock counts from
    private void keepWorld(WorldHandle worldHandle) {

        WorldMemoryStruct memory = worldMemoryBranch.resolve(worldHandle);

        npcManager.keepResidents();
        forgetFaded(memory, clockManager.getCalendarDay());
        memory.setEpoch(clockManager.getClockHandle().getWorldEpochStart());
        worldMemoryBranch.write(worldHandle);
    }

    // Library \\

    // Every entry a library keeps, by resource name, sorted
    public ObjectArrayList<String> listLibrary(SaveLibrary library) {
        return librarySaveBranch.list(library);
    }

    public boolean hasLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.has(library, name);
    }

    // An entry as it is kept, null when the library holds none of the name or it cannot be read
    public ArpgObjectStruct readLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.read(library, name);
    }

    public boolean writeLibraryEntry(SaveLibrary library, String name, ArpgObjectStruct arpg) {
        return librarySaveBranch.write(library, name, arpg);
    }

    // False when the entry stays
    public boolean deleteLibraryEntry(SaveLibrary library, String name) {
        return librarySaveBranch.delete(library, name);
    }

    // The file an entry is kept in, to name it
    public File resolveLibraryFile(SaveLibrary library, String name) {
        return librarySaveBranch.resolveFile(library, name);
    }

    // The library's folder, for the files of other kinds a library keeps beside its entries
    public File resolveLibraryDirectory(SaveLibrary library) {
        return librarySaveBranch.resolveDirectory(library);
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
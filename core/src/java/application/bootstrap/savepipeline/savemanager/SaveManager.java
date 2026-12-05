package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SaveManager extends ManagerPackage {

    /*
     * Owns the character saves and the world's. The game has one world to a
     * computer and every character is a player in it, so a world's own state,
     * the cells changed after generation and the structures players stood, is
     * kept once in the world's saves and shared by every character, apart
     * from the characters' own saves, and written whenever a character is.
     * The libraries a player keeps (ships, structures, designs) are kept
     * beside them, shared by every character in the same way.
     * Creates, continues, loads and closes characters, writing the active one
     * when it is created, replaced or its context tears down. Only the main
     * window writes saves, and an unreadable save is logged and left
     * untouched. A character is known to the world by the identity its name
     * gives it; until saves carry progression, a loaded character starts its
     * progression afresh under that identity, alive and whole. A being's look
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
    private ChunkEditBranch chunkEditBranch;
    private PlacementSaveBranch placementSaveBranch;
    private LibrarySaveBranch librarySaveBranch;

    // Directory
    private File characterDirectory;
    private File worldDirectory;

    // Active
    private String activeCharacterName;

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.playerSaveBranch = create(PlayerSaveBranch.class);
        this.playerRestoreBranch = create(PlayerRestoreBranch.class);
        this.chunkEditBranch = create(ChunkEditBranch.class);
        this.placementSaveBranch = create(PlacementSaveBranch.class);
        this.librarySaveBranch = create(LibrarySaveBranch.class);

        // Directory
        this.characterDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + "/" + EngineSetting.CHARACTER_SAVE_DIRECTORY);
        this.worldDirectory = new File(
                internal.path,
                EngineSetting.SAVE_DIRECTORY + "/" + EngineSetting.WORLD_SAVE_DIRECTORY);
    }

    @Override
    protected void get() {
        this.windowManager = get(WindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.dialogueManager = get(DialogueManager.class);
    }

    // Management \\

    public void newCharacter(WindowInstance window) {
        closeCharacter(window);
        playerManager.rerollPlayerForWindow(window.getWindowID());
    }

    public void closeCharacter(WindowInstance window) {

        saveCharacter(window);

        if (isSaveWindow(window))
            this.activeCharacterName = null;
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

        if (isSaveWindow(window))
            activateCharacter(window, characterName);

        return true;
    }

    public void saveCharacter(WindowInstance window) {

        if (!isSaveWindow(window))
            return;

        chunkEditBranch.flush();

        if (activeCharacterName == null)
            return;

        playerSaveBranch.save(
                getCharacterFile(activeCharacterName),
                playerManager.getPlayerForWindow(window.getWindowID()));
    }

    private void activateCharacter(WindowInstance window, String characterName) {

        this.activeCharacterName = characterName;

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

        if (characterArpg != null && playerRestoreBranch.restore(characterArpg, player)) {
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

    public WorldPlacementStruct[] readStructurePlacements(WorldHandle worldHandle) {
        return placementSaveBranch.read(worldHandle);
    }

    public boolean writeStructurePlacements(WorldHandle worldHandle, WorldPlacementStruct[] placements) {
        return placementSaveBranch.write(worldHandle, placements);
    }

    File resolveWorldDirectory(WorldHandle worldHandle) {
        return new File(worldDirectory, worldHandle.getWorldName());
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
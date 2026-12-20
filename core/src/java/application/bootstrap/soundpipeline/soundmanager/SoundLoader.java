package application.bootstrap.soundpipeline.soundmanager;

import java.io.File;

import application.bootstrap.soundpipeline.sound.SoundBuildStruct;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SoundLoader extends LoaderPackage {

    /*
     * Scans the sound directory for every Ogg Vorbis file and maps each name to its file; a companion ARPG file beside
     * a sound is read by the builder, never mapped itself, and any other file is refused, so every sound the game holds
     * is in the one format. Nothing loads at bootstrap: a sound loads the first time it is asked for. The loader
     * persists for that, loading a sound at once when asked by name, or reading it at once and decoding it on the
     * general thread when asked while the game runs, uploading it the frame the decode lands. A tool that lists every
     * sound asks for all but the instrument samples, under SOUND_NOTE_PATH, which load when their note set plays.
     */

    // Internal
    private File root;
    private SoundManager soundManager;
    private SoundBuilder internalSoundBuilder;
    private ThreadHandle threadHandle;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> resourceName2File;

    // Pending
    private ObjectArrayList<SoundBuildStruct> pendingBuilds;
    private Object2ObjectOpenHashMap<String, SoundBuildStruct> soundName2PendingBuild;

    // Internal \\

    @Override
    protected void create() {

        // Pending
        this.pendingBuilds = new ObjectArrayList<>();
        this.soundName2PendingBuild = new Object2ObjectOpenHashMap<>();

        this.internalSoundBuilder = create(SoundBuilder.class);
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SOUND_PATH);
        this.resourceName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Sound root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root)) {

            if (ArpgUtility.isArpgFile(file))
                continue;

            if (!FileUtility.getExtension(file).equals(EngineSetting.SOUND_FILE_EXTENSION))
                throwException("Sound file '" + file.getAbsolutePath() + "' is not an Ogg Vorbis file. Every sound "
                        + "under '" + EngineSetting.SOUND_PATH + "' is a '." + EngineSetting.SOUND_FILE_EXTENSION
                        + "' file; convert it and remove the original.");

            String soundName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            resourceName2File.put(soundName, file);
        }
    }

    @Override
    protected boolean persists() {
        return true;
    }

    // Load \\

    @Override
    protected void load(File file) {
        soundManager.addSound(internalSoundBuilder.build(file, root));
    }

    // On-Demand \\

    boolean hasFile(String soundName) {
        return resourceName2File.containsKey(soundName);
    }

    void request(String soundName) {

        SoundBuildStruct pendingSoundBuildStruct = soundName2PendingBuild.get(soundName);

        if (pendingSoundBuildStruct != null) {
            pendingSoundBuildStruct.awaitDecoded();
            finishPending(pendingBuilds.indexOf(pendingSoundBuildStruct));
            return;
        }

        File file = resourceName2File.get(soundName);

        if (file == null)
            throwException("On-demand sound load failed — no file found for: \"" + soundName + "\"");

        request(file);
    }

    int requestAsync(String soundName) {

        if (soundManager.hasSound(soundName))
            return soundManager.getSoundIDFromSoundName(soundName);

        SoundBuildStruct pendingSoundBuildStruct = soundName2PendingBuild.get(soundName);

        if (pendingSoundBuildStruct != null)
            return pendingSoundBuildStruct.getSoundID();

        File file = resourceName2File.get(soundName);

        if (file == null)
            return EngineSetting.INDEX_NOT_FOUND;

        SoundBuildStruct soundBuildStruct = internalSoundBuilder.read(file, root);

        pendingBuilds.add(soundBuildStruct);
        soundName2PendingBuild.put(soundName, soundBuildStruct);
        soundBuildStruct
                .setDecodeFuture(executeAsync(threadHandle, () -> internalSoundBuilder.decode(soundBuildStruct)));

        return soundBuildStruct.getSoundID();
    }

    void requestEveryAsync() {
        for (String soundName : resourceName2File.keySet())
            if (!isNoteSample(soundName))
                requestAsync(soundName);
    }

    // Update \\

    @Override
    protected void update() {
        for (int i = pendingBuilds.size() - 1; i >= 0; i--) {

            SoundBuildStruct soundBuildStruct = pendingBuilds.get(i);

            if (soundBuildStruct.isDecoded())
                finishPending(i);
        }
    }

    private void finishPending(int index) {

        SoundBuildStruct soundBuildStruct = pendingBuilds.get(index);

        pendingBuilds.set(index, pendingBuilds.get(pendingBuilds.size() - 1));
        pendingBuilds.remove(pendingBuilds.size() - 1);
        soundName2PendingBuild.remove(soundBuildStruct.getSoundName());
        soundManager.addSound(internalSoundBuilder.finish(soundBuildStruct));
    }

    // Utility \\

    private boolean isNoteSample(String soundName) {
        return soundName.startsWith(EngineSetting.SOUND_NOTE_PATH + EngineSetting.PATH_SEPARATOR);
    }
}

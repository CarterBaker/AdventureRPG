package application.bootstrap.musicpipeline.songmanager;

import java.io.File;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SongLoader extends LoaderPackage {

    /*
     * Scans the song ARPG directory, when there is one, and remembers every file by name, queueing none: a song loads
     * only when something names it — a song clip of another song, a player, a tool — at bootstrap or while the game
     * runs, so the loader persists for the engine lifetime.
     */

    // Internal
    private File root;
    private SongManager songManager;
    private SongBuilder internalSongBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> songName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(MusicSetting.SONG_PATH);
        this.songName2File = new Object2ObjectOpenHashMap<>();

        if (!root.isDirectory())
            return;

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            songName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
    }

    @Override
    protected void create() {
        this.internalSongBuilder = create(SongBuilder.class);
    }

    @Override
    protected void get() {
        this.songManager = get(SongManager.class);
    }

    @Override
    protected boolean persists() {
        return true;
    }

    // Load \\

    @Override
    protected void load(File file) {

        String songName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        SongHandle songHandle = internalSongBuilder.build(file, songName);

        if (songHandle == null)
            throwException("Failed to build song from: " + file.getAbsolutePath());

        songManager.addSong(songHandle);
    }

    // On-Demand \\

    void request(String songName) {

        File file = songName2File.get(songName);

        if (file == null)
            throwException("On-demand song load failed — not found in scan registry: \"" + songName + "\"");

        request(file);
    }

    boolean hasFile(String songName) {
        return songName2File.containsKey(songName);
    }

    void collectNames(ObjectArrayList<String> songNames) {

        songNames.addAll(songName2File.keySet());
        songNames.sort(null);
    }
}

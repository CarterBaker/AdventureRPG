package application.bootstrap.menupipeline.menueventsmanager.menus.music;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.performance.PerformanceInstance;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongCursorStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.song.SongHandle;
import application.bootstrap.musicpipeline.songmanager.SongManager;
import application.bootstrap.musicpipeline.util.SongFlattenUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SongbookBranch extends BranchPackage {

    /*
     * Handles the Songbook, opened over play mode by InstrumentSystem. It
     * lists the shipped songs by their display names under Songs and the
     * player's MIDI files, newest first, under My Songs, each with a notice
     * when it has none. Choosing a song lists its parts, the lanes that sound
     * notes; choosing a part plays it on the instrument in hand through the
     * performance and closes the menu. A player's song is read when it is
     * chosen and let go once its part plays or the list goes back, the play
     * holding it for itself while it sounds. Stop ends the song playing, Back
     * steps from the parts to the songs and from the songs out of the menu.
     */

    // Internal
    private MenuManager menuManager;
    private SongManager songManager;

    // Session
    private MenuInstance songbookMenuInstance;
    private PerformanceInstance performanceInstance;

    // Songs
    private ObjectArrayList<String> songNames;
    private ObjectArrayList<String> userSongNames;

    // Parts
    private SongHandle chosenSongHandle;
    private IntArrayList partLanes;
    private ObjectArrayList<SongCursorStruct> cursors;

    // Internal \\

    @Override
    protected void create() {

        // Songs
        this.songNames = new ObjectArrayList<>();
        this.userSongNames = new ObjectArrayList<>();

        // Parts
        this.partLanes = new IntArrayList();
        this.cursors = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.songManager = get(SongManager.class);
    }

    // Open / Close \\

    public void openMenu(PerformanceInstance performanceInstance, WindowInstance windowInstance) {

        if (songbookMenuInstance != null)
            return;

        this.performanceInstance = performanceInstance;
        this.songbookMenuInstance = menuManager.openMenu(MusicSetting.MENU_SONGBOOK, windowInstance);
        populateSongs();
    }

    public void closeMenu() {

        if (songbookMenuInstance == null)
            return;

        releaseChosenSong();
        this.songbookMenuInstance = menuManager.closeMenu(songbookMenuInstance);
        this.performanceInstance = null;
    }

    public void goBack() {

        if (chosenSongHandle == null) {
            closeMenu();
            return;
        }

        releaseChosenSong();
        populateSongs();
    }

    // Songs \\

    public void chooseSong(String index) {

        int row = Integer.parseInt(index);
        SongHandle songHandle = row < songNames.size()
                ? songManager.getSongHandleFromSongName(songNames.get(row))
                : songManager.loadUserSong(userSongNames.get(row - songNames.size()));

        if (songHandle == null)
            return;

        this.chosenSongHandle = songHandle;
        populateParts();
    }

    public void choosePart(String lane) {

        int partLane = Integer.parseInt(lane);

        if (chosenSongHandle.isUserSong())
            performanceInstance.playUserSong(chosenSongHandle.getSongName(), partLane);
        else
            performanceInstance.playSong(chosenSongHandle.getSongID(), partLane);

        closeMenu();
    }

    public void stopSong() {
        performanceInstance.stopSong();
    }

    private void releaseChosenSong() {

        if (chosenSongHandle != null && chosenSongHandle.isUserSong())
            songManager.releaseUserSong(chosenSongHandle);

        this.chosenSongHandle = null;
    }

    // Lists \\

    private void populateSongs() {

        menuManager.ejectAll(songbookMenuInstance, MusicSetting.ENTRY_SONGBOOK_LIST);
        songbookMenuInstance.getEntryPoint(
                MusicSetting.ENTRY_SONGBOOK_TITLE).setFontText(MusicSetting.SONGBOOK_TITLE);

        songNames.clear();
        songManager.collectSongNames(songNames);
        userSongNames.clear();
        userSongNames.addAll(songManager.getUserSongNames());

        injectSection(MusicSetting.SONGBOOK_SECTION_SONGS);

        if (songNames.isEmpty())
            injectEmptyNotice(MusicSetting.SONGBOOK_EMPTY_SONGS);

        for (int i = 0; i < songNames.size(); i++)
            injectRow(MusicSetting.MENU_SONGBOOK_SONG_ROW, MusicSetting.ELEMENT_SONGBOOK_SONG_ROW_LABEL, i,
                    songManager.getSongHandleFromSongName(songNames.get(i)).getDisplayName());

        injectSection(MusicSetting.SONGBOOK_SECTION_USER_SONGS);

        if (userSongNames.isEmpty())
            injectEmptyNotice(MusicSetting.SONGBOOK_EMPTY_USER_SONGS);

        for (int i = 0; i < userSongNames.size(); i++)
            injectRow(MusicSetting.MENU_SONGBOOK_SONG_ROW, MusicSetting.ELEMENT_SONGBOOK_SONG_ROW_LABEL,
                    songNames.size() + i, userSongNames.get(i));
    }

    private void populateParts() {

        SongData songData = chosenSongHandle.getSongData();

        menuManager.ejectAll(songbookMenuInstance, MusicSetting.ENTRY_SONGBOOK_LIST);
        songbookMenuInstance.getEntryPoint(
                MusicSetting.ENTRY_SONGBOOK_TITLE).setFontText(chosenSongHandle.getDisplayName());
        injectSection(MusicSetting.SONGBOOK_SECTION_PARTS);
        collectPartLanes(songData);

        if (partLanes.isEmpty())
            injectEmptyNotice(MusicSetting.SONGBOOK_EMPTY_PARTS);

        for (int i = 0; i < partLanes.size(); i++) {

            int lane = partLanes.getInt(i);
            String laneName = songData.getLane(lane).getName();

            injectRow(MusicSetting.MENU_SONGBOOK_PART_ROW, MusicSetting.ELEMENT_SONGBOOK_PART_ROW_LABEL, lane,
                    laneName.isEmpty() ? String.format(MusicSetting.SONGBOOK_PART_FORMAT, lane + 1) : laneName);
        }
    }

    private void collectPartLanes(SongData songData) {

        int cursorCount = SongFlattenUtility.flatten(songData, MusicSetting.SONG_LANE_ALL, cursors);

        partLanes.clear();

        for (int i = 0; i < cursorCount; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            if (songCursorStruct.getKind() == SongClipKind.NOTES && soundsNote(songCursorStruct)
                    && !partLanes.contains(songCursorStruct.getLane()))
                partLanes.add(songCursorStruct.getLane());
        }

        partLanes.sort(null);
    }

    private boolean soundsNote(SongCursorStruct songCursorStruct) {

        for (int note = 0; note < songCursorStruct.getClip().getNoteCount(); note++)
            if (songCursorStruct.playsNote(note))
                return true;

        return false;
    }

    // Rows \\

    private void injectSection(String title) {
        menuManager.inject(
                songbookMenuInstance, MusicSetting.ENTRY_SONGBOOK_LIST, MusicSetting.MENU_SONGBOOK_SECTION,
                section -> section.setFontText(title));
    }

    private void injectEmptyNotice(String text) {
        menuManager.inject(
                songbookMenuInstance, MusicSetting.ENTRY_SONGBOOK_LIST, MusicSetting.MENU_SONGBOOK_EMPTY_NOTICE,
                notice -> notice.setFontText(text));
    }

    private void injectRow(String template, String labelID, int index, String text) {
        menuManager.inject(songbookMenuInstance, MusicSetting.ENTRY_SONGBOOK_LIST, template,
                row -> {
                    row.setActionArgOverride(Integer.toString(index));

                    ElementInstance labelElementInstance = row.findChildById(labelID);

                    if (labelElementInstance != null)
                        labelElementInstance.setFontText(text);
                });
    }

    // Accessible \\

    public boolean isOpen() {
        return songbookMenuInstance != null;
    }
}

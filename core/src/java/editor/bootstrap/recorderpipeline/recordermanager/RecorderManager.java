package editor.bootstrap.recorderpipeline.recordermanager;

import java.io.File;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import application.bootstrap.musicpipeline.util.SongArpgUtility;
import application.bootstrap.musicpipeline.util.SongMidiUtility;
import application.bootstrap.renderpipeline.photofilter.PhotoFilterHandle;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveKind;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveProperty;
import editor.bootstrap.recorderpipeline.recording.RecorderDragKind;
import editor.bootstrap.recorderpipeline.recording.RecorderExportResult;
import editor.bootstrap.recorderpipeline.recording.RecorderNodeKind;
import editor.bootstrap.recorderpipeline.recording.RecorderPane;
import editor.bootstrap.recorderpipeline.recording.RecorderSoundHost;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import editor.bootstrap.recorderpipeline.recording.RecordingBodyTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingBoneTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingDragStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingKeySelectionStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingNodeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingPlayingStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTransitionStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingViewStruct;
import editor.bootstrap.recorderpipeline.recording.VideoFormat;
import editor.bootstrap.recorderpipeline.util.RecordingCurveUtility;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.transitionpipeline.transition.TransitionHandle;
import editor.bootstrap.transitionpipeline.transitionmanager.TransitionManager;
import editor.runtime.dev.DevContext;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.curves.CurveKeyMode;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderManager extends ManagerPackage {

    /*
     * Owns the recorder: the media files saved in the media directory beside
     * the player's saves, video and music alike, the one open, its transport,
     * and the editing of its bin and timeline. A session — recording, playing,
     * paused or exporting — drives the first Dev window that has not crashed,
     * found among TabManager's open tabs as console commands find it, and that
     * window's DevRecorderSystem carries the session out inside its own crash
     * boundary from what this holds: which channels play from the timeline,
     * which the take records live, and the playhead. A take records the armed
     * channels from the playhead until stopped, the clips beneath playing
     * every other channel; it then joins the bin and is laid on the timeline
     * where it was recorded, over every clip it was recorded against. Takes
     * are laid again by dragging them from the Palette tab, or at
     * the playhead, and clips are moved by
     * dragging, trimmed by dragging an edge or at the playhead, cut in two at
     * the playhead or, with the Cut tool chosen for the timeline in the Tools
     * panel, wherever it is pressed, stamped, muted, given or stripped of
     * channels, and removed, each by one method here; what is dragged snaps to
     * the timeline's edges, and the cut tool shows where it would cut under
     * the pointer. A press on the lanes is read once, where it began, for what
     * it takes hold of. The nodes of every clip playing the player — what it
     * does, run by run — are rebuilt after every edit, and are retimed, moved,
     * changed and removed here too. The view of the timeline zooms and
     * scrolls, and pages along after a playing playhead. Every value a take
     * records is laid on a curve of keys as soon as the take is stopped, and
     * every take of a recording opened that has none yet, one track a frame so
     * nothing stalls, and the curves play from then on: a recording is made of
     * keys. The Keys tab shows one layer of the selected clip's take — the
     * camera, the player, a resident, item or vehicle, the weather or the
     * clock, a row for each value it holds, or the take's Sounds layer, a row
     * for each sound it heard with a bar for every time it was heard — and
     * the Keys Graph tab the curve of the value selected. Sounds are selected, retimed along
     * their rows, copied to the playhead, added from the sound library, given
     * another volume, pitch, length or sound, and removed one by one or every
     * one of a sound at once, each by one method here, and a change to any of
     * them stops whatever the timeline was sounding so it is heard again as it
     * now stands. Keys are added, deleted, retimed on their rows, moved and
     * bent by their handles on the graph, given a mode or a typed value, and a
     * curve is laid again from the recording, each by one method here; a key
     * or handle dragged changes its curve as it moves. Any number of a curve's
     * keys are selected at once — picked one by one or boxed on the graph or a
     * row, added to or taken away from — and move and delete together; the
     * last picked is the one whose handles are drawn. A key clicked twice on
     * the graph lets its handles go their own ways, and twice again joins them
     * on one line; a handle dragged with snapping lands on its key's level and
     * on the moments and values of the curve's other keys within reach. The
     * Layers tab lists the take's tracks, the layer picked the one the Keys
     * tab shows, or every take in the bin.
     * What is selected in the pane worked in last is deleted as one: on the
     * Keys the keys, else the sound, else the node; on the Timeline the
     * transition, else the node, else the clips. A sound dragged
     * in from the sound library, or added at the playhead, is laid as a take
     * of its own holding that sound alone, the bin keeping one such take for
     * each sound however often it is laid; a clip of such a take selected
     * selects its sound, so its volume, pitch and length are changed straight
     * from the clip. Sounds add up rather than give way: while the timeline
     * plays or a take records, every clip covering the playhead sounds
     * together, and an export mixes every one of them into its video's sound.
     * The player cannot be recorded without the camera that follows it. While
     * a session plays the world, residents, thrown items and vehicles are
     * held. While a session runs, its Dev window is the one heard whichever
     * window has focus, so the world is heard from its camera and its ambience
     * and music are what a take records; while the timeline plays the sound
     * channel, they hold silent, as the take already holds them. A take and
     * the timeline playing run on whether or not the game is paused, so the
     * pause menu that lets the cursor out of the Dev window never stops a
     * take; only an export waits while the game is paused, and for a few
     * frames after, so no paused frame reaches a video. A media file with no
     * picture plays without a Dev window, its sound carried by a Recorder tab;
     * looping, the playhead runs round the range marked, or the whole media
     * file when none is. Stopping ends every session and
     * the Dev window goes back to just where it was. A transition dragged in
     * from the transitions tool is laid on the clip edge it is let go over,
     * the end of a clip another follows on its lane handing it to the start of
     * the one following; a press on one laid selects it, and dragging it moves
     * its far side to make it run longer or shorter. While the timeline plays
     * or exports, the transition the picture passes through at the playhead is
     * read again whenever it is asked for, and the Dev window renders the
     * timeline both with and without the clip it lies on — the side it plays
     * each frame set here — so the two can be blended; every clip's own sounds
     * fade in and out with its transitions. The media files themselves are
     * listed and opened in the Palette tab, made, copied and deleted through
     * the File menu.
     * Each structural change marks the recording unsaved, moves the revision
     * the recorder tab redraws on and is a step of the open recording's undo
     * history, undone and redone as one, the selection and view kept. Takes save the recording at once.
     * A clip plays a take, another recording nested by name, a song or a notes
     * clip: a saved recording dragged from the Palette tab is laid as a
     * clip nesting it, refused when it would reach the open recording again at
     * any depth, naming the loop, or when it shows a picture of another world;
     * every clip is bound to what it names whenever a recording opens, and a
     * recording is read again wherever it is nested once it is saved, so
     * editing it changes every place it lies. A nested clip clicked twice
     * opens its recording inside the open one, and Back returns to the one it
     * was opened inside, the way down shown as a breadcrumb. Any number of
     * clips are selected at once — picked alone, or added and taken away with
     * Shift — and move and are deleted together, and Nest Selection moves them
     * into a new recording laid where they were as one clip. A note dragged
     * from the Note Library is laid as a note clip whose note always fills it.
     * A media file any clip of which shows a picture is a video and exports as
     * one, frame by frame; one with none is music and exports as the game's
     * own song and rendered sound; both land in the export directory.
     * An animation clip opens on the timeline in a media file's place, its
     * ARPG as InfoManager holds it being what is edited: its one take holds a
     * track for every bone, laid once from its start, its keys edited on the
     * Keys and Keys Graph tabs like any take's and written back into the clip
     * on the frame they change, so the preview, the Info Panel and the
     * Animation Editor see them at once, and a change made to the clip
     * anywhere else is read back as a step of the same history. Its one clip
     * is never moved, cut or joined by another, nothing is recorded into it,
     * and it is saved, reverted and deleted as content; a drag begun in
     * another window is one step, and taken back whole when it is cancelled.
     * Each layer of the clip — its own tracks and every part a stamp joined —
     * lies on a lane of its own, and a press on one picks that layer.
     */

    // Internal
    private TabManager tabManager;
    private ToolManager toolManager;
    private WorldManager worldManager;
    private ClockManager clockManager;
    private NpcManager npcManager;
    private ProjectileManager projectileManager;
    private VehicleManager vehicleManager;
    private SoundManager soundManager;
    private TransitionManager transitionManager;
    private RecordingFileBranch recordingFileBranch;
    private RecordingTimelineBranch recordingTimelineBranch;
    private RecordingNodeBranch recordingNodeBranch;
    private RecordingCurveBranch recordingCurveBranch;
    private RecordingMixBranch recordingMixBranch;
    private RecordingSoundBranch recordingSoundBranch;
    private RecordingTransitionBranch recordingTransitionBranch;
    private RecordingSourceBranch recordingSourceBranch;
    private RecordingMusicBranch recordingMusicBranch;
    private RecordingRowBranch recordingRowBranch;
    private RecordingRenderBranch recordingRenderBranch;
    private RecordingLayerBranch recordingLayerBranch;
    private RecordingHistoryBranch recordingHistoryBranch;
    private RecordingAnimationBranch recordingAnimationBranch;
    private RecordingFilterBranch recordingFilterBranch;
    private InstrumentManager instrumentManager;
    private InfoManager infoManager;
    private EditorMessageManager editorMessageManager;

    // Directory
    private File mediaDirectory;
    private File exportDirectory;

    // Recording
    private RecordingInstance recordingInstance;
    private boolean unsaved;

    // Animation
    private int documentRevision;
    private int writtenRevision;
    private int gestureCount;

    // Nesting
    private ObjectArrayList<String> parentNames;

    // Transport
    private RecorderState state;
    private float playhead;
    private int armedChannels;
    private RecordingTakeStruct recordingTakeStruct;
    private float takeStart;
    private int takeCount;
    private DevContext devContext;
    private ContextPackage soundHost;
    private boolean looping;
    private boolean autoKeying;

    // Preview
    private int previewChannels;

    // Music
    private int selectedLane;
    private int renderPercent;

    // Suspension
    private boolean suspended;
    private int resumeFrames;

    // Selection
    private int selectedTake;
    private int selectedClip;
    private IntArrayList selectedClips;
    private int clickedClip;
    private long clickedMillis;
    private int selectedNode;
    private int selectedNodeClip;
    private RecordingBodyTrackStruct selectedNodeRecordingBodyTrackStruct;
    private RecorderNodeKind selectedNodeKind;
    private float selectedNodeTime;
    private int selectedTransition;

    // History
    private IntArrayList keptClips;
    private IntArrayList keptKeyTracks;
    private IntArrayList keptKeySlots;
    private IntArrayList keptKeys;

    // Transition
    private RecordingTransitionStruct recordingTransitionStruct;

    // Filter
    private String selectedFilterName;

    // Nodes
    private ObjectArrayList<RecordingNodeStruct> nodes;

    // Drag
    private RecordingDragStruct recordingDragStruct;

    // Cut
    private int cutHoverClip;
    private float cutHoverTime;

    // View
    private RecordingViewStruct recordingViewStruct;
    private int viewRevision;

    // Pane
    private RecorderPane pane;

    // Keys
    private RecordingTakeStruct keyRecordingTakeStruct;
    private ObjectArrayList<RecordingCurveTrackStruct> keyTracks;
    private int keyLayer;
    private RecordingCurveTrackStruct selectedRecordingCurveTrackStruct;
    private int selectedSlot;
    private int selectedKey;
    private RecordingKeySelectionStruct recordingKeySelectionStruct;
    private RecordingKeySelectionStruct pressedRecordingKeySelectionStruct;
    private IntArrayList boxTracks;
    private IntArrayList boxRows;
    private double graphMinimum;
    private double graphMaximum;
    private int keysRevision;
    private int curveRevision;

    // Copied
    private IntArrayList copiedTracks;
    private IntArrayList copiedSlots;
    private ObjectArrayList<RecorderCurveProperty> copiedProperties;
    private FloatArrayList copiedTimes;
    private DoubleArrayList copiedValues;
    private ObjectArrayList<CurveKeyMode> copiedModes;

    // Key Clicks
    private RecordingCurveStruct clickedRecordingCurveStruct;
    private int clickedKey;
    private long clickedKeyMillis;

    // Layers
    private int layerRevision;

    // Sounds
    private int selectedSound;
    private int soundRevision;

    // Curves
    private ObjectArrayList<RecordingCurveTrackStruct> unlaidTracks;
    private boolean curvesLaid;
    private boolean saveWhenLaid;

    // Export
    private File exportFile;
    private int exportedFrames;
    private int exportFrameCount;
    private RecorderExportResult exportResult;

    // Status
    private int revision;
    private String statusText;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.recordingFileBranch = create(RecordingFileBranch.class);
        this.recordingTimelineBranch = create(RecordingTimelineBranch.class);
        this.recordingNodeBranch = create(RecordingNodeBranch.class);
        this.recordingCurveBranch = create(RecordingCurveBranch.class);
        this.recordingMixBranch = create(RecordingMixBranch.class);
        this.recordingSoundBranch = create(RecordingSoundBranch.class);
        this.recordingTransitionBranch = create(RecordingTransitionBranch.class);
        this.recordingSourceBranch = create(RecordingSourceBranch.class);
        this.recordingMusicBranch = create(RecordingMusicBranch.class);
        this.recordingRowBranch = create(RecordingRowBranch.class);
        this.recordingRenderBranch = create(RecordingRenderBranch.class);
        this.recordingLayerBranch = create(RecordingLayerBranch.class);
        this.recordingHistoryBranch = create(RecordingHistoryBranch.class);
        this.recordingAnimationBranch = create(RecordingAnimationBranch.class);
        this.recordingFilterBranch = create(RecordingFilterBranch.class);

        // Directory
        this.mediaDirectory = new File(internal.path, EngineSetting.MEDIA_USER_DIRECTORY);
        this.exportDirectory = new File(mediaDirectory, RecorderSetting.RECORDER_EXPORT_DIRECTORY);
        recordingSourceBranch.setRecordingDirectory(mediaDirectory);

        // Nesting
        this.parentNames = new ObjectArrayList<>();

        // Transport
        this.state = RecorderState.IDLE;
        this.armedChannels = RecorderSetting.RECORDER_CHANNEL_MASK_ALL;

        // Preview
        this.previewChannels = RecorderSetting.RECORDER_CHANNEL_MASK_ALL;

        // Music
        this.renderPercent = EngineSetting.INDEX_NOT_FOUND;

        // History
        this.keptClips = new IntArrayList();
        this.keptKeyTracks = new IntArrayList();
        this.keptKeySlots = new IntArrayList();
        this.keptKeys = new IntArrayList();

        // Selection
        this.selectedClips = new IntArrayList();
        this.clickedClip = EngineSetting.INDEX_NOT_FOUND;
        clearSelection();

        // Transition
        this.recordingTransitionStruct = new RecordingTransitionStruct();

        // Nodes
        this.nodes = new ObjectArrayList<>();

        // Drag
        this.recordingDragStruct = new RecordingDragStruct();

        // Cut
        this.cutHoverClip = EngineSetting.INDEX_NOT_FOUND;

        // View
        this.recordingViewStruct = new RecordingViewStruct();

        // Pane
        this.pane = RecorderPane.KEYS;

        // Keys
        this.keyTracks = new ObjectArrayList<>();
        this.keyLayer = RecorderSetting.RECORDER_KEY_LAYER_NONE;
        this.recordingKeySelectionStruct = new RecordingKeySelectionStruct();
        this.pressedRecordingKeySelectionStruct = new RecordingKeySelectionStruct();
        this.boxTracks = new IntArrayList();
        this.boxRows = new IntArrayList();
        clearCurveSelection();

        // Copied
        this.copiedTracks = new IntArrayList();
        this.copiedSlots = new IntArrayList();
        this.copiedProperties = new ObjectArrayList<>();
        this.copiedTimes = new FloatArrayList();
        this.copiedValues = new DoubleArrayList();
        this.copiedModes = new ObjectArrayList<>();

        // Key Clicks
        this.clickedKey = EngineSetting.INDEX_NOT_FOUND;

        // Sounds
        clearSoundSelection();

        // Curves
        this.unlaidTracks = new ObjectArrayList<>();

        // Export
        this.exportResult = RecorderExportResult.NONE;

        // Status
        this.statusText = RecorderSetting.RECORDER_STATUS_READY;
    }

    @Override
    protected void get() {

        this.tabManager = get(TabManager.class);
        this.toolManager = get(ToolManager.class);
        this.worldManager = get(WorldManager.class);
        this.clockManager = get(ClockManager.class);
        this.npcManager = get(NpcManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.soundManager = get(SoundManager.class);
        this.transitionManager = get(TransitionManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.infoManager = get(InfoManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ANIMATIONS, this::refreshAnimation);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_ANIMATIONS, this::closeAnimation);
    }

    // Update \\

    @Override
    protected void update() {

        releaseCrashedDevContext();
        updateSuspension();
        advancePlayhead();
        updateView();
        updateKeyTracks();
        layCurves();
        writeAnimation();
        holdPlayback();
        updateRender();
    }

    private void releaseCrashedDevContext() {
        if (devContext != null && devContext.isCrashed())
            endEverySession();
    }

    private void updateSuspension() {

        boolean wanted = state == RecorderState.EXPORTING && clockManager.isPaused();

        if (wanted)
            this.resumeFrames = RecorderSetting.RECORDER_RESUME_FRAMES;
        else if (resumeFrames > 0)
            this.resumeFrames--;

        boolean nowSuspended = state == RecorderState.EXPORTING && (wanted || resumeFrames > 0);

        if (nowSuspended == suspended)
            return;

        this.suspended = nowSuspended;
        setStatus(suspended ? RecorderSetting.RECORDER_STATUS_SUSPENDED : resolveRunningStatus());
    }

    private String resolveRunningStatus() {
        return switch (state) {
            case RECORDING -> RecorderSetting.RECORDER_STATUS_RECORDING + recordingTakeStruct.getName();
            case PLAYING -> RecorderSetting.RECORDER_STATUS_PLAYING;
            case PAUSED -> RecorderSetting.RECORDER_STATUS_PAUSED;
            case EXPORTING -> RecorderSetting.RECORDER_STATUS_EXPORTING + exportFile.getName();
            case IDLE -> RecorderSetting.RECORDER_STATUS_READY;
        };
    }

    private void advancePlayhead() {

        if (suspended || state != RecorderState.RECORDING && state != RecorderState.PLAYING)
            return;

        playhead += internal.getDeltaTime();

        if (state != RecorderState.PLAYING)
            return;

        float loopStart = resolveLoopStart();
        float loopEnd = resolveLoopEnd();

        if (looping && loopEnd > loopStart) {

            if (playhead >= loopEnd)
                playhead = loopStart;

            return;
        }

        float duration = recordingInstance.getDuration();

        if (playhead >= duration) {
            playhead = duration;
            state = RecorderState.PAUSED;
            revision++;
        }
    }

    private float resolveLoopStart() {

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        return recordingExportStruct.hasRangeStart() ? recordingExportStruct.getRangeStart() : 0f;
    }

    private float resolveLoopEnd() {

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        return recordingExportStruct.hasRangeEnd()
                ? recordingExportStruct.getRangeEnd()
                : recordingInstance.getDuration();
    }

    private void updateView() {

        float timelineSpan = resolveTimelineSpan();

        recordingViewStruct.resolve(timelineSpan);

        if (state == RecorderState.RECORDING || state == RecorderState.PLAYING || state == RecorderState.EXPORTING)
            revealPlayhead(timelineSpan);
    }

    private void revealPlayhead() {
        revealPlayhead(resolveTimelineSpan());
    }

    private void revealPlayhead(float timelineSpan) {
        if (recordingViewStruct.reveal(playhead, timelineSpan))
            viewRevision++;
    }

    private void holdPlayback() {

        int playedChannels = devContext != null ? getPlayedChannels() : RecorderSetting.RECORDER_CHANNEL_MASK_NONE;

        holdWorld(playedChannels);
        holdSound(playedChannels);
    }

    private void holdWorld(int playedChannels) {

        npcManager.setHeld(RecorderChannel.CHARACTERS.isIn(playedChannels));
        projectileManager.setHeld(RecorderChannel.ITEMS.isIn(playedChannels));
        vehicleManager.setHeld(RecorderChannel.VEHICLES.isIn(playedChannels));
    }

    private void holdSound(int playedChannels) {

        if (devContext == null) {
            soundManager.unpinHeardWindow();
            return;
        }

        soundManager.pinHeardWindow(devContext.getWindow().getWindowID(),
                RecorderChannel.SOUND.isIn(playedChannels));
    }

    // Session \\

    private boolean bindSession(boolean needsDevWindow) {

        if (recordingInstance.isAnimation())
            return true;

        if (recordingInstance.hasPicture()
                && !recordingInstance.getWorldName().equals(worldManager.getActiveWorld().getWorldName())) {
            setStatus(RecorderSetting.RECORDER_STATUS_WRONG_WORLD + recordingInstance.getWorldName());
            return false;
        }

        ObjectArrayList<TabHandle> openTabs = tabManager.getOpenTabs();
        ContextPackage musicHost = null;

        for (int i = 0; i < openTabs.size(); i++) {

            ContextPackage content = openTabs.get(i).getTabContext().getContentContext();

            if (content instanceof DevContext candidate && !candidate.isCrashed()) {
                this.devContext = candidate;
                this.soundHost = candidate;
                return true;
            }

            if (musicHost == null && content instanceof RecorderSoundHost)
                musicHost = content;
        }

        if (!needsDevWindow && !recordingInstance.hasPicture() && musicHost != null) {
            this.soundHost = musicHost;
            return true;
        }

        setStatus(RecorderSetting.RECORDER_STATUS_NO_DEV_WINDOW);

        return false;
    }

    private boolean beginSession(boolean needsDevWindow) {

        if (state.isSession() && (devContext != null || !needsDevWindow))
            return true;

        if (state.isSession())
            endSession();

        return bindSession(needsDevWindow);
    }

    public void releaseSessionHost(ContextPackage context) {
        if (soundHost == context)
            endEverySession();
    }

    // Transport \\

    public void record() {

        if (state == RecorderState.RECORDING || state == RecorderState.EXPORTING)
            return;

        if (recordingInstance != null && recordingInstance.isAnimation()) {
            this.autoKeying = !autoKeying;
            setStatus(autoKeying
                    ? RecorderSetting.RECORDER_STATUS_AUTO_KEY_ON
                    : RecorderSetting.RECORDER_STATUS_AUTO_KEY_OFF);
            return;
        }

        if (armedChannels == RecorderSetting.RECORDER_CHANNEL_MASK_NONE) {
            setStatus(RecorderSetting.RECORDER_STATUS_NOTHING_ARMED);
            return;
        }

        if (!ensureRecording())
            return;

        if (!beginSession(true))
            return;

        cancelDrag();
        this.recordingTakeStruct = new RecordingTakeStruct(resolveTakeName(), armedChannels);
        this.takeStart = playhead;
        this.takeCount++;
        this.state = RecorderState.RECORDING;
        setStatus(RecorderSetting.RECORDER_STATUS_RECORDING + recordingTakeStruct.getName());
    }

    public void play() {

        if (state == RecorderState.RECORDING || state == RecorderState.EXPORTING || !hasClips())
            return;

        if (!beginSession(false))
            return;

        if (playhead >= recordingInstance.getDuration())
            playhead = 0f;

        this.state = RecorderState.PLAYING;
        setStatus(RecorderSetting.RECORDER_STATUS_PLAYING);
    }

    public void pause() {
        switch (state) {
            case PLAYING -> {
                this.state = RecorderState.PAUSED;
                setStatus(RecorderSetting.RECORDER_STATUS_PAUSED);
            }
            case PAUSED -> play();
            case IDLE -> preview();
            default -> {
            }
        }
    }

    public void togglePlayback() {
        if (state == RecorderState.PLAYING)
            pause();
        else
            play();
    }

    public void toggleLoop() {

        this.looping = !looping;
        setStatus(looping ? RecorderSetting.RECORDER_STATUS_LOOP_ON : RecorderSetting.RECORDER_STATUS_LOOP_OFF);
    }

    private void preview() {

        if (!hasClips() || !beginSession(false))
            return;

        this.state = RecorderState.PAUSED;
        setStatus(RecorderSetting.RECORDER_STATUS_PAUSED);
    }

    public void stop() {

        if (state == RecorderState.RECORDING) {
            finishTake();
            this.state = RecorderState.PAUSED;
            return;
        }

        if (state == RecorderState.PLAYING) {
            this.state = RecorderState.PAUSED;
            setStatus(RecorderSetting.RECORDER_STATUS_STOPPED_HELD);
            return;
        }

        endEverySession();
    }

    private void endEverySession() {

        if (!state.isSession())
            return;

        if (state == RecorderState.RECORDING)
            finishTake();

        if (state == RecorderState.EXPORTING) {
            this.exportResult = RecorderExportResult.CANCELLED;
            setStatus(RecorderSetting.RECORDER_STATUS_EXPORT_CANCELLED);
        } else if (state != RecorderState.RECORDING)
            setStatus(RecorderSetting.RECORDER_STATUS_READY);

        endSession();
    }

    private void endSession() {

        this.state = RecorderState.IDLE;
        this.devContext = null;
        this.soundHost = null;
        recordingTransitionStruct.clear();
        this.suspended = false;
        this.resumeFrames = 0;
        holdPlayback();
    }

    private void finishTake() {

        recordingTakeStruct.setDuration(playhead - takeStart);
        devContext.finishTake();

        if (recordingTakeStruct.getDuration() < RecorderSetting.RECORDER_MIN_TAKE_SECONDS) {
            setStatus(RecorderSetting.RECORDER_STATUS_TAKE_TOO_SHORT);
            this.recordingTakeStruct = null;
            return;
        }

        recordingInstance.addTake(recordingTakeStruct);
        pickClip(recordingTimelineBranch.placeRecordedTake(recordingInstance, recordingTakeStruct, takeStart));
        queueCurves(recordingTakeStruct);
        this.saveWhenLaid = true;
        this.recordingTakeStruct = null;
        markUnsaved();
        saveRecording();
        setStatus(
                RecorderSetting.RECORDER_STATUS_TAKE_SAVED + recordingInstance.getTakes().get(selectedTake).getName());
    }

    // Seek \\

    public void seek(float time) {

        if (recordingInstance == null || state == RecorderState.RECORDING || state == RecorderState.EXPORTING)
            return;

        this.playhead = Math.clamp(time, 0f, recordingInstance.getDuration());
        revealPlayhead();

        if (state == RecorderState.IDLE && !recordingInstance.isAnimation())
            preview();
    }

    public void scrub(float fraction) {
        if (recordingInstance != null)
            seek(recordingViewStruct.toTime(fraction));
    }

    public void toStart() {
        seek(0f);
    }

    public void toEnd() {
        if (recordingInstance != null)
            seek(recordingInstance.getDuration());
    }

    public float resolveLength() {
        return recordingInstance != null ? Math.max(recordingInstance.getDuration(), playhead) : playhead;
    }

    public float resolveTimelineSpan() {

        float length = resolveLength();

        return Math.max(
                RecorderSetting.RECORDER_MIN_TIMELINE_SECONDS,
                length + Math.max(
                        RecorderSetting.RECORDER_TIMELINE_TAIL_SECONDS,
                        length * RecorderSetting.RECORDER_TIMELINE_TAIL_SHARE));
    }

    // View \\

    public void zoomView(float time, float factor) {
        if (recordingViewStruct.zoom(time, factor, resolveTimelineSpan()))
            viewRevision++;
    }

    public void zoomViewIn() {
        zoomView(resolveZoomAnchor(), 1f / RecorderSetting.RECORDER_ZOOM_BUTTON_STEP);
    }

    public void zoomViewOut() {
        zoomView(resolveZoomAnchor(), RecorderSetting.RECORDER_ZOOM_BUTTON_STEP);
    }

    private float resolveZoomAnchor() {
        return recordingViewStruct.contains(playhead) ? playhead : recordingViewStruct.getMiddle();
    }

    public void fitView() {

        recordingViewStruct.fit();
        recordingViewStruct.resolve(resolveTimelineSpan());
        viewRevision++;
    }

    public void scrollView(float share) {
        if (recordingViewStruct.scrollTo(
                recordingViewStruct.getStart() + share * recordingViewStruct.getSpan(), resolveTimelineSpan()))
            viewRevision++;
    }

    // Arming \\

    public void toggleArm(RecorderChannel channel) {

        if (state == RecorderState.RECORDING || state == RecorderState.EXPORTING)
            return;

        armedChannels ^= channel.getBit();

        if (channel == RecorderChannel.PLAYER && RecorderChannel.PLAYER.isIn(armedChannels))
            armedChannels |= RecorderChannel.CAMERA.getBit();

        if (channel == RecorderChannel.CAMERA && !RecorderChannel.CAMERA.isIn(armedChannels))
            armedChannels &= ~RecorderChannel.PLAYER.getBit();

        layerRevision++;
        revision++;
    }

    public void togglePreviewChannel(RecorderChannel channel) {

        if (!channel.isIn(RecorderSetting.RECORDER_CHANNEL_MASK_HIDEABLE))
            return;

        previewChannels ^= channel.getBit();
        layerRevision++;
        revision++;
    }

    public void buildChannelLayers(ObjectArrayList<LayerNodeStruct> roots, boolean preview) {
        recordingLayerBranch.buildChannels(
                roots,
                preview ? previewChannels : armedChannels,
                preview ? RecorderSetting.RECORDER_CHANNEL_MASK_HIDEABLE : RecorderSetting.RECORDER_CHANNEL_MASK_ALL);
    }

    public boolean isShownInPreview(RecorderChannel channel) {
        return channel.isIn(previewChannels);
    }

    public RecorderChannel resolveChannelLayer(String layerKey) {
        return RecorderChannel.findByKey(layerKey);
    }

    // Recordings \\

    public boolean createRecording(String recordingName) {

        if (!isRecordingNameAvailable(recordingName)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NAME_TAKEN + recordingName);
            return false;
        }

        closeRecording();

        RecordingInstance createdRecordingInstance = create(RecordingInstance.class);

        createdRecordingInstance.constructor(
                recordingName,
                worldManager.getActiveWorld().getWorldName(),
                SongArpgUtility.createTempo(RecorderSetting.RECORDER_DEFAULT_BPM),
                MusicSetting.DEFAULT_SONG_BEATS_PER_BAR,
                MusicSetting.DEFAULT_SONG_BEAT_UNIT,
                MusicSetting.DEFAULT_SONG_KEY_ROOT,
                NoteScale.MAJOR,
                new RecordingExportStruct());

        clearParents();
        activateRecording(createdRecordingInstance);
        markUnsaved();
        saveRecording();

        return true;
    }

    public void openRecording(String recordingName) {

        if (isOpen(recordingName))
            return;

        clearParents();
        switchRecording(recordingName);
    }

    private boolean switchRecording(String recordingName) {

        File file = getRecordingFile(recordingName);

        if (!file.isFile()) {
            setStatus(RecorderSetting.RECORDER_STATUS_MISSING + recordingName);
            return false;
        }

        RecordingInstance openedRecordingInstance = recordingFileBranch.read(file, recordingName);

        if (openedRecordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_UNREADABLE + recordingName);
            return false;
        }

        closeRecording();
        activateRecording(openedRecordingInstance);
        setStatus(RecorderSetting.RECORDER_STATUS_OPENED + recordingName);

        return true;
    }

    public void saveRecording() {

        if (recordingInstance != null && recordingInstance.isAnimation()) {
            saveAnimation();
            return;
        }

        if (recordingInstance == null || !unsaved)
            return;

        String loop = recordingSourceBranch.findLoopIn(recordingInstance);

        if (loop != null) {
            setStatus(RecorderSetting.RECORDER_STATUS_LOOP_REFUSED + loop);
            return;
        }

        File file = getRecordingFile(recordingInstance.getRecordingName());

        file.getParentFile().mkdirs();

        if (!recordingFileBranch.write(file, recordingInstance)) {
            setStatus(RecorderSetting.RECORDER_STATUS_SAVE_FAILED + recordingInstance.getRecordingName());
            return;
        }

        recordingSourceBranch.forget(recordingInstance.getRecordingName());
        this.unsaved = false;
        revision++;
    }

    public void duplicateRecording(String recordingName) {

        releaseHeldPreview();

        if (recordingInstance == null || state.isSession() || refuseAnimation()
                || !isRecordingNameAvailable(recordingName))
            return;

        saveRecording();

        String sourceName = recordingInstance.getRecordingName();
        RecordingInstance copyRecordingInstance = recordingFileBranch.read(getRecordingFile(sourceName), recordingName);

        if (copyRecordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_UNREADABLE + sourceName);
            return;
        }

        closeRecording();
        clearParents();
        activateRecording(copyRecordingInstance);
        markUnsaved();
        saveRecording();
        setStatus(RecorderSetting.RECORDER_STATUS_DUPLICATED + recordingName);
    }

    public void deleteRecording() {

        if (recordingInstance == null || refuseAnimation())
            return;

        endEverySession();

        String recordingName = recordingInstance.getRecordingName();
        File file = getRecordingFile(recordingName);

        if (file.exists() && !file.delete()) {
            setStatus(RecorderSetting.RECORDER_STATUS_DELETE_FAILED + recordingName);
            return;
        }

        recordingSourceBranch.forget(recordingName);
        dropRecording();
        setStatus(RecorderSetting.RECORDER_STATUS_DELETED + recordingName);
    }

    private void dropRecording() {

        clearParents();
        this.recordingInstance = null;
        this.unsaved = false;
        recordingHistoryBranch.reset(null);
        unlaidTracks.clear();
        cancelDrag();
        clearSelection();
        recordingTransitionStruct.clear();
        rebuildNodes();
    }

    private boolean isOpen(String recordingName) {
        return recordingInstance != null && recordingInstance.getRecordingName().equals(recordingName);
    }

    private void clearParents() {
        parentNames.clear();
    }

    private void closeRecording() {

        if (recordingInstance == null)
            return;

        endEverySession();

        if (!recordingInstance.isAnimation())
            saveRecording();

        this.recordingInstance = null;
    }

    private void activateRecording(RecordingInstance activatedRecordingInstance) {

        adoptRecording(activatedRecordingInstance);
        this.unsaved = false;
        this.playhead = 0f;
        clearSelection();

        if (!activatedRecordingInstance.getClips().isEmpty())
            pickClip(0);

        fitView();
        rebuildNodes();
        recordingHistoryBranch.reset(activatedRecordingInstance);
        revision++;
    }

    private void adoptRecording(RecordingInstance adoptedRecordingInstance) {

        recordingSourceBranch.bind(adoptedRecordingInstance);
        this.recordingInstance = adoptedRecordingInstance;
        cancelDrag();
        recordingTransitionStruct.clear();
        unlaidTracks.clear();
        layerRevision++;
        this.curvesLaid = false;
        this.saveWhenLaid = false;

        for (int i = 0; i < adoptedRecordingInstance.getTakes().size(); i++)
            queueCurves(adoptedRecordingInstance.getTakes().get(i));
    }

    // Animation \\

    public void openAnimation(String clipName) {

        if (isAnimationOpen(clipName))
            return;

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName, clipName);
        RecordingInstance openedRecordingInstance =
                infoEntryStruct != null ? recordingAnimationBranch.parse(infoEntryStruct.getArpg(), clipName) : null;

        if (openedRecordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_ANIMATION_UNREADABLE + clipName);
            return;
        }

        closeRecording();
        clearParents();
        activateRecording(openedRecordingInstance);
        this.writtenRevision = documentRevision + curveRevision;
        setStatus(RecorderSetting.RECORDER_STATUS_ANIMATION_OPENED + clipName);
    }

    private void closeAnimation(InfoEntryStruct infoEntryStruct) {

        if (!isAnimationOpen(infoEntryStruct.getEntryName()))
            return;

        endEverySession();
        dropRecording();
        setStatus(RecorderSetting.RECORDER_STATUS_ANIMATION_CLOSED + infoEntryStruct.getEntryName());
    }

    private void refreshAnimation(InfoEntryStruct infoEntryStruct) {

        if (recordingAnimationBranch.isWriting() || !isAnimationOpen(infoEntryStruct.getEntryName()))
            return;

        RecordingInstance refreshedRecordingInstance =
                recordingAnimationBranch.parse(infoEntryStruct.getArpg(), infoEntryStruct.getEntryName());

        if (refreshedRecordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_ANIMATION_UNREADABLE + recordingAnimationBranch.getRefusal());
            return;
        }

        replaceRecording(refreshedRecordingInstance, statusText);
        markUnsaved();
        this.writtenRevision = documentRevision + curveRevision;
    }

    private void writeAnimation() {

        if (recordingInstance == null || !recordingInstance.isAnimation()
                || documentRevision + curveRevision == writtenRevision)
            return;

        this.writtenRevision = documentRevision + curveRevision;
        recordingAnimationBranch.write(recordingInstance);
        recordingAnimationBranch.fitSpan(recordingInstance);
        revision++;
    }

    private void saveAnimation() {

        writeAnimation();

        String clipName = recordingInstance.getAnimationName();

        setStatus(infoManager.saveDocument(InfoSetting.INFO_SCHEMA_ANIMATIONS, clipName)
                ? RecorderSetting.RECORDER_STATUS_ANIMATION_SAVED + clipName
                : infoManager.getRefusal());
    }

    private boolean refuseAnimation() {

        if (recordingInstance == null || !recordingInstance.isAnimation())
            return false;

        setStatus(RecorderSetting.RECORDER_STATUS_ANIMATION_CONTENT);

        return true;
    }

    public void beginGesture() {
        recordingHistoryBranch.beginRow(RecorderSetting.RECORDER_GESTURE_ROW_PREFIX + ++gestureCount);
    }

    public void endGesture() {
        recordingHistoryBranch.endRow();
    }

    public void cancelGesture() {

        ArpgObjectStruct step = recordingHistoryBranch.cancelRow();

        if (step != null && recordingInstance != null)
            restore(step, statusText);
    }

    public void selectBoneLayer(String boneName) {

        if (recordingInstance == null || !recordingInstance.isAnimation())
            return;

        for (int c = 0; c < recordingInstance.getClips().size(); c++)
            if (holdsBone(recordingInstance.getClips().get(c).getTake(), boneName)) {

                if (c != selectedClip) {
                    pickClip(c);
                    updateKeyTracks();
                    revision++;
                }

                break;
            }

        for (int i = 0; i < keyTracks.size(); i++)
            if (keyTracks.get(i) instanceof RecordingBoneTrackStruct bone && bone.getBoneName().equals(boneName)) {

                if (keyLayer != i)
                    selectKeyLayer(i);

                return;
            }
    }

    private static boolean holdsBone(RecordingTakeStruct layerRecordingTakeStruct, String boneName) {

        for (int i = 0; i < layerRecordingTakeStruct.getBoneTracks().size(); i++)
            if (layerRecordingTakeStruct.getBoneTracks().get(i).getBoneName().equals(boneName))
                return true;

        return false;
    }

    public boolean isAnimationOpen(String clipName) {
        return recordingInstance != null && recordingInstance.isAnimation()
                && recordingInstance.getAnimationName().equals(clipName);
    }

    public String getSelectedBoneName() {
        return selectedRecordingCurveTrackStruct instanceof RecordingBoneTrackStruct bone ? bone.getBoneName() : null;
    }

    // Takes \\

    public void selectTake(int takeIndex) {

        if (!isTakeIndex(takeIndex))
            return;

        this.selectedTake = takeIndex;
        revision++;
    }

    public int requireSelectedTake() {

        if (isTakeIndex(selectedTake))
            return selectedTake;

        setStatus(RecorderSetting.RECORDER_STATUS_NO_TAKE);

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public void renameTake(int takeIndex, String takeName) {

        if (!isTakeIndex(takeIndex) || !isLabelValid(takeName))
            return;

        recordingInstance.getTakes().get(takeIndex).setName(takeName);
        markUnsaved();
    }

    public void deleteTake(int takeIndex) {

        if (!isTakeIndex(takeIndex) || !canArrangeTimeline())
            return;

        String takeName = recordingInstance.getTakes().get(takeIndex).getName();

        recordingInstance.removeTake(takeIndex);
        clearSelection();
        this.playhead = Math.min(playhead, recordingInstance.getDuration());
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TAKE_DELETED + takeName);
    }

    public void placeTakeAtPlayhead(int takeIndex) {
        placeTake(takeIndex, playhead, 0);
    }

    public void placeTake(int takeIndex, float start, int lane) {

        if (!isTakeIndex(takeIndex) || !canArrangeTimeline())
            return;

        RecordingTakeStruct placedRecordingTakeStruct = recordingInstance.getTakes().get(takeIndex);

        pickClip(recordingTimelineBranch.placeTake(recordingInstance, placedRecordingTakeStruct, start, lane));
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_PLACED + placedRecordingTakeStruct.getName());
    }

    // Sounds \\

    public void placeSoundAtPlayhead(int soundID) {
        placeSound(soundID, playhead, 0);
    }

    public void placeSound(int soundID, float start, int lane) {

        if (recordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_RECORDING_FOR_SOUND);
            return;
        }

        if (!canArrangeTimeline())
            return;

        placeTake(
                recordingSoundBranch.requireSoundTake(
                        recordingInstance, soundManager.getSoundHandleFromSoundID(soundID)),
                start, lane);
    }

    // Clips \\

    public void selectClip(int clipIndex) {

        if (!isClipIndex(clipIndex))
            return;

        if (clipIndex != selectedNodeClip)
            clearNodeSelection();

        if (selectedTransition != EngineSetting.INDEX_NOT_FOUND
                && recordingTransitionBranch.toClipIndex(selectedTransition) != clipIndex)
            clearTransitionSelection();

        focusClip(clipIndex);
        revision++;
    }

    private void selectClipAlone(int clipIndex) {

        clearNodeSelection();
        clearTransitionSelection();
        pickClip(clipIndex);
        selectClip(clipIndex);
    }

    private void toggleClipSelection(int clipIndex) {

        if (!isClipIndex(clipIndex))
            return;

        int at = selectedClips.indexOf(clipIndex);

        clearNodeSelection();
        clearTransitionSelection();

        if (at == EngineSetting.INDEX_NOT_FOUND) {
            selectedClips.add(clipIndex);
            focusClip(clipIndex);
        } else {
            selectedClips.removeInt(at);
            this.selectedClip = selectedClips.isEmpty()
                    ? EngineSetting.INDEX_NOT_FOUND
                    : selectedClips.getInt(selectedClips.size() - 1);
        }

        revision++;
    }

    private void pickClip(int clipIndex) {

        selectedClips.clear();
        selectedClips.add(clipIndex);
        focusClip(clipIndex);
    }

    private void focusClip(int clipIndex) {

        if (!selectedClips.contains(clipIndex)) {
            selectedClips.clear();
            selectedClips.add(clipIndex);
        }

        this.selectedClip = clipIndex;
        this.selectedLane = recordingInstance.getClips().get(clipIndex).getLane();
        this.selectedTake = recordingInstance.getTakes().indexOf(recordingInstance.getClips().get(clipIndex).getTake());
    }

    private boolean openOnSecondClick(int clipIndex) {

        long now = internal.getTime();
        boolean second =
                clipIndex == clickedClip && now - clickedMillis <= RecorderSetting.RECORDER_DOUBLE_CLICK_MILLIS;

        this.clickedClip = second ? EngineSetting.INDEX_NOT_FOUND : clipIndex;
        this.clickedMillis = now;

        return second && openNested(clipIndex);
    }

    public void trimClipTo(int clipIndex, float time, boolean start) {

        if (!isClipIndex(clipIndex) || !canArrangeTimeline())
            return;

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(clipIndex);

        if (start)
            recordingTimelineBranch.trimStartTo(
                    recordingClipInstance,
                    recordingTimelineBranch.resolveTrimStart(recordingInstance, recordingClipInstance, time));
        else
            recordingTimelineBranch.trimEndTo(
                    recordingClipInstance,
                    recordingTimelineBranch.resolveTrimEnd(recordingInstance, recordingClipInstance, time));

        fitNoteClip(recordingClipInstance);
        focusClip(clipIndex);
        this.playhead = Math.min(playhead, recordingInstance.getDuration());
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRIMMED + recordingClipInstance.getSourceName());
    }

    public void moveClip(int clipIndex, float start, int lane) {

        if (!isClipIndex(clipIndex) || !canArrangeTimeline())
            return;

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(clipIndex);
        float shift = start - recordingClipInstance.getStart();
        int rise = lane - recordingClipInstance.getLane();

        recordingTimelineBranch.moveClip(recordingInstance, recordingClipInstance, start, lane);

        if (selectedClips.contains(clipIndex))
            for (int i = 0; i < selectedClips.size(); i++) {

                RecordingClipInstance carriedRecordingClipInstance =
                        recordingInstance.getClips().get(selectedClips.getInt(i));

                if (carriedRecordingClipInstance != recordingClipInstance)
                    recordingTimelineBranch.moveClip(
                            recordingInstance, carriedRecordingClipInstance,
                            carriedRecordingClipInstance.getStart() + shift,
                            carriedRecordingClipInstance.getLane() + rise);
            }

        focusClip(clipIndex);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_MOVED + recordingClipInstance.getSourceName());
    }

    public void toggleClipChannel(RecorderChannel channel) {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null || !channel.isIn(recordingClipInstance.resolveSourceChannelMask()))
            return;

        recordingClipInstance.setChannelMask(recordingClipInstance.getStoredChannelMask() ^ channel.getBit());
        markUnsaved();
    }

    public void toggleClipMute() {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null)
            return;

        recordingClipInstance.setMuted(!recordingClipInstance.isMuted());
        markUnsaved();
    }

    public void cycleClipTimeRamp(int direction) {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null)
            return;

        float[] ramps = RecorderSetting.RECORDER_TIME_RAMP_SECONDS;
        int index = 0;

        while (index < ramps.length && ramps[index] != recordingClipInstance.getTimeRampSeconds())
            index++;

        recordingClipInstance.setTimeRampSeconds(ramps[Math.floorMod(index + direction, ramps.length)]);
        markUnsaved();
    }

    public void splitClip() {
        if (requireSelectedClip() != null && !cutClip(selectedClip, playhead))
            setStatus(RecorderSetting.RECORDER_STATUS_OUTSIDE_CLIP);
    }

    private boolean cutClip(int clipIndex, float time) {

        if (!isClipIndex(clipIndex) || !canArrangeTimeline())
            return false;

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(clipIndex);
        int cut = recordingTimelineBranch.splitClip(recordingInstance, recordingClipInstance, time);

        if (cut == EngineSetting.INDEX_NOT_FOUND)
            return false;

        fitNoteClip(recordingClipInstance);
        fitNoteClip(recordingInstance.getClips().get(cut));
        clearNodeSelection();
        pickClip(cut);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_CUT + recordingClipInstance.getSourceName());

        return true;
    }

    // Cut \\

    public void hoverCut(float time, int lane, float secondsPerPixel, boolean snapping) {

        int clipIndex = isCutting() && canArrangeTimeline()
                ? recordingInstance.findClipAt(time, lane)
                : EngineSetting.INDEX_NOT_FOUND;

        this.cutHoverClip = clipIndex;

        if (clipIndex != EngineSetting.INDEX_NOT_FOUND)
            this.cutHoverTime = recordingTimelineBranch.resolveCut(
                    recordingInstance, recordingInstance.getClips().get(clipIndex), time, playhead,
                    snapping ? RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel : 0f);
    }

    public void clearCutHover() {
        this.cutHoverClip = EngineSetting.INDEX_NOT_FOUND;
    }

    public void trimClipStart() {
        trimClip(true);
    }

    public void trimClipEnd() {
        trimClip(false);
    }

    private void trimClip(boolean start) {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null)
            return;

        boolean trimmed = start
                ? recordingTimelineBranch.trimStart(recordingClipInstance, playhead)
                : recordingTimelineBranch.trimEnd(recordingClipInstance, playhead);

        if (!trimmed) {
            setStatus(RecorderSetting.RECORDER_STATUS_OUTSIDE_CLIP);
            return;
        }

        fitNoteClip(recordingClipInstance);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRIMMED + recordingClipInstance.getSourceName());
    }

    public void stampClip() {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null)
            return;

        pickClip(recordingTimelineBranch.stampClip(recordingInstance, recordingClipInstance, playhead));
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_STAMPED + recordingClipInstance.getSourceName());
    }

    public void removeClip() {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null)
            return;

        removeSelectedClips();
        this.playhead = Math.min(playhead, recordingInstance.getDuration());
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_CLIP_REMOVED + recordingClipInstance.getSourceName());
    }

    private void removeSelectedClips() {

        sortSelectedClips();

        for (int i = selectedClips.size() - 1; i >= 0; i--)
            recordingInstance.removeClip(selectedClips.getInt(i));

        clearSelection();
    }

    private void sortSelectedClips() {
        IntArrays.unstableSort(selectedClips.elements(), 0, selectedClips.size());
    }

    // Nesting \\

    public boolean openNested(int clipIndex) {

        releaseHeldPreview();

        if (!isClipIndex(clipIndex) || state.isSession())
            return false;

        String nestedName = recordingInstance.getClips().get(clipIndex).getNestedName();

        if (nestedName == null)
            return false;

        String parentName = recordingInstance.getRecordingName();

        saveRecording();

        if (!switchRecording(nestedName))
            return false;

        parentNames.add(parentName);
        revision++;

        return true;
    }

    public void backToParent() {

        releaseHeldPreview();

        if (parentNames.isEmpty() || state.isSession())
            return;

        String parentName = parentNames.pop();

        saveRecording();
        switchRecording(parentName);
        revision++;
    }

    public void nestSelection(String recordingName) {

        RecordingClipInstance focusedRecordingClipInstance = requireSelectedClip();

        if (focusedRecordingClipInstance == null)
            return;

        if (!isRecordingNameAvailable(recordingName)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NAME_TAKEN + recordingName);
            return;
        }

        float start = Float.MAX_VALUE;
        int lane = recordingInstance.getLaneCount();

        for (int i = 0; i < selectedClips.size(); i++) {

            RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(selectedClips.getInt(i));

            start = Math.min(start, recordingClipInstance.getStart());
            lane = Math.min(lane, recordingClipInstance.getLane());
        }

        mediaDirectory.mkdirs();

        if (!recordingFileBranch.write(getRecordingFile(recordingName),
                collectSelection(recordingName, start, lane))) {
            setStatus(RecorderSetting.RECORDER_STATUS_SAVE_FAILED + recordingName);
            return;
        }

        removeSelectedClips();
        layRecording(recordingName, start, lane);
        setStatus(RecorderSetting.RECORDER_STATUS_NESTED + recordingName);
    }

    private RecordingInstance collectSelection(String recordingName, float start, int lane) {

        RecordingInstance nestedRecordingInstance = create(RecordingInstance.class);

        nestedRecordingInstance.constructor(
                recordingName,
                recordingInstance.getWorldName(),
                recordingInstance.getTempo(),
                recordingInstance.getBeatsPerBar(),
                recordingInstance.getBeatUnit(),
                recordingInstance.getKeyRoot(),
                recordingInstance.getKeyScale(),
                new RecordingExportStruct());

        sortSelectedClips();

        for (int i = 0; i < selectedClips.size(); i++) {

            RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(selectedClips.getInt(i));
            RecordingTakeStruct clipRecordingTakeStruct = recordingClipInstance.getTake();

            if (clipRecordingTakeStruct != null
                    && !nestedRecordingInstance.getTakes().contains(clipRecordingTakeStruct))
                nestedRecordingInstance.addTake(clipRecordingTakeStruct);

            nestedRecordingInstance.addClip(
                    recordingClipInstance.copyTo(
                            recordingClipInstance.getLane() - lane, recordingClipInstance.getStart() - start));
        }

        return nestedRecordingInstance;
    }

    // Laying a recording \\

    public void beginRecordingDrag(String recordingName, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || state == RecorderState.RECORDING || state == RecorderState.EXPORTING)
            return;

        beginDrag(RecorderDragKind.RECORDING, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, 0f, 0f);
        recordingDragStruct.carry(recordingName);
    }

    public void beginNoteDrag(
            String instrumentName,
            int pitch,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        if (recordingDragStruct.isActive() || !ensureRecording() || !canArrangeTimeline())
            return;

        beginDrag(RecorderDragKind.NOTE, pitch, EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, 0f, 0f);
        recordingDragStruct.carry(instrumentName);
    }

    public void placeRecording(String recordingName, float start, int lane) {

        if (!canArrangeTimeline())
            return;

        if (layRecording(recordingName, start, lane))
            setStatus(RecorderSetting.RECORDER_STATUS_PLACED + recordingName);
    }

    private boolean layRecording(String recordingName, float start, int lane) {

        RecordingInstance childRecordingInstance = recordingSourceBranch.requireChild(recordingName);

        if (childRecordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_UNREADABLE + recordingName);
            return false;
        }

        String loop = recordingSourceBranch.findLoopLaying(recordingInstance, childRecordingInstance);

        if (loop != null) {
            setStatus(RecorderSetting.RECORDER_STATUS_LOOP_REFUSED + loop);
            return false;
        }

        if (!recordingSourceBranch.isWorldShared(recordingInstance, childRecordingInstance)) {
            setStatus(RecorderSetting.RECORDER_STATUS_OTHER_WORLD + childRecordingInstance.getWorldName());
            return false;
        }

        RecordingClipInstance recordingClipInstance = recordingTimelineBranch.createRecordingClip(
                recordingName, 0f, childRecordingInstance.getDuration(), lane, start,
                RecorderSetting.RECORDER_CHANNEL_MASK_ALL);

        recordingClipInstance.bindChild(childRecordingInstance);
        pickClip(recordingTimelineBranch.placeClip(recordingInstance, recordingClipInstance));
        markUnsaved();

        return true;
    }

    private RecordingClipInstance requireSelectedClip() {

        if (!canArrangeTimeline())
            return null;

        if (!isClipIndex(selectedClip)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_CLIP);
            return null;
        }

        return recordingInstance.getClips().get(selectedClip);
    }

    private boolean ensureRecording() {
        return recordingInstance != null || createRecording(resolveDefaultRecordingName());
    }

    private boolean canEditTimeline() {
        return recordingInstance != null && state != RecorderState.RECORDING && state != RecorderState.EXPORTING;
    }

    private boolean canArrangeTimeline() {
        return canEditTimeline() && !recordingInstance.isAnimation();
    }

    // Drag \\

    public void beginTakeDrag(int takeIndex, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || !canArrangeTimeline() || !isTakeIndex(takeIndex))
            return;

        beginDrag(
                RecorderDragKind.TAKE, takeIndex, EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, 0f,
                0f);
    }

    public void beginSoundDrag(int soundID, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || !ensureRecording() || !canArrangeTimeline())
            return;

        beginDrag(
                RecorderDragKind.SOUND, soundID, EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, 0f, 0f);
    }

    public void beginTransitionDrag(int transitionID, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || !canArrangeTimeline())
            return;

        beginDrag(RecorderDragKind.TRANSITION, transitionID, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, 0f, 0f);
    }

    public void pressLanes(
            float time,
            int lane,
            boolean nameRow,
            boolean extending,
            float secondsPerPixel,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        if (recordingDragStruct.isActive() || recordingInstance == null)
            return;

        if (isHanding()) {
            beginDrag(RecorderDragKind.PAN, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            return;
        }

        if (recordingInstance.isAnimation()) {
            pressAnimationLayer(windowInstance, pressX, pressY, time, lane);
            return;
        }

        int clipIndex = canArrangeTimeline() ? recordingInstance.findClipAt(time, lane) : EngineSetting.INDEX_NOT_FOUND;

        if (isCutting() && clipIndex != EngineSetting.INDEX_NOT_FOUND) {
            beginDrag(RecorderDragKind.CUT, clipIndex, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            landCut(time, RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel);
            return;
        }

        int startEdge = canArrangeTimeline() ? recordingTimelineBranch.findStartEdge(
                recordingInstance, time, lane, RecorderSetting.RECORDER_EDGE_GRAB_PIXELS * secondsPerPixel)
                : EngineSetting.INDEX_NOT_FOUND;
        int endEdge = canArrangeTimeline() ? recordingTimelineBranch.findEndEdge(
                recordingInstance, time, lane, RecorderSetting.RECORDER_EDGE_GRAB_PIXELS * secondsPerPixel)
                : EngineSetting.INDEX_NOT_FOUND;

        if (startEdge != EngineSetting.INDEX_NOT_FOUND || endEdge != EngineSetting.INDEX_NOT_FOUND) {
            beginTrimDrag(time, startEdge, endEdge, clipIndex, windowInstance, pressX, pressY);
            return;
        }

        int transitionTarget = canArrangeTimeline()
                ? recordingTransitionBranch.findTransitionAt(recordingInstance, time, lane, 0f)
                : EngineSetting.INDEX_NOT_FOUND;

        if (transitionTarget != EngineSetting.INDEX_NOT_FOUND) {
            beginDrag(RecorderDragKind.TRANSITION_LENGTH, recordingTransitionBranch.toClipIndex(transitionTarget),
                    EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, time, 0f);
            recordingDragStruct.aim(transitionTarget);
            return;
        }

        if (clipIndex == EngineSetting.INDEX_NOT_FOUND) {
            beginDrag(RecorderDragKind.PAN, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            return;
        }

        float notchTolerance = RecorderSetting.RECORDER_NOTCH_GRAB_PIXELS * secondsPerPixel;
        RecordingTakeStruct clipRecordingTakeStruct = recordingInstance.getClips().get(clipIndex).getTake();
        int nodeIndex =
                clipRecordingTakeStruct != null
                        ? recordingNodeBranch.findNodeAt(
                                nodes, clipIndex, clipRecordingTakeStruct.getPlayerTrack(), time, nameRow,
                                notchTolerance)
                        : EngineSetting.INDEX_NOT_FOUND;

        if (nodeIndex != EngineSetting.INDEX_NOT_FOUND && isNodeGrabbed(nodes.get(nodeIndex), time, notchTolerance)) {
            RecordingNodeStruct recordingNodeStruct = nodes.get(nodeIndex);

            beginDrag(
                    RecorderDragKind.NODE, clipIndex, nodeIndex, windowInstance, pressX, pressY, time,
                    recordingNodeStruct.getKind() == RecorderNodeKind.GESTURE
                            ? time - recordingNodeStruct.getStart()
                            : 0f);
            return;
        }

        beginDrag(RecorderDragKind.CLIP, clipIndex, nodeIndex, windowInstance, pressX, pressY, time,
                time - recordingInstance.getClips().get(clipIndex).getStart());
        recordingDragStruct.anchorSelection(extending, false, selectedClips.contains(clipIndex));
    }

    private void pressAnimationLayer(WindowInstance windowInstance, float pressX, float pressY, float time, int lane) {

        int layerClip = recordingInstance.findClipAt(time, lane);

        if (layerClip != EngineSetting.INDEX_NOT_FOUND && layerClip != selectedClip) {
            pickClip(layerClip);
            revision++;
        }

        beginDrag(RecorderDragKind.PAN, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, time, 0f);
    }

    public void pressViewScroll(WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || recordingInstance == null)
            return;

        beginDrag(RecorderDragKind.SCROLL, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, 0f, 0f);
    }

    private void beginTrimDrag(
            float time,
            int startEdge,
            int endEdge,
            int clipIndex,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        boolean start;

        if (clipIndex != EngineSetting.INDEX_NOT_FOUND && (startEdge == clipIndex) != (endEdge == clipIndex))
            start = startEdge == clipIndex;
        else if (startEdge == EngineSetting.INDEX_NOT_FOUND || endEdge == EngineSetting.INDEX_NOT_FOUND)
            start = startEdge != EngineSetting.INDEX_NOT_FOUND;
        else
            start = Math.abs(recordingInstance.getClips().get(startEdge).getStart() - time)
                    <= Math.abs(recordingInstance.getClips().get(endEdge).getEnd() - time);

        beginDrag(start ? RecorderDragKind.TRIM_START : RecorderDragKind.TRIM_END, start ? startEdge : endEdge,
                EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, time, 0f);
    }

    private boolean isNodeGrabbed(RecordingNodeStruct recordingNodeStruct, float time, float notchTolerance) {
        return recordingNodeStruct.isMovable() && (recordingNodeStruct.getKind() == RecorderNodeKind.GESTURE
                || recordingNodeBranch.isOnNotch(recordingNodeStruct, time, notchTolerance));
    }

    private void beginDrag(
            RecorderDragKind kind,
            int index,
            int nodeIndex,
            WindowInstance windowInstance,
            float pressX,
            float pressY,
            float pressTime,
            float grabOffset) {

        recordingDragStruct.begin(
                kind, index, nodeIndex, windowInstance, pressX, pressY, pressTime, grabOffset,
                recordingViewStruct.getStart());
        recordingDragStruct.land(false, pressTime, EngineSetting.INDEX_NOT_FOUND);
        revision++;
    }

    public void dragTo(
            float x,
            float y,
            boolean overLanes,
            float time,
            int lane,
            float secondsPerPixel,
            boolean snapping) {

        if (!recordingDragStruct.isActive())
            return;

        recordingDragStruct.travel(x, y, RecorderSetting.RECORDER_DRAG_THRESHOLD_PIXELS);

        float tolerance = snapping ? RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel : 0f;

        switch (recordingDragStruct.getKind()) {
            case TAKE, SOUND, RECORDING, NOTE, CLIP -> landSpan(overLanes, time, lane, tolerance);
            case TRIM_START, TRIM_END -> landEdge(time, tolerance);
            case CUT -> landCut(time, tolerance);
            case NODE -> landNode(time);
            case PAN, SCROLL -> panView(x, secondsPerPixel);
            case TRANSITION -> landTransition(overLanes, time, lane,
                    RecorderSetting.RECORDER_EDGE_GRAB_PIXELS * secondsPerPixel);
            case TRANSITION_LENGTH -> landTransitionLength(time, tolerance);
            case FILTER -> landFilter(overLanes, time, lane);
            case KEY, GRAPH_KEY, HANDLE_IN, HANDLE_OUT, KEYS_PRESS, GRAPH_PRESS, GRAPH_PAN, KEYS_BOX, GRAPH_BOX,
                    SOUND_EVENT, NONE -> {
            }
        }
    }

    public void dragSoundOverKeys(float x, float y, float time) {

        if (recordingDragStruct.getKind() != RecorderDragKind.SOUND)
            return;

        recordingDragStruct.travel(x, y, RecorderSetting.RECORDER_DRAG_THRESHOLD_PIXELS);
        recordingDragStruct.landOnKeys(time);
    }

    private void landSpan(boolean overLanes, float time, int lane, float tolerance) {

        if (recordingInstance == null) {
            recordingDragStruct.land(false, time, lane);
            return;
        }

        RecordingClipInstance ignoredRecordingClipInstance = recordingDragStruct.getKind() == RecorderDragKind.CLIP
                ? recordingInstance.getClips().get(recordingDragStruct.getIndex())
                : null;
        float length = resolveDragLength();
        float start = Math.max(
                0f,
                recordingTimelineBranch.snapSpan(
                        recordingInstance, Math.max(0f, time - recordingDragStruct.getGrabOffset()), length,
                        playhead, tolerance, ignoredRecordingClipInstance));

        recordingDragStruct.land(
                overLanes, start,
                recordingTimelineBranch.resolveLane(
                        recordingInstance, start, start + length, lane, ignoredRecordingClipInstance));
    }

    private void landEdge(float time, float tolerance) {

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(recordingDragStruct.getIndex());
        float snapped =
                recordingTimelineBranch.snapTime(recordingInstance, time, playhead, tolerance, recordingClipInstance);

        recordingDragStruct.land(true, recordingDragStruct.getKind() == RecorderDragKind.TRIM_START
                ? recordingTimelineBranch.resolveTrimStart(recordingInstance, recordingClipInstance, snapped)
                : recordingTimelineBranch.resolveTrimEnd(recordingInstance, recordingClipInstance, snapped),
                recordingClipInstance.getLane());
    }

    private void landCut(float time, float tolerance) {

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(recordingDragStruct.getIndex());

        recordingDragStruct.land(
                true,
                recordingTimelineBranch.resolveCut(recordingInstance, recordingClipInstance, time, playhead, tolerance),
                recordingClipInstance.getLane());
    }

    private void landNode(float time) {

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(recordingDragStruct.getIndex());

        recordingDragStruct.land(
                true,
                recordingNodeBranch.resolveLanding(
                        nodes.get(recordingDragStruct.getNode()), recordingClipInstance,
                        time - recordingDragStruct.getGrabOffset()),
                recordingClipInstance.getLane());
    }

    private void landTransition(boolean overLanes, float time, int lane, float tolerance) {

        int target = overLanes && canArrangeTimeline()
                ? recordingTransitionBranch.findDropTarget(recordingInstance, time, lane, tolerance)
                : EngineSetting.INDEX_NOT_FOUND;

        recordingDragStruct.aim(target);

        if (target == EngineSetting.INDEX_NOT_FOUND) {
            recordingDragStruct.land(false, time, lane);
            return;
        }

        RecordingClipInstance recordingClipInstance =
                recordingInstance.getClips().get(recordingTransitionBranch.toClipIndex(target));

        recordingDragStruct.land(
                true,
                recordingTransitionBranch.resolveEdgeTime(
                        recordingClipInstance, recordingTransitionBranch.toEdge(target)),
                recordingClipInstance.getLane());
    }

    private void landFilter(boolean overLanes, float time, int lane) {

        int target = overLanes && canArrangeTimeline()
                ? recordingFilterBranch.findDropTarget(recordingInstance, time, lane)
                : EngineSetting.INDEX_NOT_FOUND;

        recordingDragStruct.aim(target);

        if (target == EngineSetting.INDEX_NOT_FOUND) {
            recordingDragStruct.land(false, time, lane);
            return;
        }

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(target);

        recordingDragStruct.land(true, recordingClipInstance.getStart(), recordingClipInstance.getLane());
    }

    private void landTransitionLength(float time, float tolerance) {

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(recordingDragStruct.getIndex());
        RecorderClipEdge edge = recordingTransitionBranch.toEdge(recordingDragStruct.getTarget());
        float snapped =
                recordingTimelineBranch.snapTime(recordingInstance, time, playhead, tolerance, recordingClipInstance);

        recordingDragStruct.land(
                true,
                recordingTransitionBranch.resolveFarSide(
                        recordingClipInstance, edge,
                        recordingTransitionBranch.resolveSecondsTo(recordingClipInstance, edge, snapped)),
                recordingClipInstance.getLane());
    }

    private void panView(float x, float secondsPerPixel) {
        if (recordingDragStruct.isMoved()
                && recordingViewStruct.scrollTo(
                        recordingDragStruct.getViewStart() - (x - recordingDragStruct.getPressX()) * secondsPerPixel,
                        resolveTimelineSpan()))
            viewRevision++;
    }

    public void endDrag() {

        if (!recordingDragStruct.isActive())
            return;

        RecorderDragKind kind = recordingDragStruct.getKind();
        int index = recordingDragStruct.getIndex();
        int nodeIndex = recordingDragStruct.getNode();
        boolean moved = recordingDragStruct.isMoved();
        boolean dropped = moved && recordingDragStruct.isOverLanes();
        boolean droppedOnKeys = recordingDragStruct.isOverKeys();
        float pressTime = recordingDragStruct.getPressTime();
        float landingStart = recordingDragStruct.getLandingStart();
        int landingLane = recordingDragStruct.getLandingLane();
        boolean extending = recordingDragStruct.isExtending();
        boolean subtracting = recordingDragStruct.isSubtracting();
        boolean keySelected = recordingDragStruct.isKeySelected();
        float reachTime = recordingDragStruct.getReachTime();
        double pressValue = recordingDragStruct.getPressValue();
        double reachValue = recordingDragStruct.getReachValue();
        int target = recordingDragStruct.getTarget();
        String carriedName = recordingDragStruct.getName();
        boolean handing = isHanding();

        cancelDrag();

        switch (kind) {
            case TAKE -> {
                if (dropped)
                    placeTake(index, landingStart, landingLane);
                else
                    selectTake(index);
            }
            case RECORDING -> {
                if (dropped)
                    placeRecording(carriedName, landingStart, landingLane);
                else if (!moved)
                    openRecording(carriedName);
            }
            case NOTE -> {
                if (dropped)
                    placeNote(carriedName, index, landingStart, landingLane);
            }
            case SOUND -> {
                if (dropped)
                    placeSound(index, landingStart, landingLane);
                else if (moved && droppedOnKeys)
                    addSound(index, landingStart);
            }
            case SOUND_EVENT -> {
                if (moved)
                    moveSound(nodeIndex, landingStart);
            }
            case TRANSITION -> {
                if (moved && target != EngineSetting.INDEX_NOT_FOUND)
                    placeTransition(index, target);
            }
            case TRANSITION_LENGTH -> {
                if (moved)
                    stretchTransition(target, landingStart);
                else
                    selectTransition(target);
            }
            case FILTER -> {
                if (moved && target != EngineSetting.INDEX_NOT_FOUND)
                    placeFilter(carriedName, target);
                else if (!moved)
                    selectFilter(carriedName);
            }
            case CLIP -> {
                if (dropped)
                    moveClip(index, landingStart, landingLane);
                else if (extending)
                    toggleClipSelection(index);
                else if (nodeIndex != EngineSetting.INDEX_NOT_FOUND)
                    selectNode(nodeIndex);
                else if (!openOnSecondClick(index))
                    selectClipAlone(index);
            }
            case CUT -> {
                if (!cutClip(index, landingStart))
                    setStatus(RecorderSetting.RECORDER_STATUS_CUT_TOO_NEAR);
            }
            case TRIM_START, TRIM_END -> {
                if (moved)
                    trimClipTo(index, landingStart, kind == RecorderDragKind.TRIM_START);
                else
                    selectClipAlone(index);
            }
            case NODE -> {
                if (moved)
                    moveNode(nodeIndex, landingStart);
                else
                    selectNode(nodeIndex);
            }
            case PAN -> {
                if (!moved && !handing)
                    seek(pressTime);
            }
            case SCROLL -> {
            }
            case KEY, GRAPH_KEY -> {
                if (moved && !subtracting)
                    finishKeyEdit(recordingKeySelectionStruct.size() == 1
                            ? RecorderSetting.RECORDER_STATUS_KEY_MOVED
                            : RecorderSetting.RECORDER_STATUS_KEYS_MOVED);
                else if (!moved)
                    pickPressedKeys(extending, subtracting, keySelected);
            }
            case HANDLE_IN, HANDLE_OUT -> {
                if (moved)
                    finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEY_MOVED);
                else
                    selectKey(index);
            }
            case KEYS_PRESS, GRAPH_PRESS -> {
                if (!moved && !handing && nodeIndex != EngineSetting.INDEX_NOT_FOUND)
                    selectNode(nodeIndex);
                else if (!moved && !handing)
                    releaseKeyAt(pressTime);
            }
            case GRAPH_PAN -> {
            }
            case KEYS_BOX, GRAPH_BOX -> {
                if (moved && kind == RecorderDragKind.GRAPH_BOX)
                    boxKeys(pressTime, reachTime, Math.min(pressValue, reachValue),
                            Math.max(pressValue, reachValue), extending, subtracting);
                else if (moved)
                    boxKeys(pressTime, reachTime, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY,
                            extending, subtracting);
                else if (extending || subtracting)
                    seek(pressTime);
                else
                    releaseKeyAt(pressTime);
            }
            case NONE -> {
            }
        }
    }

    public void cancelDrag() {

        if (!recordingDragStruct.isActive())
            return;

        recordingDragStruct.clear();
        revision++;
    }

    public float resolveDragLength() {
        return switch (recordingDragStruct.getKind()) {
            case TAKE -> recordingInstance.getTakes().get(recordingDragStruct.getIndex()).getDuration();
            case SOUND -> soundManager.getSoundHandleFromSoundID(recordingDragStruct.getIndex()).getPlayedLength();
            case RECORDING -> resolveRecordingLength(recordingDragStruct.getName());
            case NOTE -> (float) recordingInstance.getTempo().toSeconds(recordingInstance.getBeatTicks());
            case CLIP -> recordingInstance.getClips().get(recordingDragStruct.getIndex()).getLength();
            case TRIM_START, TRIM_END, CUT, NODE, PAN, SCROLL, KEY, GRAPH_KEY, HANDLE_IN, HANDLE_OUT, KEYS_PRESS,
                    GRAPH_PRESS, GRAPH_PAN, KEYS_BOX, GRAPH_BOX, SOUND_EVENT, TRANSITION, TRANSITION_LENGTH, FILTER,
                    NONE -> 0f;
        };
    }

    private float resolveRecordingLength(String recordingName) {

        RecordingInstance childRecordingInstance = recordingSourceBranch.requireChild(recordingName);

        return childRecordingInstance != null ? childRecordingInstance.getDuration() : 0f;
    }

    // Nodes \\

    public void selectNode(int nodeIndex) {

        if (!isNodeIndex(nodeIndex))
            return;

        RecordingNodeStruct recordingNodeStruct = nodes.get(nodeIndex);

        selectClip(recordingNodeStruct.getClipIndex());
        anchorNode(recordingNodeStruct, recordingNodeStruct.getTakeStart());
        this.selectedNode = nodeIndex;
        clearTransitionSelection();
        clearKeySelection();
        releaseSound();
        keysRevision++;
    }

    public void nextNodeState() {
        stepNodeState(1);
    }

    public void previousNodeState() {
        stepNodeState(-1);
    }

    private void stepNodeState(int step) {

        RecordingNodeStruct recordingNodeStruct = requireSelectedNode();

        if (recordingNodeStruct == null || recordingNodeStruct.getKind() != RecorderNodeKind.MOVEMENT)
            return;

        recordingNodeBranch.stepState(resolveNodeTrack(recordingNodeStruct), recordingNodeStruct, step);
        markUnsaved();

        if (isNodeIndex(selectedNode))
            setStatus(RecorderSetting.RECORDER_STATUS_NODE_CHANGED + nodes.get(selectedNode).getLabel());
    }

    public void removeNode() {

        RecordingNodeStruct recordingNodeStruct = requireSelectedNode();

        if (recordingNodeStruct == null)
            return;

        String label = recordingNodeStruct.getLabel();

        if (recordingNodeStruct.getKind() == RecorderNodeKind.GESTURE) {
            recordingNodeBranch.removeGesture(resolveNodeTrack(recordingNodeStruct), recordingNodeStruct);
            clearNodeSelection();
        } else if (!recordingNodeBranch.removeMovement(resolveNodeTrack(recordingNodeStruct), recordingNodeStruct)) {
            setStatus(RecorderSetting.RECORDER_STATUS_ONLY_MOVEMENT);
            return;
        }

        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_NODE_REMOVED + label);
    }

    public void moveNode(int nodeIndex, float time) {

        if (!isNodeIndex(nodeIndex) || !canArrangeTimeline())
            return;

        RecordingNodeStruct recordingNodeStruct = nodes.get(nodeIndex);

        if (!recordingNodeStruct.isMovable())
            return;

        RecordingClipInstance recordingClipInstance =
                recordingInstance.getClips().get(recordingNodeStruct.getClipIndex());
        float takeTime = recordingClipInstance.toChildTime(
                recordingNodeBranch.resolveLanding(recordingNodeStruct, recordingClipInstance, time));
        String label = recordingNodeStruct.getLabel();

        if (recordingNodeStruct.getKind() == RecorderNodeKind.MOVEMENT)
            recordingNodeBranch.retimeMovement(resolveNodeTrack(recordingNodeStruct), recordingNodeStruct, takeTime);
        else
            recordingNodeBranch.moveGesture(resolveNodeTrack(recordingNodeStruct), recordingNodeStruct, takeTime);

        focusClip(recordingNodeStruct.getClipIndex());
        anchorNode(recordingNodeStruct, takeTime);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_RETIMED + label);
    }

    private RecordingNodeStruct requireSelectedNode() {

        if (!canArrangeTimeline())
            return null;

        if (!isNodeIndex(selectedNode)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_NODE);
            return null;
        }

        return nodes.get(selectedNode);
    }

    private RecordingBodyTrackStruct resolveNodeTrack(RecordingNodeStruct recordingNodeStruct) {
        return recordingNodeStruct.getTrack();
    }

    private void anchorNode(RecordingNodeStruct recordingNodeStruct, float takeTime) {

        this.selectedNodeClip = recordingNodeStruct.getClipIndex();
        this.selectedNodeRecordingBodyTrackStruct = recordingNodeStruct.getTrack();
        this.selectedNodeKind = recordingNodeStruct.getKind();
        this.selectedNodeTime = takeTime;
    }

    private void clearNodeSelection() {

        this.selectedNode = EngineSetting.INDEX_NOT_FOUND;
        this.selectedNodeClip = EngineSetting.INDEX_NOT_FOUND;
        this.selectedNodeRecordingBodyTrackStruct = null;
        this.selectedNodeKind = null;
    }

    private void rebuildNodes() {

        recordingNodeBranch.collectNodes(recordingInstance, nodes);

        this.selectedNode =
                selectedNodeKind != null
                        ? recordingNodeBranch.findNode(
                                nodes, selectedNodeClip, selectedNodeRecordingBodyTrackStruct, selectedNodeKind,
                                selectedNodeTime)
                        : EngineSetting.INDEX_NOT_FOUND;
    }

    // Music \\

    public void placeNote(String instrumentName, int pitch, float start, int lane) {

        if (!canArrangeTimeline())
            return;

        int startTick = toTick(start);
        float from = (float) recordingInstance.getTempo().toSeconds(startTick);
        float to = (float) recordingInstance.getTempo().toSeconds(startTick + recordingInstance.getBeatTicks());
        SongClipStruct noteSongClipStruct = createNoteClip(
                instrumentName,
                pitch,
                RecorderSetting.RECORDER_NOTE_VELOCITY,
                recordingInstance.getBeatTicks(),
                MusicSetting.DEFAULT_SONG_CLIP_VOLUME,
                MusicSetting.DEFAULT_SONG_CLIP_TRANSPOSE);
        RecordingClipInstance recordingClipInstance =
                recordingTimelineBranch.createNotesClip(noteSongClipStruct, 0f, to - from, lane, from);

        recordingSourceBranch.bindClip(recordingInstance, recordingClipInstance);
        pickClip(recordingTimelineBranch.placeClip(recordingInstance, recordingClipInstance));
        soundRevision++;
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_NOTE_PLACED + recordingClipInstance.resolveLabelName());
    }

    private void fitNoteClip(RecordingClipInstance recordingClipInstance) {

        if (!recordingClipInstance.isNoteClip())
            return;

        SongClipStruct noteSongClipStruct = recordingClipInstance.getSongClip();
        int length = Math.max(1, toTick(recordingClipInstance.getEnd()) - toTick(recordingClipInstance.getStart()));

        recordingClipInstance.setSpan(0f, recordingClipInstance.getLength());
        replaceSongClip(recordingClipInstance, createNoteClip(
                noteSongClipStruct.getInstrumentName(),
                noteSongClipStruct.getNotePitch(0),
                noteSongClipStruct.getNoteVelocity(0),
                length,
                noteSongClipStruct.getVolume(),
                noteSongClipStruct.getTranspose()));
    }

    private SongClipStruct createNoteClip(
            String instrumentName,
            int pitch,
            int velocity,
            int length,
            float volume,
            int transpose) {

        int[] notes = new int[MusicSetting.SONG_NOTE_STRIDE];

        notes[MusicSetting.SONG_NOTE_START] = 0;
        notes[MusicSetting.SONG_NOTE_LENGTH] = length;
        notes[MusicSetting.SONG_NOTE_PITCH] = pitch;
        notes[MusicSetting.SONG_NOTE_VELOCITY] = velocity;

        return new SongClipStruct(
                SongClipKind.NOTES,
                0,
                0,
                length,
                MusicSetting.DEFAULT_SONG_CLIP_OFFSET,
                MusicSetting.DEFAULT_SONG_CLIP_MUTED,
                volume,
                transpose,
                instrumentName,
                notes,
                MusicSetting.SONG_REFERENCE_NONE,
                MusicSetting.SONG_REFERENCE_NONE);
    }

    public void replaceSongClip(RecordingClipInstance recordingClipInstance, SongClipStruct songClipStruct) {

        if (recordingInstance == null || !recordingInstance.getClips().contains(recordingClipInstance))
            return;

        recordingClipInstance.setSongClip(songClipStruct);
        recordingSourceBranch.bindClip(recordingInstance, recordingClipInstance);
        soundRevision++;
        markUnsaved();
    }

    public int toTick(float time) {
        return (int) Math.round(recordingInstance.getTempo().toTicks(time));
    }

    // Tempo, Meter and Key \\

    public void setTempo(float bpm) {

        if (!canArrangeTimeline())
            return;

        SongTempoStruct previousSongTempoStruct = recordingInstance.getTempo();
        int[] ticks = new int[previousSongTempoStruct.getChangeCount()];
        float[] bpms = new float[ticks.length];

        for (int i = 0; i < ticks.length; i++) {
            ticks[i] = previousSongTempoStruct.getTick(i);
            bpms[i] = previousSongTempoStruct.getBpm(i);
        }

        bpms[0] = Math.clamp(Math.round(bpm * RecorderSetting.RECORDER_BPM_PRECISION)
                / RecorderSetting.RECORDER_BPM_PRECISION, MusicSetting.SONG_BPM_MIN, MusicSetting.SONG_BPM_MAX);
        retime(previousSongTempoStruct, new SongTempoStruct(ticks, bpms));
    }

    private void retime(SongTempoStruct previousSongTempoStruct, SongTempoStruct nextSongTempoStruct) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            double startTick = previousSongTempoStruct.toTicks(recordingClipInstance.getStart());
            float start = (float) nextSongTempoStruct.toSeconds(startTick);

            if (recordingClipInstance.getSongClip() != null) {

                float origin = (float) nextSongTempoStruct.toSeconds(
                        previousSongTempoStruct.toTicks(recordingClipInstance.getOrigin()));
                float end = (float) nextSongTempoStruct.toSeconds(
                        previousSongTempoStruct.toTicks(recordingClipInstance.getEnd()));

                recordingClipInstance.setSpan(start - origin, end - origin);
            }

            recordingClipInstance.setStart(start);
        }

        this.playhead = (float) nextSongTempoStruct.toSeconds(previousSongTempoStruct.toTicks(playhead));
        recordingInstance.setTempo(nextSongTempoStruct);
        rebindMusic();
    }

    public void setMeter(int beatsPerBar, int beatUnit) {

        if (!canArrangeTimeline() || beatsPerBar < 1 || beatsPerBar > MusicSetting.SONG_BEATS_PER_BAR_MAX
                || beatUnit < 1 || beatUnit > MusicSetting.SONG_BEAT_UNIT_MAX || Integer.bitCount(beatUnit) != 1)
            return;

        recordingInstance.setMeter(beatsPerBar, beatUnit);
        rebindMusic();
    }

    public void setKey(int keyRoot, NoteScale keyScale) {

        if (recordingInstance == null)
            return;

        recordingInstance.setKey(Math.floorMod(keyRoot, MusicSetting.NOTE_SEMITONES_PER_OCTAVE), keyScale);
        markUnsaved();
    }

    private void rebindMusic() {

        recordingSourceBranch.bind(recordingInstance);
        soundRevision++;
        viewRevision++;
        markUnsaved();
    }

    // Mixer \\

    public void selectLane(int lane) {

        if (recordingInstance == null || lane < 0 || lane >= recordingInstance.getLaneCount())
            return;

        this.selectedLane = lane;
        revision++;
    }

    public void setLaneName(int lane, String name) {
        if (isLaneIndex(lane)) {
            recordingInstance.getLane(lane).setName(name);
            markUnsaved();
        }
    }

    public void setLaneVolume(int lane, float volume) {
        if (isLaneIndex(lane)) {
            recordingInstance.getLane(lane).setVolume(volume);
            markUnsaved();
        }
    }

    public void setLanePan(int lane, float pan) {
        if (isLaneIndex(lane)) {
            recordingInstance.getLane(lane).setPan(pan);
            markUnsaved();
        }
    }

    public void toggleLaneMute(int lane) {
        if (isLaneIndex(lane)) {
            recordingInstance.getLane(lane).setMuted(!recordingInstance.getLane(lane).isMuted());
            markUnsaved();
        }
    }

    public void toggleLaneSolo(int lane) {
        if (isLaneIndex(lane)) {
            recordingInstance.getLane(lane).setSolo(!recordingInstance.getLane(lane).isSolo());
            markUnsaved();
        }
    }

    public String formatLaneNameInput() {
        return recordingInstance.getLane(selectedLane).getName();
    }

    public boolean isLaneNameValid(String text) {
        return isLaneIndex(selectedLane);
    }

    public void setSelectedLaneName(String text) {
        setLaneName(selectedLane, text.trim());
    }

    private boolean isLaneIndex(int lane) {
        return recordingInstance != null && lane >= 0 && lane < recordingInstance.getLaneCount();
    }

    // Music Export \\

    public void exportMidi() {

        if (recordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_RECORDING);
            return;
        }

        if (refuseAnimation())
            return;

        File file = new File(new File(internal.path, EngineSetting.MEDIA_USER_DIRECTORY),
                recordingInstance.getRecordingName() + RecorderSetting.RECORDER_EXTENSION_SEPARATOR
                        + MusicSetting.SONG_USER_FILE_EXTENSION);

        file.getParentFile().mkdirs();

        try {
            int leftOut = SongMidiUtility.write(
                    recordingMusicBranch.toSong(recordingInstance, true), file, instrumentManager);

            setStatus(leftOut == 0
                    ? RecorderSetting.RECORDER_STATUS_MIDI_EXPORTED + file.getAbsolutePath()
                    : String.format(RecorderSetting.RECORDER_STATUS_MIDI_EXPORTED_FORMAT, file.getAbsolutePath(),
                            leftOut));
        } catch (InternalException e) {
            setStatus(RecorderSetting.RECORDER_STATUS_MIDI_FAILED + e.getMessage());
        }
    }

    // Music
    public void exportMusic() {

        if (recordingInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_RECORDING);
            return;
        }

        if (refuseAnimation())
            return;

        if (recordingRenderBranch.isRunning()) {
            setStatus(RecorderSetting.RECORDER_STATUS_RENDER_RUNNING);
            return;
        }

        saveRecording();

        String recordingName = recordingInstance.getRecordingName();
        File songFile = ArpgUtility.resolveFile(
                new File(exportDirectory, RecorderSetting.RECORDER_EXPORT_SONG_DIRECTORY), recordingName);
        File soundFile = new File(new File(exportDirectory, RecorderSetting.RECORDER_EXPORT_SOUND_DIRECTORY),
                recordingName + RecorderSetting.RECORDER_EXTENSION_SEPARATOR + EngineSetting.SOUND_FILE_EXTENSION);

        if (!recordingMusicBranch.writeSong(songFile, recordingInstance)) {
            setStatus(RecorderSetting.RECORDER_STATUS_SAVE_FAILED + songFile.getAbsolutePath());
            return;
        }

        String refusal = recordingRenderBranch.begin(soundFile, recordingMusicBranch.toSong(recordingInstance, true));

        setStatus(refusal != null ? refusal : RecorderSetting.RECORDER_STATUS_RENDERING_FORMAT.formatted(0));
    }

    private void updateRender() {

        if (!recordingRenderBranch.isRunning() && !recordingRenderBranch.isFinished())
            return;

        if (recordingRenderBranch.isFinished()) {
            setStatus(recordingRenderBranch.collectResult());
            return;
        }

        int percent = recordingRenderBranch.getPercent();

        if (percent != renderPercent) {
            this.renderPercent = percent;
            setStatus(RecorderSetting.RECORDER_STATUS_RENDERING_FORMAT.formatted(percent));
        }
    }

    // Rows \\

    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows, boolean timeline) {
        if (timeline)
            recordingRowBranch.buildTimelineRows(rows);
        else
            recordingRowBranch.buildTransportRows(rows);
    }

    public void buildSettingsRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        recordingRowBranch.buildSettingsRows(rows);
    }

    public void buildKeyRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        recordingRowBranch.buildKeyRows(rows);
    }

    public String getRowsTitle(boolean keys) {

        if (keys)
            return RecorderSetting.RECORDER_KEYS_PROPERTIES_TITLE;

        return recordingInstance != null && recordingInstance.isAnimation()
                ? RecorderSetting.RECORDER_ANIMATION_PROPERTIES_TITLE
                : RecorderSetting.RECORDER_TIMELINE_PROPERTIES_TITLE;
    }

    public int getKeyRowRevision() {
        return revision + keysRevision;
    }

    public void stepRow(String key, int steps) {

        recordingHistoryBranch.beginRow(key);
        recordingRowBranch.step(key, steps);
        recordingHistoryBranch.endRow();
    }

    public void cycleRow(String key, int direction) {
        recordingRowBranch.cycle(key, direction);
    }

    public String getRowValueText(String key) {
        return recordingRowBranch.getValueText(key);
    }

    public boolean isRowValueValid(String key, String text) {
        return recordingRowBranch.isValueValid(key, text);
    }

    public void setRowValue(String key, String text) {
        recordingRowBranch.setValue(key, text);
    }

    // Selection \\

    public void deleteSelection() {

        if (pane == RecorderPane.KEYS) {
            deleteKeysPaneSelection();
            return;
        }

        if (isTransitionTarget(selectedTransition)) {
            removeTransition();
            return;
        }

        if (isNodeIndex(selectedNode)) {
            removeNode();
            return;
        }

        removeClip();
    }

    private void deleteKeysPaneSelection() {

        if (recordingKeySelectionStruct.isEmpty() && isSoundIndex(selectedSound)) {
            removeSound();
            return;
        }

        if (recordingKeySelectionStruct.isEmpty() && isNodeIndex(selectedNode)) {
            removeNode();
            return;
        }

        deleteKeys();
    }

    // History \\

    private boolean isHeldBySession() {
        return state.isSession() && state != RecorderState.PAUSED && !recordingInstance.isAnimation();
    }

    private void releaseHeldPreview() {
        if (state == RecorderState.PAUSED)
            endEverySession();
    }

    public void undo() {

        if (recordingInstance == null || isHeldBySession() || recordingDragStruct.isActive())
            return;

        ArpgObjectStruct step = recordingHistoryBranch.undo();

        if (step == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NOTHING_TO_UNDO);
            return;
        }

        restore(step, RecorderSetting.RECORDER_STATUS_UNDONE);
    }

    public void redo() {

        if (recordingInstance == null || isHeldBySession() || recordingDragStruct.isActive())
            return;

        ArpgObjectStruct step = recordingHistoryBranch.redo();

        if (step == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NOTHING_TO_REDO);
            return;
        }

        restore(step, RecorderSetting.RECORDER_STATUS_REDONE);
    }

    private void restore(ArpgObjectStruct step, String status) {

        String recordingName = recordingInstance.getRecordingName();
        RecordingInstance restoredRecordingInstance = recordingInstance.isAnimation()
                ? recordingAnimationBranch.parse(step, recordingName)
                : recordingFileBranch.parse(
                        step, recordingName, RecorderSetting.RECORDER_HISTORY_ORIGIN_PREFIX + recordingName);

        if (restoredRecordingInstance == null) {
            recordingHistoryBranch.reset(recordingInstance);
            setStatus(RecorderSetting.RECORDER_STATUS_UNREADABLE + recordingName);
            return;
        }

        replaceRecording(restoredRecordingInstance, status);
    }

    private void replaceRecording(RecordingInstance restoredRecordingInstance, String status) {

        int keptClip = selectedClip;
        int keptLayer = keyLayer;
        int keptSlot = selectedSlot;
        int keptKey = selectedKey;
        int keptSound = selectedSound;
        double keptMinimum = graphMinimum;
        double keptMaximum = graphMaximum;

        keptClips.clear();
        keptClips.addAll(selectedClips);
        keepKeySelection();

        adoptRecording(restoredRecordingInstance);
        clearSelection();
        restoreClipSelection(keptClip);
        this.unsaved = true;
        this.playhead = Math.min(playhead, recordingInstance.getDuration());
        rebuildNodes();
        updateKeyTracks();
        restoreKeySelection(keptLayer, keptSlot, keptKey, keptSound);
        this.graphMinimum = keptMinimum;
        this.graphMaximum = keptMaximum;
        this.documentRevision++;
        keysRevision++;
        setStatus(status);
    }

    private void restoreClipSelection(int keptClip) {

        for (int i = 0; i < keptClips.size(); i++)
            if (isClipIndex(keptClips.getInt(i)))
                selectedClips.add(keptClips.getInt(i));

        if (isClipIndex(keptClip))
            focusClip(keptClip);
        else if (!selectedClips.isEmpty())
            focusClip(selectedClips.getInt(selectedClips.size() - 1));
    }

    private void restoreKeySelection(int keptLayer, int keptSlot, int keptKey, int keptSound) {

        if (keptLayer == RecorderSetting.RECORDER_KEY_LAYER_NONE)
            return;

        selectCurve(keptLayer, keptSlot);

        if (keptLayer == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS) {
            selectSound(keptSound);
            return;
        }

        if (getSelectedCurve() == null || keyLayer != keptLayer)
            return;

        for (int i = 0; i < keptKeys.size(); i++) {

            int trackIndex = keptKeyTracks.getInt(i);
            int slot = keptKeySlots.getInt(i);

            if (!isKeyTrackIndex(trackIndex) || !keyTracks.get(trackIndex).hasCurve(slot)
                    || keptKeys.getInt(i) >= keyTracks.get(trackIndex).getCurve(slot).size())
                continue;

            recordingKeySelectionStruct.add(keyTracks.get(trackIndex), slot, keptKeys.getInt(i));
        }

        this.selectedKey =
                recordingKeySelectionStruct.contains(selectedRecordingCurveTrackStruct, selectedSlot, keptKey)
                        ? keptKey
                        : recordingKeySelectionStruct.findLastOn(selectedRecordingCurveTrackStruct, selectedSlot);
    }

    private void keepKeySelection() {

        keptKeyTracks.clear();
        keptKeySlots.clear();
        keptKeys.clear();

        for (int i = 0; i < recordingKeySelectionStruct.size(); i++) {
            keptKeyTracks.add(keyTracks.indexOf(recordingKeySelectionStruct.getTrack(i)));
            keptKeySlots.add(recordingKeySelectionStruct.getSlot(i));
            keptKeys.add(recordingKeySelectionStruct.getKey(i));
        }
    }

    // Pane \\

    public void showPane(RecorderPane shown) {

        this.pane = shown;
        revision++;
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        recordingLayerBranch.buildLayers(roots);
    }

    public String getLayerTitle() {
        return recordingLayerBranch.resolveTitle();
    }

    public void selectLayer(String layerKey) {
        recordingLayerBranch.selectLayer(layerKey);
    }

    public void buildTakeRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        recordingLayerBranch.buildTakeRows(rows);
    }

    public int findTakeRow(String rowKey) {
        return recordingLayerBranch.findTake(rowKey);
    }

    public String findMediaRow(String rowKey) {
        return recordingLayerBranch.findMedia(rowKey);
    }

    public int getLayerRevision() {
        return revision + layerRevision;
    }

    // Curves \\

    private void queueCurves(RecordingTakeStruct queuedRecordingTakeStruct) {
        collectCurveTracks(queuedRecordingTakeStruct, unlaidTracks);
    }

    private void layCurves() {

        if (unlaidTracks.isEmpty() || !canEditTimeline())
            return;

        RecordingCurveTrackStruct recordingCurveTrackStruct = unlaidTracks.pop();

        if (ensureCurves(recordingCurveTrackStruct)) {
            this.curvesLaid = true;

            if (keyTracks.contains(recordingCurveTrackStruct))
                keysRevision++;
        }

        if (!unlaidTracks.isEmpty())
            return;

        if (curvesLaid)
            markLaid();

        if (saveWhenLaid)
            saveRecording();

        this.curvesLaid = false;
        this.saveWhenLaid = false;
    }

    private void collectCurveTracks(
            RecordingTakeStruct collectedRecordingTakeStruct,
            ObjectArrayList<RecordingCurveTrackStruct> tracks) {

        addCurveTrack(collectedRecordingTakeStruct.getCameraTrack(), tracks);
        addCurveTrack(collectedRecordingTakeStruct.getPlayerTrack(), tracks);

        for (int i = 0; i < collectedRecordingTakeStruct.getResidentTracks().size(); i++)
            addCurveTrack(collectedRecordingTakeStruct.getResidentTracks().get(i), tracks);

        for (int i = 0; i < collectedRecordingTakeStruct.getProjectileTracks().size(); i++)
            addCurveTrack(collectedRecordingTakeStruct.getProjectileTracks().get(i), tracks);

        for (int i = 0; i < collectedRecordingTakeStruct.getVehicleTracks().size(); i++)
            addCurveTrack(collectedRecordingTakeStruct.getVehicleTracks().get(i), tracks);

        addCurveTrack(collectedRecordingTakeStruct.getWeatherTrack(), tracks);
        addCurveTrack(collectedRecordingTakeStruct.getClockTrack(), tracks);

        for (int i = 0; i < collectedRecordingTakeStruct.getBoneTracks().size(); i++)
            addCurveTrack(collectedRecordingTakeStruct.getBoneTracks().get(i), tracks);

        addCurveTrack(collectedRecordingTakeStruct.getMorphTrack(), tracks);
    }

    private void addCurveTrack(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            ObjectArrayList<RecordingCurveTrackStruct> tracks) {
        if (recordingCurveTrackStruct != null
                && (recordingCurveTrackStruct.isKeyedOnly() || !recordingCurveTrackStruct.isEmpty()))
            tracks.add(recordingCurveTrackStruct);
    }

    // Keys \\

    private void updateKeyTracks() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        RecordingTakeStruct recordingTakeStruct =
                recordingClipInstance != null ? recordingClipInstance.getTake() : null;

        if (recordingTakeStruct == keyRecordingTakeStruct)
            return;

        this.keyRecordingTakeStruct = recordingTakeStruct;
        this.keyLayer = RecorderSetting.RECORDER_KEY_LAYER_NONE;
        keyTracks.clear();
        clearCurveSelection();
        clearSoundSelection();
        layerRevision++;
        keysRevision++;

        if (recordingTakeStruct == null)
            return;

        collectCurveTracks(recordingTakeStruct, keyTracks);

        if (!keyTracks.isEmpty()) {
            selectKeyLayer(0);
            return;
        }

        if (recordingTakeStruct.getSoundTrack() == null)
            return;

        showKeyLayer(RecorderSetting.RECORDER_KEY_TRACK_SOUNDS);

        if (recordingTakeStruct.isSoundAlone() && selectedTransition == EngineSetting.INDEX_NOT_FOUND)
            selectFirstSound(EngineSetting.INDEX_NOT_FOUND);
    }

    public void selectKeyLayer(int layer) {

        if (layer == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS) {

            if (getKeySoundTrack() == null)
                return;

            showKeyLayer(layer);
            selectFirstSound(EngineSetting.INDEX_NOT_FOUND);
            return;
        }

        if (!isKeyTrackIndex(layer))
            return;

        if (ensureCurves(keyTracks.get(layer)))
            markLaid();

        selectCurve(layer, 0);
    }

    private void showKeyLayer(int layer) {

        if (layer == keyLayer)
            return;

        this.keyLayer = layer;
        layerRevision++;
        keysRevision++;
    }

    private boolean ensureCurves(RecordingCurveTrackStruct recordingCurveTrackStruct) {

        if (!canEditTimeline())
            return false;

        boolean laid = false;

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++)
            if (!recordingCurveTrackStruct.hasCurve(slot)
                    && recordingCurveBranch.ensureCurve(recordingCurveTrackStruct, slot, resolveFitWorld()))
                laid = true;

        return laid;
    }

    public void selectCurve(int trackIndex, int slot) {

        if (trackIndex == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS) {
            showKeyLayer(trackIndex);
            selectFirstSound(slot);
            return;
        }

        if (showCurve(trackIndex, slot))
            keysRevision++;
    }

    private boolean showCurve(int trackIndex, int slot) {

        if (!isKeyTrackIndex(trackIndex))
            return false;

        RecordingCurveTrackStruct recordingCurveTrackStruct = keyTracks.get(trackIndex);

        if (slot < 0 || slot >= recordingCurveTrackStruct.getCurveCount())
            return false;

        showKeyLayer(trackIndex);

        if (!recordingCurveTrackStruct.hasCurve(slot) && canEditTimeline()
                && recordingCurveBranch.ensureCurve(recordingCurveTrackStruct, slot, resolveFitWorld()))
            markLaid();

        if (recordingCurveTrackStruct == selectedRecordingCurveTrackStruct && slot == selectedSlot)
            return true;

        this.selectedRecordingCurveTrackStruct = recordingCurveTrackStruct;
        this.selectedSlot = slot;
        this.selectedKey = recordingKeySelectionStruct.findLastOn(recordingCurveTrackStruct, slot);
        releaseSound();
        frameGraph();

        return true;
    }

    public void selectKey(int keyIndex) {

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        if (recordingCurveStruct == null || keyIndex < 0 || keyIndex >= recordingCurveStruct.size())
            return;

        clearKeySelection();
        addKeyToSelection(selectedRecordingCurveTrackStruct, selectedSlot, keyIndex);
        keysRevision++;
    }

    public void selectAllKeys() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (requireSelectedCurve() == null)
            return;

        int shownKey = selectedKey;
        boolean dopeSheet = isDopeSheet();

        clearKeySelection();

        for (int i = 0; i < keyTracks.size(); i++)
            if (dopeSheet || keyTracks.get(i) == selectedRecordingCurveTrackStruct)
                boxTrack(
                        recordingClipInstance, keyTracks.get(i), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                        false);

        this.selectedKey =
                recordingKeySelectionStruct.contains(selectedRecordingCurveTrackStruct, selectedSlot, shownKey)
                        ? shownKey
                        : recordingKeySelectionStruct.findLastOn(selectedRecordingCurveTrackStruct, selectedSlot);
        keysRevision++;
    }

    private void pickPressedKeys(boolean extending, boolean subtracting, boolean keySelected) {

        if (pressedRecordingKeySelectionStruct.isEmpty())
            return;

        boolean removing = subtracting || extending && keySelected;

        if (!extending && !subtracting)
            clearKeySelection();

        for (int i = 0; i < pressedRecordingKeySelectionStruct.size(); i++) {

            if (removing)
                removeKeyFromSelection(
                        pressedRecordingKeySelectionStruct.getTrack(i), pressedRecordingKeySelectionStruct.getSlot(i),
                        pressedRecordingKeySelectionStruct.getKey(i));
            else
                addKeyToSelection(
                        pressedRecordingKeySelectionStruct.getTrack(i), pressedRecordingKeySelectionStruct.getSlot(i),
                        pressedRecordingKeySelectionStruct.getKey(i));
        }

        keysRevision++;
    }

    private void boxKeys(
            float fromTime,
            float toTime,
            double lowest,
            double highest,
            boolean extending,
            boolean subtracting) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingClipInstance == null)
            return;

        float from = Math.min(fromTime, toTime);
        float to = Math.max(fromTime, toTime);

        if (!extending && !subtracting)
            clearKeySelection();

        if (boxTracks.isEmpty() && selectedRecordingCurveTrackStruct != null)
            boxCurve(
                    recordingClipInstance, selectedRecordingCurveTrackStruct, selectedSlot, from, to, lowest, highest,
                    subtracting);

        for (int i = 0; i < boxTracks.size(); i++) {

            int trackIndex = boxTracks.getInt(i);
            int row = boxRows.getInt(i);

            if (!isKeyTrackIndex(trackIndex))
                continue;

            if (row >= 0)
                boxCurve(recordingClipInstance, keyTracks.get(trackIndex), row, from, to, lowest, highest, subtracting);
            else if (row == RecorderSetting.RECORDER_KEY_ROW_SUMMARY)
                boxTrack(recordingClipInstance, keyTracks.get(trackIndex), from, to, subtracting);
        }

        keysRevision++;
    }

    private void boxTrack(
            RecordingClipInstance recordingClipInstance,
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            float from,
            float to,
            boolean subtracting) {
        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++)
            boxCurve(
                    recordingClipInstance, recordingCurveTrackStruct, slot, from, to, Double.NEGATIVE_INFINITY,
                    Double.POSITIVE_INFINITY, subtracting);
    }

    private void boxCurve(
            RecordingClipInstance recordingClipInstance,
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            float from,
            float to,
            double lowest,
            double highest,
            boolean subtracting) {

        if (slot >= recordingCurveTrackStruct.getCurveCount() || !recordingCurveTrackStruct.hasCurve(slot))
            return;

        RecordingCurveStruct recordingCurveStruct = recordingCurveTrackStruct.getCurve(slot);

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            float time = recordingClipInstance.toTimelineTime(recordingCurveStruct.getTime(i));
            double value = recordingCurveStruct.getValue(i);

            if (time < from || time > to || value < lowest || value > highest)
                continue;

            if (subtracting)
                removeKeyFromSelection(recordingCurveTrackStruct, slot, i);
            else
                addKeyToSelection(recordingCurveTrackStruct, slot, i);
        }
    }

    public void clearBoxRows() {

        boxTracks.clear();
        boxRows.clear();
    }

    public void addBoxRow(int trackIndex, int row) {

        boxTracks.add(trackIndex);
        boxRows.add(row);
    }

    public void pressKeyRow(
            int trackIndex,
            int row,
            float time,
            float secondsPerPixel,
            boolean extending,
            boolean subtracting,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingDragStruct.isActive() || recordingClipInstance == null)
            return;

        if (isHanding()) {
            beginDrag(RecorderDragKind.KEYS_PRESS, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            return;
        }

        if (trackIndex == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS) {
            pressSoundRow(recordingClipInstance, row, time, secondsPerPixel, windowInstance, pressX, pressY);
            return;
        }

        if (!isKeyTrackIndex(trackIndex))
            return;

        RecordingCurveTrackStruct recordingCurveTrackStruct = keyTracks.get(trackIndex);
        boolean keyed = row >= 0 || row == RecorderSetting.RECORDER_KEY_ROW_SUMMARY;

        if (keyed && canEditTimeline()) {

            if (collectPressedKeys(trackIndex, row, recordingClipInstance.toChildTime(time),
                    RecorderSetting.RECORDER_KEY_GRAB_PIXELS * secondsPerPixel)) {
                beginKeyDrag(RecorderDragKind.KEY, 0.0, extending, subtracting, windowInstance, pressX, pressY, time);
                return;
            }

            if (row >= 0)
                showCurve(trackIndex, row);

            beginBoxDrag(RecorderDragKind.KEYS_BOX, time, 0.0, extending, subtracting, windowInstance, pressX, pressY);
            addBoxRow(trackIndex, row);
            keysRevision++;
            return;
        }

        if (row >= 0 && (recordingCurveTrackStruct != selectedRecordingCurveTrackStruct || row != selectedSlot))
            selectCurve(trackIndex, row);

        int nodeIndex = EngineSetting.INDEX_NOT_FOUND;

        if ((row == RecorderSetting.RECORDER_KEY_ROW_MOVEMENT || row == RecorderSetting.RECORDER_KEY_ROW_GESTURES)
                && recordingCurveTrackStruct instanceof RecordingBodyTrackStruct body) {

            float notchTolerance = RecorderSetting.RECORDER_NOTCH_GRAB_PIXELS * secondsPerPixel;

            nodeIndex = recordingNodeBranch.findNodeAt(nodes, selectedClip, body, time,
                    row == RecorderSetting.RECORDER_KEY_ROW_GESTURES, notchTolerance);

            if (nodeIndex != EngineSetting.INDEX_NOT_FOUND && canEditTimeline()
                    && isNodeGrabbed(nodes.get(nodeIndex), time, notchTolerance)) {
                RecordingNodeStruct recordingNodeStruct = nodes.get(nodeIndex);

                beginDrag(
                        RecorderDragKind.NODE, selectedClip, nodeIndex, windowInstance, pressX, pressY, time,
                        recordingNodeStruct.getKind() == RecorderNodeKind.GESTURE
                                ? time - recordingNodeStruct.getStart()
                                : 0f);
                return;
            }
        }

        beginDrag(RecorderDragKind.KEYS_PRESS, EngineSetting.INDEX_NOT_FOUND, nodeIndex,
                windowInstance, pressX, pressY, time, 0f);
    }

    private boolean collectPressedKeys(int trackIndex, int row, float takeTime, float tolerance) {

        RecordingCurveTrackStruct recordingCurveTrackStruct = keyTracks.get(trackIndex);

        pressedRecordingKeySelectionStruct.clear();

        if (row >= 0) {

            if (!showCurve(trackIndex, row) || !recordingCurveTrackStruct.hasCurve(row))
                return false;

            int key = recordingCurveTrackStruct.getCurve(row).findKey(takeTime, tolerance);

            if (key == EngineSetting.INDEX_NOT_FOUND)
                return false;

            pressedRecordingKeySelectionStruct.add(recordingCurveTrackStruct, row, key);
            return true;
        }

        if (ensureCurves(recordingCurveTrackStruct))
            markLaid();

        float nearest = findNearestKeyTime(recordingCurveTrackStruct, takeTime, tolerance);

        if (Float.isNaN(nearest))
            return false;

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            int key = recordingCurveTrackStruct.hasCurve(slot)
                    ? recordingCurveTrackStruct.getCurve(slot).findKey(nearest, tolerance)
                    : EngineSetting.INDEX_NOT_FOUND;

            if (key == EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (pressedRecordingKeySelectionStruct.isEmpty())
                showCurve(trackIndex, slot);

            pressedRecordingKeySelectionStruct.add(recordingCurveTrackStruct, slot, key);
        }

        return !pressedRecordingKeySelectionStruct.isEmpty();
    }

    private float findNearestKeyTime(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            float takeTime,
            float tolerance) {

        float found = Float.NaN;
        float nearest = tolerance;

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            if (!recordingCurveTrackStruct.hasCurve(slot))
                continue;

            RecordingCurveStruct recordingCurveStruct = recordingCurveTrackStruct.getCurve(slot);

            for (int i = 0; i < recordingCurveStruct.size(); i++) {

                float distance = Math.abs(recordingCurveStruct.getTime(i) - takeTime);

                if (distance <= nearest) {
                    found = recordingCurveStruct.getTime(i);
                    nearest = distance;
                }
            }
        }

        return found;
    }

    public void pressGraph(
            float time,
            double value,
            float secondsPerPixel,
            double valuePerPixel,
            boolean extending,
            boolean subtracting,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        if (recordingDragStruct.isActive() || recordingClipInstance == null || recordingCurveStruct == null)
            return;

        if (isHanding()) {
            beginDrag(RecorderDragKind.GRAPH_PRESS, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            recordingDragStruct.anchorValue(value);
            return;
        }

        float takeTime = recordingClipInstance.toChildTime(time);

        if (canEditTimeline() && !extending && !subtracting && selectedKey >= 0
                && selectedKey < recordingCurveStruct.size()
                && recordingCurveStruct.getMode(selectedKey) != CurveKeyMode.CONSTANT) {

            float keyTime = recordingCurveStruct.getTime(selectedKey);
            double keyValue = recordingCurveStruct.getValue(selectedKey);

            if (selectedKey > 0
                    && isWithinGrab(
                            keyTime + recordingCurveStruct.getInTime(selectedKey),
                            keyValue + recordingCurveStruct.getInValue(selectedKey), takeTime, value, secondsPerPixel,
                            valuePerPixel)) {
                pressShownKey(selectedKey);
                beginKeyDrag(RecorderDragKind.HANDLE_IN, value, false, false, windowInstance, pressX, pressY, time);
                return;
            }

            if (selectedKey < recordingCurveStruct.size() - 1
                    && isWithinGrab(
                            keyTime + recordingCurveStruct.getOutTime(selectedKey),
                            keyValue + recordingCurveStruct.getOutValue(selectedKey), takeTime, value, secondsPerPixel,
                            valuePerPixel)) {
                pressShownKey(selectedKey);
                beginKeyDrag(RecorderDragKind.HANDLE_OUT, value, false, false, windowInstance, pressX, pressY, time);
                return;
            }
        }

        int nearest = EngineSetting.INDEX_NOT_FOUND;
        double nearestPixels = RecorderSetting.RECORDER_GRAPH_GRAB_PIXELS;

        for (int i = 0; canEditTimeline() && i < recordingCurveStruct.size(); i++) {

            double pixels = Math.hypot(
                    (recordingCurveStruct.getTime(i) - takeTime) / secondsPerPixel,
                    (recordingCurveStruct.getValue(i) - value) / valuePerPixel);

            if (pixels <= nearestPixels) {
                nearest = i;
                nearestPixels = pixels;
            }
        }

        if (nearest != EngineSetting.INDEX_NOT_FOUND) {

            if (!extending && !subtracting && toggleHandlesOnSecondClick(recordingCurveStruct, nearest))
                return;

            pressShownKey(nearest);
            beginKeyDrag(
                    RecorderDragKind.GRAPH_KEY, value, extending, subtracting, windowInstance, pressX, pressY, time);
            return;
        }

        if (canEditTimeline()) {
            clearBoxRows();
            beginBoxDrag(
                    RecorderDragKind.GRAPH_BOX, time, value, extending, subtracting, windowInstance, pressX, pressY);
            return;
        }

        beginDrag(RecorderDragKind.GRAPH_PRESS, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, time, 0f);
        recordingDragStruct.anchorValue(value);
    }

    public void pressGraphPan(float time, double value, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || getSelectedCurve() == null)
            return;

        beginDrag(RecorderDragKind.GRAPH_PAN, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, time, 0f);
        recordingDragStruct.anchorValue(value);
    }

    private void pressShownKey(int keyIndex) {

        pressedRecordingKeySelectionStruct.clear();
        pressedRecordingKeySelectionStruct.add(selectedRecordingCurveTrackStruct, selectedSlot, keyIndex);
    }

    private boolean toggleHandlesOnSecondClick(RecordingCurveStruct recordingCurveStruct, int keyIndex) {

        long now = internal.getTime();
        boolean second = recordingCurveStruct == clickedRecordingCurveStruct && keyIndex == clickedKey
                && now - clickedKeyMillis <= RecorderSetting.RECORDER_DOUBLE_CLICK_MILLIS;

        this.clickedRecordingCurveStruct = second ? null : recordingCurveStruct;
        this.clickedKey = second ? EngineSetting.INDEX_NOT_FOUND : keyIndex;
        this.clickedKeyMillis = now;

        if (!second)
            return false;

        boolean freeing = recordingCurveStruct.getMode(keyIndex) != CurveKeyMode.FREE;

        if (freeing)
            recordingCurveStruct.setMode(keyIndex, CurveKeyMode.FREE);
        else
            recordingCurveStruct.joinHandles(keyIndex);

        clearKeySelection();
        addKeyToSelection(selectedRecordingCurveTrackStruct, selectedSlot, keyIndex);
        finishKeyEdit(freeing
                ? RecorderSetting.RECORDER_STATUS_HANDLES_FREED
                : RecorderSetting.RECORDER_STATUS_HANDLES_JOINED);

        return true;
    }

    private boolean isWithinGrab(
            float pointTime,
            double pointValue,
            float time,
            double value,
            float secondsPerPixel,
            double valuePerPixel) {
        return Math.hypot((pointTime - time) / secondsPerPixel, (pointValue - value) / valuePerPixel)
                <= RecorderSetting.RECORDER_GRAPH_GRAB_PIXELS;
    }

    private void beginKeyDrag(
            RecorderDragKind kind,
            double pressValue,
            boolean extending,
            boolean subtracting,
            WindowInstance windowInstance,
            float pressX,
            float pressY,
            float time) {

        boolean keySelected = recordingKeySelectionStruct.containsAll(pressedRecordingKeySelectionStruct);

        if (!keySelected && !subtracting && !extending)
            clearKeySelection();

        for (int i = 0; !subtracting && i < pressedRecordingKeySelectionStruct.size(); i++)
            addKeyToSelection(
                    pressedRecordingKeySelectionStruct.getTrack(i), pressedRecordingKeySelectionStruct.getSlot(i),
                    pressedRecordingKeySelectionStruct.getKey(i));

        RecordingCurveStruct recordingCurveStruct = pressedRecordingKeySelectionStruct.getCurve(0);
        int keyIndex = pressedRecordingKeySelectionStruct.getKey(0);

        beginDrag(kind, keyIndex, EngineSetting.INDEX_NOT_FOUND, windowInstance, pressX, pressY, time, 0f);
        recordingDragStruct.anchorKey(
                recordingCurveStruct.getTime(keyIndex), recordingCurveStruct.getValue(keyIndex), pressValue);
        recordingDragStruct.anchorSelection(extending, subtracting, keySelected);
        recordingKeySelectionStruct.anchor();
        keysRevision++;
    }

    private void beginBoxDrag(
            RecorderDragKind kind,
            float time,
            double value,
            boolean extending,
            boolean subtracting,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        clearBoxRows();
        beginDrag(kind, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, time, 0f);
        recordingDragStruct.anchorValue(value);
        recordingDragStruct.anchorSelection(extending, subtracting, false);
        recordingDragStruct.reach(time, value);
    }

    public void dragKeysTo(
            float x,
            float y,
            float time,
            double value,
            float secondsPerPixel,
            double valuePerPixel,
            boolean snapping) {

        if (!recordingDragStruct.isActive())
            return;

        recordingDragStruct.travel(x, y, RecorderSetting.RECORDER_DRAG_THRESHOLD_PIXELS);

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        if (recordingDragStruct.getKind() == RecorderDragKind.NODE) {
            landNode(time);
            return;
        }

        if (recordingDragStruct.getKind() == RecorderDragKind.SOUND_EVENT) {
            landSound(time, secondsPerPixel, snapping);
            return;
        }

        if (recordingDragStruct.getKind().isPress()) {

            if (recordingDragStruct.isMoved())
                panView(x, secondsPerPixel);

            if (recordingDragStruct.isMoved() && recordingDragStruct.getKind().isGraphPress())
                panGraph(recordingDragStruct.getPressValue() - value);

            return;
        }

        if (recordingDragStruct.getKind().isBox()) {
            recordingDragStruct.reach(time, value);
            curveRevision++;
            return;
        }

        if (!recordingDragStruct.getKind().isKey() || !recordingDragStruct.isMoved()
                || recordingDragStruct.isSubtracting() || recordingClipInstance == null || recordingCurveStruct == null
                || recordingDragStruct.getIndex() >= recordingCurveStruct.size())
            return;

        int keyIndex = recordingDragStruct.getIndex();

        if (recordingDragStruct.getKind() == RecorderDragKind.HANDLE_IN
                || recordingDragStruct.getKind() == RecorderDragKind.HANDLE_OUT) {

            float handleTime = recordingClipInstance.toChildTime(time);
            double handleValue = value;

            if (snapping) {
                handleTime = snapHandleTime(recordingCurveStruct, keyIndex, handleTime, secondsPerPixel);
                handleValue = snapHandleValue(recordingCurveStruct, handleValue, valuePerPixel);
            }

            recordingCurveStruct.setHandle(
                    keyIndex, recordingDragStruct.getKind() == RecorderDragKind.HANDLE_OUT,
                    handleTime - recordingCurveStruct.getTime(keyIndex),
                    handleValue - recordingCurveStruct.getValue(keyIndex));
            curveRevision++;
            return;
        }

        float landing =
                recordingClipInstance.toTimelineTime(recordingDragStruct.getKeyTime()) + time
                        - recordingDragStruct.getPressTime();

        if (snapping)
            landing = recordingTimelineBranch.snapTime(recordingInstance, landing, playhead,
                    RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel, null);

        moveSelectedKeys(
                recordingClipInstance.toChildTime(landing) - recordingDragStruct.getKeyTime(),
                recordingDragStruct.getKind() == RecorderDragKind.GRAPH_KEY
                        ? value - recordingDragStruct.getPressValue()
                        : 0.0);
        curveRevision++;
    }

    private float snapHandleTime(
            RecordingCurveStruct recordingCurveStruct,
            int keyIndex,
            float time,
            float secondsPerPixel) {

        float nearest = RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel;
        float snapped = time;

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            float distance = Math.abs(recordingCurveStruct.getTime(i) - time);

            if (i != keyIndex && distance <= nearest) {
                nearest = distance;
                snapped = recordingCurveStruct.getTime(i);
            }
        }

        return snapped;
    }

    private double snapHandleValue(RecordingCurveStruct recordingCurveStruct, double value, double valuePerPixel) {

        double nearest = RecorderSetting.RECORDER_SNAP_PIXELS * valuePerPixel;
        double snapped = value;

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            double distance = Math.abs(recordingCurveStruct.getValue(i) - value);

            if (distance <= nearest) {
                nearest = distance;
                snapped = recordingCurveStruct.getValue(i);
            }
        }

        return snapped;
    }

    private void moveSelectedKeys(float shift, double rise) {
        recordingKeySelectionStruct.moveAnchored(shift, rise, selectedRecordingCurveTrackStruct, selectedSlot, 0f,
                getSelectedClipStruct().getTake().getDuration());
    }

    // Curves At The Playhead \\

    private RecordingCurveStruct resolvePickedCurve(int slot) {

        if (selectedRecordingCurveTrackStruct == null || slot < 0
                || slot >= selectedRecordingCurveTrackStruct.getCurveCount())
            return null;

        if (slot != selectedSlot)
            selectCurve(keyLayer, slot);

        return selectedRecordingCurveTrackStruct.hasCurve(slot)
                ? selectedRecordingCurveTrackStruct.getCurve(slot)
                : null;
    }

    private float resolvePlayheadTakeTime(RecordingClipInstance recordingClipInstance) {
        return Math.clamp(
                recordingClipInstance.toChildTime(playhead), 0f, recordingClipInstance.getTake().getDuration());
    }

    public String formatCurveAtPlayhead(int slot) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (selectedRecordingCurveTrackStruct == null || recordingClipInstance == null || slot < 0
                || slot >= selectedRecordingCurveTrackStruct.getCurveCount()
                || !selectedRecordingCurveTrackStruct.hasCurve(slot))
            return RecorderSetting.RECORDER_ROW_VALUE_NONE;

        RecordingCurveStruct recordingCurveStruct = selectedRecordingCurveTrackStruct.getCurve(slot);

        return formatValue(
                recordingCurveStruct.getProperty().getKind(),
                recordingCurveStruct.evaluate(resolvePlayheadTakeTime(recordingClipInstance)));
    }

    public boolean isCurveValueValid(int slot, String text) {

        if (selectedRecordingCurveTrackStruct == null || slot < 0
                || slot >= selectedRecordingCurveTrackStruct.getCurveCount()
                || !selectedRecordingCurveTrackStruct.hasCurve(slot))
            return false;

        RecordingCurveStruct recordingCurveStruct = selectedRecordingCurveTrackStruct.getCurve(slot);

        return !Double.isNaN(RecordingCurveUtility.parseValue(recordingCurveStruct.getProperty().getKind(), text,
                recordingCurveStruct.evaluate(0f), clockManager.getCalendarHandle()));
    }

    public void setCurveAtPlayhead(int slot, String text) {

        if (!isCurveValueValid(slot, text) || !canEditTimeline())
            return;

        RecordingCurveStruct recordingCurveStruct = resolvePickedCurve(slot);
        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingCurveStruct == null || recordingClipInstance == null)
            return;

        float takeTime = resolvePlayheadTakeTime(recordingClipInstance);

        keyCurve(
                recordingCurveStruct, takeTime,
                RecordingCurveUtility.parseValue(
                        recordingCurveStruct.getProperty().getKind(), text, recordingCurveStruct.evaluate(takeTime),
                        clockManager.getCalendarHandle()));
    }

    public void stepCurveAtPlayhead(int slot, int steps) {

        if (!canEditTimeline())
            return;

        RecordingCurveStruct recordingCurveStruct = resolvePickedCurve(slot);
        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingCurveStruct == null || recordingClipInstance == null)
            return;

        float takeTime = resolvePlayheadTakeTime(recordingClipInstance);

        keyCurve(
                recordingCurveStruct, takeTime,
                recordingCurveStruct.evaluate(takeTime) + steps * resolveKeyValueStep());
    }

    public void cycleGraphCurve(int direction) {

        if (selectedRecordingCurveTrackStruct == null || selectedRecordingCurveTrackStruct.getCurveCount() == 0)
            return;

        selectCurve(
                keyLayer, Math.floorMod(selectedSlot + direction, selectedRecordingCurveTrackStruct.getCurveCount()));
    }

    private void keyCurve(RecordingCurveStruct recordingCurveStruct, float takeTime, double value) {

        int keyIndex = recordingCurveStruct.addKey(takeTime, value, CurveKeyMode.AUTO);

        clearKeySelection();
        addKeyToSelection(selectedRecordingCurveTrackStruct, selectedSlot, keyIndex);
        finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEY_ADDED);
    }

    // Key Edits \\

    public void copyKeys() {

        if (!requireSelectedKeys())
            return;

        float earliest = Float.POSITIVE_INFINITY;

        for (int i = 0; i < recordingKeySelectionStruct.size(); i++)
            earliest = Math.min(
                    earliest,
                    recordingKeySelectionStruct.getCurve(i).getTime(recordingKeySelectionStruct.getKey(i)));

        copiedTracks.clear();
        copiedSlots.clear();
        copiedProperties.clear();
        copiedTimes.clear();
        copiedValues.clear();
        copiedModes.clear();

        for (int i = 0; i < recordingKeySelectionStruct.size(); i++) {

            RecordingCurveStruct recordingCurveStruct = recordingKeySelectionStruct.getCurve(i);
            int key = recordingKeySelectionStruct.getKey(i);

            copiedTracks.add(keyTracks.indexOf(recordingKeySelectionStruct.getTrack(i)));
            copiedSlots.add(recordingKeySelectionStruct.getSlot(i));
            copiedProperties.add(recordingCurveStruct.getProperty());
            copiedTimes.add(recordingCurveStruct.getTime(key) - earliest);
            copiedValues.add(recordingCurveStruct.getValue(key));
            copiedModes.add(recordingCurveStruct.getMode(key));
        }

        setStatus(String.format(RecorderSetting.RECORDER_STATUS_KEYS_COPIED_FORMAT, copiedTimes.size()));
    }

    public void pasteKeys() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (!canEditTimeline() || recordingClipInstance == null)
            return;

        if (copiedTimes.isEmpty()) {
            setStatus(RecorderSetting.RECORDER_STATUS_NOTHING_COPIED);
            return;
        }

        float playheadTime = resolvePlayheadTakeTime(recordingClipInstance);
        float duration = recordingClipInstance.getTake().getDuration();
        int pasted = 0;

        for (int i = 0; i < copiedTimes.size(); i++) {

            RecordingCurveStruct recordingCurveStruct = resolveCopiedCurve(i);

            if (recordingCurveStruct == null)
                continue;

            recordingCurveStruct.addKey(
                    Math.min(playheadTime + copiedTimes.getFloat(i), duration), copiedValues.getDouble(i),
                    copiedModes.get(i));
            pasted++;
        }

        if (pasted == 0) {
            setStatus(RecorderSetting.RECORDER_STATUS_PASTE_NO_VALUE);
            return;
        }

        clearKeySelection();

        for (int i = 0; i < copiedTimes.size(); i++) {

            RecordingCurveStruct recordingCurveStruct = resolveCopiedCurve(i);

            if (recordingCurveStruct == null)
                continue;

            if (selectedRecordingCurveTrackStruct == null)
                showCurve(copiedTracks.getInt(i), copiedSlots.getInt(i));

            int key = recordingCurveStruct.findKey(Math.min(playheadTime + copiedTimes.getFloat(i), duration),
                    EngineSetting.CURVE_KEY_MIN_GAP_SECONDS);

            if (key != EngineSetting.INDEX_NOT_FOUND)
                addKeyToSelection(keyTracks.get(copiedTracks.getInt(i)), copiedSlots.getInt(i), key);
        }

        finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEYS_PASTED);
    }

    private RecordingCurveStruct resolveCopiedCurve(int copied) {

        int trackIndex = copiedTracks.getInt(copied);
        int slot = copiedSlots.getInt(copied);

        if (!isKeyTrackIndex(trackIndex) || slot >= keyTracks.get(trackIndex).getCurveCount())
            return null;

        RecordingCurveTrackStruct recordingCurveTrackStruct = keyTracks.get(trackIndex);

        if (!recordingCurveTrackStruct.hasCurve(slot)
                && recordingCurveBranch.ensureCurve(recordingCurveTrackStruct, slot, resolveFitWorld()))
            markLaid();

        return recordingCurveTrackStruct.hasCurve(slot)
                && recordingCurveTrackStruct.getCurve(slot).getProperty() == copiedProperties.get(copied)
                ? recordingCurveTrackStruct.getCurve(slot)
                : null;
    }

    public void addKeyAtPlayhead() {

        RecordingCurveStruct recordingCurveStruct = requireSelectedCurve();

        if (recordingCurveStruct == null)
            return;

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        float takeTime =
                Math.clamp(
                recordingClipInstance.toChildTime(playhead), 0f, recordingClipInstance.getTake().getDuration());

        int keyIndex =
                recordingCurveStruct.addKey(takeTime, recordingCurveStruct.evaluate(takeTime), CurveKeyMode.AUTO);

        clearKeySelection();
        addKeyToSelection(selectedRecordingCurveTrackStruct, selectedSlot, keyIndex);
        finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEY_ADDED);
    }

    public void deleteKeys() {

        if (!requireSelectedKeys())
            return;

        int count = recordingKeySelectionStruct.size();

        for (int i = 0; i < count; i++) {

            if (recordingKeySelectionStruct.countOn(
                    recordingKeySelectionStruct.getTrack(i),
                    recordingKeySelectionStruct.getSlot(i)) >= recordingKeySelectionStruct.getCurve(i).size()) {
                setStatus(RecorderSetting.RECORDER_STATUS_LAST_KEY);
                return;
            }
        }

        for (int i = count - 1; i >= 0; i--)
            recordingKeySelectionStruct.getCurve(i).removeKey(recordingKeySelectionStruct.getKey(i));

        clearKeySelection();
        finishKeyEdit(count == 1
                ? RecorderSetting.RECORDER_STATUS_KEY_DELETED
                : RecorderSetting.RECORDER_STATUS_KEYS_DELETED);
    }

    public void cycleKeyMode() {
        cycleKeyMode(1);
    }

    public void cycleKeyMode(int direction) {

        if (!requireSelectedKeys())
            return;

        CurveKeyMode shown =
                recordingKeySelectionStruct.contains(selectedRecordingCurveTrackStruct, selectedSlot, selectedKey)
                        ? getSelectedCurve().getMode(selectedKey)
                        : recordingKeySelectionStruct.getCurve(0).getMode(recordingKeySelectionStruct.getKey(0));

        setKeyMode(CurveKeyMode.VALUES[Math.floorMod(shown.ordinal() + direction, CurveKeyMode.VALUES.length)]);
    }

    public void setKeyMode(CurveKeyMode mode) {

        if (!requireSelectedKeys())
            return;

        for (int i = 0; i < recordingKeySelectionStruct.size(); i++)
            recordingKeySelectionStruct.getCurve(i).setMode(recordingKeySelectionStruct.getKey(i), mode);

        finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEY_CHANGED);
    }

    public void shiftKeys(float shift, double rise) {

        if (!requireSelectedKeys() || shift == 0f && rise == 0.0)
            return;

        recordingKeySelectionStruct.anchor();
        moveSelectedKeys(shift, rise);
        frameGraph();
        finishKeyEdit(RecorderSetting.RECORDER_STATUS_KEY_MOVED);
    }

    public void setKeyTime(float time) {

        RecordingCurveStruct recordingCurveStruct = requireSelectedKey();

        if (recordingCurveStruct == null)
            return;

        shiftKeys(getSelectedClipStruct().toChildTime(time) - recordingCurveStruct.getTime(selectedKey), 0.0);
    }

    public boolean isKeyValueValid(String text) {

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        return recordingCurveStruct != null && selectedKey >= 0 && selectedKey < recordingCurveStruct.size()
                && !Double.isNaN(parseKeyValue(recordingCurveStruct, text));
    }

    public void setKeyValue(String text) {

        RecordingCurveStruct recordingCurveStruct = requireSelectedKey();

        if (recordingCurveStruct == null || !isKeyValueValid(text))
            return;

        shiftKeys(0f, parseKeyValue(recordingCurveStruct, text) - recordingCurveStruct.getValue(selectedKey));
    }

    public double resolveKeyValueStep() {

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        return recordingCurveStruct != null
                ? recordingCurveStruct.getProperty().getKind().getMinimumSpan()
                        * RecorderSetting.RECORDER_ROW_KEYS_VALUE_STEP_SHARE
                : 0.0;
    }

    public float resolveKeyTime() {

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();
        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        return recordingCurveStruct != null && recordingClipInstance != null && selectedKey >= 0
                && selectedKey < recordingCurveStruct.size()
                ? recordingClipInstance.toTimelineTime(recordingCurveStruct.getTime(selectedKey))
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private double parseKeyValue(RecordingCurveStruct recordingCurveStruct, String text) {
        return RecordingCurveUtility.parseValue(
                recordingCurveStruct.getProperty().getKind(), text, recordingCurveStruct.getValue(selectedKey),
                clockManager.getCalendarHandle());
    }

    public String formatKeyValueInput() {

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        return recordingCurveStruct != null && selectedKey >= 0 && selectedKey < recordingCurveStruct.size()
                ? RecordingCurveUtility.formatInput(
                        recordingCurveStruct.getProperty().getKind(), recordingCurveStruct.getValue(selectedKey),
                        clockManager.getCalendarHandle())
                : "";
    }

    public String formatValue(RecorderCurveKind kind, double value) {
        return RecordingCurveUtility.formatValue(kind, value, clockManager.getCalendarHandle());
    }

    public void refitCurve() {

        RecordingCurveStruct recordingCurveStruct = requireSelectedCurve();

        if (recordingCurveStruct == null)
            return;

        recordingCurveBranch.refitCurve(selectedRecordingCurveTrackStruct, selectedSlot, resolveFitWorld());
        clearKeySelection();
        frameGraph();
        finishKeyEdit(RecorderSetting.RECORDER_STATUS_CURVE_REFIT);
    }

    private void panGraph(double shift) {

        if (shift == 0.0)
            return;

        this.graphMinimum += shift;
        this.graphMaximum += shift;
        keysRevision++;
    }

    public void zoomGraph(double value, float factor) {

        if (getSelectedCurve() == null)
            return;

        this.graphMinimum = value - (value - graphMinimum) * factor;
        this.graphMaximum = value + (graphMaximum - value) * factor;
        keysRevision++;
    }

    public void frameKeys() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingClipInstance == null)
            return;

        if (recordingViewStruct.frame(
                recordingClipInstance.getStart(), recordingClipInstance.getEnd(), resolveTimelineSpan()))
            viewRevision++;

        frameGraph();
    }

    public void frameGraph() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        if (recordingClipInstance == null || recordingCurveStruct == null || recordingCurveStruct.isEmpty())
            return;

        float from = Math.max(recordingViewStruct.getStart(), recordingClipInstance.getStart());
        float to = Math.min(recordingViewStruct.getEnd(), recordingClipInstance.getEnd());

        if (to <= from) {
            from = recordingClipInstance.getStart();
            to = recordingClipInstance.getEnd();
        }

        double minimum = recordingCurveBranch.resolveMinimum(
                recordingCurveStruct, recordingClipInstance.toChildTime(from),
                recordingClipInstance.toChildTime(to));
        double maximum = recordingCurveBranch.resolveMaximum(
                recordingCurveStruct, recordingClipInstance.toChildTime(from),
                recordingClipInstance.toChildTime(to));
        double span = Math.max(maximum - minimum, recordingCurveStruct.getProperty().getKind().getMinimumSpan());
        double middle = (minimum + maximum) * EngineSetting.HALF_DOUBLE;
        double reach = span * EngineSetting.HALF_DOUBLE
                * (1.0 + EngineSetting.RANGE_ENDS * RecorderSetting.RECORDER_GRAPH_MARGIN_SHARE);

        this.graphMinimum = middle - reach;
        this.graphMaximum = middle + reach;
        keysRevision++;
    }

    public void refitTake() {

        if (!canEditTimeline() || keyTracks.isEmpty())
            return;

        for (int i = 0; i < keyTracks.size(); i++) {

            RecordingCurveTrackStruct recordingCurveTrackStruct = keyTracks.get(i);

            for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++)
                recordingCurveTrackStruct.setCurve(slot, null);

            unlaidTracks.add(recordingCurveTrackStruct);
        }

        clearKeySelection();
        keysRevision++;
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TAKE_REFIT + keyRecordingTakeStruct.getName());
    }

    private void finishKeyEdit(String status) {

        markUnsaved();
        keysRevision++;
        setStatus(
                status + selectedRecordingCurveTrackStruct.getTrackLabel()
                        + RecorderSetting.RECORDER_KEY_STATUS_SEPARATOR
                        + selectedRecordingCurveTrackStruct.getCurveLabel(selectedSlot));
    }

    private RecordingCurveStruct requireSelectedCurve() {

        if (!canEditTimeline())
            return null;

        RecordingCurveStruct recordingCurveStruct = getSelectedCurve();

        if (recordingCurveStruct == null || getSelectedClipStruct() == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_CURVE);
            return null;
        }

        return recordingCurveStruct;
    }

    private boolean requireSelectedKeys() {

        if (requireSelectedCurve() == null)
            return false;

        if (recordingKeySelectionStruct.isEmpty()) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_KEY);
            return false;
        }

        return true;
    }

    private RecordingCurveStruct requireSelectedKey() {

        RecordingCurveStruct recordingCurveStruct = requireSelectedCurve();

        if (recordingCurveStruct == null)
            return null;

        if (selectedKey < 0 || selectedKey >= recordingCurveStruct.size()) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_KEY);
            return null;
        }

        return recordingCurveStruct;
    }

    private void releaseKeyAt(float time) {

        clearKeySelection();
        releaseSound();
        keysRevision++;
        seek(time);
    }

    private void clearCurveSelection() {

        this.selectedRecordingCurveTrackStruct = null;
        this.selectedSlot = EngineSetting.INDEX_NOT_FOUND;
        clearKeySelection();
    }

    private void addKeyToSelection(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int keyIndex) {

        recordingKeySelectionStruct.add(recordingCurveTrackStruct, slot, keyIndex);

        if (recordingCurveTrackStruct == selectedRecordingCurveTrackStruct && slot == selectedSlot)
            this.selectedKey = keyIndex;

        releaseNode();
        releaseSound();
    }

    private void releaseNode() {

        if (selectedNodeKind == null)
            return;

        clearNodeSelection();
        revision++;
    }

    private void removeKeyFromSelection(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int keyIndex) {

        recordingKeySelectionStruct.remove(recordingCurveTrackStruct, slot, keyIndex);

        if (recordingCurveTrackStruct == selectedRecordingCurveTrackStruct && slot == selectedSlot
                && selectedKey == keyIndex)
            this.selectedKey = recordingKeySelectionStruct.findLastOn(recordingCurveTrackStruct, slot);
    }

    private void clearKeySelection() {

        this.selectedKey = EngineSetting.INDEX_NOT_FOUND;
        recordingKeySelectionStruct.clear();
    }

    private WorldHandle resolveFitWorld() {

        WorldHandle activeWorldHandle = worldManager.getActiveWorld();

        return recordingInstance != null && recordingInstance.getWorldName().equals(activeWorldHandle.getWorldName())
                ? activeWorldHandle
                : null;
    }

    private RecordingClipInstance getSelectedClipStruct() {

        RecordingClipInstance recordingClipInstance =
                isClipIndex(selectedClip) ? recordingInstance.getClips().get(selectedClip) : null;

        return recordingClipInstance != null && recordingClipInstance.getTake() != null ? recordingClipInstance : null;
    }

    private boolean isKeyTrackIndex(int trackIndex) {
        return trackIndex >= 0 && trackIndex < keyTracks.size();
    }

    // Sound Layer \\

    public void selectSound(int soundIndex) {

        if (!isSoundIndex(soundIndex) || soundIndex == selectedSound)
            return;

        this.selectedSound = soundIndex;
        clearTransitionSelection();
        clearKeySelection();
        releaseNode();
        keysRevision++;
        revision++;
    }

    private void selectFirstSound(int nameIndex) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();
        RecordingSoundTrackStruct recordingSoundTrackStruct = getKeySoundTrack();

        if (recordingClipInstance == null || recordingSoundTrackStruct == null)
            return;

        for (int i = 0; i < recordingSoundTrackStruct.size(); i++)
            if ((nameIndex == EngineSetting.INDEX_NOT_FOUND || recordingSoundTrackStruct.getNameIndex(i) == nameIndex)
                    && recordingSoundBranch.isHeardIn(recordingClipInstance, recordingSoundTrackStruct, i)) {
                selectSound(i);
                return;
            }
    }

    private void pressSoundRow(
            RecordingClipInstance recordingClipInstance,
            int row,
            float time,
            float secondsPerPixel,
            WindowInstance windowInstance,
            float pressX,
            float pressY) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = recordingClipInstance.getTake().getSoundTrack();
        int soundIndex =
                recordingSoundTrackStruct != null
                        ? recordingSoundBranch.findSoundAt(
                                recordingClipInstance, recordingSoundTrackStruct,
                                row >= 0 ? row : EngineSetting.INDEX_NOT_FOUND, time,
                                RecorderSetting.RECORDER_SOUND_GRAB_PIXELS * secondsPerPixel)
                        : EngineSetting.INDEX_NOT_FOUND;

        if (soundIndex == EngineSetting.INDEX_NOT_FOUND) {
            beginDrag(RecorderDragKind.KEYS_PRESS, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                    windowInstance, pressX, pressY, time, 0f);
            return;
        }

        selectSound(soundIndex);

        if (!canArrangeTimeline())
            return;

        float start = recordingClipInstance.toTimelineTime(recordingSoundTrackStruct.getTime(soundIndex));

        beginDrag(
                RecorderDragKind.SOUND_EVENT, selectedClip, soundIndex, windowInstance, pressX, pressY, time,
                time - start);
        recordingDragStruct.land(false, start, recordingClipInstance.getLane());
    }

    private void landSound(float time, float secondsPerPixel, boolean snapping) {

        RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(recordingDragStruct.getIndex());
        float landing = time - recordingDragStruct.getGrabOffset();

        if (snapping)
            landing = recordingTimelineBranch.snapTime(recordingInstance, landing, playhead,
                    RecorderSetting.RECORDER_SNAP_PIXELS * secondsPerPixel, null);

        recordingDragStruct.land(
                false, recordingSoundBranch.resolveLanding(recordingClipInstance, landing),
                recordingClipInstance.getLane());
        curveRevision++;
    }

    public void moveSound(int soundIndex, float time) {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (!canArrangeTimeline() || recordingClipInstance == null || !isSoundIndex(soundIndex))
            return;

        RecordingSoundTrackStruct recordingSoundTrackStruct = recordingClipInstance.getTake().getSoundTrack();
        String soundName = recordingSoundTrackStruct.getSoundName(soundIndex);

        this.selectedSound = recordingSoundTrackStruct.moveEvent(soundIndex,
                recordingClipInstance.toChildTime(recordingSoundBranch.resolveLanding(recordingClipInstance, time)));
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUND_MOVED + soundName);
    }

    public void addSound(int soundID, float time) {

        if (!canArrangeTimeline())
            return;

        if (soundID == EngineSetting.INDEX_NOT_FOUND) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_LIBRARY_SOUND);
            return;
        }

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingClipInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_CLIP);
            return;
        }

        RecordingSoundTrackStruct recordingSoundTrackStruct = recordingClipInstance.getTake().getSoundTrack();

        if (recordingSoundTrackStruct == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_SOUND_LAYER);
            return;
        }

        SoundHandle soundHandle = soundManager.getSoundHandleFromSoundID(soundID);
        float takeTime = Math.clamp(
                recordingClipInstance.toChildTime(time), recordingClipInstance.getInPoint(),
                recordingClipInstance.getOutPoint());

        this.selectedSound = recordingSoundBranch.addSound(recordingSoundTrackStruct, soundHandle, takeTime);
        showKeyLayer(RecorderSetting.RECORDER_KEY_TRACK_SOUNDS);
        clearKeySelection();
        releaseNode();
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUND_ADDED + soundHandle.getSoundName());
    }

    public void addSoundAtPlayhead(int soundID) {
        if (requirePlayheadInClip())
            addSound(soundID, playhead);
    }

    public void copySoundToPlayhead() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null || !requirePlayheadInClip())
            return;

        String soundName = recordingSoundTrackStruct.getSoundName(selectedSound);

        this.selectedSound =
                recordingSoundTrackStruct.copyEvent(selectedSound, getSelectedClipStruct().toChildTime(playhead));
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUND_ADDED + soundName);
    }

    public void seekSound() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct != null)
            seek(getSelectedClipStruct().toTimelineTime(recordingSoundTrackStruct.getTime(selectedSound)));
    }

    public void replaceSound(int soundID) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null)
            return;

        if (soundID == EngineSetting.INDEX_NOT_FOUND) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_LIBRARY_SOUND);
            return;
        }

        SoundHandle soundHandle = soundManager.getSoundHandleFromSoundID(soundID);

        recordingSoundBranch.replaceSound(recordingSoundTrackStruct, selectedSound, soundHandle);
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUND_REPLACED + soundHandle.getSoundName());
    }

    public void removeSound() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null)
            return;

        String soundName = recordingSoundTrackStruct.getSoundName(selectedSound);

        recordingSoundTrackStruct.removeEvent(selectedSound);
        clearSoundSelection();
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUND_REMOVED + soundName);
    }

    public void removeEverySound() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null)
            return;

        String soundName = recordingSoundTrackStruct.getSoundName(selectedSound);

        recordingSoundBranch.removeEvery(recordingSoundTrackStruct, soundName);
        clearSoundSelection();
        finishSoundEdit(RecorderSetting.RECORDER_STATUS_SOUNDS_REMOVED + soundName);
    }

    public boolean isSoundVolumeValid(String text) {
        return isSoundIndex(selectedSound) && !Float.isNaN(recordingSoundBranch.parseAmount(text,
                RecorderSetting.RECORDER_SOUND_VOLUME_MIN_PERCENT, RecorderSetting.RECORDER_SOUND_VOLUME_MAX_PERCENT));
    }

    public void setSoundVolume(String text) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null || !isSoundVolumeValid(text))
            return;

        recordingSoundTrackStruct.setVolume(selectedSound, recordingSoundBranch.parseAmount(text,
                RecorderSetting.RECORDER_SOUND_VOLUME_MIN_PERCENT, RecorderSetting.RECORDER_SOUND_VOLUME_MAX_PERCENT)
                / RecorderSetting.RECORDER_SOUND_PERCENT);
        finishSoundEdit(
                RecorderSetting.RECORDER_STATUS_SOUND_CHANGED + recordingSoundTrackStruct.getSoundName(selectedSound));
    }

    public String formatSoundVolumeInput() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = getKeySoundTrack();

        return isSoundIndex(selectedSound) ? String.format(RecorderSetting.RECORDER_SOUND_PERCENT_FORMAT,
                recordingSoundTrackStruct.getVolume(selectedSound) * RecorderSetting.RECORDER_SOUND_PERCENT) : "";
    }

    public boolean isSoundPitchValid(String text) {
        return isSoundIndex(selectedSound) && !Float.isNaN(recordingSoundBranch.parseAmount(text,
                RecorderSetting.RECORDER_SOUND_PITCH_MIN_PERCENT, RecorderSetting.RECORDER_SOUND_PITCH_MAX_PERCENT));
    }

    public void setSoundPitch(String text) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null || !isSoundPitchValid(text))
            return;

        recordingSoundBranch.setPitch(recordingSoundTrackStruct, selectedSound, recordingSoundBranch.parseAmount(text,
                RecorderSetting.RECORDER_SOUND_PITCH_MIN_PERCENT, RecorderSetting.RECORDER_SOUND_PITCH_MAX_PERCENT)
                / RecorderSetting.RECORDER_SOUND_PERCENT);
        finishSoundEdit(
                RecorderSetting.RECORDER_STATUS_SOUND_CHANGED + recordingSoundTrackStruct.getSoundName(selectedSound));
    }

    public String formatSoundPitchInput() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = getKeySoundTrack();

        return isSoundIndex(selectedSound) ? String.format(RecorderSetting.RECORDER_SOUND_PERCENT_FORMAT,
                recordingSoundTrackStruct.getPitch(selectedSound) * RecorderSetting.RECORDER_SOUND_PERCENT) : "";
    }

    public boolean isSoundLengthValid(String text) {
        return isSoundIndex(selectedSound) && !Float.isNaN(recordingSoundBranch.parseAmount(text,
                RecorderSetting.RECORDER_SOUND_MIN_LENGTH_SECONDS, Float.MAX_VALUE));
    }

    public void setSoundLength(String text) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = requireSelectedSound();

        if (recordingSoundTrackStruct == null || !isSoundLengthValid(text))
            return;

        recordingSoundBranch.setLength(recordingSoundTrackStruct, selectedSound, recordingSoundBranch.parseAmount(
                text, RecorderSetting.RECORDER_SOUND_MIN_LENGTH_SECONDS, Float.MAX_VALUE));
        finishSoundEdit(
                RecorderSetting.RECORDER_STATUS_SOUND_CHANGED + recordingSoundTrackStruct.getSoundName(selectedSound));
    }

    public String formatSoundLengthInput() {

        RecordingSoundTrackStruct recordingSoundTrackStruct = getKeySoundTrack();

        return isSoundIndex(selectedSound)
                ? String.format(
                        RecorderSetting.RECORDER_SOUND_LENGTH_FORMAT,
                        recordingSoundTrackStruct.getDuration(selectedSound))
                : "";
    }

    private void finishSoundEdit(String status) {

        soundRevision++;
        markUnsaved();
        keysRevision++;
        setStatus(status);
    }

    private RecordingSoundTrackStruct requireSelectedSound() {

        if (!canArrangeTimeline())
            return null;

        if (!isSoundIndex(selectedSound)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_SOUND);
            return null;
        }

        return getKeySoundTrack();
    }

    private boolean requirePlayheadInClip() {

        RecordingClipInstance recordingClipInstance = getSelectedClipStruct();

        if (recordingClipInstance == null) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_CLIP);
            return false;
        }

        if (playhead < recordingClipInstance.getStart() || playhead > recordingClipInstance.getEnd()) {
            setStatus(RecorderSetting.RECORDER_STATUS_OUTSIDE_CLIP);
            return false;
        }

        return true;
    }

    private void releaseSound() {

        if (selectedSound == EngineSetting.INDEX_NOT_FOUND)
            return;

        clearSoundSelection();
        revision++;
    }

    private void clearSoundSelection() {
        this.selectedSound = EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean isSoundIndex(int soundIndex) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = getKeySoundTrack();

        return recordingSoundTrackStruct != null && soundIndex >= 0 && soundIndex < recordingSoundTrackStruct.size();
    }

    // Transitions \\

    public RecordingTransitionStruct resolveTransition() {

        if (state == RecorderState.IDLE || state == RecorderState.RECORDING) {
            recordingTransitionStruct.clear();
            return recordingTransitionStruct;
        }

        recordingTransitionBranch.resolve(recordingInstance, playhead, recordingTransitionStruct);

        return recordingTransitionStruct;
    }

    public void setTransitionWithout(boolean without) {
        recordingTransitionStruct.setWithoutPlayed(without);
    }

    public RecordingTransitionStruct getTransition() {
        return recordingTransitionStruct;
    }

    public RecordingPlayingStruct findPlaying(
            RecorderChannel channel,
            float time,
            RecordingPlayingStruct recordingPlayingStruct) {
        return recordingTransitionStruct.isWithoutPlayed()
                ? recordingInstance.findPlaying(
                        channel, time, recordingTransitionStruct.getClip(), recordingTransitionStruct.getCarried(),
                        recordingPlayingStruct)
                : recordingInstance.findPlaying(channel, time, null, null, recordingPlayingStruct);
    }

    public float resolveClipGain(RecordingClipInstance recordingClipInstance, float time) {
        return recordingTransitionBranch.resolveGain(recordingClipInstance, time);
    }

    public void placeTransition(int transitionID, int target) {

        if (!canArrangeTimeline() || !isClipIndex(recordingTransitionBranch.toClipIndex(target)))
            return;

        TransitionHandle transitionHandle = transitionManager.getTransitionHandleFromTransitionID(transitionID);

        recordingTransitionBranch.setTransition(
                recordingInstance.getClips().get(recordingTransitionBranch.toClipIndex(target)),
                recordingTransitionBranch.toEdge(target),
                transitionHandle,
                transitionHandle.getSeconds());
        selectTransition(target);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRANSITION_PLACED + transitionHandle.getDisplayName());
    }

    public void applyTransition(RecorderClipEdge edge) {

        if (requireSelectedClip() == null)
            return;

        placeTransition(transitionManager.getSelectedTransition().getTransitionID(),
                recordingTransitionBranch.resolveEdgeTarget(recordingInstance, selectedClip, edge));
    }

    public void selectTransition(int target) {

        if (!isTransitionTarget(target))
            return;

        selectClip(recordingTransitionBranch.toClipIndex(target));
        clearNodeSelection();
        clearKeySelection();
        releaseSound();
        this.selectedTransition = target;
        keysRevision++;
        revision++;
    }

    private void stretchTransition(int target, float farSide) {

        if (!isTransitionTarget(target) || !canArrangeTimeline())
            return;

        RecordingClipInstance recordingClipInstance =
                recordingInstance.getClips().get(recordingTransitionBranch.toClipIndex(target));
        RecorderClipEdge edge = recordingTransitionBranch.toEdge(target);

        recordingTransitionBranch.setSeconds(
                recordingClipInstance, edge,
                recordingTransitionBranch.resolveSecondsTo(recordingClipInstance, edge, farSide));
        selectTransition(target);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRANSITION_CHANGED
                + recordingTransitionBranch.resolveHandle(recordingClipInstance, edge).getDisplayName());
    }

    public void replaceTransition() {

        RecordingClipInstance recordingClipInstance = requireSelectedTransition();

        if (recordingClipInstance == null)
            return;

        RecorderClipEdge edge = recordingTransitionBranch.toEdge(selectedTransition);
        TransitionHandle transitionHandle = transitionManager.getSelectedTransition();

        recordingTransitionBranch.setTransition(
                recordingClipInstance, edge, transitionHandle, recordingClipInstance.getTransitionSeconds(edge));
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRANSITION_CHANGED + transitionHandle.getDisplayName());
    }

    public void removeTransition() {

        RecordingClipInstance recordingClipInstance = requireSelectedTransition();

        if (recordingClipInstance == null)
            return;

        RecorderClipEdge edge = recordingTransitionBranch.toEdge(selectedTransition);
        String displayName = recordingTransitionBranch.resolveHandle(recordingClipInstance, edge).getDisplayName();

        recordingClipInstance.clearTransition(edge);
        clearTransitionSelection();
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRANSITION_REMOVED + displayName);
    }

    public boolean isTransitionLengthValid(String text) {
        return isTransitionTarget(selectedTransition) && !Float.isNaN(recordingTransitionBranch.parseSeconds(text));
    }

    public void setTransitionLength(String text) {

        RecordingClipInstance recordingClipInstance = requireSelectedTransition();

        if (recordingClipInstance == null || !isTransitionLengthValid(text))
            return;

        RecorderClipEdge edge = recordingTransitionBranch.toEdge(selectedTransition);

        recordingTransitionBranch.setSeconds(recordingClipInstance, edge, recordingTransitionBranch.parseSeconds(text));
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_TRANSITION_CHANGED
                + recordingTransitionBranch.resolveHandle(recordingClipInstance, edge).getDisplayName());
    }

    public String formatTransitionLengthInput() {
        return isTransitionTarget(selectedTransition)
                ? String.format(RecorderSetting.RECORDER_TRANSITION_SECONDS_FORMAT,
                        getSelectedTransitionClip().resolveTransitionSeconds(getSelectedTransitionEdge()))
                : "";
    }

    private RecordingClipInstance requireSelectedTransition() {

        if (!canArrangeTimeline())
            return null;

        if (!isTransitionTarget(selectedTransition)) {
            setStatus(RecorderSetting.RECORDER_STATUS_NO_TRANSITION);
            return null;
        }

        return getSelectedTransitionClip();
    }

    private boolean isTransitionTarget(int target) {
        return target != EngineSetting.INDEX_NOT_FOUND
                && isClipIndex(recordingTransitionBranch.toClipIndex(target))
                && recordingInstance.getClips().get(recordingTransitionBranch.toClipIndex(target))
                        .hasTransition(recordingTransitionBranch.toEdge(target));
    }

    private void clearTransitionSelection() {
        this.selectedTransition = EngineSetting.INDEX_NOT_FOUND;
    }

    // Filters \\

    public ObjectArrayList<PhotoFilterHandle> getFilters() {
        return recordingFilterBranch.getFilters();
    }

    public String getSelectedFilterName() {

        if (selectedFilterName == null && !getFilters().isEmpty())
            this.selectedFilterName = getFilters().get(0).getPhotoFilterName();

        return selectedFilterName;
    }

    public void selectFilter(String filterName) {

        if (!recordingFilterBranch.isFilter(filterName) || filterName.equals(selectedFilterName))
            return;

        this.selectedFilterName = filterName;
        revision++;
    }

    public void beginFilterDrag(String filterName, WindowInstance windowInstance, float pressX, float pressY) {

        if (recordingDragStruct.isActive() || !recordingFilterBranch.isFilter(filterName))
            return;

        beginDrag(RecorderDragKind.FILTER, EngineSetting.INDEX_NOT_FOUND, EngineSetting.INDEX_NOT_FOUND,
                windowInstance, pressX, pressY, 0f, 0f);
        recordingDragStruct.carry(filterName);
    }

    public void placeFilter(String filterName, int clipIndex) {

        if (!canArrangeTimeline() || !isClipIndex(clipIndex) || !recordingFilterBranch.isFilter(filterName))
            return;

        recordingInstance.getClips().get(clipIndex).setFilterName(filterName);
        selectClipAlone(clipIndex);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_FILTER_PLACED + recordingFilterBranch.describe(filterName));
    }

    public void applyFilter() {
        if (requireSelectedClip() != null)
            placeFilter(getSelectedFilterName(), selectedClip);
    }

    public void removeFilter() {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null || !recordingClipInstance.hasFilter())
            return;

        String displayName = recordingFilterBranch.describe(recordingClipInstance.getFilterName());

        recordingClipInstance.setFilterName(null);
        markUnsaved();
        setStatus(RecorderSetting.RECORDER_STATUS_FILTER_REMOVED + displayName);
    }

    public void cycleClipFilter(int direction) {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null || direction == 0)
            return;

        recordingClipInstance.setFilterName(
                recordingFilterBranch.step(recordingClipInstance.getFilterName(), direction));
        markUnsaved();
    }

    public boolean isClipFilterValid(String text) {
        return recordingFilterBranch.isTyped(text);
    }

    public void setClipFilter(String text) {

        RecordingClipInstance recordingClipInstance = requireSelectedClip();

        if (recordingClipInstance == null || !isClipFilterValid(text))
            return;

        recordingClipInstance.setFilterName(recordingFilterBranch.resolveTyped(text));
        markUnsaved();
    }

    public String describeFilter(String filterName) {
        return recordingFilterBranch.describe(filterName);
    }

    public PhotoFilterHandle resolveFilterHandle(String filterName) {
        return recordingFilterBranch.resolveHandle(filterName);
    }

    // Export Settings \\

    public void cycleResolution(int direction) {

        if (!canEditExport())
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();
        int index = findIndex(RecorderSetting.RECORDER_EXPORT_HEIGHTS, recordingExportStruct.getHeight());
        int next = Math.floorMod(index + direction, RecorderSetting.RECORDER_EXPORT_HEIGHTS.length);

        recordingExportStruct.setSize(
                RecorderSetting.RECORDER_EXPORT_WIDTHS[next], RecorderSetting.RECORDER_EXPORT_HEIGHTS[next]);
        markUnsaved();
    }

    public void cycleFrameRate(int direction) {

        if (!canEditExport())
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();
        int index = findIndex(RecorderSetting.RECORDER_EXPORT_FRAME_RATES, recordingExportStruct.getFrameRate());

        recordingExportStruct.setFrameRate(RecorderSetting.RECORDER_EXPORT_FRAME_RATES[
                Math.floorMod(index + direction, RecorderSetting.RECORDER_EXPORT_FRAME_RATES.length)]);
        markUnsaved();
    }

    public void cycleFormat(int direction) {

        if (!canEditExport())
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        recordingExportStruct.setFormat(VideoFormat.VALUES[
                Math.floorMod(recordingExportStruct.getFormat().ordinal() + direction, VideoFormat.VALUES.length)]);
        markUnsaved();
    }

    public void cycleMotionBlur(int direction) {

        if (!canEditExport())
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();
        int index = findIndex(
                RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES,
                recordingExportStruct.getMotionBlurSamples());

        recordingExportStruct.setMotionBlurSamples(RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES[
                Math.floorMod(index + direction, RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES.length)]);
        markUnsaved();
    }

    public void toggleSupersample() {

        if (!canEditExport())
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        recordingExportStruct.setSupersampled(!recordingExportStruct.isSupersampled());
        markUnsaved();
    }

    public void setRangeStart() {
        if (recordingInstance != null)
            setRangeStartAt(playhead);
    }

    public void setRangeStartAt(float time) {

        if (!canEditExport())
            return;

        float start = Math.clamp(time, 0f, recordingInstance.getDuration());
        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        recordingExportStruct.setRangeStart(start);

        if (recordingExportStruct.hasRangeEnd() && recordingExportStruct.getRangeEnd() < start)
            recordingExportStruct.setRangeEnd(RecorderSetting.RECORDER_TIME_UNSET);

        markUnsaved();
    }

    public void setRangeEnd() {
        if (recordingInstance != null)
            setRangeEndAt(playhead);
    }

    public void setRangeEndAt(float time) {

        if (!canEditExport())
            return;

        float end = Math.clamp(time, 0f, recordingInstance.getDuration());
        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        recordingExportStruct.setRangeEnd(end);

        if (recordingExportStruct.hasRangeStart() && recordingExportStruct.getRangeStart() > end)
            recordingExportStruct.setRangeStart(RecorderSetting.RECORDER_TIME_UNSET);

        markUnsaved();
    }

    private boolean canEditExport() {
        return recordingInstance != null && state != RecorderState.EXPORTING;
    }

    private int findIndex(int[] values, int value) {

        for (int i = 0; i < values.length; i++)
            if (values[i] == value)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Export \\

    public void export() {

        if (state == RecorderState.EXPORTING || refuseAnimation())
            return;

        this.exportResult = RecorderExportResult.REFUSED;

        if (state == RecorderState.RECORDING) {
            setStatus(RecorderSetting.RECORDER_STATUS_EXPORT_WHILE_RECORDING);
            return;
        }

        if (clockManager.isPaused()) {
            setStatus(RecorderSetting.RECORDER_STATUS_EXPORT_WHILE_PAUSED);
            return;
        }

        if (!hasClips() || !beginSession(true))
            return;

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        cancelDrag();
        saveRecording();
        exportDirectory.mkdirs();

        float duration = recordingInstance.getDuration();
        float span = recordingExportStruct.resolveEnd(duration) - recordingExportStruct.resolveStart(duration);

        this.exportFile = resolveVideoFile(recordingExportStruct.getFormat());
        this.exportedFrames = 0;
        this.exportFrameCount = Math.max(1, Math.round(span * recordingExportStruct.getFrameRate()));
        this.playhead = recordingExportStruct.resolveStart(duration);
        this.state = RecorderState.EXPORTING;
        this.exportResult = RecorderExportResult.EXPORTING;
        setStatus(RecorderSetting.RECORDER_STATUS_EXPORTING + exportFile.getName());
    }

    public boolean prepareExportMix(int sampleRate) {

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();
        float duration = recordingInstance.getDuration();

        return recordingMixBranch.prepare(
                recordingInstance, recordingExportStruct.resolveStart(duration),
                recordingExportStruct.resolveEnd(duration), sampleRate);
    }

    public void mixExportAudio(float time, short[] samples, int frameCount) {
        recordingMixBranch.mix(recordingInstance, time, samples, frameCount);
    }

    public void releaseExportMix() {
        recordingMixBranch.clear();
    }

    public void reportExportProgress(int exportedFrames) {
        this.exportedFrames = exportedFrames;
    }

    public void finishExport(boolean succeeded, String message) {

        if (state != RecorderState.EXPORTING)
            return;

        endSession();
        this.exportResult = succeeded ? RecorderExportResult.EXPORTED : RecorderExportResult.FAILED;

        if (!succeeded && exportFile.exists())
            exportFile.delete();

        setStatus(succeeded
                ? RecorderSetting.RECORDER_STATUS_EXPORTED + exportFile.getAbsolutePath()
                : RecorderSetting.RECORDER_STATUS_EXPORT_FAILED + message);
    }

    private File resolveVideoFile(VideoFormat format) {

        int number = RecorderSetting.RECORDER_FIRST_NAME_NUMBER;
        File file;

        do {
            file = new File(exportDirectory, recordingInstance.getRecordingName()
                    + RecorderSetting.RECORDER_VIDEO_NAME_SEPARATOR + number
                    + RecorderSetting.RECORDER_EXTENSION_SEPARATOR + format.getExtension());
            number++;
        } while (file.exists());

        return file;
    }

    // Names \\

    private String resolveDefaultRecordingName() {

        int number = RecorderSetting.RECORDER_FIRST_NAME_NUMBER;

        while (!isRecordingNameAvailable(RecorderSetting.RECORDER_DEFAULT_NAME_PREFIX + number))
            number++;

        return RecorderSetting.RECORDER_DEFAULT_NAME_PREFIX + number;
    }

    private String resolveTakeName() {

        int number = recordingInstance.getTakes().size() + 1;

        while (recordingInstance.hasTakeName(RecorderSetting.RECORDER_TAKE_NAME_PREFIX + number))
            number++;

        return RecorderSetting.RECORDER_TAKE_NAME_PREFIX + number;
    }

    public boolean isRecordingNameAvailable(String recordingName) {
        return FileUtility.isValidFileName(recordingName, RecorderSetting.RECORDER_NAME_MAX_LENGTH)
                && !getRecordingFile(recordingName).exists();
    }

    public boolean isLabelValid(String label) {
        return !label.isBlank() && label.length() <= RecorderSetting.RECORDER_LABEL_MAX_LENGTH;
    }

    public ObjectArrayList<String> getRecordingNames() {

        ObjectArrayList<File> recordingFiles = new ObjectArrayList<>();
        File[] files = mediaDirectory.listFiles();

        if (files != null)
            for (File file : files)
                if (ArpgUtility.isArpgFile(file))
                    recordingFiles.add(file);

        recordingFiles.sort((first, second) -> Long.compare(second.lastModified(), first.lastModified()));

        ObjectArrayList<String> recordingNames = new ObjectArrayList<>(recordingFiles.size());

        for (int i = 0; i < recordingFiles.size(); i++)
            recordingNames.add(FileUtility.getFileName(recordingFiles.get(i)));

        return recordingNames;
    }

    private File getRecordingFile(String recordingName) {
        return ArpgUtility.resolveFile(mediaDirectory, recordingName);
    }

    // Utility \\

    private boolean hasClips() {

        if (recordingInstance != null && !recordingInstance.getClips().isEmpty())
            return true;

        setStatus(RecorderSetting.RECORDER_STATUS_NOTHING_RECORDED);

        return false;
    }

    private boolean isTakeIndex(int takeIndex) {
        return recordingInstance != null && takeIndex >= 0 && takeIndex < recordingInstance.getTakes().size();
    }

    private boolean isClipIndex(int clipIndex) {
        return recordingInstance != null && clipIndex >= 0 && clipIndex < recordingInstance.getClips().size();
    }

    private boolean isNodeIndex(int nodeIndex) {
        return recordingInstance != null && nodeIndex >= 0 && nodeIndex < nodes.size();
    }

    private void clearSelection() {

        this.selectedTake = EngineSetting.INDEX_NOT_FOUND;
        this.selectedClip = EngineSetting.INDEX_NOT_FOUND;
        selectedClips.clear();
        clearNodeSelection();
        clearTransitionSelection();
    }

    private void markUnsaved() {

        this.unsaved = true;
        this.documentRevision++;
        rebuildNodes();
        revision++;
        recordingHistoryBranch.commit(recordingInstance);
    }

    private void markLaid() {

        this.unsaved = true;
        rebuildNodes();
        revision++;
        recordingHistoryBranch.rebase(recordingInstance);
    }

    private void setStatus(String statusText) {

        this.statusText = statusText;
        editorMessageManager.report(statusText);
        revision++;
    }

    // Accessible \\

    public boolean isSessionFor(DevContext contextDevContext) {
        return devContext == contextDevContext && state.isSession();
    }

    public boolean isSoundHost(ContextPackage context) {
        return soundHost == context && state.isSession();
    }

    public boolean isLooping() {
        return looping;
    }

    public boolean isAutoKeying() {
        return autoKeying && recordingInstance != null && recordingInstance.isAnimation();
    }

    public boolean isRecordLit() {
        return state == RecorderState.RECORDING || isAutoKeying();
    }

    public boolean isSuspended() {
        return suspended;
    }

    public boolean isSoundPlayed() {
        return (state == RecorderState.PLAYING || state == RecorderState.RECORDING) && !suspended;
    }

    public int getPlayedChannels() {
        return state.isSession() ? previewChannels & ~getLiveChannels() : RecorderSetting.RECORDER_CHANNEL_MASK_NONE;
    }

    public int getLiveChannels() {
        return isTaking() ? recordingTakeStruct.getChannelMask() : RecorderSetting.RECORDER_CHANNEL_MASK_NONE;
    }

    public boolean isTaking() {
        return state == RecorderState.RECORDING;
    }

    public RecorderState getState() {
        return state;
    }

    public float getPlayhead() {
        return playhead;
    }

    public void setExportPlayhead(float playhead) {
        if (state == RecorderState.EXPORTING)
            this.playhead = playhead;
    }

    public boolean hasRecording() {
        return recordingInstance != null;
    }

    public RecordingInstance getRecording() {
        return recordingInstance;
    }

    public boolean isUnsaved() {
        return recordingInstance != null && recordingInstance.isAnimation()
                ? infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_ANIMATIONS, recordingInstance.getAnimationName())
                : unsaved;
    }

    public RecordingTakeStruct getTake() {
        return recordingTakeStruct;
    }

    public float getTakeTime() {
        return playhead - takeStart;
    }

    public int getTakeCount() {
        return takeCount;
    }

    public int getSelectedTake() {
        return selectedTake;
    }

    public int getSelectedClip() {
        return selectedClip;
    }

    public boolean isClipSelected(int clipIndex) {
        return selectedClips.contains(clipIndex);
    }

    public ObjectArrayList<String> getParentNames() {
        return parentNames;
    }

    public int getLaneCount() {
        return recordingInstance != null ? recordingInstance.getShownLaneCount() : RecorderSetting.RECORDER_SHOWN_LANES;
    }

    public int getSelectedLane() {
        return selectedLane;
    }

    public int getSelectedNode() {
        return selectedNode;
    }

    public RecordingClipInstance getSelectedTransitionClip() {
        return isTransitionTarget(selectedTransition)
                ? recordingInstance.getClips().get(recordingTransitionBranch.toClipIndex(selectedTransition))
                : null;
    }

    public RecorderClipEdge getSelectedTransitionEdge() {
        return isTransitionTarget(selectedTransition) ? recordingTransitionBranch.toEdge(selectedTransition) : null;
    }

    public TransitionHandle resolveTransitionHandle(
            RecordingClipInstance recordingClipInstance,
            RecorderClipEdge edge) {
        return recordingTransitionBranch.resolveHandle(recordingClipInstance, edge);
    }

    public ObjectArrayList<RecordingNodeStruct> getNodes() {
        return nodes;
    }

    public RecordingDragStruct getDrag() {
        return recordingDragStruct;
    }

    public boolean isCutting() {
        return toolManager.getTool(getToolCanvas()) == EditorTool.CUT;
    }

    public boolean isHanding() {
        return toolManager.getTool(getToolCanvas()) == EditorTool.HAND;
    }

    public ToolCanvas getToolCanvas() {
        return ToolCanvas.RECORDER;
    }

    public boolean hasPicture() {
        return recordingInstance != null && recordingInstance.hasPicture();
    }

    public int getCutHoverClip() {
        return isCutting() ? cutHoverClip : EngineSetting.INDEX_NOT_FOUND;
    }

    public float getCutHoverTime() {
        return cutHoverTime;
    }

    public RecordingViewStruct getView() {
        return recordingViewStruct;
    }

    public RecorderPane getPane() {
        return pane;
    }

    public ObjectArrayList<RecordingCurveTrackStruct> getKeyTracks() {
        return keyTracks;
    }

    public int getKeyLayer() {
        return keyLayer;
    }

    public RecordingCurveTrackStruct getSelectedTrack() {
        return selectedRecordingCurveTrackStruct;
    }

    public int getSelectedSlot() {
        return selectedSlot;
    }

    public RecordingCurveStruct getSelectedCurve() {
        return selectedRecordingCurveTrackStruct != null
                ? selectedRecordingCurveTrackStruct.getCurve(selectedSlot)
                : null;
    }

    public int getSelectedKey() {
        return selectedKey;
    }

    public RecordingKeySelectionStruct getKeySelection() {
        return recordingKeySelectionStruct;
    }

    public boolean isDopeSheet() {
        return recordingInstance != null && recordingInstance.isAnimation() && isKeyTrackIndex(keyLayer);
    }

    public RecordingSoundTrackStruct getKeySoundTrack() {
        return keyRecordingTakeStruct != null ? keyRecordingTakeStruct.getSoundTrack() : null;
    }

    public int getSelectedSound() {
        return selectedSound;
    }

    public boolean isSoundHeardIn(RecordingClipInstance recordingClipInstance, int soundIndex) {
        return recordingSoundBranch.isHeardIn(recordingClipInstance, getKeySoundTrack(), soundIndex);
    }

    public int countSounds(int nameIndex) {
        return recordingSoundBranch.countSounds(getKeySoundTrack(), nameIndex);
    }

    public int getSoundRevision() {
        return soundRevision;
    }

    public RecordingClipInstance getKeyClip() {
        return getSelectedClipStruct();
    }

    public double getGraphMinimum() {
        return graphMinimum;
    }

    public double getGraphMaximum() {
        return graphMaximum;
    }

    public int getKeysRevision() {
        return keysRevision;
    }

    public int getCurveRevision() {
        return curveRevision;
    }

    public int getViewRevision() {
        return viewRevision;
    }

    public File getExportFile() {
        return exportFile;
    }

    public int getExportedFrames() {
        return exportedFrames;
    }

    public int getExportFrameCount() {
        return exportFrameCount;
    }

    public RecorderExportResult getExportResult() {
        return exportResult;
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}

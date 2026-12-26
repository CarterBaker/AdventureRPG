package editor.bootstrap.recorderpipeline.recordermanager;

import java.io.File;
import java.nio.ByteBuffer;

import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.util.SongArpgUtility;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveProperty;
import editor.bootstrap.recorderpipeline.recording.RecorderOverlay;
import editor.bootstrap.recorderpipeline.recording.RecordingBodyTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCameraTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingClockTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingOverlayStreamStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingOverlayTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingPackCacheStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingProjectileTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingSourceKind;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingVehicleTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingWeatherTrackStruct;
import editor.bootstrap.recorderpipeline.recording.VideoFormat;
import editor.bootstrap.recorderpipeline.util.RecordingArpgUtility;
import editor.bootstrap.transitionpipeline.TransitionSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import engine.util.mathematics.curves.CurveKeyMode;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class RecordingFileBranch extends BranchPackage {

    /*
     * Writes a media file to its ARPG file and reads one back. The file keeps
     * the world it was made in, its tempo map and meter through the song codec,
     * its key and every lane's mix, the movement states and actions by name so
     * a recording outlives either list changing, how it exports, its bin of
     * takes with their tracks — each track's samples packed into one block by
     * RecordingArpgUtility, a character's identity, clips and looks written
     * plainly beside them, an overlay's frames as one block of frame sizes and
     * one of their packed bytes, its sounds as the names they use and one block
     * of every sound heard — and the clips on its timeline, each naming the
     * kind of its source and its take by its place in the bin, its nested
     * recording or song by name, or holding its notes clip written by the song
     * codec, with the span, channels and transition on each edge it was given,
     * kept as asked. Beside each track lie the curves it has been given, each
     * naming its property and part with its keys packed into one block, their
     * modes named once for the whole file as the states and actions are. A file
     * of any other version, one missing any part, or one that no longer fits
     * the game is logged and comes back null without touching anything. The
     * same tree is what the recorder's undo history keeps of each step, built
     * and read back here; every packed block is kept by what it packs, so a
     * track or curve no edit has touched since is written as the very block it
     * was last written or read with, and the steps and saves of a recording
     * share them. An animation clip open on the timeline is built as the clip's
     * own ARPG (RecordingAnimationBranch), which is what its history keeps.
     */

    // Internal
    private RecordingAnimationBranch recordingAnimationBranch;
    private RecordingTimelineBranch recordingTimelineBranch;

    // Read
    private boolean seeding;
    private IntArrayList keyModes;

    // Cache
    private RecordingPackCacheStruct recordingPackCacheStruct;

    // Internal \\

    @Override
    protected void create() {

        // Cache
        this.recordingPackCacheStruct = new RecordingPackCacheStruct();
    }

    @Override
    protected void get() {

        this.recordingAnimationBranch = get(RecordingAnimationBranch.class);
        this.recordingTimelineBranch = get(RecordingTimelineBranch.class);
    }

    // Write \\

    boolean write(File file, RecordingInstance recordingInstance) {
        return ArpgUtility.tryWriteObject(file, build(recordingInstance));
    }

    ArpgObjectStruct build(RecordingInstance recordingInstance) {

        if (recordingInstance.isAnimation())
            return recordingAnimationBranch.build(recordingInstance);

        ArpgObjectStruct recordingArpg = new ArpgObjectStruct();

        recordingArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_VERSION, RecorderSetting.RECORDER_FILE_VERSION);
        recordingArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_WORLD, recordingInstance.getWorldName());
        recordingArpg.add(
                RecorderSetting.RECORDER_FILE_KEY_TEMPOS, SongArpgUtility.writeTempo(recordingInstance.getTempo()));
        recordingArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_BEATS_PER_BAR, recordingInstance.getBeatsPerBar());
        recordingArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_BEAT_UNIT, recordingInstance.getBeatUnit());
        recordingArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_KEY_ROOT, recordingInstance.getKeyRoot());
        recordingArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_KEY_SCALE, ArpgUtility.toEnumName(recordingInstance.getKeyScale()));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_LANES, buildLanes(recordingInstance));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_STATES, buildEnumNames(EntityState.VALUES));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_ACTIONS, buildEnumNames(EntityAction.VALUES));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_KEY_MODES, buildEnumNames(CurveKeyMode.VALUES));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_EXPORT, buildExport(recordingInstance.getExportStruct()));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_TAKES, buildTakes(recordingInstance));
        recordingArpg.add(RecorderSetting.RECORDER_FILE_KEY_CLIPS, buildClips(recordingInstance));
        recordingPackCacheStruct.finish();

        return recordingArpg;
    }

    private ArpgArrayStruct buildLanes(RecordingInstance recordingInstance) {

        ArpgArrayStruct lanesArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingInstance.getLaneCount(); i++)
            lanesArpg.add(SongArpgUtility.writeLane(recordingInstance.getLane(i).toSongLane()));

        return lanesArpg;
    }

    private ArpgArrayStruct buildEnumNames(Enum<?>[] values) {

        ArpgArrayStruct namesArpg = new ArpgArrayStruct();

        for (int i = 0; i < values.length; i++)
            namesArpg.add(values[i].name().toLowerCase());

        return namesArpg;
    }

    private ArpgObjectStruct buildExport(RecordingExportStruct recordingExportStruct) {

        ArpgObjectStruct exportArpg = new ArpgObjectStruct();

        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_WIDTH, recordingExportStruct.getWidth());
        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_HEIGHT, recordingExportStruct.getHeight());
        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_FRAME_RATE, recordingExportStruct.getFrameRate());
        exportArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_FORMAT, ArpgUtility.toEnumName(recordingExportStruct.getFormat()));
        exportArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_MOTION_BLUR, recordingExportStruct.getMotionBlurSamples());
        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_SUPERSAMPLE, recordingExportStruct.isSupersampled());
        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_RANGE_START, recordingExportStruct.getRangeStart());
        exportArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_RANGE_END, recordingExportStruct.getRangeEnd());

        return exportArpg;
    }

    private ArpgArrayStruct buildTakes(RecordingInstance recordingInstance) {

        ArpgArrayStruct takesArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingInstance.getTakes().size(); i++)
            takesArpg.add(buildTake(recordingInstance.getTakes().get(i)));

        return takesArpg;
    }

    private ArpgObjectStruct buildTake(RecordingTakeStruct recordingTakeStruct) {

        ArpgObjectStruct takeArpg = new ArpgObjectStruct();

        takeArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_NAME, recordingTakeStruct.getName());
        takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_CHANNELS, buildChannels(recordingTakeStruct.getChannelMask()));
        takeArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_DURATION, recordingTakeStruct.getDuration());

        if (recordingTakeStruct.getCameraTrack() != null) {
            takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_CAMERA, packCamera(recordingTakeStruct.getCameraTrack()));
            takeArpg.add(
                    RecorderSetting.RECORDER_FILE_KEY_CAMERA_CURVES, buildCurves(recordingTakeStruct.getCameraTrack()));
        }

        if (recordingTakeStruct.hasPlayerTrack())
            takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_PLAYER, buildBody(recordingTakeStruct.getPlayerTrack()));

        ArpgArrayStruct residentsArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingTakeStruct.getResidentTracks().size(); i++)
            residentsArpg.add(buildBody(recordingTakeStruct.getResidentTracks().get(i)));

        takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_RESIDENTS, residentsArpg);

        ArpgArrayStruct projectilesArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingTakeStruct.getProjectileTracks().size(); i++)
            projectilesArpg.add(buildProjectile(recordingTakeStruct.getProjectileTracks().get(i)));

        takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_PROJECTILES, projectilesArpg);

        ArpgArrayStruct vehiclesArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingTakeStruct.getVehicleTracks().size(); i++)
            vehiclesArpg.add(buildVehicle(recordingTakeStruct.getVehicleTracks().get(i)));

        takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_VEHICLES, vehiclesArpg);

        if (recordingTakeStruct.getWeatherTrack() != null) {
            takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_WEATHER, packWeather(recordingTakeStruct.getWeatherTrack()));
            takeArpg.add(
                    RecorderSetting.RECORDER_FILE_KEY_WEATHER_CURVES,
                    buildCurves(recordingTakeStruct.getWeatherTrack()));
        }

        if (recordingTakeStruct.getClockTrack() != null)
            takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_CLOCK, buildClock(recordingTakeStruct.getClockTrack()));

        if (recordingTakeStruct.getOverlayTrack() != null)
            takeArpg.add(
                    RecorderSetting.RECORDER_FILE_KEY_INTERFACE, buildOverlays(recordingTakeStruct.getOverlayTrack()));

        if (recordingTakeStruct.getSoundTrack() != null)
            takeArpg.add(RecorderSetting.RECORDER_FILE_KEY_SOUNDS, buildSounds(recordingTakeStruct.getSoundTrack()));

        return takeArpg;
    }

    private ArpgArrayStruct buildChannels(int channelMask) {

        ArpgArrayStruct channelsArpg = new ArpgArrayStruct();

        for (RecorderChannel channel : RecorderChannel.VALUES)
            if (channel.isIn(channelMask))
                channelsArpg.add(ArpgUtility.toEnumName(channel));

        return channelsArpg;
    }

    private ArpgObjectStruct buildBody(RecordingBodyTrackStruct recordingBodyTrackStruct) {

        ArpgObjectStruct bodyArpg = new ArpgObjectStruct();

        bodyArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_TEMPLATE, recordingBodyTrackStruct.getTemplateName());
        bodyArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_GENDER, recordingBodyTrackStruct.getGenderName());
        bodyArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_NAME, recordingBodyTrackStruct.getDisplayName());

        ArpgArrayStruct clipsArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingBodyTrackStruct.getClipNames().size(); i++)
            clipsArpg.add(recordingBodyTrackStruct.getClipNames().get(i));

        bodyArpg.add(RecorderSetting.RECORDER_FILE_KEY_CLIPS, clipsArpg);

        ArpgArrayStruct looksArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingBodyTrackStruct.getLooks().size(); i++) {

            ArpgObjectStruct lookArpg = new ArpgObjectStruct();

            lookArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_TIME, recordingBodyTrackStruct.getLookTimes().getFloat(i));
            lookArpg.add(RecorderSetting.RECORDER_FILE_KEY_LOOK, recordingBodyTrackStruct.getLooks().get(i));
            looksArpg.add(lookArpg);
        }

        bodyArpg.add(RecorderSetting.RECORDER_FILE_KEY_LOOKS, looksArpg);
        bodyArpg.add(RecorderSetting.RECORDER_FILE_KEY_SAMPLES, packBody(recordingBodyTrackStruct));
        bodyArpg.add(RecorderSetting.RECORDER_FILE_KEY_CURVES, buildCurves(recordingBodyTrackStruct));

        return bodyArpg;
    }

    private ArpgObjectStruct buildProjectile(RecordingProjectileTrackStruct recordingProjectileTrackStruct) {

        ArpgObjectStruct projectileArpg = new ArpgObjectStruct();

        projectileArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_ITEM, recordingProjectileTrackStruct.getItemName());
        projectileArpg.add(RecorderSetting.RECORDER_FILE_KEY_SAMPLES, packProjectile(recordingProjectileTrackStruct));
        projectileArpg.add(RecorderSetting.RECORDER_FILE_KEY_CURVES, buildCurves(recordingProjectileTrackStruct));

        return projectileArpg;
    }

    private ArpgObjectStruct buildVehicle(RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        ArpgObjectStruct vehicleArpg = new ArpgObjectStruct();

        vehicleArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_VEHICLE, recordingVehicleTrackStruct.getVehicleName());
        vehicleArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_MASTS, recordingVehicleTrackStruct.getMastCount());
        vehicleArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_SAILS, recordingVehicleTrackStruct.getSailCount());
        vehicleArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_DOORS, recordingVehicleTrackStruct.getDoorCount());
        vehicleArpg.add(RecorderSetting.RECORDER_FILE_KEY_SAMPLES, packVehicle(recordingVehicleTrackStruct));
        vehicleArpg.add(RecorderSetting.RECORDER_FILE_KEY_DRIVE, packVehicleDrive(recordingVehicleTrackStruct));
        vehicleArpg.add(RecorderSetting.RECORDER_FILE_KEY_CURVES, buildCurves(recordingVehicleTrackStruct));

        return vehicleArpg;
    }

    private ArpgObjectStruct buildClock(RecordingClockTrackStruct recordingClockTrackStruct) {

        ArpgObjectStruct clockArpg = new ArpgObjectStruct();

        clockArpg.add(RecorderSetting.RECORDER_FILE_KEY_SAMPLES, packClockSamples(recordingClockTrackStruct));
        clockArpg.add(RecorderSetting.RECORDER_FILE_KEY_JUMPS, packClockJumps(recordingClockTrackStruct));
        clockArpg.add(RecorderSetting.RECORDER_FILE_KEY_CURVES, buildCurves(recordingClockTrackStruct));

        return clockArpg;
    }

    private ArpgArrayStruct buildCurves(RecordingCurveTrackStruct recordingCurveTrackStruct) {

        ArpgArrayStruct curvesArpg = new ArpgArrayStruct();

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            RecordingCurveStruct recordingCurveStruct = recordingCurveTrackStruct.getCurve(slot);

            if (recordingCurveStruct == null || recordingCurveStruct.isEmpty())
                continue;

            ArpgObjectStruct curveArpg = new ArpgObjectStruct();

            curveArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_PROPERTY,
                    ArpgUtility.toEnumName(recordingCurveStruct.getProperty()));
            curveArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_PART, recordingCurveStruct.getPart());
            curveArpg.add(RecorderSetting.RECORDER_FILE_KEY_KEYS, packCurve(recordingCurveStruct));
            curvesArpg.add(curveArpg);
        }

        return curvesArpg;
    }

    private ArpgElementStruct buildOverlays(RecordingOverlayTrackStruct recordingOverlayTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingOverlayTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ArpgArrayStruct overlaysArpg = new ArpgArrayStruct();

        for (RecorderOverlay overlay : RecorderOverlay.VALUES) {

            RecordingOverlayStreamStruct recordingOverlayStreamStruct = recordingOverlayTrackStruct.getStream(overlay);

            if (recordingOverlayStreamStruct.isEmpty())
                continue;

            ArpgObjectStruct overlayArpg = new ArpgObjectStruct();

            overlayArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_OVERLAY, ArpgUtility.toEnumName(overlay));
            overlayArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_FRAMES, packOverlayFrames(recordingOverlayStreamStruct));
            overlayArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_DATA,
                    RecordingArpgUtility.toText(packOverlayData(recordingOverlayStreamStruct)));
            overlaysArpg.add(overlayArpg);
        }

        recordingPackCacheStruct.keep(
                recordingOverlayTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION, overlaysArpg);

        return overlaysArpg;
    }

    private ArpgObjectStruct buildSounds(RecordingSoundTrackStruct recordingSoundTrackStruct) {

        ArpgArrayStruct namesArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingSoundTrackStruct.getSoundNames().size(); i++)
            namesArpg.add(recordingSoundTrackStruct.getSoundNames().get(i));

        ArpgObjectStruct soundsArpg = new ArpgObjectStruct();

        soundsArpg.add(RecorderSetting.RECORDER_FILE_KEY_NAMES, namesArpg);
        soundsArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_EVENTS, packSounds(recordingSoundTrackStruct));

        return soundsArpg;
    }

    private ArpgArrayStruct buildClips(RecordingInstance recordingInstance) {

        ArpgArrayStruct clipsArpg = new ArpgArrayStruct();

        for (int i = 0; i < recordingInstance.getClips().size(); i++) {

            RecordingClipInstance recordingClipInstance = recordingInstance.getClips().get(i);
            ArpgObjectStruct clipArpg = new ArpgObjectStruct();

            addSource(clipArpg, recordingClipInstance, recordingInstance);
            clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_LANE, recordingClipInstance.getLane());
            clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_START, recordingClipInstance.getStart());
            clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_IN, recordingClipInstance.getStoredInPoint());
            clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_OUT, recordingClipInstance.getStoredOutPoint());
            clipArpg.add(
                    RecorderSetting.RECORDER_FILE_KEY_CHANNELS,
                    buildChannels(recordingClipInstance.getStoredChannelMask()));
            clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_MUTED, recordingClipInstance.isMuted());
            clipArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_TIME_RAMP, recordingClipInstance.getTimeRampSeconds());

            if (recordingClipInstance.hasFilter())
                clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_FILTER, recordingClipInstance.getFilterName());

            addTransitions(clipArpg, recordingClipInstance);
            clipsArpg.add(clipArpg);
        }

        return clipsArpg;
    }

    private void addSource(
            ArpgObjectStruct clipArpg,
            RecordingClipInstance recordingClipInstance,
            RecordingInstance recordingInstance) {

        clipArpg.addProperty(
                RecorderSetting.RECORDER_FILE_KEY_SOURCE,
                ArpgUtility.toEnumName(recordingClipInstance.getSourceKind()));

        switch (recordingClipInstance.getSourceKind()) {
            case TAKE ->
                    clipArpg.addProperty(
                            RecorderSetting.RECORDER_FILE_KEY_TAKE,
                            recordingInstance.getTakes().indexOf(recordingClipInstance.getTake()));
            case RECORDING ->
                    clipArpg.addProperty(
                            RecorderSetting.RECORDER_FILE_KEY_RECORDING, recordingClipInstance.getSourceName());
            case SONG ->
                    clipArpg.addProperty(RecorderSetting.RECORDER_FILE_KEY_SONG, recordingClipInstance.getSourceName());
            case NOTES ->
                    clipArpg.add(
                            RecorderSetting.RECORDER_FILE_KEY_NOTES,
                            SongArpgUtility.writeClip(recordingClipInstance.getSongClip()));
        }
    }

    private void addTransitions(ArpgObjectStruct clipArpg, RecordingClipInstance recordingClipInstance) {
        for (int i = 0; i < RecorderClipEdge.VALUES.length; i++) {

            RecorderClipEdge edge = RecorderClipEdge.VALUES[i];

            if (!recordingClipInstance.hasTransition(edge))
                continue;

            ArpgObjectStruct transitionArpg = new ArpgObjectStruct();

            transitionArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_NAME, recordingClipInstance.getTransitionName(edge));
            transitionArpg.addProperty(
                    RecorderSetting.RECORDER_FILE_KEY_SECONDS, recordingClipInstance.getTransitionSeconds(edge));
            clipArpg.add(RecorderSetting.RECORDER_FILE_TRANSITION_PREFIX + edge.getKey(), transitionArpg);
        }
    }

    // Pack \\

    private ArpgElementStruct packCamera(RecordingCameraTrackStruct recordingCameraTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingCameraTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingCameraTrackStruct.size(), RecorderSetting.RECORDER_CAMERA_SAMPLE_BYTES);

        writePlaces(block, recordingCameraTrackStruct);
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getDirectionsX());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getDirectionsY());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getDirectionsZ());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getShakeYaws());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getShakePitches());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getShakeRolls());
        RecordingArpgUtility.writeFloats(block, recordingCameraTrackStruct.getFovs());

        return keep(recordingCameraTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packCurve(RecordingCurveStruct recordingCurveStruct) {

        ArpgElementStruct packed =
                recordingPackCacheStruct.find(recordingCurveStruct, recordingCurveStruct.getRevision());

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingCurveStruct.size(), RecorderSetting.RECORDER_CURVE_KEY_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingCurveStruct.getTimes());
        RecordingArpgUtility.writeDoubles(block, recordingCurveStruct.getValues());
        RecordingArpgUtility.writeInts(block, recordingCurveStruct.getModes());
        RecordingArpgUtility.writeFloats(block, recordingCurveStruct.getInTimes());
        RecordingArpgUtility.writeDoubles(block, recordingCurveStruct.getInValues());
        RecordingArpgUtility.writeFloats(block, recordingCurveStruct.getOutTimes());
        RecordingArpgUtility.writeDoubles(block, recordingCurveStruct.getOutValues());

        return keep(recordingCurveStruct, recordingCurveStruct.getRevision(), block);
    }

    private ArpgElementStruct packBody(RecordingBodyTrackStruct recordingBodyTrackStruct) {

        ArpgElementStruct packed =
                recordingPackCacheStruct.find(recordingBodyTrackStruct, recordingBodyTrackStruct.getRevision());

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingBodyTrackStruct.size(), RecorderSetting.RECORDER_BODY_SAMPLE_BYTES);

        writePlaces(block, recordingBodyTrackStruct);
        RecordingArpgUtility.writeInts(block, recordingBodyTrackStruct.getStates());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getHorizontalSpeeds());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getVerticalSpeeds());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getBodyYaws());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getBodyYawRates());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getLookPitches());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getLookYaws());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getGroundOffsets());
        RecordingArpgUtility.writeInts(block, recordingBodyTrackStruct.getActions());
        RecordingArpgUtility.writeInts(block, recordingBodyTrackStruct.getClips());
        RecordingArpgUtility.writeFloats(block, recordingBodyTrackStruct.getPhases());
        RecordingArpgUtility.writeInts(block, recordingBodyTrackStruct.getSequences());

        return keep(recordingBodyTrackStruct, recordingBodyTrackStruct.getRevision(), block);
    }

    private ArpgElementStruct packProjectile(RecordingProjectileTrackStruct recordingProjectileTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingProjectileTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingProjectileTrackStruct.size(), RecorderSetting.RECORDER_PROJECTILE_SAMPLE_BYTES);

        writePlaces(block, recordingProjectileTrackStruct);
        RecordingArpgUtility.writeFloats(block, recordingProjectileTrackStruct.getOrientationsW());
        RecordingArpgUtility.writeFloats(block, recordingProjectileTrackStruct.getOrientationsX());
        RecordingArpgUtility.writeFloats(block, recordingProjectileTrackStruct.getOrientationsY());
        RecordingArpgUtility.writeFloats(block, recordingProjectileTrackStruct.getOrientationsZ());

        return keep(recordingProjectileTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packVehicle(RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingVehicleTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingVehicleTrackStruct.size(),
                resolveVehicleSampleBytes(
                        recordingVehicleTrackStruct.getMastCount(), recordingVehicleTrackStruct.getSailCount(),
                        recordingVehicleTrackStruct.getDoorCount()));

        writePlaces(block, recordingVehicleTrackStruct);
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getOrientationsW());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getOrientationsX());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getOrientationsY());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getOrientationsZ());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getRudderAngles());
        RecordingArpgUtility.writeInts(block, recordingVehicleTrackStruct.getAnchored());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getBraceAngles());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getSailHoists());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getDoorOpenings());

        return keep(recordingVehicleTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packVehicleDrive(RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingVehicleTrackStruct.getThrottles(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingVehicleTrackStruct.size(), RecorderSetting.RECORDER_VEHICLE_DRIVE_SAMPLE_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getThrottles());
        RecordingArpgUtility.writeFloats(block, recordingVehicleTrackStruct.getInflations());

        return keep(recordingVehicleTrackStruct.getThrottles(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packWeather(RecordingWeatherTrackStruct recordingWeatherTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingWeatherTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingWeatherTrackStruct.size(), RecorderSetting.RECORDER_WEATHER_SAMPLE_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingWeatherTrackStruct.getTimes());
        RecordingArpgUtility.writeDoubles(block, recordingWeatherTrackStruct.getDays());
        RecordingArpgUtility.writeDoubles(block, recordingWeatherTrackStruct.getFlowsX());
        RecordingArpgUtility.writeDoubles(block, recordingWeatherTrackStruct.getFlowsZ());
        RecordingArpgUtility.writeFloats(block, recordingWeatherTrackStruct.getGustTimes());

        return keep(recordingWeatherTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packClockSamples(RecordingClockTrackStruct recordingClockTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingClockTrackStruct.getTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingClockTrackStruct.size(), RecorderSetting.RECORDER_CLOCK_SAMPLE_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingClockTrackStruct.getTimes());
        RecordingArpgUtility.writeLongs(block, recordingClockTrackStruct.getElapsedMillis());

        return keep(recordingClockTrackStruct.getTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct packClockJumps(RecordingClockTrackStruct recordingClockTrackStruct) {

        ArpgElementStruct packed = recordingPackCacheStruct.find(
                recordingClockTrackStruct.getJumpTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION);

        if (packed != null)
            return packed;

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingClockTrackStruct.getJumpTimes().size(), RecorderSetting.RECORDER_CLOCK_SAMPLE_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingClockTrackStruct.getJumpTimes());
        RecordingArpgUtility.writeLongs(block, recordingClockTrackStruct.getJumpMillis());

        return keep(recordingClockTrackStruct.getJumpTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION, block);
    }

    private ArpgElementStruct keep(Object source, int revision, ByteBuffer block) {

        ArpgElementStruct packed = new ArpgValueStruct(RecordingArpgUtility.toText(block));

        recordingPackCacheStruct.keep(source, revision, packed);

        return packed;
    }

    private String packSounds(RecordingSoundTrackStruct recordingSoundTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingSoundTrackStruct.size(), RecorderSetting.RECORDER_SOUND_EVENT_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getTimes());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getDurations());
        RecordingArpgUtility.writeInts(block, recordingSoundTrackStruct.getNameIndices());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getVolumes());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getPitches());
        RecordingArpgUtility.writeInts(block, recordingSoundTrackStruct.getSpatials());
        RecordingArpgUtility.writeLongs(block, recordingSoundTrackStruct.getChunkCoordinates());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getPositionsX());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getPositionsY());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getPositionsZ());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getHeardGains());
        RecordingArpgUtility.writeFloats(block, recordingSoundTrackStruct.getHeardPans());

        return RecordingArpgUtility.toText(block);
    }

    private String packOverlayFrames(RecordingOverlayStreamStruct recordingOverlayStreamStruct) {

        ByteBuffer block = RecordingArpgUtility.allocateBlock(
                recordingOverlayStreamStruct.size(), RecorderSetting.RECORDER_OVERLAY_FRAME_BYTES);

        RecordingArpgUtility.writeFloats(block, recordingOverlayStreamStruct.getTimes());
        RecordingArpgUtility.writeInts(block, recordingOverlayStreamStruct.getWidths());
        RecordingArpgUtility.writeInts(block, recordingOverlayStreamStruct.getHeights());
        RecordingArpgUtility.writeInts(block, recordingOverlayStreamStruct.getKeyframes());

        for (int i = 0; i < recordingOverlayStreamStruct.size(); i++)
            block.putInt(recordingOverlayStreamStruct.getFrame(i).length);

        return RecordingArpgUtility.toText(block);
    }

    private byte[] packOverlayData(RecordingOverlayStreamStruct recordingOverlayStreamStruct) {

        byte[] data = new byte[Math.toIntExact(recordingOverlayStreamStruct.getByteCount())];
        int offset = 0;

        for (int i = 0; i < recordingOverlayStreamStruct.size(); i++) {

            byte[] frame = recordingOverlayStreamStruct.getFrame(i);

            System.arraycopy(frame, 0, data, offset, frame.length);
            offset += frame.length;
        }

        return data;
    }

    private void writePlaces(ByteBuffer block, RecordingTrackStruct recordingTrackStruct) {

        RecordingArpgUtility.writeFloats(block, recordingTrackStruct.getTimes());
        RecordingArpgUtility.writeLongs(block, recordingTrackStruct.getChunkCoordinates());
        RecordingArpgUtility.writeFloats(block, recordingTrackStruct.getPositionsX());
        RecordingArpgUtility.writeFloats(block, recordingTrackStruct.getPositionsY());
        RecordingArpgUtility.writeFloats(block, recordingTrackStruct.getPositionsZ());
    }

    private int resolveVehicleSampleBytes(int mastCount, int sailCount, int doorCount) {
        return RecorderSetting.RECORDER_VEHICLE_SAMPLE_BYTES
                + (mastCount + sailCount + doorCount) * RecorderSetting.RECORDER_VEHICLE_PART_BYTES;
    }

    // Read \\

    RecordingInstance read(File file, String recordingName) {

        ArpgObjectStruct recordingArpg = ArpgUtility.tryLoadObject(file);

        if (recordingArpg == null)
            return null;

        return parse(recordingArpg, recordingName, file.getAbsolutePath());
    }

    RecordingInstance parse(ArpgObjectStruct recordingArpg, String recordingName, String origin) {
        try {
            return parseRecording(recordingArpg, recordingName);
        } catch (InternalException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_UNREADABLE + origin, e);
            return null;
        }
    }

    private RecordingInstance parseRecording(ArpgObjectStruct recordingArpg, String recordingName) {

        if (ArpgUtility.getInt(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_VERSION, EngineSetting.INDEX_NOT_FOUND)
                != RecorderSetting.RECORDER_FILE_VERSION
                || !ArpgUtility.hasString(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_WORLD)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_TEMPOS)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_LANES)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_STATES)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_ACTIONS)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_KEY_MODES)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_TAKES)
                || !ArpgUtility.hasArray(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_CLIPS))
            return rejectFile(recordingName);

        int beatsPerBar = ArpgUtility.validateInt(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_BEATS_PER_BAR);
        int beatUnit = ArpgUtility.validateInt(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_BEAT_UNIT);
        int keyRoot = ArpgUtility.validateInt(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_KEY_ROOT);
        String owner = RecorderSetting.RECORDER_FILE_OWNER_PREFIX + recordingName;

        SongArpgUtility.validateMeter(beatsPerBar, beatUnit, owner);
        SongArpgUtility.validateKeyRoot(keyRoot, owner);

        RecordingInstance recordingInstance = create(RecordingInstance.class);

        recordingInstance.constructor(
                recordingName, recordingArpg.get(RecorderSetting.RECORDER_FILE_KEY_WORLD).getAsString(),
                SongArpgUtility.readTempo(recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_TEMPOS), owner),
                beatsPerBar, beatUnit, keyRoot,
                ArpgUtility.toEnum(
                        ArpgUtility.validateString(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_KEY_SCALE),
                        NoteScale.class),
                parseExport(recordingArpg));
        parseLanes(recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_LANES), recordingInstance, owner);

        IntArrayList states = resolveEnumOrdinals(
                recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_STATES), EntityState.class);
        IntArrayList actions = resolveEnumOrdinals(
                recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_ACTIONS), EntityAction.class);

        this.keyModes = resolveEnumOrdinals(
                recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_KEY_MODES), CurveKeyMode.class);
        this.seeding = isIdentity(states, EntityState.VALUES.length)
                && isIdentity(actions, EntityAction.VALUES.length)
                && isIdentity(keyModes, CurveKeyMode.VALUES.length);

        boolean parsed = parseTakes(
                recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_TAKES), recordingInstance, states, actions)
                && parseClips(recordingArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_CLIPS), recordingInstance,
                        owner);

        return parsed ? recordingInstance : rejectFile(recordingName);
    }

    private void parseLanes(ArpgArrayStruct lanesArpg, RecordingInstance recordingInstance, String owner) {

        if (lanesArpg.size() > recordingInstance.getLaneCount())
            throwException(
                    owner + " has " + lanesArpg.size() + " lanes, more than " + recordingInstance.getLaneCount() + ".");

        for (int i = 0; i < lanesArpg.size(); i++)
            recordingInstance.getLane(i).readFrom(SongArpgUtility.readLane(lanesArpg.get(i).getAsObject(),
                    owner + RecorderSetting.RECORDER_FILE_LANE_OWNER + i));
    }

    private RecordingInstance rejectFile(String recordingName) {

        errorLog(RecorderSetting.RECORDER_MESSAGE_MALFORMED + recordingName);

        return null;
    }

    private <E extends Enum<E>> IntArrayList resolveEnumOrdinals(ArpgArrayStruct namesArpg, Class<E> enumClass) {

        IntArrayList ordinals = new IntArrayList(namesArpg.size());

        for (int i = 0; i < namesArpg.size(); i++)
            ordinals.add(ArpgUtility.toEnum(namesArpg.get(i).getAsString(), enumClass).ordinal());

        return ordinals;
    }

    private boolean isIdentity(IntArrayList ordinals, int count) {

        if (ordinals.size() != count)
            return false;

        for (int i = 0; i < count; i++)
            if (ordinals.getInt(i) != i)
                return false;

        return true;
    }

    private RecordingExportStruct parseExport(ArpgObjectStruct recordingArpg) {

        RecordingExportStruct recordingExportStruct = new RecordingExportStruct();

        if (!ArpgUtility.hasObject(recordingArpg, RecorderSetting.RECORDER_FILE_KEY_EXPORT))
            return recordingExportStruct;

        ArpgObjectStruct exportArpg = recordingArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_EXPORT);

        recordingExportStruct.setSize(
                ArpgUtility.getInt(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_WIDTH, recordingExportStruct.getWidth()),
                ArpgUtility.getInt(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_HEIGHT, recordingExportStruct.getHeight()));
        recordingExportStruct.setFrameRate(
                ArpgUtility.getInt(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_FRAME_RATE,
                        recordingExportStruct.getFrameRate()));
        recordingExportStruct.setFormat(
                ArpgUtility.getEnum(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_FORMAT, VideoFormat.class,
                        recordingExportStruct.getFormat()));
        recordingExportStruct.setMotionBlurSamples(
                ArpgUtility.getInt(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_MOTION_BLUR,
                        recordingExportStruct.getMotionBlurSamples()));
        recordingExportStruct.setSupersampled(
                ArpgUtility.getBoolean(exportArpg, RecorderSetting.RECORDER_FILE_KEY_SUPERSAMPLE, false));
        recordingExportStruct.setRangeStart(
                ArpgUtility.getFloat(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_RANGE_START,
                        RecorderSetting.RECORDER_TIME_UNSET));
        recordingExportStruct.setRangeEnd(
                ArpgUtility.getFloat(
                        exportArpg, RecorderSetting.RECORDER_FILE_KEY_RANGE_END, RecorderSetting.RECORDER_TIME_UNSET));

        return recordingExportStruct;
    }

    private boolean parseTakes(
            ArpgArrayStruct takesArpg,
            RecordingInstance recordingInstance,
            IntArrayList states,
            IntArrayList actions) {

        for (int i = 0; i < takesArpg.size(); i++) {

            ArpgObjectStruct takeArpg = takesArpg.get(i).getAsObject();

            if (!ArpgUtility.hasString(takeArpg, RecorderSetting.RECORDER_FILE_KEY_NAME)
                    || !ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_CHANNELS)
                    || !ArpgUtility.hasNumber(takeArpg, RecorderSetting.RECORDER_FILE_KEY_DURATION))
                return false;

            RecordingTakeStruct recordingTakeStruct = new RecordingTakeStruct(
                    takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_NAME).getAsString(),
                    parseChannels(takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_CHANNELS)));

            recordingTakeStruct.setDuration(takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_DURATION).getAsFloat());

            if (!parseTracks(takeArpg, recordingTakeStruct, states, actions))
                return false;

            recordingInstance.addTake(recordingTakeStruct);
        }

        return true;
    }

    private boolean parseClips(ArpgArrayStruct clipsArpg, RecordingInstance recordingInstance, String owner) {

        for (int i = 0; i < clipsArpg.size(); i++) {

            ArpgObjectStruct clipArpg = clipsArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(clipArpg, RecorderSetting.RECORDER_FILE_KEY_START)
                    || !ArpgUtility.hasNumber(clipArpg, RecorderSetting.RECORDER_FILE_KEY_IN)
                    || !ArpgUtility.hasNumber(clipArpg, RecorderSetting.RECORDER_FILE_KEY_OUT)
                    || !ArpgUtility.hasArray(clipArpg, RecorderSetting.RECORDER_FILE_KEY_CHANNELS))
                return false;

            RecordingClipInstance recordingClipInstance = parseSource(
                    clipArpg, recordingInstance,
                    clipArpg.get(RecorderSetting.RECORDER_FILE_KEY_IN).getAsFloat(),
                    clipArpg.get(RecorderSetting.RECORDER_FILE_KEY_OUT).getAsFloat(),
                    Math.clamp(
                            ArpgUtility.getInt(clipArpg, RecorderSetting.RECORDER_FILE_KEY_LANE, 0), 0,
                            MusicSetting.SONG_LANE_COUNT - 1),
                    clipArpg.get(RecorderSetting.RECORDER_FILE_KEY_START).getAsFloat(),
                    parseChannels(clipArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_CHANNELS)),
                    owner + RecorderSetting.RECORDER_FILE_CLIP_OWNER + i);

            if (recordingClipInstance == null)
                return false;

            recordingClipInstance.setMuted(
                    ArpgUtility.getBoolean(clipArpg, RecorderSetting.RECORDER_FILE_KEY_MUTED, false));
            recordingClipInstance.setTimeRampSeconds(
                    ArpgUtility.getFloat(clipArpg, RecorderSetting.RECORDER_FILE_KEY_TIME_RAMP, 0f));
            recordingClipInstance.setFilterName(
                    ArpgUtility.getString(clipArpg, RecorderSetting.RECORDER_FILE_KEY_FILTER, null));
            parseTransitions(clipArpg, recordingClipInstance);
            recordingInstance.addClip(recordingClipInstance);
        }

        return true;
    }

    private RecordingClipInstance parseSource(
            ArpgObjectStruct clipArpg,
            RecordingInstance recordingInstance,
            float inPoint,
            float outPoint,
            int lane,
            float start,
            int channelMask,
            String owner) {

        RecordingSourceKind kind = ArpgUtility.toEnum(
                ArpgUtility.validateString(clipArpg, RecorderSetting.RECORDER_FILE_KEY_SOURCE),
                RecordingSourceKind.class);

        return switch (kind) {
            case TAKE -> {
                int takeIndex = ArpgUtility.getInt(
                        clipArpg, RecorderSetting.RECORDER_FILE_KEY_TAKE, EngineSetting.INDEX_NOT_FOUND);

                yield takeIndex >= 0 && takeIndex < recordingInstance.getTakes().size()
                        ? recordingTimelineBranch.createTakeClip(
                                recordingInstance.getTakes().get(takeIndex), inPoint, outPoint, lane, start,
                                channelMask)
                        : null;
            }
            case RECORDING ->
                    ArpgUtility.hasString(clipArpg, RecorderSetting.RECORDER_FILE_KEY_RECORDING)
                            ? recordingTimelineBranch.createRecordingClip(
                                    clipArpg.get(RecorderSetting.RECORDER_FILE_KEY_RECORDING).getAsString(), inPoint,
                                    outPoint, lane, start, channelMask)
                            : null;
            case SONG ->
                    ArpgUtility.hasString(clipArpg, RecorderSetting.RECORDER_FILE_KEY_SONG)
                            ? recordingTimelineBranch.createSongClip(
                                    clipArpg.get(RecorderSetting.RECORDER_FILE_KEY_SONG).getAsString(), inPoint,
                                    outPoint, lane, start)
                            : null;
            case NOTES ->
                    ArpgUtility.hasObject(clipArpg, RecorderSetting.RECORDER_FILE_KEY_NOTES)
                            ? recordingTimelineBranch.createNotesClip(
                                    SongArpgUtility.readClip(
                                            clipArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_NOTES), 1, owner),
                                    inPoint, outPoint, lane, start)
                            : null;
        };
    }

    private void parseTransitions(ArpgObjectStruct clipArpg, RecordingClipInstance recordingClipInstance) {
        for (int i = 0; i < RecorderClipEdge.VALUES.length; i++) {

            RecorderClipEdge edge = RecorderClipEdge.VALUES[i];
            String key = RecorderSetting.RECORDER_FILE_TRANSITION_PREFIX + edge.getKey();

            if (!ArpgUtility.hasObject(clipArpg, key))
                continue;

            ArpgObjectStruct transitionArpg = clipArpg.getAsObject(key);

            if (ArpgUtility.hasString(transitionArpg, RecorderSetting.RECORDER_FILE_KEY_NAME))
                recordingClipInstance.setTransition(
                        edge, transitionArpg.get(RecorderSetting.RECORDER_FILE_KEY_NAME).getAsString(),
                        Math.clamp(
                                ArpgUtility.getFloat(
                                        transitionArpg, RecorderSetting.RECORDER_FILE_KEY_SECONDS,
                                        TransitionSetting.TRANSITION_DEFAULT_SECONDS),
                                TransitionSetting.TRANSITION_MIN_SECONDS, TransitionSetting.TRANSITION_MAX_SECONDS));
        }
    }

    private int parseChannels(ArpgArrayStruct channelsArpg) {

        int channelMask = RecorderSetting.RECORDER_CHANNEL_MASK_NONE;

        for (int i = 0; i < channelsArpg.size(); i++) {

            String channelName = channelsArpg.get(i).getAsString();

            if (channelName.equalsIgnoreCase(RecorderSetting.RECORDER_FILE_CHANNEL_WORLD))
                channelMask |= RecorderChannel.CHARACTERS.getBit() | RecorderChannel.ITEMS.getBit();
            else
                channelMask |= ArpgUtility.toEnum(channelName, RecorderChannel.class).getBit();
        }

        return channelMask;
    }

    private boolean parseTracks(
            ArpgObjectStruct takeArpg,
            RecordingTakeStruct recordingTakeStruct,
            IntArrayList states,
            IntArrayList actions) {

        if (recordingTakeStruct.getCameraTrack() != null
                && (
                        !ArpgUtility.hasString(takeArpg, RecorderSetting.RECORDER_FILE_KEY_CAMERA)
                                || !unpackCamera(
                                        takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_CAMERA).getAsString(),
                                        recordingTakeStruct.getCameraTrack())
                                || !parseCurves(
                                        takeArpg, RecorderSetting.RECORDER_FILE_KEY_CAMERA_CURVES,
                                        recordingTakeStruct.getCameraTrack())))
            return false;

        if (recordingTakeStruct.getCameraTrack() != null)
            remember(
                    recordingTakeStruct.getCameraTrack(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_CAMERA));

        if (ArpgUtility.hasObject(takeArpg, RecorderSetting.RECORDER_FILE_KEY_PLAYER)) {

            RecordingBodyTrackStruct playerRecordingBodyTrackStruct =
                    parseBody(takeArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_PLAYER), states, actions);

            if (playerRecordingBodyTrackStruct == null)
                return false;

            recordingTakeStruct.setPlayerTrack(playerRecordingBodyTrackStruct);
        }

        if (ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_RESIDENTS)
                && !parseResidents(takeArpg, recordingTakeStruct, states, actions))
            return false;

        if (ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_PROJECTILES)
                && !parseProjectiles(takeArpg, recordingTakeStruct))
            return false;

        if (ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_VEHICLES)
                && !parseVehicles(takeArpg, recordingTakeStruct))
            return false;

        if (recordingTakeStruct.getWeatherTrack() != null
                && (
                        !ArpgUtility.hasString(takeArpg, RecorderSetting.RECORDER_FILE_KEY_WEATHER)
                                || !unpackWeather(
                                        takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_WEATHER).getAsString(),
                                        recordingTakeStruct.getWeatherTrack())
                                || !parseCurves(
                                        takeArpg, RecorderSetting.RECORDER_FILE_KEY_WEATHER_CURVES,
                                        recordingTakeStruct.getWeatherTrack())))
            return false;

        if (recordingTakeStruct.getWeatherTrack() != null)
            remember(
                    recordingTakeStruct.getWeatherTrack(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    takeArpg.get(RecorderSetting.RECORDER_FILE_KEY_WEATHER));

        if (recordingTakeStruct.getClockTrack() != null
                && (
                        !ArpgUtility.hasObject(takeArpg, RecorderSetting.RECORDER_FILE_KEY_CLOCK)
                                || !unpackClock(
                                        takeArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_CLOCK),
                                        recordingTakeStruct.getClockTrack())
                                || !parseCurves(
                                        takeArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_CLOCK),
                                        RecorderSetting.RECORDER_FILE_KEY_CURVES, recordingTakeStruct.getClockTrack())))
            return false;

        if (recordingTakeStruct.getClockTrack() != null) {
            remember(
                    recordingTakeStruct.getClockTrack().getTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    takeArpg.getAsObject(
                            RecorderSetting.RECORDER_FILE_KEY_CLOCK).get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES));
            remember(
                    recordingTakeStruct.getClockTrack().getJumpTimes(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    takeArpg.getAsObject(
                            RecorderSetting.RECORDER_FILE_KEY_CLOCK).get(RecorderSetting.RECORDER_FILE_KEY_JUMPS));
        }

        if (recordingTakeStruct.getOverlayTrack() != null
                && ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_INTERFACE)
                && !parseOverlays(
                        takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_INTERFACE),
                        recordingTakeStruct.getOverlayTrack()))
            return false;

        if (recordingTakeStruct.getOverlayTrack() != null
                && ArpgUtility.hasArray(takeArpg, RecorderSetting.RECORDER_FILE_KEY_INTERFACE))
            remember(recordingTakeStruct.getOverlayTrack(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_INTERFACE));

        return recordingTakeStruct.getSoundTrack() == null
                || ArpgUtility.hasObject(takeArpg, RecorderSetting.RECORDER_FILE_KEY_SOUNDS) && parseSounds(
                        takeArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_SOUNDS),
                        recordingTakeStruct.getSoundTrack());
    }

    private boolean parseSounds(ArpgObjectStruct soundsArpg, RecordingSoundTrackStruct recordingSoundTrackStruct) {

        if (!ArpgUtility.hasArray(soundsArpg, RecorderSetting.RECORDER_FILE_KEY_NAMES)
                || !ArpgUtility.hasString(soundsArpg, RecorderSetting.RECORDER_FILE_KEY_EVENTS))
            return false;

        ArpgArrayStruct namesArpg = soundsArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_NAMES);

        for (int i = 0; i < namesArpg.size(); i++)
            recordingSoundTrackStruct.resolveNameIndex(namesArpg.get(i).getAsString());

        return unpackSounds(
                soundsArpg.get(RecorderSetting.RECORDER_FILE_KEY_EVENTS).getAsString(), recordingSoundTrackStruct);
    }

    private boolean parseResidents(
            ArpgObjectStruct takeArpg,
            RecordingTakeStruct recordingTakeStruct,
            IntArrayList states,
            IntArrayList actions) {

        ArpgArrayStruct residentsArpg = takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_RESIDENTS);

        for (int i = 0; i < residentsArpg.size(); i++) {

            RecordingBodyTrackStruct recordingBodyTrackStruct =
                    parseBody(residentsArpg.get(i).getAsObject(), states, actions);

            if (recordingBodyTrackStruct == null)
                return false;

            recordingTakeStruct.getResidentTracks().add(recordingBodyTrackStruct);
        }

        return true;
    }

    private boolean parseProjectiles(ArpgObjectStruct takeArpg, RecordingTakeStruct recordingTakeStruct) {

        ArpgArrayStruct projectilesArpg = takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_PROJECTILES);

        for (int i = 0; i < projectilesArpg.size(); i++) {

            ArpgObjectStruct projectileArpg = projectilesArpg.get(i).getAsObject();

            if (!ArpgUtility.hasString(projectileArpg, RecorderSetting.RECORDER_FILE_KEY_ITEM)
                    || !ArpgUtility.hasString(projectileArpg, RecorderSetting.RECORDER_FILE_KEY_SAMPLES))
                return false;

            RecordingProjectileTrackStruct recordingProjectileTrackStruct = new RecordingProjectileTrackStruct(
                    projectileArpg.get(RecorderSetting.RECORDER_FILE_KEY_ITEM).getAsString());

            if (!unpackProjectile(
                    projectileArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES).getAsString(),
                    recordingProjectileTrackStruct)
                    || !parseCurves(
                            projectileArpg, RecorderSetting.RECORDER_FILE_KEY_CURVES, recordingProjectileTrackStruct))
                return false;

            remember(
                    recordingProjectileTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    projectileArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES));

            recordingTakeStruct.getProjectileTracks().add(recordingProjectileTrackStruct);
        }

        return true;
    }

    private boolean parseVehicles(ArpgObjectStruct takeArpg, RecordingTakeStruct recordingTakeStruct) {

        ArpgArrayStruct vehiclesArpg = takeArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_VEHICLES);

        for (int i = 0; i < vehiclesArpg.size(); i++) {

            ArpgObjectStruct vehicleArpg = vehiclesArpg.get(i).getAsObject();

            if (!ArpgUtility.hasString(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_VEHICLE)
                    || !ArpgUtility.hasNumber(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_MASTS)
                    || !ArpgUtility.hasNumber(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_SAILS)
                    || !ArpgUtility.hasNumber(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_DOORS)
                    || !ArpgUtility.hasString(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_SAMPLES))
                return false;

            RecordingVehicleTrackStruct recordingVehicleTrackStruct = new RecordingVehicleTrackStruct(
                    vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_VEHICLE).getAsString(),
                    vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_MASTS).getAsInt(),
                    vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAILS).getAsInt(),
                    vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_DOORS).getAsInt());

            if (recordingVehicleTrackStruct.getMastCount() < 0 || recordingVehicleTrackStruct.getSailCount() < 0
                    || recordingVehicleTrackStruct.getDoorCount() < 0
                    || !unpackVehicle(
                            vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES).getAsString(),
                            recordingVehicleTrackStruct)
                    || !unpackVehicleDrive(vehicleArpg, recordingVehicleTrackStruct)
                    || !parseCurves(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_CURVES, recordingVehicleTrackStruct))
                return false;

            remember(
                    recordingVehicleTrackStruct, RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                    vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES));

            recordingTakeStruct.getVehicleTracks().add(recordingVehicleTrackStruct);
        }

        return true;
    }

    private boolean parseOverlays(
            ArpgArrayStruct overlaysArpg,
            RecordingOverlayTrackStruct recordingOverlayTrackStruct) {

        for (int i = 0; i < overlaysArpg.size(); i++) {

            ArpgObjectStruct overlayArpg = overlaysArpg.get(i).getAsObject();

            if (!ArpgUtility.hasString(overlayArpg, RecorderSetting.RECORDER_FILE_KEY_OVERLAY)
                    || !ArpgUtility.hasString(overlayArpg, RecorderSetting.RECORDER_FILE_KEY_FRAMES)
                    || !ArpgUtility.hasString(overlayArpg, RecorderSetting.RECORDER_FILE_KEY_DATA))
                return false;

            RecordingOverlayStreamStruct recordingOverlayStreamStruct = recordingOverlayTrackStruct.getStream(
                    ArpgUtility.toEnum(
                            overlayArpg.get(RecorderSetting.RECORDER_FILE_KEY_OVERLAY).getAsString(),
                            RecorderOverlay.class));

            if (!unpackOverlay(
                    overlayArpg.get(RecorderSetting.RECORDER_FILE_KEY_FRAMES).getAsString(),
                    overlayArpg.get(RecorderSetting.RECORDER_FILE_KEY_DATA).getAsString(),
                    recordingOverlayStreamStruct))
                return false;
        }

        return true;
    }

    private RecordingBodyTrackStruct parseBody(ArpgObjectStruct bodyArpg, IntArrayList states, IntArrayList actions) {

        if (!ArpgUtility.hasString(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_TEMPLATE)
                || !ArpgUtility.hasString(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_GENDER)
                || !ArpgUtility.hasString(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_NAME)
                || !ArpgUtility.hasArray(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_CLIPS)
                || !ArpgUtility.hasArray(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_LOOKS)
                || !ArpgUtility.hasString(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_SAMPLES))
            return null;

        RecordingBodyTrackStruct recordingBodyTrackStruct = new RecordingBodyTrackStruct(
                bodyArpg.get(RecorderSetting.RECORDER_FILE_KEY_TEMPLATE).getAsString(),
                bodyArpg.get(RecorderSetting.RECORDER_FILE_KEY_GENDER).getAsString(),
                bodyArpg.get(RecorderSetting.RECORDER_FILE_KEY_NAME).getAsString());

        ArpgArrayStruct clipsArpg = bodyArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_CLIPS);

        for (int i = 0; i < clipsArpg.size(); i++)
            recordingBodyTrackStruct.getClipNames().add(clipsArpg.get(i).getAsString());

        ArpgArrayStruct looksArpg = bodyArpg.getAsArray(RecorderSetting.RECORDER_FILE_KEY_LOOKS);

        for (int i = 0; i < looksArpg.size(); i++) {

            ArpgObjectStruct lookArpg = looksArpg.get(i).getAsObject();

            if (!ArpgUtility.hasNumber(lookArpg, RecorderSetting.RECORDER_FILE_KEY_TIME)
                    || !ArpgUtility.hasObject(lookArpg, RecorderSetting.RECORDER_FILE_KEY_LOOK))
                return null;

            recordingBodyTrackStruct.addLook(
                    lookArpg.get(RecorderSetting.RECORDER_FILE_KEY_TIME).getAsFloat(),
                    lookArpg.getAsObject(RecorderSetting.RECORDER_FILE_KEY_LOOK));
        }

        if (!unpackBody(
                bodyArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES).getAsString(), recordingBodyTrackStruct, states,
                actions)
                || !parseCurves(bodyArpg, RecorderSetting.RECORDER_FILE_KEY_CURVES, recordingBodyTrackStruct))
            return null;

        remember(
                recordingBodyTrackStruct, recordingBodyTrackStruct.getRevision(),
                bodyArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES));

        return recordingBodyTrackStruct;
    }

    private boolean parseCurves(
            ArpgObjectStruct ownerArpg,
            String key,
            RecordingCurveTrackStruct recordingCurveTrackStruct) {

        if (!ArpgUtility.hasArray(ownerArpg, key))
            return true;

        ArpgArrayStruct curvesArpg = ownerArpg.getAsArray(key);

        for (int i = 0; i < curvesArpg.size(); i++) {

            ArpgObjectStruct curveArpg = curvesArpg.get(i).getAsObject();

            if (!ArpgUtility.hasString(curveArpg, RecorderSetting.RECORDER_FILE_KEY_PROPERTY)
                    || !ArpgUtility.hasString(curveArpg, RecorderSetting.RECORDER_FILE_KEY_KEYS))
                return false;

            RecorderCurveProperty property =
                    findCurveProperty(curveArpg.get(RecorderSetting.RECORDER_FILE_KEY_PROPERTY).getAsString());
            int part = ArpgUtility.getInt(
                    curveArpg, RecorderSetting.RECORDER_FILE_KEY_PART, EngineSetting.INDEX_NOT_FOUND);
            int slot =
                    property != null
                            ? recordingCurveTrackStruct.findCurveSlot(property, part)
                            : EngineSetting.INDEX_NOT_FOUND;

            if (slot == EngineSetting.INDEX_NOT_FOUND)
                continue;

            RecordingCurveStruct recordingCurveStruct = new RecordingCurveStruct(property, part);

            if (!unpackCurve(curveArpg.get(RecorderSetting.RECORDER_FILE_KEY_KEYS).getAsString(), recordingCurveStruct))
                return false;

            remember(
                    recordingCurveStruct, recordingCurveStruct.getRevision(),
                    curveArpg.get(RecorderSetting.RECORDER_FILE_KEY_KEYS));

            recordingCurveTrackStruct.setCurve(slot, recordingCurveStruct);
        }

        return true;
    }

    private void remember(Object source, int revision, ArpgElementStruct block) {
        if (seeding)
            recordingPackCacheStruct.remember(source, revision, block);
    }

    private RecorderCurveProperty findCurveProperty(String name) {

        for (RecorderCurveProperty property : RecorderCurveProperty.values())
            if (property.name().equalsIgnoreCase(name))
                return property;

        return null;
    }

    // Unpack \\

    private boolean unpackCamera(String text, RecordingCameraTrackStruct recordingCameraTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_CAMERA_SAMPLE_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        readPlaces(block, count, recordingCameraTrackStruct);
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getDirectionsX());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getDirectionsY());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getDirectionsZ());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getShakeYaws());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getShakePitches());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getShakeRolls());
        RecordingArpgUtility.readFloats(block, count, recordingCameraTrackStruct.getFovs());

        return true;
    }

    private boolean unpackBody(
            String text,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            IntArrayList states,
            IntArrayList actions) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_BODY_SAMPLE_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        readPlaces(block, count, recordingBodyTrackStruct);
        RecordingArpgUtility.readInts(block, count, recordingBodyTrackStruct.getStates());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getHorizontalSpeeds());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getVerticalSpeeds());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getBodyYaws());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getBodyYawRates());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getLookPitches());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getLookYaws());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getGroundOffsets());
        RecordingArpgUtility.readInts(block, count, recordingBodyTrackStruct.getActions());
        RecordingArpgUtility.readInts(block, count, recordingBodyTrackStruct.getClips());
        RecordingArpgUtility.readFloats(block, count, recordingBodyTrackStruct.getPhases());
        RecordingArpgUtility.readInts(block, count, recordingBodyTrackStruct.getSequences());

        return remapOrdinals(recordingBodyTrackStruct.getStates(), states)
                && remapOrdinals(recordingBodyTrackStruct.getActions(), actions)
                && areClipsValid(recordingBodyTrackStruct);
    }

    private boolean remapOrdinals(IntArrayList column, IntArrayList ordinals) {

        for (int i = 0; i < column.size(); i++) {

            int written = column.getInt(i);

            if (written < 0 || written >= ordinals.size())
                return false;

            column.set(i, ordinals.getInt(written));
        }

        return true;
    }

    private boolean areClipsValid(RecordingBodyTrackStruct recordingBodyTrackStruct) {

        IntArrayList clips = recordingBodyTrackStruct.getClips();

        for (int i = 0; i < clips.size(); i++)
            if (clips.getInt(i) < RecorderSetting.RECORDER_NO_CLIP
                    || clips.getInt(i) >= recordingBodyTrackStruct.getClipNames().size())
                return false;

        return true;
    }

    private boolean unpackCurve(String text, RecordingCurveStruct recordingCurveStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_CURVE_KEY_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        RecordingArpgUtility.readFloats(block, count, recordingCurveStruct.getTimes());
        RecordingArpgUtility.readDoubles(block, count, recordingCurveStruct.getValues());
        RecordingArpgUtility.readInts(block, count, recordingCurveStruct.getModes());
        RecordingArpgUtility.readFloats(block, count, recordingCurveStruct.getInTimes());
        RecordingArpgUtility.readDoubles(block, count, recordingCurveStruct.getInValues());
        RecordingArpgUtility.readFloats(block, count, recordingCurveStruct.getOutTimes());
        RecordingArpgUtility.readDoubles(block, count, recordingCurveStruct.getOutValues());

        if (count == 0 || !recordingCurveStruct.isOrdered()
                || !remapOrdinals(recordingCurveStruct.getModes(), keyModes))
            return false;

        recordingCurveStruct.resolveHandles();

        return true;
    }

    private boolean unpackProjectile(String text, RecordingProjectileTrackStruct recordingProjectileTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_PROJECTILE_SAMPLE_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        readPlaces(block, count, recordingProjectileTrackStruct);
        RecordingArpgUtility.readFloats(block, count, recordingProjectileTrackStruct.getOrientationsW());
        RecordingArpgUtility.readFloats(block, count, recordingProjectileTrackStruct.getOrientationsX());
        RecordingArpgUtility.readFloats(block, count, recordingProjectileTrackStruct.getOrientationsY());
        RecordingArpgUtility.readFloats(block, count, recordingProjectileTrackStruct.getOrientationsZ());

        return true;
    }

    private boolean unpackVehicle(String text, RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(
                text,
                resolveVehicleSampleBytes(
                        recordingVehicleTrackStruct.getMastCount(), recordingVehicleTrackStruct.getSailCount(),
                        recordingVehicleTrackStruct.getDoorCount()));

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        readPlaces(block, count, recordingVehicleTrackStruct);
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getOrientationsW());
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getOrientationsX());
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getOrientationsY());
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getOrientationsZ());
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getRudderAngles());
        RecordingArpgUtility.readInts(block, count, recordingVehicleTrackStruct.getAnchored());
        RecordingArpgUtility.readFloats(
                block, count * recordingVehicleTrackStruct.getMastCount(),
                recordingVehicleTrackStruct.getBraceAngles());
        RecordingArpgUtility.readFloats(
                block, count * recordingVehicleTrackStruct.getSailCount(), recordingVehicleTrackStruct.getSailHoists());
        RecordingArpgUtility.readFloats(
                block, count * recordingVehicleTrackStruct.getDoorCount(),
                recordingVehicleTrackStruct.getDoorOpenings());

        return true;
    }

    private boolean unpackVehicleDrive(
            ArpgObjectStruct vehicleArpg,
            RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        if (!ArpgUtility.hasString(vehicleArpg, RecorderSetting.RECORDER_FILE_KEY_DRIVE)) {

            recordingVehicleTrackStruct.getThrottles().size(recordingVehicleTrackStruct.size());
            recordingVehicleTrackStruct.getInflations().size(recordingVehicleTrackStruct.size());
            return true;
        }

        ByteBuffer block = RecordingArpgUtility.fromText(
                vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_DRIVE).getAsString(),
                RecorderSetting.RECORDER_VEHICLE_DRIVE_SAMPLE_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        if (count != recordingVehicleTrackStruct.size())
            return false;

        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getThrottles());
        RecordingArpgUtility.readFloats(block, count, recordingVehicleTrackStruct.getInflations());
        remember(
                recordingVehicleTrackStruct.getThrottles(), RecorderSetting.RECORDER_PACK_RECORDED_REVISION,
                vehicleArpg.get(RecorderSetting.RECORDER_FILE_KEY_DRIVE));

        return true;
    }

    private boolean unpackSounds(String text, RecordingSoundTrackStruct recordingSoundTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_SOUND_EVENT_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getTimes());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getDurations());
        RecordingArpgUtility.readInts(block, count, recordingSoundTrackStruct.getNameIndices());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getVolumes());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getPitches());
        RecordingArpgUtility.readInts(block, count, recordingSoundTrackStruct.getSpatials());
        RecordingArpgUtility.readLongs(block, count, recordingSoundTrackStruct.getChunkCoordinates());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getPositionsX());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getPositionsY());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getPositionsZ());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getHeardGains());
        RecordingArpgUtility.readFloats(block, count, recordingSoundTrackStruct.getHeardPans());
        recordingSoundTrackStruct.resolveLongestDuration();

        for (int i = 0; i < count; i++)
            if (recordingSoundTrackStruct.getNameIndices().getInt(i) < 0
                    || recordingSoundTrackStruct.getNameIndices().getInt(
                            i) >= recordingSoundTrackStruct.getSoundNames().size())
                return false;

        return true;
    }

    private boolean unpackWeather(String text, RecordingWeatherTrackStruct recordingWeatherTrackStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(text, RecorderSetting.RECORDER_WEATHER_SAMPLE_BYTES);

        if (block == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);

        RecordingArpgUtility.readFloats(block, count, recordingWeatherTrackStruct.getTimes());
        RecordingArpgUtility.readDoubles(block, count, recordingWeatherTrackStruct.getDays());
        RecordingArpgUtility.readDoubles(block, count, recordingWeatherTrackStruct.getFlowsX());
        RecordingArpgUtility.readDoubles(block, count, recordingWeatherTrackStruct.getFlowsZ());
        RecordingArpgUtility.readFloats(block, count, recordingWeatherTrackStruct.getGustTimes());

        return true;
    }

    private boolean unpackClock(ArpgObjectStruct clockArpg, RecordingClockTrackStruct recordingClockTrackStruct) {

        if (!ArpgUtility.hasString(clockArpg, RecorderSetting.RECORDER_FILE_KEY_SAMPLES)
                || !ArpgUtility.hasString(clockArpg, RecorderSetting.RECORDER_FILE_KEY_JUMPS))
            return false;

        ByteBuffer samples = RecordingArpgUtility.fromText(
                clockArpg.get(RecorderSetting.RECORDER_FILE_KEY_SAMPLES).getAsString(),
                RecorderSetting.RECORDER_CLOCK_SAMPLE_BYTES);
        ByteBuffer jumps = RecordingArpgUtility.fromText(
                clockArpg.get(RecorderSetting.RECORDER_FILE_KEY_JUMPS).getAsString(),
                RecorderSetting.RECORDER_CLOCK_SAMPLE_BYTES);

        if (samples == null || jumps == null)
            return false;

        int sampleCount = RecordingArpgUtility.readSampleCount(samples);
        int jumpCount = RecordingArpgUtility.readSampleCount(jumps);

        RecordingArpgUtility.readFloats(samples, sampleCount, recordingClockTrackStruct.getTimes());
        RecordingArpgUtility.readLongs(samples, sampleCount, recordingClockTrackStruct.getElapsedMillis());
        RecordingArpgUtility.readFloats(jumps, jumpCount, recordingClockTrackStruct.getJumpTimes());
        RecordingArpgUtility.readLongs(jumps, jumpCount, recordingClockTrackStruct.getJumpMillis());

        return true;
    }

    private boolean unpackOverlay(
            String framesText,
            String dataText,
            RecordingOverlayStreamStruct recordingOverlayStreamStruct) {

        ByteBuffer block = RecordingArpgUtility.fromText(framesText, RecorderSetting.RECORDER_OVERLAY_FRAME_BYTES);
        byte[] data = RecordingArpgUtility.fromText(dataText);

        if (block == null || data == null)
            return false;

        int count = RecordingArpgUtility.readSampleCount(block);
        int timesAt = RecorderSetting.RECORDER_BLOCK_HEADER_BYTES;
        int widthsAt = timesAt + count * Float.BYTES;
        int heightsAt = widthsAt + count * Integer.BYTES;
        int keyframesAt = heightsAt + count * Integer.BYTES;
        int lengthsAt = keyframesAt + count * Integer.BYTES;
        int offset = 0;

        for (int i = 0; i < count; i++) {

            int length = block.getInt(lengthsAt + i * Integer.BYTES);

            if (length < 0 || offset + length > data.length)
                return false;

            byte[] frame = new byte[length];

            System.arraycopy(data, offset, frame, 0, length);
            offset += length;

            recordingOverlayStreamStruct.addFrame(
                    block.getFloat(timesAt + i * Float.BYTES),
                    block.getInt(widthsAt + i * Integer.BYTES),
                    block.getInt(heightsAt + i * Integer.BYTES),
                    block.getInt(keyframesAt + i * Integer.BYTES) != 0,
                    frame);
        }

        return offset == data.length;
    }

    private void readPlaces(ByteBuffer block, int count, RecordingTrackStruct recordingTrackStruct) {

        RecordingArpgUtility.readFloats(block, count, recordingTrackStruct.getTimes());
        RecordingArpgUtility.readLongs(block, count, recordingTrackStruct.getChunkCoordinates());
        RecordingArpgUtility.readFloats(block, count, recordingTrackStruct.getPositionsX());
        RecordingArpgUtility.readFloats(block, count, recordingTrackStruct.getPositionsY());
        RecordingArpgUtility.readFloats(block, count, recordingTrackStruct.getPositionsZ());
    }
}

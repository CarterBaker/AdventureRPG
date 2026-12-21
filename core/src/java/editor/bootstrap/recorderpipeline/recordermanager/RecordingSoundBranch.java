package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingSoundBranch extends BranchPackage {

    /*
     * Reads and edits the sounds of a take as the Keys pane's Sounds layer
     * shows them. A sound is found under a moment of its clip, on the layer's
     * own row among them all or on its own sound's row among its kind; it is
     * retimed within its clip, added from the sound library as the library
     * plays it, given another pitch — a sound that plays through running
     * shorter or longer with it — another length no longer than it can run,
     * or another sound heard as loud as the library would play it, and every
     * one of a sound is removed at once. Every edit changes the take, so every
     * clip of it hears the change. A sound laid on the timeline is a take of
     * that sound alone, the bin keeping one such take for each sound however
     * often it is laid. Nothing here marks the recording changed;
     * RecorderManager does, once, for each edit.
     */

    // Internal
    private SoundManager soundManager;

    // Internal \\

    @Override
    protected void get() {
        this.soundManager = get(SoundManager.class);
    }

    // Sound Takes \\

    int requireSoundTake(RecordingInstance recordingInstance, SoundHandle soundHandle) {

        ObjectArrayList<RecordingTakeStruct> takes = recordingInstance.getTakes();

        for (int i = 0; i < takes.size(); i++)
            if (takes.get(i).isSoundOf(soundHandle.getSoundName()))
                return i;

        return addSoundTake(recordingInstance, soundHandle);
    }

    private int addSoundTake(RecordingInstance recordingInstance, SoundHandle soundHandle) {

        float length = soundHandle.getPlayedLength();
        RecordingTakeStruct soundRecordingTakeStruct = new RecordingTakeStruct(
                resolveSoundTakeName(recordingInstance, soundHandle.getSoundName()), RecorderChannel.SOUND.getBit());

        soundRecordingTakeStruct.getSoundTrack().addEvent(
                0f,
                length,
                soundHandle.getSoundName(),
                SoundSetting.DEFAULT_SOUND_VOLUME,
                SoundSetting.DEFAULT_SOUND_PITCH,
                false,
                0L,
                0f,
                0f,
                0f,
                soundHandle.getVolume(),
                0f);
        soundRecordingTakeStruct.setDuration(length);
        recordingInstance.addTake(soundRecordingTakeStruct);

        return recordingInstance.getTakes().size() - 1;
    }

    private String resolveSoundTakeName(RecordingInstance recordingInstance, String soundName) {

        String baseName = soundName.substring(soundName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);
        String takeName = baseName;
        int number = RecorderSetting.RECORDER_SOUND_TAKE_FIRST_NUMBER;

        while (recordingInstance.hasTakeName(takeName))
            takeName = baseName + RecorderSetting.RECORDER_SOUND_TAKE_NAME_SEPARATOR + number++;

        return takeName;
    }

    String findSoleSound(RecordingTakeStruct recordingTakeStruct) {

        if (recordingTakeStruct.getSoundTrack().size() == 0)
            return null;

        String soundName = recordingTakeStruct.getSoundTrack().getSoundName(0);

        return recordingTakeStruct.isSoundOf(soundName) ? soundName : null;
    }

    // Find \\

    int findSoundAt(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int nameIndex,
            float time,
            float tolerance) {

        float takeTime = recordingClipInstance.toChildTime(time);
        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int i = recordingSoundTrackStruct.findFirstSounding(takeTime - tolerance);
                i < recordingSoundTrackStruct.size()
                        && recordingSoundTrackStruct.getTime(i) <= takeTime + tolerance; i++)
            if ((nameIndex == EngineSetting.INDEX_NOT_FOUND || recordingSoundTrackStruct.getNameIndex(i) == nameIndex)
                    && takeTime <= recordingSoundTrackStruct.getTime(i) + recordingSoundTrackStruct.getDuration(i)
                            + tolerance
                    && isHeardIn(recordingClipInstance, recordingSoundTrackStruct, i))
                found = i;

        return found;
    }

    boolean isHeardIn(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int index) {
        return recordingSoundTrackStruct.getTime(index) < recordingClipInstance.getOutPoint()
                && recordingSoundTrackStruct.getTime(index)
                        + recordingSoundTrackStruct.getDuration(index) > recordingClipInstance.getInPoint();
    }

    int countSounds(RecordingSoundTrackStruct recordingSoundTrackStruct, int nameIndex) {

        int count = 0;

        for (int i = 0; i < recordingSoundTrackStruct.size(); i++)
            if (recordingSoundTrackStruct.getNameIndex(i) == nameIndex)
                count++;

        return count;
    }

    float resolveLanding(RecordingClipInstance recordingClipInstance, float start) {
        return Math.clamp(start, recordingClipInstance.getStart(), recordingClipInstance.getEnd());
    }

    // Add \\

    int addSound(RecordingSoundTrackStruct recordingSoundTrackStruct, SoundHandle soundHandle, float takeTime) {
        return recordingSoundTrackStruct.addEvent(
                takeTime,
                soundHandle.getPlayedLength(),
                soundHandle.getSoundName(),
                SoundSetting.DEFAULT_SOUND_VOLUME,
                SoundSetting.DEFAULT_SOUND_PITCH,
                false,
                0L,
                0f,
                0f,
                0f,
                soundHandle.getVolume(),
                0f);
    }

    // Change \\

    void setPitch(RecordingSoundTrackStruct recordingSoundTrackStruct, int index, float pitch) {

        if (!isLooping(recordingSoundTrackStruct, index))
            recordingSoundTrackStruct.setDuration(
                    index,
                    recordingSoundTrackStruct.getDuration(index) * recordingSoundTrackStruct.getPitch(index) / pitch);

        recordingSoundTrackStruct.setPitch(index, pitch);
    }

    void setLength(RecordingSoundTrackStruct recordingSoundTrackStruct, int index, float length) {
        recordingSoundTrackStruct.setDuration(
                index,
                Math.clamp(
                        length, RecorderSetting.RECORDER_SOUND_MIN_LENGTH_SECONDS,
                        Math.max(
                                RecorderSetting.RECORDER_SOUND_MIN_LENGTH_SECONDS,
                                resolveLongestLength(recordingSoundTrackStruct, index))));
    }

    void replaceSound(RecordingSoundTrackStruct recordingSoundTrackStruct, int index, SoundHandle soundHandle) {

        String previousName = recordingSoundTrackStruct.getSoundName(index);
        float heardGain = soundManager.hasSound(previousName)
                ? recordingSoundTrackStruct.getHeardGain(index)
                        / soundManager.getSoundHandleFromSoundName(previousName).getVolume() * soundHandle.getVolume()
                : recordingSoundTrackStruct.getVolume(index) * soundHandle.getVolume();

        recordingSoundTrackStruct.setSound(index, soundHandle.getSoundName(), heardGain);

        if (!soundHandle.isLoop())
            recordingSoundTrackStruct.setDuration(
                    index, soundHandle.getPlayedLength() / recordingSoundTrackStruct.getPitch(index));
    }

    int removeEvery(RecordingSoundTrackStruct recordingSoundTrackStruct, String soundName) {

        int removed = 0;

        for (int i = recordingSoundTrackStruct.size() - 1; i >= 0; i--) {

            if (!recordingSoundTrackStruct.getSoundName(i).equals(soundName))
                continue;

            recordingSoundTrackStruct.removeEvent(i);
            removed++;
        }

        return removed;
    }

    // Utility \\

    float resolveLongestLength(RecordingSoundTrackStruct recordingSoundTrackStruct, int index) {
        return isLooping(recordingSoundTrackStruct, index)
                || !soundManager.hasSound(recordingSoundTrackStruct.getSoundName(index))
                ? Float.MAX_VALUE
                : soundManager.getSoundHandleFromSoundName(
                        recordingSoundTrackStruct.getSoundName(
                                index)).getPlayedLength() / recordingSoundTrackStruct.getPitch(index);
    }

    boolean isLooping(RecordingSoundTrackStruct recordingSoundTrackStruct, int index) {
        return soundManager.hasSound(recordingSoundTrackStruct.getSoundName(index))
                && soundManager.getSoundHandleFromSoundName(recordingSoundTrackStruct.getSoundName(index)).isLoop();
    }

    float parseAmount(String text, float minimum, float maximum) {
        try {
            float value = Float.parseFloat(text.trim());
            return value >= minimum && value <= maximum ? value : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }
}

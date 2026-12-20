package application.bootstrap.musicpipeline.util;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongCursorStruct;
import application.bootstrap.musicpipeline.song.SongData;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SongFlattenUtility extends EngineUtility {

    /*
     * Lays a song out flat, as a DAW renders nested sequences: every notes and sound clip that plays, the song clips
     * around it opened in place at any depth, each as a cursor holding the window of the played song's ticks it sounds
     * within, the shift from its source's ticks to the played song's, and the transpose and gain every clip and lane
     * around it add up to. A muted clip, a muted lane and an unsoloed lane while another is soloed play nothing, at
     * every depth. A song clip plays its song from its offset for its length, at the played song's tempo. Playback and
     * MIDI export both play exactly this. Cursors are reused from the list given and only made when it holds too few.
     * Never held — all methods static.
     */

    // Flatten \\

    public static int flatten(SongData songData, int lane, ObjectArrayList<SongCursorStruct> cursors) {
        return flattenSong(songData, lane, MusicSetting.SONG_LANE_ALL, 0, 0, Integer.MAX_VALUE, 0, 1f, cursors, 0);
    }

    private static int flattenSong(
            SongData songData,
            int lane,
            int playedLane,
            int base,
            int windowStart,
            int windowEnd,
            int transpose,
            float gain,
            ObjectArrayList<SongCursorStruct> cursors,
            int count) {

        for (int i = 0; i < songData.getClipCount(); i++) {

            SongClipStruct songClipStruct = songData.getClip(i);
            int start = Math.max(windowStart, base + songClipStruct.getStart());
            int end = Math.min(windowEnd, base + songClipStruct.getEnd());

            if (songClipStruct.isMuted() || !songData.isLaneHeard(songClipStruct.getLane()) || start >= end
                    || (lane != MusicSetting.SONG_LANE_ALL && songClipStruct.getLane() != lane))
                continue;

            int clipLane = playedLane != MusicSetting.SONG_LANE_ALL ? playedLane : songClipStruct.getLane();
            int shift = base + songClipStruct.getStart() - songClipStruct.getOffset();
            int clipTranspose = transpose + songClipStruct.getTranspose();
            float clipGain = gain * songClipStruct.getVolume() * songData.getLane(songClipStruct.getLane()).getVolume();

            if (songClipStruct.getKind() == SongClipKind.SONG) {
                count =
                        flattenSong(songClipStruct.getSongHandle().getSongData(), MusicSetting.SONG_LANE_ALL, clipLane,
                        shift,
                        start, end, clipTranspose, clipGain, cursors, count);
                continue;
            }

            if (count == cursors.size())
                cursors.add(new SongCursorStruct());

            cursors.get(count++).begin(songClipStruct, clipLane, shift, start, end, clipTranspose, clipGain);
        }

        return count;
    }
}

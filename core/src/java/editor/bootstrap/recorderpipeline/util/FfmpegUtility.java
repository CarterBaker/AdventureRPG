package editor.bootstrap.recorderpipeline.util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;

public class FfmpegUtility extends EngineUtility {

    /*
     * The editor's one way to ffmpeg, run only on a thread of the thread
     * pipeline. ffmpeg is the one on the PATH, else the portable copy
     * Delivery.bat keeps in the user's local application data; without
     * either nothing runs and the caller tells the owner to run Delivery.bat
     * once. Sound is encoded with the very settings Delivery.bat converts
     * sounds with — Ogg Vorbis at quality 5, 48 kHz, no metadata — so a
     * render is the engine's ordinary sound. Never held — all methods static.
     */

    // Find \\

    public static File findFfmpeg() {

        String path = System.getenv(RecorderSetting.FFMPEG_PATH_VARIABLE);

        if (path != null)
            for (String directory : path.split(File.pathSeparator)) {

                File found = findIn(new File(directory));

                if (found != null)
                    return found;
            }

        String localAppData = System.getenv(RecorderSetting.FFMPEG_LOCAL_APP_DATA_VARIABLE);

        return localAppData != null
                ? findIn(new File(localAppData, RecorderSetting.FFMPEG_PORTABLE_DIRECTORY))
                : null;
    }

    private static File findIn(File directory) {

        for (int i = 0; i < RecorderSetting.FFMPEG_FILE_NAMES.length; i++) {

            File candidate = new File(directory, RecorderSetting.FFMPEG_FILE_NAMES[i]);

            if (candidate.isFile() && candidate.canExecute())
                return candidate;
        }

        return null;
    }

    // Encode \\

    public static void encodeVorbis(File ffmpeg, File pcmFile, int sampleRate, int channels, File target) {

        ProcessBuilder processBuilder = new ProcessBuilder(
                ffmpeg.getAbsolutePath(),
                RecorderSetting.FFMPEG_ARG_NO_STDIN,
                RecorderSetting.FFMPEG_ARG_LOG_LEVEL, RecorderSetting.FFMPEG_LOG_ERRORS,
                RecorderSetting.FFMPEG_ARG_OVERWRITE,
                RecorderSetting.FFMPEG_ARG_FORMAT, RecorderSetting.FFMPEG_FORMAT_PCM,
                RecorderSetting.FFMPEG_ARG_RATE, Integer.toString(sampleRate),
                RecorderSetting.FFMPEG_ARG_CHANNELS, Integer.toString(channels),
                RecorderSetting.FFMPEG_ARG_INPUT, pcmFile.getAbsolutePath(),
                RecorderSetting.FFMPEG_ARG_MAP, RecorderSetting.FFMPEG_MAP_FIRST_AUDIO,
                RecorderSetting.FFMPEG_ARG_MAP_METADATA, RecorderSetting.FFMPEG_MAP_METADATA_NONE,
                RecorderSetting.FFMPEG_ARG_AUDIO_CODEC, RecorderSetting.FFMPEG_CODEC_VORBIS,
                RecorderSetting.FFMPEG_ARG_AUDIO_QUALITY, RecorderSetting.FFMPEG_VORBIS_QUALITY,
                RecorderSetting.FFMPEG_ARG_RATE, Integer.toString(RecorderSetting.FFMPEG_SOUND_RATE),
                target.getAbsolutePath());

        processBuilder.redirectErrorStream(true);

        try {

            Process process = processBuilder.start();
            String output;

            try (InputStream stream = process.getInputStream()) {
                output = new String(stream.readAllBytes()).trim();
            }

            int exit = process.waitFor();

            if (exit != 0)
                throw new InternalException(
                        "ffmpeg failed (" + exit + ") encoding " + target.getName() + ": " + output);
        } catch (IOException e) {
            throw new InternalException("ffmpeg could not be run: " + ffmpeg.getAbsolutePath(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InternalException("ffmpeg was interrupted encoding " + target.getName(), e);
        }
    }
}

package editor.bootstrap.recorderpipeline.util;

import java.util.Locale;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveKind;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveProperty;
import editor.bootstrap.recorderpipeline.recording.RecordingCameraTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingVehicleTrackStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class RecordingCurveUtility extends EngineUtility {

    /*
     * Reads a track's values the way its curves carry them, and plays each
     * value from its curve wherever the track has one, from its samples
     * wherever it does not. Positions are read across chunks from the chunk
     * a track began in, so a curve of one runs on unbroken; the camera's look
     * is a yaw and a pitch, and the turn of items and vehicles a yaw, pitch
     * and roll as Quaternion.setFromEulerAngles() builds them. An angle that
     * turns round is played the short way, whichever way its curve wound.
     * Values are written and read back as the Keys tab shows them, the
     * clock as the day and the time of day it stands on.
     */

    // Angles \\

    public static double toDirectionYaw(float directionX, float directionZ) {
        return Math.toDegrees(Math.atan2(directionX, directionZ));
    }

    public static double toDirectionPitch(float directionX, float directionY, float directionZ) {

        double length = Math.sqrt(directionX * directionX + directionY * directionY + directionZ * directionZ);

        return length > 0.0 ? Math.toDegrees(Math.asin(Math.clamp(directionY / length, -1.0, 1.0))) : 0.0;
    }

    public static Vector3 toDirection(double yaw, double pitch, Vector3 out) {

        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        double flat = Math.cos(pitchRadians);

        return out.set(
                (float) (Math.sin(yawRadians) * flat),
                (float) Math.sin(pitchRadians),
                (float) (Math.cos(yawRadians) * flat));
    }

    public static double toEulerAngle(RecorderCurveProperty property, Quaternion quaternion) {
        return switch (property) {
            case YAW -> quaternion.getYawDegrees();
            case PITCH -> quaternion.getPitchDegrees();
            case ROLL -> quaternion.getRollDegrees();
            default -> throwException("A turn holds no " + property.getLabel() + ".");
        };
    }

    public static double wrapDegrees(double degrees) {
        return degrees - RecorderSetting.RECORDER_FULL_TURN_DEGREES
                * Math.round(degrees / RecorderSetting.RECORDER_FULL_TURN_DEGREES);
    }

    // Values \\

    public static String formatValue(RecorderCurveKind kind, double value, CalendarHandle calendarHandle) {
        return switch (kind) {
            case DISTANCE -> String.format(Locale.ROOT, RecorderSetting.RECORDER_VALUE_FORMAT_DISTANCE, value);
            case ANGLE, DEGREES -> String.format(Locale.ROOT, RecorderSetting.RECORDER_VALUE_FORMAT_DEGREES, value);
            case SCALAR -> String.format(Locale.ROOT, RecorderSetting.RECORDER_VALUE_FORMAT_SCALAR, value);
            case CLOCK -> formatClock(RecorderSetting.RECORDER_VALUE_FORMAT_CLOCK, value, calendarHandle);
        };
    }

    public static String formatInput(RecorderCurveKind kind, double value, CalendarHandle calendarHandle) {
        return kind == RecorderCurveKind.CLOCK
                ? formatClock(RecorderSetting.RECORDER_VALUE_FORMAT_CLOCK_INPUT, value, calendarHandle)
                : formatValue(kind, value, calendarHandle);
    }

    private static String formatClock(String format, double elapsedMillis, CalendarHandle calendarHandle) {

        long millisPerDay = resolveMillisPerDay(calendarHandle);
        int minutesPerDay = resolveMinutesPerDay(calendarHandle);
        long sinceStart = Math.round(elapsedMillis) + resolveStartMillis(calendarHandle, millisPerDay, minutesPerDay);
        int minute = (int) (Math.floorMod(sinceStart, millisPerDay) * minutesPerDay / millisPerDay);

        return String.format(Locale.ROOT, format, Math.floorDiv(sinceStart, millisPerDay),
                minute / calendarHandle.getMinutesPerHour(), minute % calendarHandle.getMinutesPerHour());
    }

    public static double parseValue(
            RecorderCurveKind kind,
            String text,
            double current,
            CalendarHandle calendarHandle) {
        try {
            return kind == RecorderCurveKind.CLOCK
                    ? parseClock(text.trim(), current, calendarHandle)
                    : Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static double parseClock(String text, double current, CalendarHandle calendarHandle) {

        long millisPerDay = resolveMillisPerDay(calendarHandle);
        int minutesPerDay = resolveMinutesPerDay(calendarHandle);
        long startMillis = resolveStartMillis(calendarHandle, millisPerDay, minutesPerDay);
        String[] words = text.split(RecorderSetting.RECORDER_VALUE_WORD_PATTERN);
        boolean timeOnly = words.length == 1 && words[0].contains(RecorderSetting.RECORDER_VALUE_CLOCK_SEPARATOR);

        if (words.length < 1 || words.length > RecorderSetting.RECORDER_VALUE_CLOCK_WORDS || words[0].isEmpty())
            return Double.NaN;

        long day = timeOnly
                ? Math.floorDiv(Math.round(current) + startMillis, millisPerDay)
                : Long.parseLong(words[0]);
        String time =
                timeOnly ? words[0] : words.length == RecorderSetting.RECORDER_VALUE_CLOCK_WORDS ? words[1] : null;
        int minuteOfDay = 0;

        if (time != null) {

            String[] parts = time.split(RecorderSetting.RECORDER_VALUE_CLOCK_SEPARATOR);

            if (parts.length != RecorderSetting.RECORDER_VALUE_CLOCK_PARTS)
                return Double.NaN;

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            if (hour < 0 || hour >= calendarHandle.getHoursPerDay() || minute < 0
                    || minute >= calendarHandle.getMinutesPerHour())
                return Double.NaN;

            minuteOfDay = hour * calendarHandle.getMinutesPerHour() + minute;
        }

        if (day < 0)
            return Double.NaN;

        return day * millisPerDay + Math.ceilDiv(minuteOfDay * millisPerDay, minutesPerDay) - startMillis;
    }

    private static long resolveMillisPerDay(CalendarHandle calendarHandle) {
        return CalendarSetting.MILLIS_PER_REAL_DAY / calendarHandle.getDaysPerDay();
    }

    private static int resolveMinutesPerDay(CalendarHandle calendarHandle) {
        return calendarHandle.getHoursPerDay() * calendarHandle.getMinutesPerHour();
    }

    private static long resolveStartMillis(CalendarHandle calendarHandle, long millisPerDay, int minutesPerDay) {

        long startMinute = calendarHandle.getStartHour() * calendarHandle.getMinutesPerHour()
                + calendarHandle.getStartMinute();

        return Math.ceilDiv(startMinute * millisPerDay, minutesPerDay);
    }

    // Read \\

    public static double readSample(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            int sample,
            WorldHandle worldHandle) {

        RecorderCurveProperty property = recordingCurveTrackStruct.getCurveProperty(slot);

        if (!property.isPosition() || !(recordingCurveTrackStruct instanceof RecordingTrackStruct placed))
            return recordingCurveTrackStruct.readCurveSample(slot, sample);

        if (property == RecorderCurveProperty.POSITION_Y)
            return placed.getPositionY(sample);

        long delta = resolveChunkDelta(worldHandle, placed.getChunkCoordinate(0), placed.getChunkCoordinate(sample));

        return property == RecorderCurveProperty.POSITION_X
                ? placed.getPositionX(sample) + (double) Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE
                : placed.getPositionZ(sample) + (double) Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE;
    }

    private static long resolveChunkDelta(WorldHandle worldHandle, long fromChunk, long toChunk) {
        return worldHandle != null
                ? WorldWrapUtility.unwrapToGridCoordinate(worldHandle, fromChunk, toChunk)
                : Coordinate2Long.subtract(toChunk, fromChunk);
    }

    // Play \\

    private static double resolve(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            float takeTime,
            double recorded) {

        if (!recordingCurveTrackStruct.hasCurve(slot))
            return recorded;

        double value = recordingCurveTrackStruct.getCurve(slot).evaluate(takeTime);

        return recordingCurveTrackStruct.getCurveProperty(slot).getKind().isWrapping() ? wrapDegrees(value) : value;
    }

    public static float resolveFloat(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            RecorderCurveProperty property,
            float takeTime,
            FloatArrayList column,
            int sample,
            float blend) {

        int slot = recordingCurveTrackStruct.findCurveSlot(property);

        if (recordingCurveTrackStruct.hasCurve(slot))
            return (float) resolve(recordingCurveTrackStruct, slot, takeTime, 0.0);

        return property.getKind().isWrapping()
                ? RecordingSampleUtility.blendDegrees(column, sample, blend)
                : RecordingSampleUtility.blend(column, sample, blend);
    }

    public static double resolveDouble(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            RecorderCurveProperty property,
            float takeTime,
            DoubleArrayList column,
            int sample,
            float blend) {

        int slot = recordingCurveTrackStruct.findCurveSlot(property);

        return recordingCurveTrackStruct.hasCurve(slot)
                ? resolve(recordingCurveTrackStruct, slot, takeTime, 0.0)
                : RecordingSampleUtility.blend(column, sample, blend);
    }

    public static float resolvePart(
            RecordingVehicleTrackStruct recordingVehicleTrackStruct,
            RecorderCurveProperty property,
            int part,
            float takeTime,
            FloatArrayList column,
            int partCount,
            int sample,
            float blend) {

        int slot = recordingVehicleTrackStruct.findCurveSlot(property, part);

        return recordingVehicleTrackStruct.hasCurve(slot)
                ? (float) resolve(recordingVehicleTrackStruct, slot, takeTime, 0.0)
                : recordingVehicleTrackStruct.blendPart(column, partCount, part, sample, blend);
    }

    public static void resolvePlace(
            WorldHandle worldHandle,
            RecordingTrackStruct recordingTrackStruct,
            float takeTime,
            int sample,
            float blend,
            WorldPositionStruct outWorldPositionStruct) {

        int slotX = recordingTrackStruct.findCurveSlot(RecorderCurveProperty.POSITION_X);
        int slotY = recordingTrackStruct.findCurveSlot(RecorderCurveProperty.POSITION_Y);
        int slotZ = recordingTrackStruct.findCurveSlot(RecorderCurveProperty.POSITION_Z);

        if (!recordingTrackStruct.hasCurve(slotX) && !recordingTrackStruct.hasCurve(slotY)
                && !recordingTrackStruct.hasCurve(slotZ)) {
            RecordingSampleUtility.resolvePlace(
                    worldHandle, recordingTrackStruct, sample, blend, outWorldPositionStruct);
            return;
        }

        double x = resolve(recordingTrackStruct, slotX, takeTime,
                blendSample(recordingTrackStruct, slotX, sample, blend, worldHandle));
        double y = resolve(recordingTrackStruct, slotY, takeTime,
                blendSample(recordingTrackStruct, slotY, sample, blend, worldHandle));
        double z = resolve(recordingTrackStruct, slotZ, takeTime,
                blendSample(recordingTrackStruct, slotZ, sample, blend, worldHandle));

        outWorldPositionStruct.getPosition().set((float) x, (float) y, (float) z);
        outWorldPositionStruct.setChunkCoordinate(recordingTrackStruct.getChunkCoordinate(0));
        WorldPositionUtility.settleChunk(worldHandle, outWorldPositionStruct);
    }

    private static double blendSample(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            int sample,
            float blend,
            WorldHandle worldHandle) {

        double from = readSample(recordingCurveTrackStruct, slot, sample, worldHandle);

        if (blend <= 0f || sample + 1 >= recordingCurveTrackStruct.size())
            return from;

        return from + (readSample(recordingCurveTrackStruct, slot, sample + 1, worldHandle) - from) * blend;
    }

    public static Quaternion resolveOrientation(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            float takeTime,
            FloatArrayList columnW,
            FloatArrayList columnX,
            FloatArrayList columnY,
            FloatArrayList columnZ,
            int sample,
            float blend,
            Quaternion out) {

        out.set(
                RecordingSampleUtility.blend(columnW, sample, blend),
                RecordingSampleUtility.blend(columnX, sample, blend),
                RecordingSampleUtility.blend(columnY, sample, blend),
                RecordingSampleUtility.blend(columnZ, sample, blend)).normalize();

        int yawSlot = recordingCurveTrackStruct.findCurveSlot(RecorderCurveProperty.YAW);
        int pitchSlot = recordingCurveTrackStruct.findCurveSlot(RecorderCurveProperty.PITCH);
        int rollSlot = recordingCurveTrackStruct.findCurveSlot(RecorderCurveProperty.ROLL);

        if (!recordingCurveTrackStruct.hasCurve(yawSlot) && !recordingCurveTrackStruct.hasCurve(pitchSlot)
                && !recordingCurveTrackStruct.hasCurve(rollSlot))
            return out;

        double yaw = resolve(recordingCurveTrackStruct, yawSlot, takeTime, out.getYawDegrees());
        double pitch = resolve(recordingCurveTrackStruct, pitchSlot, takeTime, out.getPitchDegrees());
        double roll = resolve(recordingCurveTrackStruct, rollSlot, takeTime, out.getRollDegrees());

        return out.setFromEulerAngles((float) yaw, (float) pitch, (float) roll);
    }

    public static Vector3 resolveDirection(
            RecordingCameraTrackStruct recordingCameraTrackStruct,
            float takeTime,
            int sample,
            float blend,
            Vector3 out) {

        out.set(
                RecordingSampleUtility.blend(recordingCameraTrackStruct.getDirectionsX(), sample, blend),
                RecordingSampleUtility.blend(recordingCameraTrackStruct.getDirectionsY(), sample, blend),
                RecordingSampleUtility.blend(recordingCameraTrackStruct.getDirectionsZ(), sample, blend));

        int yawSlot = recordingCameraTrackStruct.findCurveSlot(RecorderCurveProperty.YAW);
        int pitchSlot = recordingCameraTrackStruct.findCurveSlot(RecorderCurveProperty.PITCH);

        if (!recordingCameraTrackStruct.hasCurve(yawSlot) && !recordingCameraTrackStruct.hasCurve(pitchSlot))
            return out;

        return toDirection(
                resolve(recordingCameraTrackStruct, yawSlot, takeTime, toDirectionYaw(out.x, out.z)),
                resolve(recordingCameraTrackStruct, pitchSlot, takeTime, toDirectionPitch(out.x, out.y, out.z)),
                out);
    }
}

package engine.settings;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;

import engine.input.Binding;
import engine.input.InputCode;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;

public class SettingsUtility extends EngineUtility {

    /*
     * Handles all Settings I/O and bridges Settings to KeyBindings. Single
     * point of contact for loading, saving, applying, flushing, and resetting
     * bindings. Every public field of Settings is stored under its own name,
     * so a new field persists without further work; a field missing from the
     * file keeps its default. Loaded values are clamped to the ranges the
     * settings menu offers, so a malformed file can never push the engine out
     * of bounds. Never held — all methods static.
     */

    // Settings \\

    public static Settings load(File file) {

        if (!file.exists()) {
            Settings defaults = new Settings();

            save(file, defaults);
            return defaults;
        }

        ArpgObjectStruct settingsArpg = ArpgUtility.tryLoadObject(file);
        Settings loaded = settingsArpg != null ? readSettings(settingsArpg) : null;

        if (loaded == null) {
            errorLog("Settings could not be read, defaults applied: " + file.getAbsolutePath());
            return new Settings();
        }

        sanitize(loaded);

        return loaded;
    }

    public static void save(File file, Settings settings) {
        ArpgUtility.tryWriteObject(file, writeSettings(settings));
    }

    private static void sanitize(Settings settings) {

        if (settings.windowWidth < EngineSetting.MIN_WINDOW_DIMENSION)
            settings.windowWidth = EngineSetting.MIN_WINDOW_DIMENSION;

        if (settings.windowHeight < EngineSetting.MIN_WINDOW_DIMENSION)
            settings.windowHeight = EngineSetting.MIN_WINDOW_DIMENSION;

        settings.detailRadius = Math.clamp(
                settings.detailRadius,
                EngineSetting.DETAIL_RADIUS_MIN,
                EngineSetting.DETAIL_RADIUS_MAX);
        settings.textureQuality = Math.clamp(
                settings.textureQuality,
                EngineSetting.TEXTURE_QUALITY_LOW,
                EngineSetting.TEXTURE_QUALITY_HIGH);
        settings.textureAnisotropy = Math.clamp(
                settings.textureAnisotropy,
                EngineSetting.TEXTURE_ANISOTROPY_LEVELS[0],
                EngineSetting.TEXTURE_ANISOTROPY_LEVELS[EngineSetting.TEXTURE_ANISOTROPY_LEVELS.length - 1]);
        settings.maxRenderDistance = Math.clamp(
                settings.maxRenderDistance,
                EngineSetting.RENDER_DISTANCE_MIN,
                EngineSetting.RENDER_DISTANCE_MAX);
        settings.treeModelDistance = Math.clamp(
                settings.treeModelDistance,
                EngineSetting.TREE_MODEL_DISTANCE_MIN,
                EngineSetting.TREE_MODEL_DISTANCE_MAX);
        settings.treeDetailDistance = Math.clamp(
                settings.treeDetailDistance,
                EngineSetting.TREE_DETAIL_DISTANCE_MIN,
                EngineSetting.TREE_DETAIL_DISTANCE_MAX);
        settings.treeSharedLevel = Math.clamp(
                settings.treeSharedLevel,
                EngineSetting.TREE_LOD_SHARED_MIN,
                EngineSetting.TREE_LOD_SHARED_MAX);
        settings.characterDetailDistance = Math.clamp(
                settings.characterDetailDistance,
                EngineSetting.CHARACTER_DETAIL_DISTANCE_MIN,
                EngineSetting.CHARACTER_DETAIL_DISTANCE_MAX);
        settings.menuRenderDistance = Math.clamp(
                settings.menuRenderDistance,
                EngineSetting.RENDER_DISTANCE_MIN,
                EngineSetting.RENDER_DISTANCE_MAX);
        settings.menuTreeDetailDistance = Math.clamp(
                settings.menuTreeDetailDistance,
                EngineSetting.TREE_DETAIL_DISTANCE_MIN,
                EngineSetting.TREE_DETAIL_DISTANCE_MAX);
        settings.FOV = Math.clamp(
                settings.FOV,
                EngineSetting.FIELD_OF_VIEW_MIN,
                EngineSetting.FIELD_OF_VIEW_MAX);
        settings.mouseSensitivity = Math.clamp(
                settings.mouseSensitivity,
                EngineSetting.MOUSE_SENSITIVITY_MIN,
                EngineSetting.MOUSE_SENSITIVITY_MAX);
        settings.cameraShakeIntensity = Math.clamp(
                settings.cameraShakeIntensity,
                EngineSetting.CAMERA_SHAKE_INTENSITY_MIN,
                EngineSetting.CAMERA_SHAKE_INTENSITY_MAX);

        sanitizePostProcessing(settings);
        sanitizeAudio(settings);
        sanitizeColors(settings);
        sanitizeQuickReplies(settings);
        settings.minTextSize = Math.clamp(
                settings.minTextSize,
                EngineSetting.FONT_MIN_SIZE_MIN,
                EngineSetting.FONT_MIN_SIZE_MAX);
    }

    private static void sanitizeAudio(Settings settings) {

        settings.masterVolume = Math.clamp(settings.masterVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
        settings.musicVolume = Math.clamp(settings.musicVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
        settings.effectVolume = Math.clamp(settings.effectVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
        settings.ambientVolume = Math.clamp(
                settings.ambientVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
        settings.interfaceVolume = Math.clamp(
                settings.interfaceVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
        settings.voiceVolume = Math.clamp(settings.voiceVolume, EngineSetting.VOLUME_MIN, EngineSetting.VOLUME_MAX);
    }

    private static void sanitizePostProcessing(Settings settings) {

        settings.outlineThickness = Math.clamp(
                settings.outlineThickness,
                EngineSetting.OUTLINE_THICKNESS_MIN,
                EngineSetting.OUTLINE_THICKNESS_MAX);
        settings.outlineStrength = Math.clamp(
                settings.outlineStrength,
                EngineSetting.OUTLINE_STRENGTH_MIN,
                EngineSetting.OUTLINE_STRENGTH_MAX);
        settings.depthOfFieldStrength = Math.clamp(
                settings.depthOfFieldStrength,
                EngineSetting.DEPTH_OF_FIELD_STRENGTH_MIN,
                EngineSetting.DEPTH_OF_FIELD_STRENGTH_MAX);
        settings.depthOfFieldBlur = Math.clamp(
                settings.depthOfFieldBlur,
                EngineSetting.DEPTH_OF_FIELD_BLUR_MIN,
                EngineSetting.DEPTH_OF_FIELD_BLUR_MAX);
        settings.depthOfFieldThirdPersonStrength = Math.clamp(
                settings.depthOfFieldThirdPersonStrength,
                EngineSetting.DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH_MIN,
                EngineSetting.DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH_MAX);
        settings.bloomIntensity = Math.clamp(
                settings.bloomIntensity,
                EngineSetting.BLOOM_INTENSITY_MIN,
                EngineSetting.BLOOM_INTENSITY_MAX);
        settings.brightness = Math.clamp(
                settings.brightness,
                EngineSetting.BRIGHTNESS_MIN,
                EngineSetting.BRIGHTNESS_MAX);
        settings.contrast = Math.clamp(
                settings.contrast,
                EngineSetting.CONTRAST_MIN,
                EngineSetting.CONTRAST_MAX);
        settings.saturation = Math.clamp(
                settings.saturation,
                EngineSetting.SATURATION_MIN,
                EngineSetting.SATURATION_MAX);
        settings.vignette = Math.clamp(
                settings.vignette,
                EngineSetting.VIGNETTE_MIN,
                EngineSetting.VIGNETTE_MAX);
        settings.chromaticAberration = Math.clamp(
                settings.chromaticAberration,
                EngineSetting.CHROMATIC_ABERRATION_MIN,
                EngineSetting.CHROMATIC_ABERRATION_MAX);
        settings.filmGrain = Math.clamp(
                settings.filmGrain,
                EngineSetting.FILM_GRAIN_MIN,
                EngineSetting.FILM_GRAIN_MAX);
    }

    private static void sanitizeColors(Settings settings) {

        Settings defaults = new Settings();

        settings.uiColorBackground = sanitizeColor(settings.uiColorBackground, defaults.uiColorBackground);
        settings.uiColorPanel = sanitizeColor(settings.uiColorPanel, defaults.uiColorPanel);
        settings.uiColorHeader = sanitizeColor(settings.uiColorHeader, defaults.uiColorHeader);
        settings.uiColorControl = sanitizeColor(settings.uiColorControl, defaults.uiColorControl);
        settings.uiColorControlHover = sanitizeColor(settings.uiColorControlHover, defaults.uiColorControlHover);
        settings.uiColorAccent = sanitizeColor(settings.uiColorAccent, defaults.uiColorAccent);
        settings.uiColorAccentHover = sanitizeColor(settings.uiColorAccentHover, defaults.uiColorAccentHover);
        settings.uiColorOutline = sanitizeColor(settings.uiColorOutline, defaults.uiColorOutline);
        settings.uiColorShadow = sanitizeColor(settings.uiColorShadow, defaults.uiColorShadow);
        settings.uiColorText = sanitizeColor(settings.uiColorText, defaults.uiColorText);
        settings.uiColorTextMuted = sanitizeColor(settings.uiColorTextMuted, defaults.uiColorTextMuted);
        settings.uiColorTextOnAccent = sanitizeColor(settings.uiColorTextOnAccent, defaults.uiColorTextOnAccent);
        settings.uiColorDanger = sanitizeColor(settings.uiColorDanger, defaults.uiColorDanger);
        settings.uiColorFrame = sanitizeColor(settings.uiColorFrame, defaults.uiColorFrame);
        settings.uiColorFrameOutline = sanitizeColor(settings.uiColorFrameOutline, defaults.uiColorFrameOutline);
        settings.uiColorWindowActive = sanitizeColor(settings.uiColorWindowActive, defaults.uiColorWindowActive);
        settings.uiColorWindowHover = sanitizeColor(settings.uiColorWindowHover, defaults.uiColorWindowHover);
    }

    private static void sanitizeQuickReplies(Settings settings) {

        int count = Math.min(
                settings.quickReplyKeys.length,
                Math.min(settings.quickReplyTexts.length, settings.quickReplyOccasions.length));

        settings.quickReplyKeys = Arrays.copyOf(settings.quickReplyKeys, count);
        settings.quickReplyTexts = Arrays.copyOf(settings.quickReplyTexts, count);
        settings.quickReplyOccasions = Arrays.copyOf(settings.quickReplyOccasions, count);
    }

    private static float[] sanitizeColor(float[] color, float[] fallback) {

        if (color == null || color.length != EngineSetting.COLOR_CHANNEL_COUNT)
            return fallback;

        for (int i = 0; i < color.length; i++)
            color[i] = Math.max(EngineSetting.COLOR_CHANNEL_MIN,
                    Math.min(EngineSetting.COLOR_CHANNEL_MAX, color[i]));

        return color;
    }

    // Fields \\

    private static Settings readSettings(ArpgObjectStruct settingsArpg) {

        Settings settings = new Settings();

        try {

            for (Field field : Settings.class.getFields())
                if (isStoredField(field) && settingsArpg.has(field.getName()))
                    field.set(settings, readValue(field.getType(), settingsArpg.get(field.getName())));

            return settings;
        } catch (IllegalAccessException | RuntimeException e) {
            return null;
        }
    }

    private static ArpgObjectStruct writeSettings(Settings settings) {

        ArpgObjectStruct settingsArpg = new ArpgObjectStruct();

        try {

            for (Field field : Settings.class.getFields())
                if (isStoredField(field))
                    settingsArpg.add(field.getName(), writeValue(field.get(settings)));
        } catch (IllegalAccessException e) {
            throwException("Settings could not be captured for saving", e);
        }

        return settingsArpg;
    }

    private static boolean isStoredField(Field field) {
        return !Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers());
    }

    private static Object readValue(Class<?> type, ArpgElementStruct element) {

        if (type == boolean.class)
            return element.getAsBoolean();

        if (type == int.class)
            return element.getAsInt();

        if (type == float.class)
            return element.getAsFloat();

        if (type == int[].class)
            return readIntArray(element.getAsArray());

        if (type == float[].class)
            return readFloatArray(element.getAsArray());

        if (type == String[].class)
            return readStringArray(element.getAsArray());

        return throwException("Settings field type is not supported: " + type.getSimpleName());
    }

    private static ArpgElementStruct writeValue(Object value) {

        if (value instanceof Boolean booleanValue)
            return new ArpgValueStruct(booleanValue);

        if (value instanceof Integer intValue)
            return new ArpgValueStruct(intValue);

        if (value instanceof Float floatValue)
            return new ArpgValueStruct(floatValue);

        if (value instanceof int[] intArray)
            return writeIntArray(intArray);

        if (value instanceof float[] floatArray)
            return writeFloatArray(floatArray);

        if (value instanceof String[] stringArray)
            return writeStringArray(stringArray);

        return throwException("Settings field type is not supported: " + value.getClass().getSimpleName());
    }

    private static int[] readIntArray(ArpgArrayStruct array) {

        int[] values = new int[array.size()];

        for (int i = 0; i < values.length; i++)
            values[i] = array.get(i).getAsInt();

        return values;
    }

    private static float[] readFloatArray(ArpgArrayStruct array) {

        float[] values = new float[array.size()];

        for (int i = 0; i < values.length; i++)
            values[i] = array.get(i).getAsFloat();

        return values;
    }

    private static String[] readStringArray(ArpgArrayStruct array) {

        String[] values = new String[array.size()];

        for (int i = 0; i < values.length; i++)
            values[i] = array.get(i).getAsString();

        return values;
    }

    private static ArpgArrayStruct writeIntArray(int[] values) {

        ArpgArrayStruct array = new ArpgArrayStruct();

        for (int value : values)
            array.add(value);

        return array;
    }

    private static ArpgArrayStruct writeFloatArray(float[] values) {

        ArpgArrayStruct array = new ArpgArrayStruct();

        for (float value : values)
            array.add(value);

        return array;
    }

    private static ArpgArrayStruct writeStringArray(String[] values) {

        ArpgArrayStruct array = new ArpgArrayStruct();

        for (String value : values)
            array.add(value);

        return array;
    }

    // KeyBindings \\

    public static void applyBindings(Settings settings) {

        KeyBindings.MOVE_FORWARD.set(toInputCodes(settings.bindMoveForward));
        KeyBindings.MOVE_BACK.set(toInputCodes(settings.bindMoveBack));
        KeyBindings.MOVE_LEFT.set(toInputCodes(settings.bindMoveLeft));
        KeyBindings.MOVE_RIGHT.set(toInputCodes(settings.bindMoveRight));
        KeyBindings.JUMP.set(toInputCodes(settings.bindJump));
        KeyBindings.WALK.set(toInputCodes(settings.bindWalk));
        KeyBindings.SPRINT.set(toInputCodes(settings.bindSprint));
        KeyBindings.SECONDARY.set(toInputCodes(settings.bindSecondary));
        KeyBindings.ACTIVATE.set(toInputCodes(settings.bindActivate));
        KeyBindings.DRAG.set(toInputCodes(settings.bindDrag));
        KeyBindings.INVENTORY.set(toInputCodes(settings.bindInventory));
        KeyBindings.NOTEBOOK.set(toInputCodes(settings.bindNotebook));
        KeyBindings.SCREENSHOT.set(toInputCodes(settings.bindScreenshot));
        KeyBindings.PHOTO_PANEL.set(toInputCodes(settings.bindPhotoPanel));
        KeyBindings.ROTATE_ITEM.set(toInputCodes(settings.bindRotateItem));
        KeyBindings.TURN_LEFT.set(toInputCodes(settings.bindTurnLeft));
        KeyBindings.TURN_RIGHT.set(toInputCodes(settings.bindTurnRight));
        KeyBindings.CYCLE_PREVIOUS.set(toInputCodes(settings.bindCyclePrevious));
        KeyBindings.CYCLE_NEXT.set(toInputCodes(settings.bindCycleNext));
        KeyBindings.LEVEL_UP.set(toInputCodes(settings.bindLevelUp));
        KeyBindings.LEVEL_DOWN.set(toInputCodes(settings.bindLevelDown));
        KeyBindings.TALK_UP.set(toInputCodes(settings.bindTalkUp));
        KeyBindings.TALK_DOWN.set(toInputCodes(settings.bindTalkDown));
        KeyBindings.TALK_LEFT.set(toInputCodes(settings.bindTalkLeft));
        KeyBindings.TALK_RIGHT.set(toInputCodes(settings.bindTalkRight));
        KeyBindings.TALK_SAY.set(toInputCodes(settings.bindTalkSay));
        KeyBindings.PAGE_BACK.set(toInputCodes(settings.bindPageBack));
        KeyBindings.PAGE_FORWARD.set(toInputCodes(settings.bindPageForward));
        KeyBindings.PLAY_INSTRUMENT.set(toInputCodes(settings.bindPlayInstrument));
        KeyBindings.SONGBOOK.set(toInputCodes(settings.bindSongbook));
        KeyBindings.LEAVE_INSTRUMENT.set(toInputCodes(settings.bindLeaveInstrument));
        KeyBindings.NOTE_C.set(toInputCodes(settings.bindNoteC));
        KeyBindings.NOTE_C_SHARP.set(toInputCodes(settings.bindNoteCSharp));
        KeyBindings.NOTE_D.set(toInputCodes(settings.bindNoteD));
        KeyBindings.NOTE_D_SHARP.set(toInputCodes(settings.bindNoteDSharp));
        KeyBindings.NOTE_E.set(toInputCodes(settings.bindNoteE));
        KeyBindings.NOTE_F.set(toInputCodes(settings.bindNoteF));
        KeyBindings.NOTE_F_SHARP.set(toInputCodes(settings.bindNoteFSharp));
        KeyBindings.NOTE_G.set(toInputCodes(settings.bindNoteG));
        KeyBindings.NOTE_G_SHARP.set(toInputCodes(settings.bindNoteGSharp));
        KeyBindings.NOTE_A.set(toInputCodes(settings.bindNoteA));
        KeyBindings.NOTE_A_SHARP.set(toInputCodes(settings.bindNoteASharp));
        KeyBindings.NOTE_B.set(toInputCodes(settings.bindNoteB));
        KeyBindings.NOTE_HIGH_C.set(toInputCodes(settings.bindNoteHighC));
        KeyBindings.OCTAVE_DOWN.set(toInputCodes(settings.bindOctaveDown));
        KeyBindings.OCTAVE_UP.set(toInputCodes(settings.bindOctaveUp));
        KeyBindings.SOFTER.set(toInputCodes(settings.bindSofter));
        KeyBindings.LOUDER.set(toInputCodes(settings.bindLouder));
        KeyBindings.TOGGLE_INSPECTOR.set(toInputCodes(settings.bindToggleInspector));
        KeyBindings.FOCUS_SELECTED.set(toInputCodes(settings.bindFocusSelected));
        KeyBindings.DELETE_SELECTED.set(toInputCodes(settings.bindDeleteSelected));
        KeyBindings.SAVE.set(toInputCodes(settings.bindSave));
        KeyBindings.UNDO.set(toInputCodes(settings.bindUndo));
        KeyBindings.REDO.set(toInputCodes(settings.bindRedo));
        KeyBindings.DUPLICATE.set(toInputCodes(settings.bindDuplicate));
        KeyBindings.OPEN_CONSOLE.set(toInputCodes(settings.bindOpenConsole));
    }

    public static void flushBindings(Settings settings) {

        settings.bindMoveForward = toCodes(KeyBindings.MOVE_FORWARD);
        settings.bindMoveBack = toCodes(KeyBindings.MOVE_BACK);
        settings.bindMoveLeft = toCodes(KeyBindings.MOVE_LEFT);
        settings.bindMoveRight = toCodes(KeyBindings.MOVE_RIGHT);
        settings.bindJump = toCodes(KeyBindings.JUMP);
        settings.bindWalk = toCodes(KeyBindings.WALK);
        settings.bindSprint = toCodes(KeyBindings.SPRINT);
        settings.bindSecondary = toCodes(KeyBindings.SECONDARY);
        settings.bindActivate = toCodes(KeyBindings.ACTIVATE);
        settings.bindDrag = toCodes(KeyBindings.DRAG);
        settings.bindInventory = toCodes(KeyBindings.INVENTORY);
        settings.bindNotebook = toCodes(KeyBindings.NOTEBOOK);
        settings.bindScreenshot = toCodes(KeyBindings.SCREENSHOT);
        settings.bindPhotoPanel = toCodes(KeyBindings.PHOTO_PANEL);
        settings.bindRotateItem = toCodes(KeyBindings.ROTATE_ITEM);
        settings.bindTurnLeft = toCodes(KeyBindings.TURN_LEFT);
        settings.bindTurnRight = toCodes(KeyBindings.TURN_RIGHT);
        settings.bindCyclePrevious = toCodes(KeyBindings.CYCLE_PREVIOUS);
        settings.bindCycleNext = toCodes(KeyBindings.CYCLE_NEXT);
        settings.bindLevelUp = toCodes(KeyBindings.LEVEL_UP);
        settings.bindLevelDown = toCodes(KeyBindings.LEVEL_DOWN);
        settings.bindTalkUp = toCodes(KeyBindings.TALK_UP);
        settings.bindTalkDown = toCodes(KeyBindings.TALK_DOWN);
        settings.bindTalkLeft = toCodes(KeyBindings.TALK_LEFT);
        settings.bindTalkRight = toCodes(KeyBindings.TALK_RIGHT);
        settings.bindTalkSay = toCodes(KeyBindings.TALK_SAY);
        settings.bindPageBack = toCodes(KeyBindings.PAGE_BACK);
        settings.bindPageForward = toCodes(KeyBindings.PAGE_FORWARD);
        settings.bindPlayInstrument = toCodes(KeyBindings.PLAY_INSTRUMENT);
        settings.bindSongbook = toCodes(KeyBindings.SONGBOOK);
        settings.bindLeaveInstrument = toCodes(KeyBindings.LEAVE_INSTRUMENT);
        settings.bindNoteC = toCodes(KeyBindings.NOTE_C);
        settings.bindNoteCSharp = toCodes(KeyBindings.NOTE_C_SHARP);
        settings.bindNoteD = toCodes(KeyBindings.NOTE_D);
        settings.bindNoteDSharp = toCodes(KeyBindings.NOTE_D_SHARP);
        settings.bindNoteE = toCodes(KeyBindings.NOTE_E);
        settings.bindNoteF = toCodes(KeyBindings.NOTE_F);
        settings.bindNoteFSharp = toCodes(KeyBindings.NOTE_F_SHARP);
        settings.bindNoteG = toCodes(KeyBindings.NOTE_G);
        settings.bindNoteGSharp = toCodes(KeyBindings.NOTE_G_SHARP);
        settings.bindNoteA = toCodes(KeyBindings.NOTE_A);
        settings.bindNoteASharp = toCodes(KeyBindings.NOTE_A_SHARP);
        settings.bindNoteB = toCodes(KeyBindings.NOTE_B);
        settings.bindNoteHighC = toCodes(KeyBindings.NOTE_HIGH_C);
        settings.bindOctaveDown = toCodes(KeyBindings.OCTAVE_DOWN);
        settings.bindOctaveUp = toCodes(KeyBindings.OCTAVE_UP);
        settings.bindSofter = toCodes(KeyBindings.SOFTER);
        settings.bindLouder = toCodes(KeyBindings.LOUDER);
        settings.bindToggleInspector = toCodes(KeyBindings.TOGGLE_INSPECTOR);
        settings.bindFocusSelected = toCodes(KeyBindings.FOCUS_SELECTED);
        settings.bindDeleteSelected = toCodes(KeyBindings.DELETE_SELECTED);
        settings.bindSave = toCodes(KeyBindings.SAVE);
        settings.bindUndo = toCodes(KeyBindings.UNDO);
        settings.bindRedo = toCodes(KeyBindings.REDO);
        settings.bindDuplicate = toCodes(KeyBindings.DUPLICATE);
        settings.bindOpenConsole = toCodes(KeyBindings.OPEN_CONSOLE);
    }

    public static void resetBindings(Settings settings) {

        applyBindings(new Settings());
        flushBindings(settings);
    }

    // Utility \\

    private static InputCode[] toInputCodes(int[] codes) {

        if (codes == null)
            return null;

        InputCode[] result = new InputCode[codes.length];

        for (int i = 0; i < codes.length; i++)
            result[i] = InputCode.fromStoredCode(codes[i]);

        return result;
    }

    private static int[] toCodes(Binding binding) {

        InputCode[] codes = binding.getCodes();
        int[] result = new int[codes.length];

        for (int i = 0; i < codes.length; i++)
            result[i] = codes[i].toStoredCode();

        return result;
    }
}
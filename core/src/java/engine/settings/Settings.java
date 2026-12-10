package engine.settings;

import engine.input.Buttons;
import engine.input.InputCode;
import engine.input.Keys;
import engine.root.EngineSetting;

public class Settings {

    /*
     * User-configurable runtime values. Serialized to and from disk via
     * SettingsUtility. Fields are public and mutable — patched at runtime and
     * flushed on close or settings change. Bindings hold stored input codes,
     * so a binding may be a key or a mouse button. The talk lists hold what a
     * player changed of the quick replies. The main menu streams the
     * world behind it on its own distances apart from play, and either can
     * leave out its chunks or its distant terrain.
     */

    // Debug
    public boolean debug = true;

    // Window
    public float FOV = 70;
    public int windowWidth = 1280;
    public int windowHeight = 720;
    public int windowX = EngineSetting.WINDOW_POSITION_UNSET;
    public int windowY = EngineSetting.WINDOW_POSITION_UNSET;
    public boolean windowMaximized;
    public boolean fullscreen;
    public boolean vsync = true;

    // Render
    public int maxRenderDistance = 32;
    public int detailRadius = 48;
    public int treeDetailDistance = 4;
    public int treeModelDistance = EngineSetting.TREE_MODEL_DISTANCE_DEFAULT;
    public int treeSharedLevel = EngineSetting.TREE_LOD_SHARED_DEFAULT;
    public int characterDetailDistance = 12;
    public int textureQuality = EngineSetting.TEXTURE_QUALITY_MEDIUM;
    public int textureAnisotropy = EngineSetting.TEXTURE_ANISOTROPY_DEFAULT;
    public boolean macroTerrain = true;

    // Render — Main Menu
    public boolean menuChunkStreaming = true;
    public int menuRenderDistance = 16;
    public int menuTreeDetailDistance = 2;
    public boolean menuMacroTerrain = true;

    // Post Processing — Outlines
    public boolean outlines = true;
    public int outlineThickness = 2;
    public float outlineStrength = 0.8f;

    // Post Processing — Image
    public boolean antiAliasing = true;
    public boolean depthOfField = true;
    public float depthOfFieldStrength = 0.2f;
    public float depthOfFieldBlur = 0.2f;
    public boolean depthOfFieldThirdPerson = true;
    public float depthOfFieldThirdPersonStrength = 0.6f;
    public boolean bloom = true;
    public float bloomIntensity = 0.2f;

    // Post Processing — Color
    public float brightness = 1f;
    public float contrast = 1.08f;
    public float saturation = 1.15f;

    // Post Processing — Lens
    public float vignette = 0.2f;
    public float chromaticAberration = 0.2f;
    public float filmGrain = 0.15f;

    // Input
    public float mouseSensitivity = 0.15f;

    // Gameplay — Camera
    public boolean cameraShake = true;
    public float cameraShakeIntensity = 0.7f;
    public boolean headBob = true;

    // Audio — every level from silent to full, the master scaling each category
    public float masterVolume = 1f;
    public float musicVolume = 0.7f;
    public float effectVolume = 1f;
    public float ambientVolume = 0.8f;
    public float interfaceVolume = 0.8f;
    public float voiceVolume = 1f;

    // Interface
    public int minTextSize = EngineSetting.FONT_MIN_SIZE_DEFAULT;

    // Talk — the quick replies the player changed, by key: the lines turned off, and every line the player wrote or
    // reworded, its words and, for a line of the player's own, the occasion it is offered on, one entry to each
    // line in all three lists
    public String[] quickRepliesOff = {};
    public String[] quickReplyKeys = {};
    public String[] quickReplyTexts = {};
    public String[] quickReplyOccasions = {};

    // Editor — Interface Colors
    public float[] uiColorBackground = { 0.075f, 0.082f, 0.098f, 1.0f };
    public float[] uiColorPanel = { 0.118f, 0.129f, 0.153f, 1.0f };
    public float[] uiColorHeader = { 0.153f, 0.165f, 0.192f, 1.0f };
    public float[] uiColorControl = { 0.204f, 0.220f, 0.259f, 1.0f };
    public float[] uiColorControlHover = { 0.263f, 0.282f, 0.333f, 1.0f };
    public float[] uiColorAccent = { 0.298f, 0.553f, 0.965f, 1.0f };
    public float[] uiColorAccentHover = { 0.420f, 0.643f, 0.984f, 1.0f };
    public float[] uiColorOutline = { 0.231f, 0.251f, 0.294f, 1.0f };
    public float[] uiColorShadow = { 0.0f, 0.0f, 0.0f, 0.55f };
    public float[] uiColorText = { 0.886f, 0.898f, 0.925f, 1.0f };
    public float[] uiColorTextMuted = { 0.576f, 0.604f, 0.659f, 1.0f };
    public float[] uiColorTextOnAccent = { 1.0f, 1.0f, 1.0f, 1.0f };
    public float[] uiColorDanger = { 0.898f, 0.302f, 0.302f, 1.0f };
    public float[] uiColorFrame = { 0.110f, 0.118f, 0.141f, 1.0f };
    public float[] uiColorFrameOutline = { 0.231f, 0.251f, 0.294f, 1.0f };
    public float[] uiColorWindowActive = { 0.298f, 0.553f, 0.965f, 1.0f };
    public float[] uiColorWindowHover = { 0.420f, 0.643f, 0.984f, 1.0f };

    // Bindings — Game Movement
    public int[] bindMoveForward = { Keys.W };
    public int[] bindMoveBack = { Keys.S };
    public int[] bindMoveLeft = { Keys.A };
    public int[] bindMoveRight = { Keys.D };
    public int[] bindJump = { Keys.SPACE };
    public int[] bindWalk = { Keys.CONTROL_LEFT };
    public int[] bindSprint = { Keys.SHIFT_LEFT };

    // Bindings — Game Actions
    public int[] bindSecondary = { InputCode.storedMouseCode(Buttons.RIGHT) };
    public int[] bindActivate = { Keys.E };
    public int[] bindInventory = { Keys.I };
    public int[] bindScreenshot = { Keys.F12 };
    public int[] bindPhotoPanel = { Keys.TAB };
    public int[] bindRotateItem = { Keys.R };
    public int[] bindTurnLeft = { Keys.COMMA };
    public int[] bindTurnRight = { Keys.PERIOD };
    public int[] bindCyclePrevious = { Keys.Q };
    public int[] bindCycleNext = { Keys.F };
    public int[] bindLevelUp = { Keys.PAGE_UP };
    public int[] bindLevelDown = { Keys.PAGE_DOWN };

    // Bindings — Talk
    public int[] bindTalkUp = { Keys.UP };
    public int[] bindTalkDown = { Keys.DOWN };
    public int[] bindTalkLeft = { Keys.LEFT };
    public int[] bindTalkRight = { Keys.RIGHT };
    public int[] bindTalkSay = { Keys.ENTER };

    // Bindings — Music
    public int[] bindPlayInstrument = { Keys.B };
    public int[] bindSongbook = { Keys.N };
    public int[] bindLeaveInstrument = { Keys.ESCAPE };
    public int[] bindNoteC = { Keys.A };
    public int[] bindNoteCSharp = { Keys.W };
    public int[] bindNoteD = { Keys.S };
    public int[] bindNoteDSharp = { Keys.E };
    public int[] bindNoteE = { Keys.D };
    public int[] bindNoteF = { Keys.F };
    public int[] bindNoteFSharp = { Keys.T };
    public int[] bindNoteG = { Keys.G };
    public int[] bindNoteGSharp = { Keys.Y };
    public int[] bindNoteA = { Keys.H };
    public int[] bindNoteASharp = { Keys.U };
    public int[] bindNoteB = { Keys.J };
    public int[] bindNoteHighC = { Keys.K };
    public int[] bindOctaveDown = { Keys.Z };
    public int[] bindOctaveUp = { Keys.X };
    public int[] bindSofter = { Keys.C };
    public int[] bindLouder = { Keys.V };

    // Bindings — Editor Single
    public int[] bindToggleInspector = { Keys.I };
    public int[] bindFocusSelected = { Keys.F };
    public int[] bindDeleteSelected = { Keys.DELETE };

    // Bindings — Editor Combos
    public int[] bindSave = { Keys.CONTROL_LEFT, Keys.S };
    public int[] bindUndo = { Keys.CONTROL_LEFT, Keys.Z };
    public int[] bindRedo = { Keys.CONTROL_LEFT, Keys.Y };
    public int[] bindDuplicate = { Keys.CONTROL_LEFT, Keys.D };
    public int[] bindOpenConsole = { Keys.CONTROL_LEFT, Keys.GRAVE };
}
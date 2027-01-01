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
    public boolean debug;

    // Window
    public float FOV;
    public int windowWidth;
    public int windowHeight;
    public int windowX;
    public int windowY;
    public boolean windowMaximized;
    public boolean fullscreen;
    public boolean vsync;

    // Render
    public int maxRenderDistance;
    public int detailRadius;
    public int treeDetailDistance;
    public int treeModelDistance;
    public int treeSharedLevel;
    public int characterDetailDistance;
    public int textureQuality;
    public int textureAnisotropy;
    public boolean macroTerrain;

    // Main Menu
    public boolean menuChunkStreaming;
    public int menuRenderDistance;
    public int menuTreeDetailDistance;
    public boolean menuMacroTerrain;

    // Outlines
    public boolean outlines;
    public int outlineThickness;
    public float outlineStrength;

    // Image
    public boolean antiAliasing;
    public boolean depthOfField;
    public float depthOfFieldStrength;
    public float depthOfFieldBlur;
    public boolean depthOfFieldThirdPerson;
    public float depthOfFieldThirdPersonStrength;
    public boolean bloom;
    public float bloomIntensity;

    // Color
    public float brightness;
    public float contrast;
    public float saturation;

    // Lens
    public float vignette;
    public float chromaticAberration;
    public float filmGrain;

    // Input
    public float mouseSensitivity;

    // Camera
    public boolean cameraShake;
    public float cameraShakeIntensity;
    public boolean headBob;

    // Audio
    public float masterVolume;
    public float musicVolume;
    public float effectVolume;
    public float ambientVolume;
    public float interfaceVolume;
    public float voiceVolume;

    // Interface
    public int minTextSize;

    // Quick Replies
    public String[] quickRepliesOff;
    public String[] quickReplyKeys;
    public String[] quickReplyTexts;
    public String[] quickReplyOccasions;

    // Interface Colors
    public float[] uiColorBackground;
    public float[] uiColorPanel;
    public float[] uiColorHeader;
    public float[] uiColorControl;
    public float[] uiColorControlHover;
    public float[] uiColorAccent;
    public float[] uiColorAccentHover;
    public float[] uiColorOutline;
    public float[] uiColorShadow;
    public float[] uiColorText;
    public float[] uiColorTextMuted;
    public float[] uiColorTextOnAccent;
    public float[] uiColorDanger;
    public float[] uiColorFrame;
    public float[] uiColorFrameOutline;
    public float[] uiColorWindowActive;
    public float[] uiColorWindowHover;

    // Movement Bindings
    public int[] bindMoveForward;
    public int[] bindMoveBack;
    public int[] bindMoveLeft;
    public int[] bindMoveRight;
    public int[] bindJump;
    public int[] bindWalk;
    public int[] bindSprint;

    // Action Bindings
    public int[] bindSecondary;
    public int[] bindActivate;
    public int[] bindDrag;
    public int[] bindInventory;
    public int[] bindNotebook;
    public int[] bindScreenshot;
    public int[] bindPhotoPanel;
    public int[] bindRotateItem;
    public int[] bindTurnLeft;
    public int[] bindTurnRight;
    public int[] bindCyclePrevious;
    public int[] bindCycleNext;
    public int[] bindLevelUp;
    public int[] bindLevelDown;

    // Talk Bindings
    public int[] bindTalkUp;
    public int[] bindTalkDown;
    public int[] bindTalkLeft;
    public int[] bindTalkRight;
    public int[] bindTalkSay;
    public int[] bindPageBack;
    public int[] bindPageForward;

    // Music Bindings
    public int[] bindPlayInstrument;
    public int[] bindSongbook;
    public int[] bindLeaveInstrument;
    public int[] bindNoteC;
    public int[] bindNoteCSharp;
    public int[] bindNoteD;
    public int[] bindNoteDSharp;
    public int[] bindNoteE;
    public int[] bindNoteF;
    public int[] bindNoteFSharp;
    public int[] bindNoteG;
    public int[] bindNoteGSharp;
    public int[] bindNoteA;
    public int[] bindNoteASharp;
    public int[] bindNoteB;
    public int[] bindNoteHighC;
    public int[] bindOctaveDown;
    public int[] bindOctaveUp;
    public int[] bindSofter;
    public int[] bindLouder;

    // Editor Single Bindings
    public int[] bindToggleInspector;
    public int[] bindFocusSelected;
    public int[] bindDeleteSelected;

    // Editor Combo Bindings
    public int[] bindSave;
    public int[] bindUndo;
    public int[] bindRedo;
    public int[] bindDuplicate;

    // Constructor \\

    public Settings() {

        // Debug
        this.debug = true;

        // Window
        this.FOV = EngineSetting.SETTINGS_DEFAULT_FOV;
        this.windowWidth = EngineSetting.SETTINGS_DEFAULT_WINDOW_WIDTH;
        this.windowHeight = EngineSetting.SETTINGS_DEFAULT_WINDOW_HEIGHT;
        this.windowX = EngineSetting.WINDOW_POSITION_UNSET;
        this.windowY = EngineSetting.WINDOW_POSITION_UNSET;
        this.vsync = true;

        // Render
        this.maxRenderDistance = EngineSetting.SETTINGS_DEFAULT_MAX_RENDER_DISTANCE;
        this.detailRadius = EngineSetting.SETTINGS_DEFAULT_DETAIL_RADIUS;
        this.treeDetailDistance = EngineSetting.SETTINGS_DEFAULT_TREE_DETAIL_DISTANCE;
        this.treeModelDistance = EngineSetting.TREE_MODEL_DISTANCE_DEFAULT;
        this.treeSharedLevel = EngineSetting.TREE_LOD_SHARED_DEFAULT;
        this.characterDetailDistance = EngineSetting.SETTINGS_DEFAULT_CHARACTER_DETAIL_DISTANCE;
        this.textureQuality = EngineSetting.TEXTURE_QUALITY_MEDIUM;
        this.textureAnisotropy = EngineSetting.TEXTURE_ANISOTROPY_DEFAULT;
        this.macroTerrain = true;

        // Main Menu
        this.menuChunkStreaming = true;
        this.menuRenderDistance = EngineSetting.SETTINGS_DEFAULT_MENU_RENDER_DISTANCE;
        this.menuTreeDetailDistance = EngineSetting.SETTINGS_DEFAULT_MENU_TREE_DETAIL_DISTANCE;
        this.menuMacroTerrain = true;

        // Outlines
        this.outlines = true;
        this.outlineThickness = EngineSetting.SETTINGS_DEFAULT_OUTLINE_THICKNESS;
        this.outlineStrength = EngineSetting.SETTINGS_DEFAULT_OUTLINE_STRENGTH;

        // Image
        this.antiAliasing = true;
        this.depthOfField = true;
        this.depthOfFieldStrength = EngineSetting.SETTINGS_DEFAULT_DEPTH_OF_FIELD_STRENGTH;
        this.depthOfFieldBlur = EngineSetting.SETTINGS_DEFAULT_DEPTH_OF_FIELD_BLUR;
        this.depthOfFieldThirdPerson = true;
        this.depthOfFieldThirdPersonStrength = EngineSetting.SETTINGS_DEFAULT_DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH;
        this.bloom = true;
        this.bloomIntensity = EngineSetting.SETTINGS_DEFAULT_BLOOM_INTENSITY;

        // Color
        this.brightness = EngineSetting.SETTINGS_DEFAULT_BRIGHTNESS;
        this.contrast = EngineSetting.SETTINGS_DEFAULT_CONTRAST;
        this.saturation = EngineSetting.SETTINGS_DEFAULT_SATURATION;

        // Lens
        this.vignette = EngineSetting.SETTINGS_DEFAULT_VIGNETTE;
        this.chromaticAberration = EngineSetting.SETTINGS_DEFAULT_CHROMATIC_ABERRATION;
        this.filmGrain = EngineSetting.SETTINGS_DEFAULT_FILM_GRAIN;

        // Input
        this.mouseSensitivity = EngineSetting.SETTINGS_DEFAULT_MOUSE_SENSITIVITY;

        // Camera
        this.cameraShake = true;
        this.cameraShakeIntensity = EngineSetting.SETTINGS_DEFAULT_CAMERA_SHAKE_INTENSITY;
        this.headBob = true;

        // Audio
        this.masterVolume = EngineSetting.SETTINGS_DEFAULT_MASTER_VOLUME;
        this.musicVolume = EngineSetting.SETTINGS_DEFAULT_MUSIC_VOLUME;
        this.effectVolume = EngineSetting.SETTINGS_DEFAULT_EFFECT_VOLUME;
        this.ambientVolume = EngineSetting.SETTINGS_DEFAULT_AMBIENT_VOLUME;
        this.interfaceVolume = EngineSetting.SETTINGS_DEFAULT_INTERFACE_VOLUME;
        this.voiceVolume = EngineSetting.SETTINGS_DEFAULT_VOICE_VOLUME;

        // Interface
        this.minTextSize = EngineSetting.FONT_MIN_SIZE_DEFAULT;

        // Quick Replies
        this.quickRepliesOff = new String[] {};
        this.quickReplyKeys = new String[] {};
        this.quickReplyTexts = new String[] {};
        this.quickReplyOccasions = new String[] {};

        // Interface Colors
        this.uiColorBackground = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_BACKGROUND.clone();
        this.uiColorPanel = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_PANEL.clone();
        this.uiColorHeader = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_HEADER.clone();
        this.uiColorControl = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_CONTROL.clone();
        this.uiColorControlHover = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_CONTROL_HOVER.clone();
        this.uiColorAccent = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_ACCENT.clone();
        this.uiColorAccentHover = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_ACCENT_HOVER.clone();
        this.uiColorOutline = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_OUTLINE.clone();
        this.uiColorShadow = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_SHADOW.clone();
        this.uiColorText = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_TEXT.clone();
        this.uiColorTextMuted = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_TEXT_MUTED.clone();
        this.uiColorTextOnAccent = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_TEXT_ON_ACCENT.clone();
        this.uiColorDanger = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_DANGER.clone();
        this.uiColorFrame = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_FRAME.clone();
        this.uiColorFrameOutline = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_FRAME_OUTLINE.clone();
        this.uiColorWindowActive = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_WINDOW_ACTIVE.clone();
        this.uiColorWindowHover = EngineSetting.SETTINGS_DEFAULT_UI_COLOR_WINDOW_HOVER.clone();

        // Movement Bindings
        this.bindMoveForward = new int[] { Keys.W };
        this.bindMoveBack = new int[] { Keys.S };
        this.bindMoveLeft = new int[] { Keys.A };
        this.bindMoveRight = new int[] { Keys.D };
        this.bindJump = new int[] { Keys.SPACE };
        this.bindWalk = new int[] { Keys.CONTROL_LEFT };
        this.bindSprint = new int[] { Keys.SHIFT_LEFT };

        // Action Bindings
        this.bindSecondary = new int[] { InputCode.storedMouseCode(Buttons.RIGHT) };
        this.bindActivate = new int[] { Keys.E };
        this.bindDrag = new int[] { Keys.G };
        this.bindInventory = new int[] { Keys.I };
        this.bindNotebook = new int[] { Keys.J };
        this.bindScreenshot = new int[] { Keys.F12 };
        this.bindPhotoPanel = new int[] { Keys.TAB };
        this.bindRotateItem = new int[] { Keys.R };
        this.bindTurnLeft = new int[] { Keys.COMMA };
        this.bindTurnRight = new int[] { Keys.PERIOD };
        this.bindCyclePrevious = new int[] { Keys.Q };
        this.bindCycleNext = new int[] { Keys.F };
        this.bindLevelUp = new int[] { Keys.PAGE_UP };
        this.bindLevelDown = new int[] { Keys.PAGE_DOWN };

        // Talk Bindings
        this.bindTalkUp = new int[] { Keys.UP };
        this.bindTalkDown = new int[] { Keys.DOWN };
        this.bindTalkLeft = new int[] { Keys.LEFT };
        this.bindTalkRight = new int[] { Keys.RIGHT };
        this.bindTalkSay = new int[] { Keys.ENTER };
        this.bindPageBack = new int[] { Keys.LEFT };
        this.bindPageForward = new int[] { Keys.RIGHT };

        // Music Bindings
        this.bindPlayInstrument = new int[] { Keys.B };
        this.bindSongbook = new int[] { Keys.N };
        this.bindLeaveInstrument = new int[] { Keys.ESCAPE };
        this.bindNoteC = new int[] { Keys.A };
        this.bindNoteCSharp = new int[] { Keys.W };
        this.bindNoteD = new int[] { Keys.S };
        this.bindNoteDSharp = new int[] { Keys.E };
        this.bindNoteE = new int[] { Keys.D };
        this.bindNoteF = new int[] { Keys.F };
        this.bindNoteFSharp = new int[] { Keys.T };
        this.bindNoteG = new int[] { Keys.G };
        this.bindNoteGSharp = new int[] { Keys.Y };
        this.bindNoteA = new int[] { Keys.H };
        this.bindNoteASharp = new int[] { Keys.U };
        this.bindNoteB = new int[] { Keys.J };
        this.bindNoteHighC = new int[] { Keys.K };
        this.bindOctaveDown = new int[] { Keys.Z };
        this.bindOctaveUp = new int[] { Keys.X };
        this.bindSofter = new int[] { Keys.C };
        this.bindLouder = new int[] { Keys.V };

        // Editor Single Bindings
        this.bindToggleInspector = new int[] { Keys.I };
        this.bindFocusSelected = new int[] { Keys.F };
        this.bindDeleteSelected = new int[] { Keys.DELETE };

        // Editor Combo Bindings
        this.bindSave = new int[] { Keys.CONTROL_LEFT, Keys.S };
        this.bindUndo = new int[] { Keys.CONTROL_LEFT, Keys.Z };
        this.bindRedo = new int[] { Keys.CONTROL_LEFT, Keys.Y };
        this.bindDuplicate = new int[] { Keys.CONTROL_LEFT, Keys.D };
        this.bindOpenConsole = new int[] { Keys.CONTROL_LEFT, Keys.GRAVE };
    }
    public int[] bindOpenConsole;
}
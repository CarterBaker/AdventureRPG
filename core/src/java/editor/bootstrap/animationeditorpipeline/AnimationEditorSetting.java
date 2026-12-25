package editor.bootstrap.animationeditorpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

public class AnimationEditorSetting {

    /*
     * Every constant the animation editor pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Animation Editor Manager
    public static final String ANIMATION_EDITOR_STATUS_NOT_RECORDING = "Record is off: press Ctrl+R, then"
            + " pose; every bone you move is keyed at the playhead";
    public static final String ANIMATION_EDITOR_FIELD_RIG = "rig";
    public static final String ANIMATION_EDITOR_DEFAULT_RIG = "HumanoidRig";
    public static final String ANIMATION_EDITOR_FIELD_LOOP = "loop";
    public static final String ANIMATION_EDITOR_FIELD_TRACKS = "tracks";
    public static final String ANIMATION_EDITOR_MESSAGE_CREATED = "Created ";
    public static final String ANIMATION_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String ANIMATION_EDITOR_MESSAGE_REVERTED = "Reverted ";
    public static final String ANIMATION_EDITOR_MESSAGE_DELETED = "Deleted ";
    public static final float ANIMATION_EDITOR_FRAME_RATE = 30f;
    public static final String ANIMATION_EDITOR_KEY_CLIP = "clip";
    public static final float ANIMATION_EDITOR_TIMELINE_MIN_SPAN = 1f;
    public static final String ANIMATION_EDITOR_STATUS_NO_CLIP = "No clip open: pick an animation"
            + " in the Palette, or File, New";
    public static final String ANIMATION_EDITOR_TIME_SEPARATOR = " / ";
    public static final String ANIMATION_EDITOR_TIME_SUFFIX = "s";
    public static final String ANIMATION_EDITOR_STATUS_PLAYING = "Playing";
    public static final String ANIMATION_EDITOR_STATUS_PAUSED = "Paused";
    public static final String ANIMATION_EDITOR_STATUS_NO_RIG = "This clip names no rig the engine knows";
    public static final String ANIMATION_EDITOR_STATUS_NO_CHARACTER = "No character is built on this clip's rig";
    public static final String ANIMATION_EDITOR_STATUS_POSE_HINT = "Drag a joint, or G R S for the bone picked;"
            + " X Y Z hold an axis, twice for the bone's own";
    public static final String ANIMATION_EDITOR_STATUS_RECORD_HINT = "Record is off (Ctrl+R)";
    public static final String ANIMATION_EDITOR_AXIS_OWN = " own";
    public static final int ANIMATION_EDITOR_CHAIN_POSED_LINKS = 2;

    // Animation Edit Branch
    public static final String ANIMATION_EDITOR_MESSAGE_REFUSED = "Not keyed: ";
    public static final String ANIMATION_EDITOR_FIELD_PARTS = "parts";
    public static final float ANIMATION_EDITOR_KEY_EPSILON = 0.0005f;

    // Animation Property Branch
    public static final String ANIMATION_EDITOR_KEY_BONE = "bone";
    public static final String ANIMATION_EDITOR_KEY_CHARACTER = "character";
    public static final String ANIMATION_EDITOR_KEY_LOOP = "loop";
    public static final float ANIMATION_EDITOR_SCALE_MIN = 0.01f;
    public static final String ANIMATION_EDITOR_KEY_ADD_KEY = "add_key";
    public static final String ANIMATION_EDITOR_KEY_DELETE_KEY = "delete_key";
    public static final String ANIMATION_EDITOR_KEY_PREVIOUS_KEY = "previous_key";
    public static final String ANIMATION_EDITOR_KEY_NEXT_KEY = "next_key";
    public static final String ANIMATION_EDITOR_KEY_KEY_EARLIER = "key_earlier";
    public static final String ANIMATION_EDITOR_KEY_KEY_LATER = "key_later";
    public static final String ANIMATION_EDITOR_KEY_KEY_POSE = "key_pose";
    public static final String ANIMATION_EDITOR_KEY_COPY_POSE = "copy_pose";
    public static final String ANIMATION_EDITOR_KEY_PASTE_POSE = "paste_pose";
    public static final String ANIMATION_EDITOR_KEY_MIRROR_POSE = "mirror_pose";
    public static final String ANIMATION_EDITOR_KEY_PASTE_MIRRORED = "paste_mirrored";
    public static final String ANIMATION_EDITOR_KEY_RECORD = "record";
    public static final String ANIMATION_EDITOR_KEY_GRAB = "pose_grab";
    public static final String ANIMATION_EDITOR_KEY_ROTATE = "pose_rotate";
    public static final String ANIMATION_EDITOR_KEY_SCALE = "pose_scale";
    public static final String ANIMATION_EDITOR_KEY_CLEAR_ROTATION = "clear_rotation";
    public static final String ANIMATION_EDITOR_KEY_CLEAR_POSITION = "clear_position";
    public static final String ANIMATION_EDITOR_KEY_CLEAR_SCALE = "clear_scale";
    public static final String ANIMATION_EDITOR_MESSAGE_POSE_COPIED = "Pose copied";
    public static final String ANIMATION_EDITOR_MESSAGE_NOTHING_COPIED = "No pose copied on this rig yet";
    public static final String ANIMATION_EDITOR_LEFT_SUFFIX = "_l";
    public static final String ANIMATION_EDITOR_RIGHT_SUFFIX = "_r";

    // Animation Row Branch
    public static final String ANIMATION_EDITOR_HEADER_CLIP = "Clip";
    public static final String ANIMATION_EDITOR_LABEL_CHARACTER = "Entity";
    public static final String ANIMATION_EDITOR_KEY_RIG = "clip_rig";
    public static final String ANIMATION_EDITOR_LABEL_RIG = "Rig";
    public static final String ANIMATION_EDITOR_KEY_LENGTH = "clip_length";
    public static final String ANIMATION_EDITOR_LABEL_LENGTH = "Length";
    public static final String ANIMATION_EDITOR_LABEL_LOOP = "Loops";
    public static final String ANIMATION_EDITOR_PALETTE_NO_CHARACTER =
            "No entity chosen: pick one in the Properties tab";
    public static final String ANIMATION_EDITOR_PALETTE_NO_ANIMATIONS =
            "No animations on this entity's rig yet: File, New";
    public static final String ANIMATION_EDITOR_HEADER_ROOT_FOLDER = "Animations";
    public static final String ANIMATION_EDITOR_HEADER_NO_KEY = "No key at ";
    public static final String ANIMATION_EDITOR_HEADER_KEY = "Key ";
    public static final String ANIMATION_EDITOR_KEY_AT = " at ";

    // Animation Editor Channel
    public static final String ANIMATION_EDITOR_LABEL_ROTATION = "Rotation";
    public static final float ANIMATION_EDITOR_ROTATION_STEP = 5f;
    public static final String ANIMATION_EDITOR_LABEL_POSITION = "Position";
    public static final float ANIMATION_EDITOR_POSITION_STEP = 0.005f;
    public static final String ANIMATION_EDITOR_LABEL_SCALE = "Scale";
    public static final float ANIMATION_EDITOR_SCALE_STEP = 0.05f;

    // Menus
    public static final String MENU_TOOLBAR = "editor/AnimationEditor/Toolbar";
    public static final int ENTRY_STATUS = 0;

    // Pose
    public static final String SHORTCUT_SNAP = "AnimationEditor/Snap";

    // Animation Editor Context
    public static final FileMenuTableStruct FILE_MENU_ANIMATION = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.AnimationEditorBranch")
            .with(FileMenuAction.NEW, "newClip")
            .with(FileMenuAction.SAVE, "saveClip")
            .with(FileMenuAction.REVERT, "revertClip")
            .with(FileMenuAction.DELETE, "deleteClip")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final String ANIMATION_PROPERTIES_TITLE = "Key";
    public static final CharacterViewTemplateStruct ANIMATION_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/AnimationEditor/animation_editor_header_row",
            "editor/AnimationEditor/animation_editor_item_row",
            "editor/AnimationEditor/animation_editor_item_row_selected",
            "editor/AnimationEditor/animation_editor_number_row",
            "editor/AnimationEditor/animation_editor_text_row",
            "editor/AnimationEditor/animation_editor_choice_row",
            "editor/AnimationEditor/animation_editor_action_row",
            null,
            "animation_editor_row_label",
            "animation_editor_row_value",
            "animation_editor_row_value_button",
            "animation_editor_row_decrease",
            "animation_editor_row_increase",
            "animation_editor_row_track",
            "animation_editor_row_knob",
            null,
            null,
            null);

    // Animation Editor Ghost System
    public static final int ANIMATION_EDITOR_GHOST_FRAMES = 3;
    public static final float ANIMATION_EDITOR_GHOST_WIDTH = 0.012f;
    public static final float[] ANIMATION_EDITOR_GHOST_BEFORE_COLOR = { 0.95f, 0.38f, 0.3f, 0.7f };
    public static final float[] ANIMATION_EDITOR_GHOST_AFTER_COLOR = { 0.36f, 0.85f, 0.42f, 0.7f };
    public static final int ANIMATION_EDITOR_PATH_SAMPLES = 120;
    public static final float ANIMATION_EDITOR_PATH_WIDTH = 0.004f;
    public static final float ANIMATION_EDITOR_PATH_KEY_SIZE = 0.012f;
    public static final float ANIMATION_EDITOR_PATH_PLAYHEAD_SIZE = 0.02f;
    public static final float[] ANIMATION_EDITOR_PATH_KEY_COLOR = { 1f, 0.8f, 0.2f, 1f };
    public static final float[] ANIMATION_EDITOR_PATH_PLAYHEAD_COLOR = { 1f, 1f, 1f, 1f };

    // Animation Editor Pose System
    public static final float ANIMATION_EDITOR_IK_REACH_MARGIN = 0.0005f;
    public static final float ANIMATION_EDITOR_IK_POLE_EPSILON = 0.000001f;
}

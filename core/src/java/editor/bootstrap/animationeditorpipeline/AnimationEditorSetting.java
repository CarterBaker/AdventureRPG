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
    public static final String ANIMATION_EDITOR_STATUS_NOT_RECORDING = "Record is off: press Record on the"
            + " Recorder, then pose; every bone you move is keyed at the playhead";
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
    public static final String ANIMATION_EDITOR_STATUS_NO_CLIP = "No clip open."
            + " Pick an animation in the Hierarchy or press New.";
    public static final String ANIMATION_EDITOR_TIME_SEPARATOR = " / ";
    public static final String ANIMATION_EDITOR_TIME_SUFFIX = "s";
    public static final String ANIMATION_EDITOR_STATUS_PLAYING = "Playing";
    public static final String ANIMATION_EDITOR_STATUS_PAUSED = "Paused";
    public static final String ANIMATION_EDITOR_STATUS_NO_RIG = "This clip names no rig the engine knows";
    public static final String ANIMATION_EDITOR_STATUS_NO_CHARACTER = "No character is built on this clip's rig";
    public static final String ANIMATION_EDITOR_STATUS_POSE_HINT = "Press Record, then drag a joint to pose its"
            + " bone, keyed at the playhead; X Y Z hold a turn to an axis, Ctrl snaps; drag off the joints to orbit";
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
    public static final String ANIMATION_EDITOR_MESSAGE_POSE_COPIED = "Pose copied";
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
    public static final String ANIMATION_EDITOR_LABEL_ADD_KEY = "Add Key";
    public static final String ANIMATION_EDITOR_HEADER_KEY = "Key ";
    public static final String ANIMATION_EDITOR_KEY_AT = " at ";
    public static final String ANIMATION_EDITOR_LABEL_DELETE_KEY = "Delete Key";
    public static final String ANIMATION_EDITOR_LABEL_KEY_EARLIER = "Key a Frame Earlier";
    public static final String ANIMATION_EDITOR_LABEL_KEY_LATER = "Key a Frame Later";
    public static final String ANIMATION_EDITOR_LABEL_PREVIOUS_KEY = "Previous Key";
    public static final String ANIMATION_EDITOR_LABEL_NEXT_KEY = "Next Key";
    public static final String ANIMATION_EDITOR_HEADER_POSE = "Whole Pose";
    public static final String ANIMATION_EDITOR_LABEL_KEY_POSE = "Key Pose";
    public static final String ANIMATION_EDITOR_LABEL_COPY_POSE = "Copy Pose";
    public static final String ANIMATION_EDITOR_LABEL_PASTE_POSE = "Paste Pose";
    public static final String ANIMATION_EDITOR_LABEL_MIRROR_POSE = "Mirror Pose";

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

    // Animation Editor Pose System
    public static final float ANIMATION_EDITOR_IK_REACH_MARGIN = 0.0005f;
    public static final float ANIMATION_EDITOR_IK_POLE_EPSILON = 0.000001f;
}

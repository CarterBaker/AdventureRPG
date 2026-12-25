package editor.bootstrap.charactereditorpipeline;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.input.Buttons;
import engine.input.Keys;

public class CharacterEditorSetting {

    /*
     * Every constant the character editor pipeline owns, the windows it runs in included: its manager, branches
     * and utilities first, then its runtime contexts.
     */

    // Mesh Topology
    public static final int TRIANGLE_CORNER_THIRD = 2;
    public static final int TRIANGLE_PREVIOUS_CORNER_STEP = 2;
    public static final int QUAD_OPPOSITE_CORNER_STEP = 2;
    public static final int QUAD_PREVIOUS_CORNER_STEP = 3;
    public static final int MANIFOLD_EDGE_FACE_COUNT = 2;

    // UV Layout
    public static final int UV_PAIR_SOURCE_U = 0;
    public static final int UV_PAIR_SOURCE_V = 1;
    public static final int UV_PAIR_TARGET_U = 2;
    public static final int UV_PAIR_TARGET_V = 3;
    public static final int UV_PAIR_FLOATS = 4;
    public static final float UV_MIRROR_FACTOR = 2f;

    // Character Editor Manager
    public static final float CHARACTER_VIEW_WEIGHT_RATIO = 0.5f;
    public static final String CHARACTER_EDITOR_PART_BODY = "body";
    public static final float CHARACTER_EDITOR_MESH_RADIUS_DEFAULT = 0.1f;
    public static final float CHARACTER_EDITOR_MESH_SNAP_DEFAULT = 0.005f;
    public static final float CHARACTER_EDITOR_PART_SIZE_DEFAULT = 0.1f;
    public static final String CHARACTER_EDITOR_FIELD_RACE = "race";
    public static final String CHARACTER_MODEL_MESSAGE_NOT_WRITTEN = "The model could not be written: ";
    public static final String CHARACTER_MODEL_MESSAGE_CREATED = "Made the model ";
    public static final String CHARACTER_MODEL_MESSAGE_BLANK =
            "Blank model: choose a root part (such as the Torso) in the Stamps tab and click in the Sculpt tab";
    public static final String CHARACTER_MODEL_MESSAGE_OPENED = "Opened the model ";
    public static final String CHARACTER_MODEL_MESSAGE_NOT_READ = "The model could not be read: ";
    public static final String CHARACTER_MODEL_MESSAGE_ROOT_ONLY =
            "A blank model starts from a root part, one that joins no host, such as the Torso";
    public static final String CHARACTER_STAMP_MESSAGE_PLACED = "Joined the part ";
    public static final String CHARACTER_MODEL_MESSAGE_IMPORT_MODEL = "Import takes an open model from the workspace";
    public static final String CHARACTER_MODEL_MESSAGE_IMPORTED = "Imported the model into the race ";
    public static final String CHARACTER_MODEL_MESSAGE_IMPORTED_WORN = "Imported the model as worn by the item ";
    public static final String CHARACTER_MODEL_MESSAGE_IMPORTED_ITEM = "Imported the painted model into the item ";
    public static final String CHARACTER_RIG_MESSAGE_OWN_RIG_PART =
            "Pick the layer of a hair style or a worn model on the character's own rig to give it a rig of its own";
    public static final String CHARACTER_HAIR_MESH_SUFFIX = "Mesh";
    public static final String CHARACTER_MODEL_FIELD_RIG = "rig";
    public static final String CHARACTER_EDITOR_MESSAGE_MESH_NOT_SAVED = "A mesh file could not be written";
    public static final String CHARACTER_RIG_MESSAGE_OWN_RIG =
            "Saved on a rig of its own, taken up once the editor starts again: ";
    public static final String CHARACTER_RIG_MESSAGE_NEW_MODEL_ONLY =
            "New Rig gives a workspace model with a body a rig of its own";
    public static final String CHARACTER_RIG_MESSAGE_OWN_RIG_ALREADY = "The model stands on a rig of its own already: ";
    public static final String CHARACTER_RIG_MESSAGE_NEW = "The model now stands on a rig of its own: ";
    public static final String CHARACTER_PAINT_MESSAGE_NOT_SAVED = "A painted map could not be written";
    public static final String CHARACTER_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String CHARACTER_EDITOR_MESSAGE_REVERTED = "Reverted ";
    public static final String CHARACTER_MODEL_MESSAGE_NOT_RACE =
            "A model is copied or removed as a file in the workspace, not here";
    public static final String CHARACTER_EDITOR_MESSAGE_COPIED = "Copied as ";
    public static final String CHARACTER_EDITOR_MESSAGE_DELETED = "Deleted ";
    public static final String CHARACTER_PAINT_KEY_COLOR = "paint_color";
    public static final String CHARACTER_PAINT_KEY_HSB = "paint_hsb";
    public static final String CHARACTER_RIG_KEY_BONE = "rig_bone";
    public static final String CHARACTER_EDITOR_KEY_BONE = "bone";
    public static final String CHARACTER_EDITOR_MESSAGE_POSE_PLAYING =
            "Sculpt strokes need a still pose: pick Bind or a struck pose under Pose, and turn Preview Springs off"
                    + " (Idle, Walk, Run and the springs move)";
    public static final String CHARACTER_EDITOR_MESSAGE_TOPOLOGY_SHAPE =
            "The topology changes only on the base shape: return to it under Shape Keys";
    public static final String CHARACTER_EDITOR_MESSAGE_UNDONE = "Undone";
    public static final String CHARACTER_EDITOR_MESSAGE_NOTHING_TO_UNDO = "Nothing to undo";
    public static final String CHARACTER_EDITOR_MESSAGE_REDONE = "Redone";
    public static final String CHARACTER_EDITOR_MESSAGE_NOTHING_TO_REDO = "Nothing to redo";
    public static final String CHARACTER_RIG_MESSAGE_NO_REGION = "Rig and weigh digits on the Hands or Feet layers";
    public static final String CHARACTER_RIG_MESSAGE_UNRIGGED = "Rig the digits first";
    public static final String CHARACTER_RIG_MESSAGE_HAIR_REGION = "Rig and weigh hair locks on the Hair layers";
    public static final String CHARACTER_RIG_MESSAGE_HAIR_OWN_RIG =
            "The hair stands on the character's own rig: give it Rig Of Its Own first, then start the editor again";
    public static final String CHARACTER_RIG_MESSAGE_HAIR_UNRIGGED = "Rig the hair locks first";
    public static final float CHARACTER_HAIR_LENGTH_UNIT = 0.01f;
    public static final String CHARACTER_HAIR_MESSAGE_NO_WORN = "The character wears no hair to take strands from";
    public static final float CHARACTER_HAIR_WIDTH_UNIT = 0.001f;
    public static final String CHARACTER_HAIR_MESSAGE_NO_GROOM = "No hair is open";
    public static final String CHARACTER_HAIR_DEFAULT_BONE = "head";
    public static final String CHARACTER_HAIR_MESSAGE_MADE = "Made the hair ";
    public static final String CHARACTER_HAIR_MESSAGE_NOT_WRITTEN = "The hair file could not be written: ";
    public static final String CHARACTER_HAIR_MESSAGE_OPENED = "Opened the hair ";
    public static final String CHARACTER_HAIR_MESSAGE_SAVED = "Saved the hair ";
    public static final String CHARACTER_HAIR_MESSAGE_REVERTED = "Reverted the hair ";
    public static final String CHARACTER_HAIR_MESSAGE_IMPORTED = "Imported the hair as the feature ";
    public static final String CHARACTER_RIG_MESSAGE_PREVIEW_ON = "Springs preview live in the pose chosen";
    public static final String CHARACTER_RIG_MESSAGE_PREVIEW_OFF = "Spring preview off, the bind pose held";
    public static final String CHARACTER_EDITOR_MESSAGE_MESH_NOT_REVERTED = "The mesh file could not be read";
    public static final float CHARACTER_EDITOR_MESH_RADIUS_WHEEL_FACTOR = 1.1f;
    public static final float CHARACTER_EDITOR_MESH_RADIUS_MIN = 0.005f;
    public static final float CHARACTER_EDITOR_MESH_RADIUS_MAX = 2f;
    public static final float CHARACTER_TOPOLOGY_DETAIL_UNIT = 0.001f;
    public static final String CHARACTER_EDITOR_STATUS_NO_TEMPLATE = "No character open."
            + " Pick an entity or a race in the Hierarchy.";
    public static final String CHARACTER_REGION_STATUS_NO_PART = "This character wears no ";
    public static final String CHARACTER_EDITOR_STATUS_TRANSFORM_HINT =
            "X Y Z hold to an axis, type a number, Ctrl snaps, click or "
            + "Enter confirms, right click or Esc cancels";
    public static final String CHARACTER_MODEL_MESSAGE_RACE_TABS =
            "Appearance and Equipment belong to a race: Import the model into one to set them";

    // Character Edit Branch
    public static final String CHARACTER_EDITOR_FIELD_APPEARANCE = "appearance";
    public static final String CHARACTER_EDITOR_FIELD_EQUIPMENT = "equipment";
    public static final String CHARACTER_EDITOR_FIELD_GENDERS = "genders";
    public static final String CHARACTER_EDITOR_FIELD_FEATURES = "features";
    public static final String CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS = "feature_variants";
    public static final String CHARACTER_EDITOR_FIELD_SHAPES = "shapes";
    public static final String CHARACTER_EDITOR_FIELD_SLIDERS = "sliders";
    public static final String CHARACTER_EDITOR_FIELD_PLAYER = "player";
    public static final String CHARACTER_EDITOR_FIELD_PLAYABLE = "playable";
    public static final String CHARACTER_EDITOR_FIELD_MIN = "min";
    public static final String CHARACTER_EDITOR_FIELD_MAX = "max";
    public static final String CHARACTER_EDITOR_FIELD_RANGES = "ranges";
    public static final String CHARACTER_EDITOR_FIELD_OVERLAYS = "overlays";
    public static final String CHARACTER_EDITOR_FIELD_DEFAULT = "default";
    public static final String CHARACTER_EDITOR_FIELD_COLORS = "colors";
    public static final float CHARACTER_EDITOR_COLOR_DEFAULT = 1f;
    public static final String CHARACTER_EDITOR_FIELD_PALETTES = "palettes";
    public static final String CHARACTER_EDITOR_FIELD_DETAILS = "details";
    public static final String CHARACTER_EDITOR_FIELD_LAYERS = "layers";
    public static final String CHARACTER_EDITOR_FIELD_LAYER_DETAIL = "detail";
    public static final String CHARACTER_EDITOR_FIELD_LABEL = "label";
    public static final String CHARACTER_EDITOR_FIELD_BUILD = "build";
    public static final String CHARACTER_EDITOR_FIELD_BONES = "bones";
    public static final String CHARACTER_EDITOR_FIELD_ANCHORS = "anchors";
    public static final String CHARACTER_EDITOR_FIELD_BOX_NAME = "name";
    public static final String CHARACTER_EDITOR_FIELD_HAND = "hand";
    public static final String CHARACTER_EDITOR_FIELD_BONE = "bone";
    public static final String CHARACTER_EDITOR_FIELD_HOLD = "hold";

    // Character Property Branch
    public static final String CHARACTER_EDITOR_KEY_ANCHOR = "anchor";
    public static final String CHARACTER_EDITOR_KEY_THIN = "thin";
    public static final String CHARACTER_EDITOR_KEY_HEAVY = "heavy";
    public static final String CHARACTER_EDITOR_KEY_DETAIL = "detail";
    public static final String CHARACTER_EDITOR_KEY_SHAPE = "shape";
    public static final String CHARACTER_EDITOR_KEY_SHAPE_MIN = "shape_min";
    public static final String CHARACTER_EDITOR_KEY_SHAPE_MAX = "shape_max";
    public static final String CHARACTER_EDITOR_KEY_BLINK = "blink";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT = "weight";
    public static final String CHARACTER_EDITOR_KEY_HEAD = "head";
    public static final String CHARACTER_EDITOR_KEY_GIRTH = "girth";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_POSITION = "anchor_position";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_ROTATION = "anchor_rotation";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_SIZE = "anchor_size";
    public static final String CHARACTER_EDITOR_FIELD_THIN = "thin";
    public static final String CHARACTER_EDITOR_FIELD_HEAVY = "heavy";
    public static final String CHARACTER_EDITOR_FIELD_POSITION = "position";
    public static final String CHARACTER_EDITOR_FIELD_ROTATION = "rotation";
    public static final String CHARACTER_EDITOR_FIELD_SIZE = "size";
    public static final float CHARACTER_EDITOR_DETAIL_MIN = 0f;
    public static final float CHARACTER_EDITOR_DETAIL_MAX = 2f;
    public static final float CHARACTER_EDITOR_GIRTH_MIN = 0f;
    public static final float CHARACTER_EDITOR_GIRTH_MAX = 2f;
    public static final float CHARACTER_EDITOR_ANCHOR_SIZE_MIN = 0.01f;
    public static final float CHARACTER_EDITOR_COLOR_STEP = 0.02f;
    public static final float CHARACTER_EDITOR_BUILD_FACTOR_STEP = 0.05f;
    public static final float CHARACTER_EDITOR_WEIGHT_STEP = 0.1f;
    public static final float CHARACTER_EDITOR_DETAIL_STEP = 0.05f;
    public static final float CHARACTER_EDITOR_SHAPE_STEP = 0.05f;
    public static final float CHARACTER_EDITOR_HEAD_STEP = 0.05f;
    public static final float CHARACTER_EDITOR_GIRTH_STEP = 0.05f;
    public static final float CHARACTER_EDITOR_POSITION_STEP = 0.005f;
    public static final float CHARACTER_EDITOR_ROTATION_STEP = 5f;
    public static final float CHARACTER_EDITOR_SIZE_STEP = 0.01f;
    public static final float CHARACTER_EDITOR_BUILD_FACTOR_MIN = 0.1f;
    public static final float CHARACTER_EDITOR_BUILD_FACTOR_MAX = 3f;
    public static final String CHARACTER_EDITOR_KEY_POSE = "pose";
    public static final String CHARACTER_EDITOR_KEY_SIDE = "side";
    public static final String CHARACTER_EDITOR_KEY_GENDER = "gender";
    public static final String CHARACTER_EDITOR_KEY_PLAYABLE = "playable";
    public static final String CHARACTER_EDITOR_KEY_OFFERED = "offered";
    public static final String CHARACTER_EDITOR_KEY_OVERLAY_STYLE = "overlay_style";
    public static final String CHARACTER_EDITOR_KEY_FEATURE = "feature";
    public static final String CHARACTER_EDITOR_KEY_FEATURE_VARIANT = "feature_variant";
    public static final String CHARACTER_EDITOR_KEY_GEAR = "gear";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_BOX = "anchor_box";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_BONE = "anchor_bone";
    public static final String CHARACTER_EDITOR_KEY_ANCHOR_HOLD = "anchor_hold";
    public static final String CHARACTER_EDITOR_OFFERED_SEPARATOR = "/";
    public static final String CHARACTER_EDITOR_SWITCH_ON = "On";
    public static final String CHARACTER_EDITOR_SWITCH_OFF = "Off";
    public static final String CHARACTER_EDITOR_TONE_DEFAULT = "Default";
    public static final String CHARACTER_EDITOR_VARIANT_DEFAULT_SUFFIX = " (feature default)";
    public static final String CHARACTER_EDITOR_FEATURE_DEFAULT_SUFFIX = " (race default)";
    public static final float CHARACTER_EDITOR_ANCHOR_SIZE_DEFAULT = 0.2f;
    public static final String CHARACTER_EDITOR_KEY_ADD_ANCHOR = "add_anchor";
    public static final String CHARACTER_EDITOR_KEY_DUPLICATE_ANCHOR = "duplicate_anchor";
    public static final String CHARACTER_EDITOR_KEY_REMOVE_ANCHOR = "remove_anchor";

    // Character Row Branch
    public static final String CHARACTER_EDITOR_HEADER_PREVIEW = "Preview";
    public static final String CHARACTER_EDITOR_LABEL_GENDER = "Gender";
    public static final String CHARACTER_EDITOR_LABEL_POSE = "Pose";
    public static final String CHARACTER_EDITOR_LABEL_SIDE = "Side";
    public static final String CHARACTER_EDITOR_HEADER_CREATOR = "Creator";
    public static final String CHARACTER_EDITOR_LABEL_PLAYABLE = "Playable";
    public static final String CHARACTER_EDITOR_HEADER_NO_APPEARANCE = "No appearance block";
    public static final String CHARACTER_EDITOR_HEADER_FEATURES = "Features";
    public static final String CHARACTER_EDITOR_LABEL_VARIANT_SUFFIX = "_variant";
    public static final String CHARACTER_EDITOR_HEADER_OVERLAYS = "Marks";
    public static final String CHARACTER_EDITOR_LABEL_OVERLAY_AMOUNT = "Amount";
    public static final String CHARACTER_EDITOR_HEADER_BONES = "Bones";
    public static final String CHARACTER_EDITOR_HEADER_GEAR = "Gear";
    public static final String CHARACTER_EDITOR_HEADER_ANCHORS = "Anchors";
    public static final String CHARACTER_VIEW_PAIR_SEPARATOR = "  :  ";
    public static final String CHARACTER_EDITOR_LABEL_TONE = "Tone Worn";
    public static final String CHARACTER_EDITOR_LABEL_TONE_PREFIX = "Tone ";
    public static final String CHARACTER_EDITOR_LABEL_ADD_TONE = "Add Tone";
    public static final String CHARACTER_EDITOR_LABEL_REMOVE_TONE = "Remove Tone";
    public static final String CHARACTER_EDITOR_HEADER_DETAILS = "Details";
    public static final String CHARACTER_EDITOR_LABEL_BLINK = "Blink";
    public static final String CHARACTER_EDITOR_HEADER_PREVIEW_BODY = "Preview Body";
    public static final String CHARACTER_EDITOR_LABEL_WEIGHT = "Weight";
    public static final String CHARACTER_EDITOR_LABEL_HEAD = "Head";
    public static final String[] CHARACTER_VIEW_CHANNEL_LABELS = { "Red", "Green", "Blue" };
    public static final String CHARACTER_EDITOR_HEADER_BUILD_CURVE = "Build Curve";
    public static final String CHARACTER_EDITOR_LABEL_THIN = "Thin";
    public static final String CHARACTER_EDITOR_LABEL_HEAVY = "Heavy";
    public static final String CHARACTER_EDITOR_LABEL_GIRTH = "Girth";
    public static final String CHARACTER_EDITOR_HEADER_ANCHOR = "Anchor";
    public static final String CHARACTER_EDITOR_LABEL_ADD_ANCHOR = "Add Anchor";
    public static final String CHARACTER_EDITOR_LABEL_DUPLICATE_ANCHOR = "Duplicate Anchor";
    public static final String CHARACTER_EDITOR_LABEL_REMOVE_ANCHOR = "Remove Anchor";
    public static final String CHARACTER_EDITOR_LABEL_BOX = "Box";
    public static final String CHARACTER_EDITOR_LABEL_BONE = "Bone";
    public static final String CHARACTER_EDITOR_LABEL_HOLD = "Held";
    public static final String CHARACTER_EDITOR_LABEL_POSITION = "Position";
    public static final String CHARACTER_EDITOR_LABEL_ROTATION = "Rotation";
    public static final String CHARACTER_EDITOR_LABEL_SIZE = "Size";
    public static final String CHARACTER_VIEW_LABEL_SPACE = " ";
    public static final String CHARACTER_EDITOR_LABEL_SHAPE_PLAYER = "Player";

    // Character History Branch
    public static final int CHARACTER_MESH_HISTORY_MAX_STEPS = 64;

    // Character Mesh Branch
    public static final String CHARACTER_EDITOR_SHAPE_NAME_PREFIX = "shape_";
    public static final String CHARACTER_EDITOR_MESSAGE_MESH_EMPTY = "A mesh needs at least one face";
    public static final String CHARACTER_EDITOR_MESSAGE_MESH_LIMIT = "That edit would pass the mesh vertex limit";

    // Character Model Branch
    public static final String MODEL_USER_DIRECTORY = "Models";
    public static final String MODEL_MESSAGE_NO_MESH = "Open a character's mesh first";
    public static final String MODEL_MESSAGE_EXPORTED = "Exported ";
    public static final String MODEL_MESSAGE_EXPORT_FAILED = "The model could not be written to ";
    public static final String GLTF_FILE_EXTENSION = "glb";
    public static final String MODEL_MESSAGE_REFUSED = "Import refused: ";
    public static final String MODEL_MESSAGE_BONES_ADDED = " bones added to the rig. Run Import again";
    public static final String MODEL_UNNAMED_MATERIAL = "(unnamed)";
    public static final String MODEL_MESSAGE_IMPORTED = "Imported ";
    public static final String MODEL_MESSAGE_IMPORTED_QUADS = " quads from ";

    // Character Workspace Branch
    public static final String CHARACTER_WORKSPACE_DIRECTORY = "Characters";
    public static final String CHARACTER_WORKSPACE_PREFIX = "workspace/";
    public static final String CHARACTER_MODEL_FIELD_GEOMETRY = "mesh";
    public static final String CHARACTER_MODEL_FIELD_VAO = "vao";
    public static final String CHARACTER_MODEL_MESSAGE_NO_RACE =
            "Neither a race nor an animation tree stands on the rig to preview the model with: ";
    public static final String CHARACTER_MODEL_FIELD_GENDERS = "genders";
    public static final String CHARACTER_MODEL_FIELD_SPECIES = "species";
    public static final String CHARACTER_MODEL_FIELD_EQUIPMENT = "equipment";
    public static final String CHARACTER_MODEL_FIELD_APPEARANCE = "appearance";
    public static final String[] CHARACTER_MODEL_LOOK_FIELDS = { "head_bone", "colors", "palettes", "details" };
    public static final String CHARACTER_MODEL_FIELD_MATERIAL = "material";
    public static final String CHARACTER_MODEL_STANDALONE_MATERIAL = "characters/StandardCharacterMaterial";
    public static final String CHARACTER_MODEL_STANDALONE_SPECIES = "Human";
    public static final String CHARACTER_MODEL_FIELD_ANIMATION_TREE = "animation_tree";
    public static final String CHARACTER_MODEL_FIELD_MESH = "mesh";
    public static final String[] CHARACTER_MODEL_GENDER_FIELDS = { "rig", "material", "animation_tree" };
    public static final String CHARACTER_MODEL_IMPORT_FOLDER = "characters/";
    public static final String CHARACTER_RIG_REST_CLIP_SUFFIX = "Rest";
    public static final String CHARACTER_RIG_REST_TREE_SUFFIX = "AnimationTree";
    public static final String CHARACTER_RIG_FIELD_SLIDERS = "sliders";
    public static final String CHARACTER_RIG_FIELD_FOLLOWS = "follows";
    public static final String CHARACTER_RIG_NEW_SUFFIX = "Rig";
    public static final int CHARACTER_FREE_NAME_FIRST_NUMBER = 2;
    public static final float[] CHARACTER_RIG_REST_KEY_TIMES = { 0f, 1f };
    public static final String CHARACTER_RIG_FIELD_LOOP = "loop";
    public static final String CHARACTER_RIG_FIELD_TRACKS = "tracks";
    public static final String CHARACTER_RIG_FIELD_CLIP = "clip";
    public static final String CHARACTER_RIG_REST_NODE = "idle";
    public static final String CHARACTER_RIG_REST_LAYER = "base";
    public static final String CHARACTER_RIG_FIELD_NODES = "nodes";
    public static final String CHARACTER_RIG_FIELD_DEFAULT = "default";
    public static final String CHARACTER_RIG_FIELD_LAYERS = "layers";
    public static final String CHARACTER_ITEM_IMPORT_FOLDER = "items/painted/";
    public static final String CHARACTER_WORN_IMPORT_FOLDER = "worn/";
    public static final String CHARACTER_MODEL_FIELD_PLAYABLE = "playable";

    // Character Selection Branch
    public static final int CHARACTER_LOOP_VALENCE = 4;
    public static final float CHARACTER_MESH_BONE_SELECT_WEIGHT = 0.25f;
    public static final String CHARACTER_EDITOR_MESSAGE_HIDE_NONE = "Nothing to hide";
    public static final String CHARACTER_EDITOR_MESSAGE_HIDE_ALL = "Something must stay shown: Reveal shows it all";
    public static final float CHARACTER_MESH_MIRROR_REACH = 0.003f;
    public static final float CHARACTER_MESH_CENTER_TOLERANCE = 0.001f;

    // Character Weight Branch
    public static final String CHARACTER_RIG_MESSAGE_WEIGHED = " vertices weighed onto the digits";
    public static final float CHARACTER_HAIR_LOCK_MIN_LENGTH = 0.15f;
    public static final String CHARACTER_RIG_MESSAGE_HAIR_WEIGHED = " hair vertices weighed onto the locks";
    public static final float CHARACTER_HAIR_WEIGHT_ROOT = 0.03f;
    public static final float CHARACTER_MESH_WEIGHT_EPSILON = 0.0001f;
    public static final float CHARACTER_HAIR_WEIGHT_BLEND = 0.03f;
    public static final float CHARACTER_WEIGHT_SEGMENT_REACH_MIN = -0.5f;
    public static final float CHARACTER_WEIGHT_SEGMENT_REACH_MAX = 1.5f;
    public static final float CHARACTER_RIG_WEIGHT_BALL_BLEND = 0.25f;
    public static final float CHARACTER_RIG_WEIGHT_BLEND = 0.05f;
    public static final float CHARACTER_RIG_WEIGHT_PALM_REACH = 0.022f;
    public static final float CHARACTER_RIG_WEIGHT_PALM_SHARE = 0.6f;
    public static final float CHARACTER_SYMMETRY_HALF = 0.5f;

    // Character Sculpt Branch
    public static final float CHARACTER_MESH_SPAN_EPSILON = 0.0001f;
    public static final String CHARACTER_EDITOR_MESSAGE_FLAT_SELECTION = "The selection has no size on that axis";
    public static final String CHARACTER_EDITOR_MESSAGE_NOTHING_TO_EXTRUDE = "Select faces or edges to extrude";
    public static final String CHARACTER_EDITOR_MESSAGE_NO_FACES = "Select whole faces first";
    public static final String CHARACTER_EDITOR_MESSAGE_FACE_VERTICES = "Select 3 or 4 vertices to make a face";
    public static final String CHARACTER_EDITOR_MESSAGE_FACE_FLAT = "Those vertices lie on one line";
    public static final int CHARACTER_FACE_SECOND_FROM_END = 2;
    public static final int CHARACTER_MERGE_MIN_VERTICES = 2;
    public static final String CHARACTER_EDITOR_MESSAGE_MERGE_VERTICES = "Select 2 or more vertices to merge";

    // Character Reshape Branch
    public static final String CHARACTER_EDITOR_MESSAGE_NO_BEVEL =
            "Select edges with a face on each side, and run them into each other or to a corner";
    public static final String CHARACTER_EDITOR_MESSAGE_NO_SLIDE = "Select an edge loop to slide";
    public static final float CHARACTER_RESHAPE_SHARP_LIMIT = 0.5f;
    public static final int CHARACTER_BEVEL_CAP_EDGES = 3;

    // Character Bridge Branch
    public static final String CHARACTER_EDITOR_MESSAGE_NO_BRIDGE =
            "Select two open edges, or two patches of faces, to bridge";
    public static final int CHARACTER_BRIDGE_PAIR = 2;
    public static final int CHARACTER_BEVEL_END_FACES = 3;
    public static final float CHARACTER_RESHAPE_EPSILON = 1.0e-6f;
    public static final float CHARACTER_RESHAPE_REACH_LIMIT = 0.98f;
    public static final float CHARACTER_RESHAPE_SINE_MIN = 0.3f;
    public static final int CHARACTER_RESHAPE_CROWDED = -2;

    // Character Shape Branch
    public static final float CHARACTER_SCULPT_DRAW_RATE = 0.1f;
    public static final float CHARACTER_SCULPT_INFLATE_RATE = 0.1f;
    public static final float CHARACTER_SCULPT_SMOOTH_RATE = 0.5f;
    public static final float CHARACTER_SCULPT_PINCH_RATE = 0.2f;
    public static final float CHARACTER_SCULPT_CREASE_PINCH_RATE = 0.25f;
    public static final float CHARACTER_SCULPT_CREASE_RATE = 0.06f;
    public static final float CHARACTER_SCULPT_RELAX_RATE = 0.5f;
    public static final float CHARACTER_SCULPT_FLATTEN_RATE = 0.5f;
    public static final float CHARACTER_SCULPT_CLAY_LIFT = 0.15f;
    public static final float CHARACTER_SCULPT_CLAY_RATE = 0.5f;

    // Character Mask Branch
    public static final float CHARACTER_MASK_SMOOTH_RATE = 0.5f;

    // Character Topology Branch
    public static final int CHARACTER_TOPOLOGY_LATTICE = 3;
    public static final float CHARACTER_TOPOLOGY_FACE_COVERAGE = 0.2f;
    public static final float CHARACTER_TOPOLOGY_MERGE_BELOW = 0.75f;
    public static final float CHARACTER_TOPOLOGY_SPLIT_ABOVE = 1.5f;
    public static final String CHARACTER_TOPOLOGY_MESSAGE_TRIANGLE =
            "The stroke would split a triangle, which only quads take: join it into quads first";
    public static final int CHARACTER_TOPOLOGY_GROW_SPLIT_EDGES = 2;
    public static final int CHARACTER_TOPOLOGY_MASK_FULL = 0b1111;
    public static final int[] CHARACTER_TOPOLOGY_TEMPLATE_FULL = {
            0, 0, 1, 0, 1, 1, 0, 1,
            1, 0, 2, 0, 2, 1, 1, 1,
            2, 0, 3, 0, 3, 1, 2, 1,
            0, 1, 1, 1, 1, 2, 0, 2,
            1, 1, 2, 1, 2, 2, 1, 2,
            2, 1, 3, 1, 3, 2, 2, 2,
            0, 2, 1, 2, 1, 3, 0, 3,
            1, 2, 2, 2, 2, 3, 1, 3,
            2, 2, 3, 2, 3, 3, 2, 3 };
    public static final int CHARACTER_TOPOLOGY_MASK_SIDE = 0b0001;
    public static final int[] CHARACTER_TOPOLOGY_TEMPLATE_SIDE = {
            0, 0, 1, 0, 1, 1, 0, 3,
            1, 0, 2, 0, 2, 1, 1, 1,
            2, 0, 3, 0, 3, 3, 2, 1,
            1, 1, 2, 1, 3, 3, 0, 3 };
    public static final int CHARACTER_TOPOLOGY_MASK_CORNER = 0b0011;
    public static final int[] CHARACTER_TOPOLOGY_TEMPLATE_CORNER = {
            0, 0, 1, 0, 1, 1, 0, 3,
            1, 0, 2, 0, 2, 1, 1, 1,
            2, 0, 3, 0, 3, 1, 2, 1,
            2, 1, 3, 1, 3, 2, 2, 2,
            1, 1, 2, 1, 2, 2, 0, 3,
            2, 2, 3, 2, 3, 3, 0, 3 };
    public static final int[] CHARACTER_TOPOLOGY_TEMPLATE_STRIP = {
            0, 0, 1, 0, 1, 3, 0, 3,
            1, 0, 2, 0, 2, 3, 1, 3,
            2, 0, 3, 0, 3, 3, 2, 3 };
    public static final int CHARACTER_TOPOLOGY_MASK_STRIP = 0b0101;
    public static final int CHARACTER_TOPOLOGY_REDUCE_MAX = 16;
    public static final float CHARACTER_TOPOLOGY_REDUCE_SHARE = 0.25f;
    public static final int CHARACTER_TOPOLOGY_COLLAPSE_SHARED_FACES = 2;
    public static final int CHARACTER_TOPOLOGY_DOUBLET_FACES = 2;
    public static final float CHARACTER_TOPOLOGY_AREA_SHARE_MIN = 0.1f;
    public static final float CHARACTER_TOPOLOGY_FLIP_COSINE = 0.2f;

    // Character Edge Branch
    public static final String CHARACTER_TOPOLOGY_MESSAGE_FLIPPED = "Edge flipped";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_OPEN_EDGE = "That edge needs exactly two faces beside it";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_SEAM =
            "A UV seam keeps its faces in separate islands: Clear Seam on it first";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_WINDING =
            "The faces beside that edge wind opposite ways: Flip Faces on one of them first";
    public static final int CHARACTER_TOPOLOGY_SHARED_EDGE_CORNERS = 2;
    public static final String CHARACTER_TOPOLOGY_MESSAGE_JOINED = "Those corners are joined already";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_RING_TRIANGLE = "Loop Cut runs through quads, not triangles";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_CUT = " faces cut";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_DISSOLVED = " edges dissolved";
    public static final int CHARACTER_TOPOLOGY_LOOP_CLOSED = 0;
    public static final int CHARACTER_TOPOLOGY_LOOP_POLE = 2;
    public static final String CHARACTER_TOPOLOGY_MESSAGE_POLE =
            "That loop meets a pole or a triangle: Dissolve Loop takes a loop that closes or runs to an open edge";
    public static final int CHARACTER_TOPOLOGY_BOUNDARY_REGULAR_FACES = 2;
    public static final int CHARACTER_TOPOLOGY_LOOP_OPEN = 1;
    public static final float CHARACTER_TOPOLOGY_MERGE_DISTANCE = 0.0001f;
    public static final String CHARACTER_TOPOLOGY_MESSAGE_MERGED_NONE = "No vertices stand within the merge distance";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_MERGED = " vertices merged by distance";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_FACES_FLIPPED = " faces flipped";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_TRIANGULATE_NONE = "Select whole quads to split";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_TRIANGULATED = " quads split into triangles";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_JOIN_NONE =
            "Select pairs of triangles that share an edge, a texture and a zone";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_JOINED_TRIANGLES = " triangle pairs joined into quads";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_DEGENERATE_NONE = "No degenerate faces";
    public static final String CHARACTER_TOPOLOGY_MESSAGE_DEGENERATE = " degenerate faces deleted";
    public static final float CHARACTER_TOPOLOGY_AREA_EPSILON = 1.0e-12f;
    public static final String CHARACTER_TOPOLOGY_MESSAGE_SELECTED = " vertices selected";
    public static final String CHARACTER_TOPOLOGY_LABEL_QUADS = " quads";
    public static final String CHARACTER_TOPOLOGY_LABEL_TRIANGLES = " triangles";
    public static final String CHARACTER_TOPOLOGY_LABEL_POLES = " poles";
    public static final long CHARACTER_TOPOLOGY_FACE_MASK = 0xFFFFFFFFL;

    // Character Groom Branch
    public static final String CHARACTER_HAIR_WORKSPACE_DIRECTORY = "Hair";
    public static final String CHARACTER_HAIR_EXPORT_FOLDER = "Hair";
    public static final String CHARACTER_HAIR_MESSAGE_OUTSIDE = "Open takes a hair from the workspace's Hair folder";
    public static final String CHARACTER_HAIR_MESSAGE_NOT_READ = "The hair file could not be read: ";
    public static final String CHARACTER_HAIR_FIELD_RIG = "rig";
    public static final String CHARACTER_HAIR_FIELD_SOURCE = "source";
    public static final String CHARACTER_HAIR_FIELD_STRANDS = "strands";
    public static final String CHARACTER_HAIR_FIELD_TEXTURE = "texture";
    public static final String CHARACTER_HAIR_FIELD_BONE = "bone";
    public static final String CHARACTER_HAIR_FIELD_WIDTH = "width";
    public static final String CHARACTER_HAIR_FIELD_TAPER = "taper";
    public static final String CHARACTER_HAIR_FIELD_NORMAL = "normal";
    public static final String CHARACTER_HAIR_FIELD_POINTS = "points";
    public static final float CHARACTER_HAIR_TAPER_DEFAULT = 0.35f;
    public static final int CHARACTER_HAIR_HISTORY_MAX = 64;
    public static final float CHARACTER_HAIR_POINT_SPACING = 0.01f;
    public static final int CHARACTER_HAIR_MIN_POINTS = 2;
    public static final float CHARACTER_HAIR_ROOT_LIFT = 0.001f;
    public static final float CHARACTER_HAIR_TWIN_REACH = 0.005f;
    public static final float CHARACTER_HAIR_SMOOTH_RATE = 0.5f;
    public static final float CHARACTER_HAIR_EPSILON = 1.0e-6f;
    public static final float CHARACTER_HAIR_GROW_RATE = 0.004f;
    public static final float CHARACTER_HAIR_SEGMENT_MIN = 0.001f;
    public static final String CHARACTER_HAIR_MESSAGE_NO_SELECTION = "Select strands first";
    public static final String CHARACTER_HAIR_MESSAGE_DELETED = " strands deleted";
    public static final String CHARACTER_HAIR_MESSAGE_FROM_WORN = " strands taken from the hair worn";
    public static final String CHARACTER_HAIR_MESSAGE_NO_STRANDS = "The hair has no strands to export";
    public static final String CHARACTER_HAIR_MESSAGE_EXPORTED = "Exported the hair's cards to ";
    public static final String CHARACTER_HAIR_FIELD_MESH = "mesh";
    public static final float[] CHARACTER_HAIR_CARD_U = { 0f, 0.5f, 1f };
    public static final String CHARACTER_HAIR_SLOT = "hair";
    public static final String CHARACTER_HAIR_FIELD_SLOT = "slot";
    public static final String CHARACTER_HAIR_DEFAULT_FEATURE_FOLDER = "humanoid/hair/";
    public static final String CHARACTER_HAIR_MESSAGE_NOT_EXPORT = "Import takes a hair exported to Exports/Hair";
    public static final String CHARACTER_HAIR_RIG_FOLDER = "hair/";
    public static final String CHARACTER_HAIR_NAME_NEW = "NewHair";
    public static final String CHARACTER_HAIR_HEADER_NO_GROOM = "Draw or Place starts a hair";
    public static final String CHARACTER_HAIR_LABEL_STRANDS = " strands";
    public static final String CHARACTER_HAIR_LABEL_SELECTED = " selected";
    public static final String CHARACTER_HAIR_KEY_MATERIAL = "hair_material";
    public static final String CHARACTER_HAIR_LABEL_MATERIAL = "Material";
    public static final String CHARACTER_HAIR_HEADER_SELECTED = "Selected Strands";
    public static final String CHARACTER_HAIR_KEY_WIDTH = "hair_width";
    public static final String CHARACTER_HAIR_LABEL_WIDTH = "Width (mm)";
    public static final String CHARACTER_HAIR_KEY_TAPER = "hair_taper";
    public static final String CHARACTER_HAIR_LABEL_TAPER = "Taper";
    public static final String CHARACTER_HAIR_KEY_PREFIX = "hair_";
    public static final float CHARACTER_HAIR_WIDTH_STEP = 0.5f;
    public static final float CHARACTER_HAIR_TAPER_STEP = 0.05f;
    public static final String CHARACTER_HAIR_KEY_FROM_WORN = "hair_from_worn";
    public static final String CHARACTER_HAIR_KEY_SELECT_ALL = "hair_select_all";
    public static final String CHARACTER_HAIR_KEY_SELECT_NONE = "hair_select_none";
    public static final String CHARACTER_HAIR_KEY_SELECT_INVERT = "hair_select_invert";
    public static final String CHARACTER_HAIR_KEY_DELETE = "hair_delete";
    public static final String CHARACTER_HAIR_DEFAULT_TEXTURE = "characters/standard/Hair";

    // Character Symmetry Branch
    public static final int CHARACTER_SYMMETRY_SIDE_KEPT = 1;
    public static final int CHARACTER_SYMMETRY_SIDE_REMOVED = -1;
    public static final int CHARACTER_SYMMETRY_SIDE_CENTRE = 0;
    public static final float CHARACTER_SYMMETRY_BONE_REACH = 0.02f;
    public static final float CHARACTER_SYMMETRY_AXIS_SPREAD_MIN = 0.0001f;
    public static final float CHARACTER_SYMMETRY_DOUBLE_ANGLE = 2f;
    public static final float CHARACTER_SYMMETRY_AXIS_WELD = 0.01f;
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRIZED = "Symmetrized ";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_SEPARATOR = ": ";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_FACES = " faces, ";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_CUT = " edges cut at the centre, ";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_LAID = " vertices laid on it";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_OVERLAP_START = ", ";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_OVERLAP =
            " UV islands mirrored in place, with no twin island on the side removed to take";
    public static final String CHARACTER_EDITOR_MESSAGE_SYMMETRY_UNMATCHED =
            " bones off the centre have no twin, so the mirrored side weighs onto them too:"
                    + " Rig Hair Locks then Weigh Onto Locks give it chains of its own";

    // Character Command Branch
    public static final String COMMAND_MIRROR_BODY_LEFT = "mirrorbodyleft";
    public static final String COMMAND_MIRROR_BODY_RIGHT = "mirrorbodyright";
    public static final String COMMAND_MIRROR_HAIR_LEFT = "mirrorhairleft";
    public static final String COMMAND_MIRROR_HAIR_RIGHT = "mirrorhairright";
    public static final String COMMAND_MESSAGE_NO_CHARACTER_ACTION = "The character tabs have no action for command: ";
    public static final String COMMAND_MESSAGE_NO_PART_MESH =
            "No character is open in the character tabs, or it wears no mesh of its own for its ";

    // Character Rig Branch
    public static final long CHARACTER_RIG_SLIDER_SIGNATURE_PRIME = 1000003L;
    public static final String CHARACTER_RIG_FIELD_PARENT = "parent";
    public static final float CHARACTER_RIG_SIZE_MIN = 0.005f;
    public static final float CHARACTER_RIG_NEW_BONE_OFFSET = 0.1f;
    public static final float CHARACTER_RIG_NEW_BONE_SIZE = 0.08f;
    public static final String CHARACTER_RIG_MESSAGE_ADDED = "Added ";
    public static final String CHARACTER_RIG_MESSAGE_NO_DIGITS = "No new digits found under this region's bones";
    public static final String CHARACTER_RIG_MESSAGE_DIGITS =
            " digit bones added; weigh onto them with Weigh Onto Digits";
    public static final String CHARACTER_RIG_MESSAGE_NO_HAIR = "No new hair locks long enough for spring bones";
    public static final String CHARACTER_RIG_FIELD_SPRINGS = "springs";
    public static final String CHARACTER_RIG_MESSAGE_HAIR =
            " hair locks rigged on spring chains; weigh onto them with Weigh Onto Locks";
    public static final String CHARACTER_HAIR_LOCK_PREFIX = "hair_";
    public static final float CHARACTER_HAIR_LOCK_RADIUS = 0.045f;
    public static final String CHARACTER_RIG_DIGIT_SEPARATOR = "_";
    public static final String CHARACTER_RIG_MESSAGE_SPRING_NONE =
            "Pick a bone with a chain of single children below it, in no spring chain or IK handle yet";
    public static final String CHARACTER_RIG_MESSAGE_SPRING_ADDED = "Spring chain added: ";
    public static final String CHARACTER_RIG_MESSAGE_SPRING_FREE = "The selected bone is in no spring chain";
    public static final String CHARACTER_RIG_MESSAGE_SPRING_REMOVED = "Spring chain removed: ";
    public static final String CHARACTER_RIG_SPRING_SUFFIX = "_spring";
    public static final String CHARACTER_RIG_FIELD_IK = "ik";
    public static final String[] CHARACTER_RIG_SPRING_FIELDS = { "stiffness", "damping", "gravity", "drag", "radius" };
    public static final float[] CHARACTER_RIG_SPRING_DEFAULTS = {
            120f, 20f, 9.8f, 3f, AnimationSetting.RIG_SPRING_RADIUS_DEFAULT };
    public static final String CHARACTER_RIG_FIELD_COLLIDERS = "colliders";
    public static final float[] CHARACTER_RIG_SPRING_MAXIMA = {
            AnimationSetting.RIG_SPRING_STIFFNESS_MAX, AnimationSetting.RIG_SPRING_DAMPING_MAX,
            AnimationSetting.RIG_SPRING_GRAVITY_MAX, AnimationSetting.RIG_SPRING_DRAG_MAX,
            AnimationSetting.RIG_SPRING_RADIUS_MAX };
    public static final String CHARACTER_RIG_MESSAGE_IK_NONE =
            "Pick the bone a handle drags, two bones below a limb's root, that has none yet";
    public static final String CHARACTER_RIG_MESSAGE_IK_ADDED = " IK handles added";
    public static final String CHARACTER_RIG_MESSAGE_IK_REMOVED = " IK handles removed";
    public static final String CHARACTER_RIG_MESSAGE_PART_HELD = "A layer already holds the selected bone: ";
    public static final String CHARACTER_RIG_MESSAGE_PART_NAMED = "A layer of that name already exists: ";
    public static final String CHARACTER_RIG_FIELD_PARTS = "parts";
    public static final String CHARACTER_RIG_MESSAGE_PART_ADDED = "Added the layer ";
    public static final String CHARACTER_RIG_MESSAGE_PART_NONE = "No layer holds the selected bone";
    public static final String CHARACTER_RIG_MESSAGE_PART_REMOVED = "Removed the layer ";
    public static final float CHARACTER_RIG_IK_POLE_SCALE = 1000f;
    public static final String CHARACTER_RIG_IK_SUFFIX = "_ik";
    public static final String CHARACTER_RIG_FIELD_POLE = "pole";
    public static final float CHARACTER_RIG_IK_POLE_MIN = 0.002f;
    public static final String CHARACTER_MESH_BONE_SUFFIX_RIGHT = "_r";
    public static final String CHARACTER_RIG_NEW_BONE_NAME = "bone_";
    public static final String CHARACTER_MESH_BONE_SUFFIX_LEFT = "_l";
    public static final String CHARACTER_RIG_MESSAGE_LOADED_BONE = "Only bones added since the editor started can be"
            + " renamed or removed";
    public static final String CHARACTER_RIG_MESSAGE_REMOVED = "Removed ";
    public static final String CHARACTER_RIG_MESSAGE_NO_SIDE = "Every bone to mirror must end in _l or _r";
    public static final String CHARACTER_RIG_MESSAGE_MIRRORED = "Mirrored ";
    public static final String CHARACTER_RIG_MESSAGE_REFUSED = "Rig not applied: ";
    public static final String CHARACTER_RIG_MESSAGE_RESTART =
            "Changes to the bones loaded at the start take hold when the editor next starts";
    public static final String CHARACTER_RIG_MESSAGE_LEADER_BONE = "This bone is the character's: edit it on ";
    public static final String CHARACTER_RIG_MESSAGE_SHARED =
            "Every item shares this rig: give the model a rig of its own with New Rig For The Model first";

    // Character Collider Branch
    public static final String CHARACTER_RIG_FIELD_BONE = "bone";
    public static final String CHARACTER_RIG_FIELD_RADIUS = "radius";
    public static final float CHARACTER_RIG_COLLIDER_RADIUS_MIN = 0.002f;
    public static final String CHARACTER_RIG_FIELD_START = "start";
    public static final String CHARACTER_RIG_FIELD_OFFSET = "offset";
    public static final String CHARACTER_RIG_FIELD_END = "end";
    public static final String CHARACTER_RIG_FIELD_SHAPE = "shape";
    public static final String CHARACTER_RIG_MESSAGE_COLLIDER_FULL = "A rig carries at most "
            + AnimationSetting.RIG_COLLIDER_MAX + " colliders";
    public static final String CHARACTER_RIG_MESSAGE_COLLIDER_ADDED = "Collider added: ";
    public static final String CHARACTER_RIG_MESSAGE_COLLIDER_NONE = "The selected bone carries no collider";
    public static final String CHARACTER_RIG_MESSAGE_COLLIDER_REMOVED = "Collider removed: ";
    public static final float CHARACTER_RIG_COLLIDER_CENTRE_SHARE = 0.5f;
    public static final float CHARACTER_RIG_COLLIDER_WIDTH_SHARE = 0.5f;
    public static final String CHARACTER_RIG_COLLIDER_SUFFIX = "_collider";
    public static final int CHARACTER_RIG_COLLIDER_FIELD_RADIUS = 0;
    public static final int CHARACTER_RIG_COLLIDER_FIELD_END = 4;
    public static final int CHARACTER_RIG_COLLIDER_FIELD_START = 1;

    // Character Paint Branch
    public static final float[] CHARACTER_PAINT_COLOR_DEFAULT = { 1f, 1f, 1f };
    public static final String CHARACTER_PAINT_IMAGE_SEPARATOR = "/";
    public static final String CHARACTER_PAINT_LAYER_BASE = "Base";
    public static final String CHARACTER_PAINT_IMAGE_PREFIX = "paint/";
    public static final long CHARACTER_PAINT_PREVIEW_NANOS = 250_000_000L;
    public static final float CHARACTER_PAINT_AREA_EPSILON = 0.000001f;
    public static final float CHARACTER_PAINT_BLEED_PIXELS = 1.5f;
    public static final int CHARACTER_PAINT_MAX_LAYERS = 8;
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_FULL = "A map holds at most "
            + CHARACTER_PAINT_MAX_LAYERS + " layers";
    public static final String CHARACTER_PAINT_LAYER_NAME = "Layer ";
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_ADDED = "Layer added: ";
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_BASE = "The base layer is the image itself and stays";
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_REMOVED = "Layer removed: ";
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_END = "The layer already stands at that end of the stack";
    public static final String CHARACTER_PAINT_MESSAGE_LAYER_MOVED = "Layer moved: ";
    public static final String[] CHARACTER_PAINT_MAP_LABELS = {
            "Albedo", "Normal", "Height", "AO", "Metallic", "Roughness", "Tint" };
    public static final String[] CHARACTER_PAINT_MAP_ALIASES = {
            "albedo", "normal", "height", "ao", "metallic", "roughness", "tint" };
    public static final String[] CHARACTER_PAINT_MAP_SUFFIXES = { "A", "n", "h", "ao", "m", "rough", "tint" };
    public static final String CHARACTER_PAINT_SUFFIX_SEPARATOR = "_";
    public static final String CHARACTER_PAINT_EXTENSION_SEPARATOR = ".";

    // Character Paint Property Branch
    public static final String CHARACTER_PAINT_KEY_OPACITY = "paint_opacity";
    public static final String CHARACTER_PAINT_KEY_MAP_ITEM = "paint_map_item";
    public static final String CHARACTER_PAINT_KEY_MAP_SETTING = "paint_map_setting";
    public static final String CHARACTER_PAINT_KEY_MAP_GENERATE = "paint_map_generate";
    public static final String CHARACTER_PAINT_KEY_MAP_CLEAR = "paint_map_clear";
    public static final float CHARACTER_PAINT_COLOR_STEP = 0.02f;
    public static final float CHARACTER_PAINT_HSB_STEP = 0.01f;
    public static final float CHARACTER_PAINT_OPACITY_STEP = 0.05f;
    public static final int CHARACTER_PAINT_HSB_HUE = 0;
    public static final int CHARACTER_PAINT_HSB_SATURATION = 1;
    public static final int CHARACTER_PAINT_HSB_BRIGHTNESS = 2;

    // Character Bone Display Branch
    public static final String BONE_DISPLAY_HEADER = "Bone Display";
    public static final String BONE_DISPLAY_KEY_STYLE = "bone_display_style";
    public static final String BONE_DISPLAY_LABEL_STYLE = "Style";
    public static final String[] BONE_DISPLAY_COLOR_NAMES = {
            "Grey", "White", "Red", "Orange", "Yellow", "Green", "Teal", "Blue", "Violet", "Pink" };
    public static final float[][] BONE_DISPLAY_COLORS = {
            { 0.62f, 0.66f, 0.72f }, { 0.95f, 0.95f, 0.95f }, { 0.9f, 0.25f, 0.25f }, { 0.95f, 0.55f, 0.18f },
            { 0.95f, 0.85f, 0.25f }, { 0.35f, 0.8f, 0.35f }, { 0.25f, 0.75f, 0.75f }, { 0.35f, 0.55f, 0.95f },
            { 0.65f, 0.4f, 0.9f }, { 0.95f, 0.45f, 0.75f } };
    public static final float BONE_DISPLAY_ALPHA = 0.55f;

    // Character UV Branch
    public static final String UV_KEY_MARK_SEAM = "uv_mark_seam";
    public static final String UV_KEY_CLEAR_SEAM = "uv_clear_seam";
    public static final String UV_KEY_SEAMS_FROM_ISLANDS = "uv_seams_from_islands";
    public static final String UV_KEY_UNWRAP = "uv_unwrap";
    public static final String UV_KEY_PACK = "uv_pack";
    public static final String UV_KEY_AVERAGE_SCALE = "uv_average_scale";
    public static final String UV_KEY_STITCH = "uv_stitch";
    public static final String UV_KEY_PIN = "uv_pin";
    public static final String UV_KEY_UNPIN = "uv_unpin";
    public static final String UV_KEY_FLIP_U = "uv_flip_u";
    public static final String UV_KEY_FLIP_V = "uv_flip_v";
    public static final String UV_KEY_SELECT_ALL = "uv_select_all";
    public static final String UV_KEY_DESELECT_ALL = "uv_deselect_all";
    public static final String UV_KEY_INVERT = "uv_invert";
    public static final String UV_KEY_SELECT_LINKED = "uv_select_linked";
    public static final String UV_KEY_CENTER = "uv_center";
    public static final String UV_MESSAGE_NO_CORNERS = "Select UVs in the UV Editor first";
    public static final String UV_HEADER_SELECTED = "UVs selected: ";
    public static final String[] UV_CENTER_LABELS = { "U", "V" };
    public static final float UV_CENTER_STEP = 0.001f;
    public static final String UV_MESSAGE_NO_EDGES = "Select the vertices of the edges to cut";
    public static final String UV_MESSAGE_SEAMS_MARKED = "Seams marked: ";
    public static final String UV_MESSAGE_SEAMS_CLEARED = "Seams cleared: ";
    public static final String UV_MESSAGE_NO_ISLAND_EDGES = "No edge between two UV islands is shown";
    public static final String UV_MESSAGE_NO_FACES = "Select the faces to unwrap";
    public static final String UV_MESSAGE_UNWRAPPED = "Islands unwrapped: ";
    public static final String UV_MESSAGE_UNWRAP_FAILED = "Islands with no area or no boundary, left as they were: ";
    public static final float UV_WELD_EPSILON = 1e-5f;
    public static final int UV_BOUNDS_FLOATS = 4;
    public static final float UV_PACK_MARGIN = 0.01f;
    public static final double UV_UNWRAP_EPSILON = 1e-12;
    public static final int UV_BOUNDS_MIN_U = 0;
    public static final int UV_BOUNDS_MIN_V = 1;
    public static final float UV_PACK_SHELF_WIDTH = 1.1f;
    public static final int UV_BOUNDS_MAX_U = 2;
    public static final int UV_BOUNDS_MAX_V = 3;
    public static final String UV_MESSAGE_NO_STITCH = "No selected UV meets a neighbouring island";
    public static final String UV_MESSAGE_STITCHED = "Islands stitched: ";
    public static final String UV_MESSAGE_PINNED = "UVs pinned: ";
    public static final String UV_MESSAGE_UNPINNED = "UVs unpinned: ";
    public static final float UV_SNAP_MOVE = 0.0625f;
    public static final String UV_UNIT_TILES = " of the tile";

    // Character Control Branch
    public static final String CHARACTER_CONTROL_FIELD_CONTROLS = "controls";
    public static final String CHARACTER_CONTROL_FIELD_DRIVES = "drives";
    public static final String CHARACTER_CONTROL_FIELD_SLIDER = "slider";
    public static final String CHARACTER_CONTROL_FIELD_NAME = "name";
    public static final int CHARACTER_CONTROL_MIN_SLIDERS = 2;
    public static final String CHARACTER_CONTROL_MESSAGE_PICK = "Pick two bone sliders or more for the control first";
    public static final String CHARACTER_CONTROL_FIELD_GROUP = "group";
    public static final String CHARACTER_CONTROL_MESSAGE_ADDED = "Control added: ";
    public static final String CHARACTER_CONTROL_NEW_NAME = "control_";
    public static final String CHARACTER_CONTROL_MESSAGE_REMOVED = "Control removed: ";
    public static final String CHARACTER_CONTROL_FIELD_INCREASE = "increase";
    public static final int CHARACTER_CONTROL_KEY_FLOATS = 2;
    public static final float CHARACTER_CONTROL_KEY_REACH = 0.02f;
    public static final String CHARACTER_CONTROL_FIELD_KEYS = "keys";

    // Character Slider Branch
    public static final String CHARACTER_EDITOR_KEY_SHAPE_PLAYER = "shape_player";
    public static final String CHARACTER_EDITOR_KEY_SHAPE_PICK = "shape_pick";
    public static final String CHARACTER_EDITOR_KEY_DRIVE_ADJUST = "drive_adjust";
    public static final String CHARACTER_EDITOR_KEY_DRIVE_INCREASE = "drive_increase";
    public static final String CHARACTER_EDITOR_KEY_CONTROL_ADD = "control_add";
    public static final String CHARACTER_EDITOR_KEY_CONTROL_REMOVE = "control_remove";
    public static final String CHARACTER_EDITOR_LABEL_CONTROL_ADD = "Add Control";
    public static final String CHARACTER_EDITOR_LABEL_SHAPE_PICK = "Pick For Control";
    public static final String CHARACTER_EDITOR_LABEL_CONTROL_REMOVE = "Remove Control";
    public static final String CHARACTER_EDITOR_LABEL_SHAPE_MIN = "Min";
    public static final String CHARACTER_EDITOR_LABEL_SHAPE_MAX = "Max";
    public static final String CHARACTER_EDITOR_LABEL_DRIVE_PREFIX = "Drives ";
    public static final String CHARACTER_EDITOR_LABEL_DRIVE_INCREASE = "Increase";
    public static final String CHARACTER_EDITOR_LABEL_SLIDER_JOIN = " ";
    public static final int CHARACTER_EDITOR_DRIVE_KEY_STRIDE = 256;
    public static final float CHARACTER_VIEW_DECIMAL_SCALE = 10000f;
    public static final float CHARACTER_EDITOR_SLIDER_STEPS = 100f;
    public static final String CHARACTER_CONTROL_MESSAGE_AT_ZERO = "Move the control away from zero to set a key";
    public static final int CHARACTER_CONTROL_SOLVE_PASSES = 4;

    // Character Paint Row Branch
    public static final String CHARACTER_PAINT_HEADER_NO_TEXTURE = "The part worn here has no texture to paint";
    public static final String CHARACTER_PAINT_HEADER_PAINT = "Paint ";
    public static final String CHARACTER_PAINT_LABEL_OPACITY = "Opacity";
    public static final String CHARACTER_PAINT_HEADER_HSB = "Hue, Saturation, Brightness";
    public static final String[] CHARACTER_PAINT_HSB_LABELS = { "Hue", "Saturation", "Brightness" };
    public static final String CHARACTER_PAINT_HEADER_RGB = "Red, Green, Blue";
    public static final String[] CHARACTER_PAINT_COLOR_LABELS = { "Red", "Green", "Blue" };
    public static final float CHARACTER_PAINT_CHANNEL_MIN = 0f;
    public static final float CHARACTER_PAINT_CHANNEL_MAX = 1f;
    public static final String CHARACTER_PAINT_HEADER_MAPS = "Maps of ";
    public static final ImageMap[] CHARACTER_PAINT_IMAGE_MAPS = {
            ImageMap.ALBEDO, ImageMap.NORMAL, ImageMap.HEIGHT, ImageMap.AMBIENT_OCCLUSION, ImageMap.METALLIC,
            ImageMap.ROUGHNESS, ImageMap.TINT };

    // Character Rig Property Branch
    public static final String CHARACTER_RIG_KEY_NAME = "rig_name";
    public static final String CHARACTER_RIG_KEY_PARENT = "rig_parent";
    public static final String CHARACTER_RIG_KEY_SPRING = "rig_spring";
    public static final String CHARACTER_RIG_KEY_SLIDER = "rig_slider";
    public static final String CHARACTER_RIG_KEY_POSITION = "rig_position";
    public static final String CHARACTER_RIG_KEY_ROTATION = "rig_rotation";
    public static final String CHARACTER_RIG_KEY_SIZE = "rig_size";
    public static final String CHARACTER_RIG_KEY_COLLIDER = "rig_collider";
    public static final String CHARACTER_RIG_KEY_COLLIDER_VALUE = "rig_collider_value";
    public static final String CHARACTER_RIG_KEY_COLLIDER_SHAPE = "rig_collider_shape";
    public static final String CHARACTER_RIG_KEY_COLLIDER_CHAINS = "rig_collider_chains";
    public static final String CHARACTER_RIG_KEY_SPRING_COLLIDER = "rig_spring_collider";
    public static final String CHARACTER_RIG_KEY_MOVE = "rig_move";
    public static final String CHARACTER_RIG_KEY_TURN = "rig_turn";
    public static final String CHARACTER_RIG_KEY_SCALE = "rig_scale";
    public static final String CHARACTER_RIG_KEY_EXTRUDE = "rig_extrude";
    public static final String CHARACTER_RIG_KEY_ADD_BONE = "rig_add_bone";
    public static final String CHARACTER_RIG_KEY_REMOVE_BONE = "rig_remove_bone";
    public static final String CHARACTER_RIG_KEY_MIRROR_BONE = "rig_mirror_bone";
    public static final String CHARACTER_RIG_KEY_SYMMETRIZE_LEFT = "rig_symmetrize_left";
    public static final String CHARACTER_RIG_KEY_SYMMETRIZE_RIGHT = "rig_symmetrize_right";
    public static final String CHARACTER_RIG_KEY_UNDO = "rig_undo";
    public static final String CHARACTER_RIG_KEY_REDO = "rig_redo";
    public static final String CHARACTER_RIG_KEY_SAVE = "rig_save";
    public static final String CHARACTER_RIG_KEY_REVERT = "rig_revert";
    public static final String CHARACTER_RIG_KEY_DIGITS = "rig_digits";
    public static final String CHARACTER_RIG_KEY_IK_ADD = "rig_ik_add";
    public static final String CHARACTER_RIG_KEY_IK_REMOVE = "rig_ik_remove";
    public static final String CHARACTER_RIG_KEY_PART_ADD = "rig_part_add";
    public static final String CHARACTER_RIG_KEY_PART_REMOVE = "rig_part_remove";
    public static final String CHARACTER_RIG_KEY_HAIR = "rig_hair";
    public static final String CHARACTER_RIG_KEY_SPRING_ADD = "rig_spring_add";
    public static final String CHARACTER_RIG_KEY_SPRING_REMOVE = "rig_spring_remove";
    public static final String CHARACTER_RIG_KEY_SPRING_PREVIEW = "rig_spring_preview";
    public static final String CHARACTER_RIG_KEY_COLLIDER_ADD = "rig_collider_add";
    public static final String CHARACTER_RIG_KEY_COLLIDER_REMOVE = "rig_collider_remove";
    public static final float[] CHARACTER_RIG_SPRING_STEPS = { 5f, 0.5f, 0.5f, 0.1f, 0.002f };
    public static final float CHARACTER_RIG_COLLIDER_RADIUS_STEP = 0.002f;
    public static final float CHARACTER_RIG_COLLIDER_POINT_STEP = 0.002f;
    public static final String[] CHARACTER_RIG_COLLIDER_SHAPE_LABELS = { "Sphere", "Capsule" };
    public static final String CHARACTER_RIG_LABEL_CHAINS_ALL = "All";
    public static final String CHARACTER_RIG_LABEL_CHAINS_SOME = " of ";
    public static final int CHARACTER_RIG_COLLIDER_STRIDE = 7;
    public static final String CHARACTER_RIG_KEY_RIG_NEW = "rig_new";
    public static final String CHARACTER_RIG_KEY_RIG_OWN = "rig_own";

    // Character Rig Row Branch
    public static final String CHARACTER_RIG_INDENT = "   ";
    public static final String CHARACTER_RIG_ADDED_MARKER = "  +";
    public static final String CHARACTER_RIG_HEADER_NO_RIG = "This character has no rig to edit";
    public static final String CHARACTER_RIG_LABEL_NAME = "Name";
    public static final String CHARACTER_RIG_LABEL_PARENT = "Parent";
    public static final String CHARACTER_RIG_HEADER_SLIDERS = "Sliders";
    public static final String CHARACTER_RIG_HEADER_SPRING = "Spring Chain ";
    public static final String[] CHARACTER_RIG_SPRING_LABELS = { "Stiffness", "Damping", "Gravity", "Drag", "Radius" };
    public static final String CHARACTER_RIG_HEADER_SPRING_COLLIDERS = "Rests Against";
    public static final String CHARACTER_RIG_HEADER_COLLIDERS = "Colliders";
    public static final String CHARACTER_RIG_LABEL_COLLIDER = "Collider ";
    public static final String CHARACTER_RIG_LABEL_SHAPE = "Shape";
    public static final String CHARACTER_RIG_LABEL_RADIUS = "Radius";
    public static final String CHARACTER_RIG_LABEL_START = "Start";
    public static final String CHARACTER_RIG_LABEL_END = "End";
    public static final String CHARACTER_RIG_LABEL_OFFSET = "Offset";
    public static final String CHARACTER_RIG_LABEL_CHAINS = "Spring Chains";
    public static final String CHARACTER_RIG_HEADER_STRUCTURE = "Edit Bones";
    public static final String CHARACTER_RIG_LABEL_ADD_BONE = "Add Child Bone";
    public static final String CHARACTER_RIG_LABEL_REMOVE_BONE = "Remove Bone  (X)";
    public static final String CHARACTER_RIG_LABEL_MIRROR_BONE = "Mirror to Other Side";
    public static final String CHARACTER_RIG_LABEL_SYMMETRIZE_LEFT = "Symmetrize  Left to Right";
    public static final String CHARACTER_RIG_LABEL_SYMMETRIZE_RIGHT = "Symmetrize  Right to Left";
    public static final String CHARACTER_RIG_HEADER_FILE = "Rig File";
    public static final String CHARACTER_EDITOR_LABEL_UNDO = "Undo  (Ctrl+Z)";
    public static final String CHARACTER_EDITOR_LABEL_REDO = "Redo  (Ctrl+Y)";
    public static final String CHARACTER_RIG_LABEL_SAVE = "Save Rig";
    public static final String CHARACTER_RIG_LABEL_REVERT = "Revert Rig";

    // Character Mesh Property Branch
    public static final String CHARACTER_EDITOR_KEY_MESH_PART = "mesh_part";
    public static final String CHARACTER_EDITOR_KEY_MESH_CENTER = "mesh_center";
    public static final String CHARACTER_EDITOR_KEY_MESH_SIZE = "mesh_size";
    public static final String CHARACTER_EDITOR_KEY_MESH_ROTATE = "mesh_rotate";
    public static final String CHARACTER_EDITOR_KEY_MESH_RADIUS = "mesh_radius";
    public static final String CHARACTER_EDITOR_KEY_MESH_SNAP = "mesh_snap";
    public static final String CHARACTER_EDITOR_KEY_PART_SIZE = "part_size";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_TARGET = "brush_weight";
    public static final String CHARACTER_EDITOR_KEY_MESH_PROPORTIONAL = "mesh_proportional";
    public static final String CHARACTER_EDITOR_KEY_PART_SHAPE = "part_shape";
    public static final String CHARACTER_EDITOR_KEY_PART_TEXTURE = "part_texture";
    public static final String CHARACTER_EDITOR_KEY_FACE_TEXTURE = "face_texture";
    public static final String CHARACTER_EDITOR_KEY_EDIT_SHAPE = "edit_shape";
    public static final String CHARACTER_EDITOR_KEY_SELECT_ALL = "select_all";
    public static final String CHARACTER_EDITOR_KEY_SELECT_NONE = "select_none";
    public static final String CHARACTER_EDITOR_KEY_SELECT_INVERT = "select_invert";
    public static final String CHARACTER_EDITOR_KEY_SELECT_LINKED = "select_linked";
    public static final String CHARACTER_EDITOR_KEY_SELECT_MORE = "select_more";
    public static final String CHARACTER_EDITOR_KEY_SELECT_LESS = "select_less";
    public static final String CHARACTER_EDITOR_KEY_SELECT_MIRROR = "select_mirror";
    public static final String CHARACTER_EDITOR_KEY_SELECT_BONE = "select_bone";
    public static final String CHARACTER_EDITOR_KEY_HIDE = "hide";
    public static final String CHARACTER_EDITOR_KEY_HIDE_UNSELECTED = "hide_unselected";
    public static final String CHARACTER_EDITOR_KEY_REVEAL = "reveal";
    public static final String CHARACTER_EDITOR_KEY_POSE_RESET = "pose_reset";
    public static final String CHARACTER_EDITOR_KEY_MASK_INVERT = "mask_invert";
    public static final String CHARACTER_EDITOR_KEY_MASK_CLEAR = "mask_clear";
    public static final String CHARACTER_EDITOR_KEY_GRAB = "grab";
    public static final String CHARACTER_EDITOR_KEY_ROTATE = "rotate";
    public static final String CHARACTER_EDITOR_KEY_SCALE = "scale";
    public static final String CHARACTER_EDITOR_KEY_EXTRUDE = "extrude";
    public static final String CHARACTER_EDITOR_KEY_INSET = "inset";
    public static final String CHARACTER_EDITOR_KEY_BEVEL = "bevel";
    public static final String CHARACTER_EDITOR_KEY_SLIDE = "slide";
    public static final String CHARACTER_EDITOR_KEY_DUPLICATE = "duplicate";
    public static final String CHARACTER_EDITOR_KEY_DELETE_VERTICES = "delete_vertices";
    public static final String CHARACTER_EDITOR_KEY_DELETE_FACES = "delete_faces";
    public static final String CHARACTER_EDITOR_KEY_MAKE_FACE = "make_face";
    public static final String CHARACTER_EDITOR_KEY_BRIDGE = "bridge";
    public static final String CHARACTER_EDITOR_KEY_PART_NAME = "part_name";
    public static final String CHARACTER_EDITOR_KEY_SELECT_PART = "select_part";
    public static final String CHARACTER_EDITOR_KEY_SAVE_PARTS = "save_parts";
    public static final String CHARACTER_EDITOR_KEY_UPDATE_PARTS = "update_parts";
    public static final String CHARACTER_EDITOR_KEY_MERGE = "merge";
    public static final String CHARACTER_EDITOR_KEY_SUBDIVIDE = "subdivide";
    public static final String CHARACTER_TOPOLOGY_KEY_MERGE_DISTANCE = "merge_distance";
    public static final String CHARACTER_TOPOLOGY_KEY_FLIP_FACES = "flip_faces";
    public static final String CHARACTER_TOPOLOGY_KEY_TRIANGULATE = "triangulate";
    public static final String CHARACTER_TOPOLOGY_KEY_JOIN_TRIANGLES = "join_triangles";
    public static final String CHARACTER_TOPOLOGY_KEY_DELETE_DEGENERATE = "delete_degenerate";
    public static final String CHARACTER_TOPOLOGY_KEY_SELECT_POLES = "select_poles";
    public static final String CHARACTER_TOPOLOGY_KEY_SELECT_TRIANGLES = "select_triangles";
    public static final String CHARACTER_TOPOLOGY_KEY_SELECT_NON_MANIFOLD = "select_non_manifold";
    public static final String CHARACTER_EDITOR_KEY_SYMMETRIZE_POSITIVE = "symmetrize_positive";
    public static final String CHARACTER_EDITOR_KEY_SYMMETRIZE_NEGATIVE = "symmetrize_negative";
    public static final String CHARACTER_EDITOR_KEY_ADD_PART = "add_part";
    public static final String CHARACTER_EDITOR_KEY_ADD_SHAPE = "add_shape";
    public static final String CHARACTER_EDITOR_KEY_SAVE_MESH = "save_mesh";
    public static final String CHARACTER_EDITOR_KEY_REVERT_MESH = "revert_mesh";
    public static final String CHARACTER_EDITOR_KEY_UNDO = "undo";
    public static final String CHARACTER_EDITOR_KEY_REDO = "redo";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_ASSIGN = "weight_assign";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_ADD = "weight_add";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_SUBTRACT = "weight_subtract";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_REMOVE = "weight_remove";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_NORMALIZE = "weight_normalize";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_SMOOTH = "weight_smooth";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_POSITIVE = "weight_mirror_positive";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_MIRROR_NEGATIVE = "weight_mirror_negative";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_DIGITS = "weight_digits";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_LOCKS = "weight_locks";
    public static final float CHARACTER_EDITOR_MESH_ROTATE_STEP = 15f;
    public static final float CHARACTER_EDITOR_MESH_SNAP_MAX = 0.5f;
    public static final float CHARACTER_EDITOR_PART_SIZE_MIN = 0.005f;
    public static final float CHARACTER_EDITOR_PART_SIZE_MAX = 2f;
    public static final float CHARACTER_EDITOR_MESH_RADIUS_STEP = 0.01f;
    public static final float CHARACTER_EDITOR_MESH_SNAP_STEP = 0.005f;
    public static final float CHARACTER_EDITOR_WEIGHT_STEP_FINE = 0.05f;
    public static final String CHARACTER_EDITOR_SHAPE_BASE = "Base";
    public static final String CHARACTER_EDITOR_KEY_WEIGHT_PREFIX = "weight_";
    public static final String CHARACTER_EDITOR_MESSAGE_NO_TEXTURE = "No texture to make the part in";
    public static final String CHARACTER_EDITOR_LABEL_VERTICES = " vertices";
    public static final String CHARACTER_EDITOR_LABEL_FACES = " faces";
    public static final String CHARACTER_EDITOR_LABEL_SELECTED = " selected";

    // Character Mesh Row Branch
    public static final String CHARACTER_EDITOR_HEADER_PARTS = "Parts";
    public static final String CHARACTER_EDITOR_HEADER_OPTIONS = "Options";
    public static final String CHARACTER_EDITOR_LABEL_PROPORTIONAL = "Proportional";
    public static final String CHARACTER_EDITOR_LABEL_RADIUS = "Radius";
    public static final String CHARACTER_EDITOR_LABEL_SNAP = "Snap (Ctrl)";
    public static final String CHARACTER_EDITOR_HEADER_SELECTION = "Selection";
    public static final String CHARACTER_EDITOR_LABEL_BODY_PART = "Body Part";
    public static final String CHARACTER_EDITOR_LABEL_CENTER = "Center";
    public static final String CHARACTER_EDITOR_LABEL_TURN = "Turn";
    public static final String CHARACTER_EDITOR_HEADER_FACES = "Selected Faces";
    public static final String CHARACTER_EDITOR_LABEL_TEXTURE = "Texture";
    public static final String CHARACTER_EDITOR_HEADER_NEW_PART = "New Part";
    public static final String CHARACTER_EDITOR_LABEL_SHAPE = "Shape";
    public static final String CHARACTER_EDITOR_LABEL_ADD_PART = "Add at ";
    public static final String CHARACTER_TOPOLOGY_HEADER_STATS = "Topology";
    public static final String CHARACTER_EDITOR_HEADER_SHAPE_KEYS = "Shape Keys";
    public static final String CHARACTER_EDITOR_LABEL_EDIT_SHAPE = "Sculpting";
    public static final String CHARACTER_EDITOR_LABEL_ADD_SHAPE = "Add Shape Key";
    public static final String CHARACTER_EDITOR_HEADER_ACTIVE_VERTEX = "Active Vertex";
    public static final String CHARACTER_EDITOR_HEADER_NO_MESH = "This part has no mesh file to edit";
    public static final String CHARACTER_EDITOR_HEADER_MESH_FILE = "Mesh File";
    public static final String CHARACTER_EDITOR_LABEL_SAVE_MESH = "Save Mesh";
    public static final String CHARACTER_EDITOR_LABEL_REVERT_MESH = "Revert Mesh";

    // Character Pose Property Branch
    public static final String CHARACTER_EDITOR_KEY_POSE_TURN = "pose_turn";
    public static final String[] CHARACTER_EDITOR_POSE_TURN_LABELS = { "Turn X", "Turn Y", "Turn Z" };
    public static final float CHARACTER_EDITOR_POSE_TURN_STEP = 5f;

    // Character Region Branch
    public static final String CHARACTER_REGION_NO_PREFIX = "";
    public static final String CHARACTER_REGION_LABEL_HAIR = "Hair";
    public static final float CHARACTER_REGION_PICK_SHARE = 0.5f;
    public static final String CHARACTER_REGION_HAIR_FRAME = "head";

    // Character Digit Branch
    public static final float CHARACTER_RIG_DIGIT_MIN_LENGTH = 0.02f;
    public static final float CHARACTER_RIG_DIGIT_ROOT_REACH = 0.025f;
    public static final float[] CHARACTER_RIG_DIGIT_SHARES = { 0f, 0.49f, 0.78f };
    public static final float CHARACTER_RIG_DIGIT_THICKNESS_SHARE = 2f;
    public static final String[] CHARACTER_RIG_DIGIT_NAMES = { "thumb", "index", "middle", "ring", "pinky" };
    public static final String CHARACTER_RIG_DIGIT_GENERIC = "digit";
    public static final float CHARACTER_RIG_BALL_SHARE = 0.72f;
    public static final float CHARACTER_RIG_BALL_SLAB = 0.012f;
    public static final String CHARACTER_RIG_TOE_NAME = "toe";
    public static final int CHARACTER_RIG_AXIS_ITERATIONS = 32;

    // Character Hair Branch
    public static final float CHARACTER_HAIR_CARD_MIN_SPAN = 0.5f;
    public static final float CHARACTER_HAIR_ROW_GAP = 0.001f;
    public static final int CHARACTER_HAIR_LOCK_SAMPLES = 9;
    public static final float CHARACTER_HAIR_LOCK_SEGMENT = 0.1f;
    public static final int CHARACTER_HAIR_LOCK_MIN_SEGMENTS = 2;
    public static final int CHARACTER_HAIR_LOCK_MAX_SEGMENTS = 4;
    public static final float CHARACTER_HAIR_LOCK_THICKNESS_SHARE = 2f;
    public static final float CHARACTER_HAIR_WEIGHT_REACH = 0.09f;

    // Character Placement Branch
    public static final float CHARACTER_STAMP_JOINT_SIZE_SHARE = 0.05f;
    public static final float CHARACTER_STAMP_ATTACH_REACH_SHARE = 0.12f;
    public static final String CHARACTER_STAMP_MESSAGE_FAR = "A part attaches near a joint or a yellow attach point";
    public static final float CHARACTER_STAMP_RADIUS_MIN = 0.001f;
    public static final int CHARACTER_PLACEMENT_MIRROR_COPIES = 2;
    public static final String CHARACTER_FUR_MESSAGE_NONE = "No faces face the fur there";
    public static final float CHARACTER_VIEW_RAY_EPSILON = 0.00001f;
    public static final float CHARACTER_STAMP_PARALLEL_COSINE = 0.9999f;
    public static final float CHARACTER_STAMP_CENTRE_SHARE = 0.02f;
    public static final float CHARACTER_STAMP_POSITION_SCALE = 100000f;
    public static final float CHARACTER_STAMP_BIND_REACH_SHARE = 0.12f;
    public static final String CHARACTER_STAMP_MESSAGE_ROOT_AIM =
            "This body has that part already: aim at it to swap it";

    // Character Graft Branch
    public static final String CHARACTER_STAMP_MESSAGE_SWAPPED = "Swapped in the part ";
    public static final String CHARACTER_STAMP_MESSAGE_ANIMATED = "; its animations joined clips: ";
    public static final int CHARACTER_STAMP_FIRST_NUMBER = 2;
    public static final String CHARACTER_PART_MIXED = "Several";
    public static final String CHARACTER_PART_MESSAGE_NONE =
            "No part there yet: select faces and name their Body Part in Properties";
    public static final String CHARACTER_PART_MESSAGE_NO_BONES = "The rig has no bones listed for the part ";
    public static final String CHARACTER_PART_MESSAGE_SAVED = " parts saved as stamps";
    public static final String CHARACTER_PART_MESSAGE_NO_STAMP = "None of these parts has a saved stamp";
    public static final String CHARACTER_PART_MESSAGE_UPDATED = " parts updated from their stamps";
    public static final String[] CHARACTER_STAMP_COLLIDER_POINTS = {
            CHARACTER_RIG_FIELD_OFFSET, CHARACTER_RIG_FIELD_START, CHARACTER_RIG_FIELD_END };
    public static final String CHARACTER_STAMP_NUMBER_SEPARATOR = "_";
    public static final String CHARACTER_STAMP_MESSAGE_NO_HOLE = "No faces to open a hole in there";
    public static final String CHARACTER_STAMP_MESSAGE_NO_LOOP = "The part's plug loop is not open in its mesh";
    public static final float CHARACTER_STAMP_HOLE_SHARE = 1f;
    public static final int[] CHARACTER_STAMP_MIRRORED_CORNERS = { 0, 3, 2, 1 };
    public static final int[] CHARACTER_STAMP_CORNERS = { 0, 1, 2, 3 };
    public static final float CHARACTER_STAMP_WELD_SHARE = 0.5f;
    public static final float CHARACTER_STAMP_PACE_SHARE = 0.5f;
    public static final String CHARACTER_RIG_FIELD_BONES = "bones";
    public static final String CHARACTER_RIG_FIELD_STAMPS = "stamps";

    // Character Fur Branch
    public static final int CHARACTER_FUR_HASH_CHANNELS = 4;
    public static final int CHARACTER_FUR_CHANNEL_U = 0;
    public static final int CHARACTER_FUR_CHANNEL_V = 1;
    public static final int CHARACTER_FUR_CHANNEL_LENGTH = 2;
    public static final float CHARACTER_FUR_TURN_JITTER_DEGREES = 30f;
    public static final int CHARACTER_FUR_CHANNEL_TURN = 3;
    public static final float[] CHARACTER_FUR_COMB = { 0f, -1f, -1f };
    public static final int CHARACTER_FUR_COMB_FLIPPED = 1;
    public static final float[] CHARACTER_FUR_COMB_FALLBACK = { 0f, 0f, -1f };
    public static final String CHARACTER_FUR_MESSAGE_LAID = "Laid fur cards: ";
    public static final long CHARACTER_FUR_SALT = 0x5E3D9A17C42B6F81L;

    // Character State Branch
    public static final String CHARACTER_STATE_FILE_NAME = "EditorCharacter";
    public static final String CHARACTER_STATE_KEY_MODEL = "model";
    public static final String CHARACTER_STATE_KEY_RACE = "race";
    public static final String CHARACTER_STATE_KEY_REGION = "region";
    public static final String CHARACTER_STATE_KEY_GENDER = "gender";

    // Character Bone Display
    public static final String BONE_DISPLAY_LABEL_OCTAHEDRAL = "Octahedral";
    public static final int CHARACTER_VIEW_MARKER_OCTAHEDRAL = 1;
    public static final float BONE_DISPLAY_OCTAHEDRAL_LENGTH_SHARE = 0.2f;
    public static final String BONE_DISPLAY_LABEL_STICK = "Stick";
    public static final int CHARACTER_VIEW_MARKER_CUBE = 0;
    public static final float BONE_DISPLAY_STICK_WIDTH = 0.012f;
    public static final String BONE_DISPLAY_LABEL_BBONE = "B-Bone";
    public static final float BONE_DISPLAY_BBONE_SIZE_SHARE = 1f;
    public static final String BONE_DISPLAY_LABEL_ENVELOPE = "Envelope";
    public static final float BONE_DISPLAY_WIRE_WIDTH = 0.003f;
    public static final String BONE_DISPLAY_LABEL_WIRE = "Wire";
    public static final String BONE_DISPLAY_LABEL_HIDDEN = "Hidden";

    // Character Bone Kind
    public static final String BONE_DISPLAY_KEY_BODY = "bone_display_body";
    public static final String BONE_DISPLAY_LABEL_BODY = "Body Bones";
    public static final int BONE_DISPLAY_DEFAULT_BODY = 7;
    public static final String BONE_DISPLAY_KEY_FACE = "bone_display_face";
    public static final String BONE_DISPLAY_LABEL_FACE = "Face Bones";
    public static final int BONE_DISPLAY_DEFAULT_FACE = 9;
    public static final String BONE_DISPLAY_KEY_HAIR = "bone_display_hair";
    public static final String BONE_DISPLAY_LABEL_HAIR = "Hair Bones";
    public static final int BONE_DISPLAY_DEFAULT_HAIR = 3;

    // Character Editor Color
    public static final String CHARACTER_EDITOR_KEY_COLOR_PREFIX = "color_";
    public static final String CHARACTER_EDITOR_KEY_COLOR_SUFFIX = "_color";
    public static final String CHARACTER_EDITOR_KEY_TONE_SUFFIX = "_tone";
    public static final String CHARACTER_EDITOR_KEY_TONE_COLOR_SUFFIX = "_tone_color";
    public static final String CHARACTER_EDITOR_KEY_ADD_TONE_SUFFIX = "_add_tone";
    public static final String CHARACTER_EDITOR_KEY_REMOVE_TONE_SUFFIX = "_remove_tone";
    public static final String[] CHARACTER_EDITOR_COLOR_KEY_SUFFIXES = {
            CHARACTER_EDITOR_KEY_REMOVE_TONE_SUFFIX, CHARACTER_EDITOR_KEY_ADD_TONE_SUFFIX,
            CHARACTER_EDITOR_KEY_TONE_COLOR_SUFFIX, CHARACTER_EDITOR_KEY_COLOR_SUFFIX,
            CHARACTER_EDITOR_KEY_TONE_SUFFIX };

    // Character Editor Mode
    public static final String CHARACTER_EDITOR_MODE_APPEARANCE = "Appearance";
    public static final String CHARACTER_EDITOR_MODE_EQUIPMENT = "Equipment";
    public static final String CHARACTER_EDITOR_MODE_MESH = "Mesh";
    public static final String CHARACTER_EDITOR_STATUS_MESH_HINT =
            "Select brushes over vertices, a soft brush selecting"
            + " part way, each click adds, Ctrl removes, Shift turns one on or off;"
            + " Move, Rotate and Scale follow it; drag off the mesh to orbit";
    public static final String CHARACTER_EDITOR_MODE_TOPOLOGY = "Topology";
    public static final String CHARACTER_EDITOR_STATUS_TOPOLOGY_HINT = "Flip Edge turns the edge clicked (Ctrl the"
            + " other way), Loop Cut cuts a loop across it, Dissolve Loop takes its loop away; Topology brushes faces"
            + " finer, Ctrl coarser; drag off the mesh to orbit";
    public static final String CHARACTER_EDITOR_MODE_SCULPT = "Sculpt";
    public static final String CHARACTER_EDITOR_STATUS_SCULPT_HINT = "Drag on the mesh to sculpt with the tool in use,"
            + " Ctrl inverts the stroke; drag off it to orbit, right-drag to pan";
    public static final String CHARACTER_EDITOR_MODE_WEIGHTS = "Weights";
    public static final String CHARACTER_EDITOR_MODE_PAINT = "Paint";
    public static final String CHARACTER_EDITOR_STATUS_PAINT_HINT = "Drag on the mesh to paint the map chosen; Fill"
            + " fills the island clicked, Pick takes its colour; drag off it to orbit, right-drag to pan";
    public static final String CHARACTER_EDITOR_MODE_HAIR = "Hair";
    public static final String CHARACTER_EDITOR_STATUS_HAIR_HINT = "Draw drags a strand from the scalp, Place grows"
            + " one where it clicks; Brush paints the material chosen, Nudge combs, Raise and Lower lengthen and"
            + " shorten, Erase cuts; drag off the head to orbit";
    public static final String CHARACTER_EDITOR_MODE_RIG = "Rig";
    public static final String CHARACTER_EDITOR_STATUS_RIG_HINT = "Click a joint to pick its bone; Move drags it,"
            + " Rotate turns its bind, Scale sizes it, Place adds a child, Erase removes one; the mesh stays put (Pose"
            + " on the Mesh layer moves it); drag off the joints to orbit";
    public static final String CHARACTER_EDITOR_MODE_UV = "UV";
    public static final String CHARACTER_EDITOR_STATUS_UV_HINT = "Select the vertices of the edges to cut and Mark"
            + " Seam, then select the faces and Unwrap; their UVs show in the UV Editor; drag off the mesh to orbit";

    // Character Editor Pose
    public static final String CHARACTER_EDITOR_POSE_REST = "Bind";
    public static final String CHARACTER_EDITOR_POSE_IDLE = "Idle";
    public static final String CHARACTER_EDITOR_POSE_WALK = "Walk";
    public static final float CHARACTER_EDITOR_WALK_SPEED = 2.1f;
    public static final String CHARACTER_EDITOR_POSE_RUN = "Run";
    public static final float CHARACTER_EDITOR_RUN_SPEED = 8f;

    // Character Editor Shape
    public static final String CHARACTER_EDITOR_SHAPE_PLANE = "Plane";
    public static final String CHARACTER_EDITOR_SHAPE_BOX = "Box";
    public static final String CHARACTER_EDITOR_SHAPE_CYLINDER = "Cylinder";
    public static final String CHARACTER_EDITOR_SHAPE_SPHERE = "Sphere";

    // Character Editor Side
    public static final String CHARACTER_EDITOR_SIDE_LEFT = "Left";
    public static final String CHARACTER_EDITOR_SIDE_RIGHT = "Right";

    // Character Editor Transform
    public static final String CHARACTER_EDITOR_TRANSFORM_GRAB = "Grab";
    public static final String CHARACTER_EDITOR_TRANSFORM_ROTATE = "Rotate";
    public static final String CHARACTER_EDITOR_TRANSFORM_SCALE = "Scale";
    public static final String CHARACTER_EDITOR_TRANSFORM_INSET = "Inset";
    public static final String CHARACTER_EDITOR_TRANSFORM_BEVEL = "Bevel";
    public static final String CHARACTER_EDITOR_TRANSFORM_SLIDE = "Edge Slide";

    // Character Region Struct
    public static final String CHARACTER_REGION_LABEL_WHOLE = "Body";

    // Character Mesh Utility
    public static final int CHARACTER_MESH_KEY_BITS = 21;
    public static final long CHARACTER_MESH_KEY_MASK = (1L << CHARACTER_MESH_KEY_BITS) - 1L;
    public static final int CHARACTER_MESH_SHAPE_SEGMENTS = 8;
    public static final int CHARACTER_MESH_CYLINDER_SEGMENT_VERTICES = 2;
    public static final int CHARACTER_MESH_CAP_SEGMENTS_PER_FACE = 2;
    public static final int CHARACTER_MESH_SHAPE_RINGS = 6;
    public static final int CHARACTER_MESH_SPHERE_POLE_BANDS = 2;

    // Character Loop Utility
    public static final int CHARACTER_LOOP_MIN_VERTICES = 3;

    // Character Unwrap Utility
    public static final int UV_UNWRAP_MIN_PINS = 2;
    public static final int UV_UNWRAP_ROW_TERMS = 6;
    public static final int UV_UNWRAP_TRIANGLE_TERMS = 7;
    public static final int UV_UNWRAP_TRIANGLE_CORNERS = 3;
    public static final int UV_UNWRAP_CONFORMAL_ROWS = 2;
    public static final int UV_UNWRAP_MIN_ITERATIONS = 500;
    public static final int UV_UNWRAP_ITERATIONS_PER_UNKNOWN = 2;
    public static final double UV_UNWRAP_TOLERANCE = 1e-9;

    // Gltf Export Utility
    public static final String GLTF_KEY_VERSION = "version";
    public static final String GLTF_ASSET_VERSION = "2.0";
    public static final String GLTF_KEY_GENERATOR = "generator";
    public static final String GLTF_GENERATOR = "AdventureRPG";
    public static final String GLTF_EXTENSION_NGON = "FB_ngon_encoding";
    public static final String GLTF_KEY_ASSET = "asset";
    public static final String GLTF_KEY_EXTENSIONS_USED = "extensionsUsed";
    public static final String GLTF_KEY_SCENE = "scene";
    public static final String GLTF_KEY_ACCESSORS = "accessors";
    public static final String GLTF_KEY_BUFFER_VIEWS = "bufferViews";
    public static final String GLTF_KEY_BYTE_LENGTH = "byteLength";
    public static final String GLTF_KEY_BUFFERS = "buffers";
    public static final int GLTF_MATRIX_FLOATS = 16;
    public static final String GLTF_TYPE_VEC3 = "VEC3";
    public static final String GLTF_TYPE_VEC2 = "VEC2";
    public static final String GLTF_TYPE_VEC4 = "VEC4";
    public static final int GLTF_COMPONENT_UNSIGNED_SHORT = 5123;
    public static final int GLTF_TARGET_ARRAY_BUFFER = 34962;
    public static final String GLTF_TYPE_MAT4 = "MAT4";
    public static final String GLTF_KEY_TEXTURE = "texture";
    public static final String GLTF_KEY_ZONE = "zone";
    public static final String GLTF_KEY_NAME = "name";
    public static final String GLTF_MATERIAL_ZONE_OPEN = " (";
    public static final String GLTF_MATERIAL_ZONE_CLOSE = ")";
    public static final String GLTF_KEY_EXTRAS = "extras";
    public static final int GLTF_FAN_LEAD_BEFORE_END = 2;
    public static final int[] GLTF_QUAD_FAN_CORNERS = { 0, 1, 2, 0, 2, 3 };
    public static final String GLTF_TYPE_SCALAR = "SCALAR";
    public static final int GLTF_COMPONENT_UNSIGNED_INT = 5125;
    public static final int GLTF_TARGET_ELEMENT_ARRAY_BUFFER = 34963;
    public static final String GLTF_KEY_MATRIX = "matrix";
    public static final String GLTF_KEY_CHILDREN = "children";
    public static final String GLTF_KEY_MESH = "mesh";
    public static final String GLTF_KEY_SKIN = "skin";
    public static final String GLTF_KEY_NODES = "nodes";
    public static final String GLTF_KEY_JOINTS = "joints";
    public static final String GLTF_KEY_INVERSE_BIND_MATRICES = "inverseBindMatrices";
    public static final String GLTF_KEY_SCENES = "scenes";
    public static final String GLTF_KEY_SKINS = "skins";
    public static final String GLTF_ATTRIBUTE_POSITION = "POSITION";
    public static final String GLTF_ATTRIBUTE_NORMAL = "NORMAL";
    public static final String GLTF_ATTRIBUTE_TEXCOORD_0 = "TEXCOORD_0";
    public static final String GLTF_ATTRIBUTE_JOINTS_0 = "JOINTS_0";
    public static final String GLTF_ATTRIBUTE_WEIGHTS_0 = "WEIGHTS_0";
    public static final String GLTF_ATTRIBUTE_MASKS = "_MASKS";
    public static final String GLTF_KEY_ATTRIBUTES = "attributes";
    public static final String GLTF_KEY_INDICES = "indices";
    public static final String GLTF_KEY_MATERIAL = "material";
    public static final String GLTF_KEY_MODE = "mode";
    public static final int GLTF_MODE_TRIANGLES = 4;
    public static final String GLTF_KEY_TARGETS = "targets";
    public static final String GLTF_KEY_EXTENSIONS = "extensions";
    public static final String GLTF_KEY_TARGET_NAMES = "targetNames";
    public static final String GLTF_KEY_PRIMITIVES = "primitives";
    public static final String GLTF_KEY_MESHES = "meshes";
    public static final String GLTF_KEY_MATERIALS = "materials";
    public static final int GLTF_COMPONENT_FLOAT = 5126;
    public static final String GLTF_KEY_BUFFER = "buffer";
    public static final String GLTF_KEY_BYTE_OFFSET = "byteOffset";
    public static final String GLTF_KEY_TARGET = "target";
    public static final String GLTF_KEY_BUFFER_VIEW = "bufferView";
    public static final String GLTF_KEY_COMPONENT_TYPE = "componentType";
    public static final String GLTF_KEY_COUNT = "count";
    public static final String GLTF_KEY_TYPE = "type";
    public static final String GLTF_KEY_MIN = "min";
    public static final String GLTF_KEY_MAX = "max";
    public static final int GLTF_HEADER_BYTES = 12;
    public static final int GLTF_CHUNK_HEADER_BYTES = 8;
    public static final int GLTF_CHUNK_COUNT = 2;
    public static final int GLTF_MAGIC = 0x46546C67;
    public static final int GLTF_VERSION = 2;
    public static final int GLTF_CHUNK_JSON = 0x4E4F534A;
    public static final int GLTF_CHUNK_BIN = 0x004E4942;
    public static final int GLTF_ALIGNMENT = 4;

    // Gltf Import Utility
    public static final String GLTF_KEY_TRANSLATION = "translation";
    public static final String GLTF_KEY_ROTATION = "rotation";
    public static final String GLTF_KEY_SCALE = "scale";
    public static final String GLTF_MORPH_NAME_PREFIX = "target_";
    public static final String GLTF_ATTRIBUTE_JOINTS_1 = "JOINTS_1";
    public static final int GLTF_FAN_CORNERS_PAST_TRIANGLES = 2;
    public static final int GLTF_FAN_SECOND_TRIANGLE_SHARED_CORNER = 4;
    public static final int GLTF_FAN_SECOND_TRIANGLE_LAST_CORNER = 5;
    public static final float GLTF_QUAD_NEIGHBOUR_COSINE = -1f;
    public static final float GLTF_QUAD_FLAT_COSINE = 0.9f;

    // Gltf Read Utility
    public static final int GLTF_COMPONENT_BYTE = 5120;
    public static final int GLTF_COMPONENT_UNSIGNED_BYTE = 5121;
    public static final int GLTF_COMPONENT_SHORT = 5122;
    public static final String GLTF_KEY_NORMALIZED = "normalized";
    public static final String GLTF_KEY_SPARSE = "sparse";
    public static final String GLTF_KEY_VALUES = "values";
    public static final String GLTF_KEY_BYTE_STRIDE = "byteStride";
    public static final String GLTF_KEY_URI = "uri";

    // Menus
    public static final String MENU_TOOLBAR = "editor/CharacterEditor/Toolbar";
    public static final int ENTRY_STATUS = 0;

    // Markers
    public static final float HELD_ANCHOR_MARKER_SIZE = 0.06f;

    // Input
    public static final String SHORTCUT_TOGGLE_SELECTION = "CharacterEditor/ToggleSelection";
    public static final String SHORTCUT_SUBTRACT_SELECTION = "CharacterEditor/SubtractSelection";
    public static final String SHORTCUT_LOOP_SELECTION = "CharacterEditor/LoopSelection";
    public static final String SHORTCUT_SNAP = "CharacterEditor/Snap";
    public static final String SHORTCUT_ERASE_COLLIDER = "CharacterEditor/EraseCollider";
    public static final String SHORTCUT_INVERT_STROKE = "CharacterEditor/InvertStroke";
    public static final String SHORTCUT_SMOOTH_STROKE = "CharacterEditor/SmoothStroke";
    public static final String SHORTCUT_ERASE_STROKE = "CharacterEditor/EraseStroke";
    public static final String SHORTCUT_LINE_STROKE = "CharacterEditor/LineStroke";
    public static final String SHORTCUT_PICK_COLOR = "CharacterEditor/PickColor";

    // Mesh Input
    public static final float DRAG_PIXELS = 4f;

    // Mesh View
    public static final float OCCLUSION_BIAS = 0.003f;
    public static final float OCCLUSION_EPSILON = 0.000001f;
    public static final int OCCLUSION_CELL_PIXELS = 24;
    public static final byte VISIBILITY_UNKNOWN = 0;
    public static final byte VISIBILITY_SHOWN = 1;
    public static final byte VISIBILITY_HIDDEN = 2;

    // Overlay
    public static final String MATERIAL_OVERLAY = "editor/CharacterMeshOverlayMaterial";
    public static final String UNIFORM_DEPTH_BIAS = "u_depthBias";
    public static final String UNIFORM_DENSITY_PIXELS = "u_densityPixels";
    public static final int OVERLAY_COLOR_FLOATS = 4;
    public static final float OVERLAY_DEPTH_BIAS = 0.0004f;
    public static final float OVERLAY_DENSITY_PIXELS = 16f;
    public static final float SURFACE_DEPTH_BIAS = 0.0002f;
    public static final int DEPTH_SURFACE = RenderSetting.DEPTH_OVER_SKINNED;
    public static final int DEPTH_OVERLAY = RenderSetting.DEPTH_OVER_SKINNED + 1;
    public static final int DEPTH_GUIDES = RenderSetting.DEPTH_OVER_SKINNED + 2;
    public static final float VERTEX_HALF_PIXELS = 1.75f;
    public static final float VERTEX_SELECTED_HALF_PIXELS = 3.5f;
    public static final float WEIGHT_HALF_PIXELS = 3f;
    public static final float WEIGHT_SELECTED_HALF_PIXELS = 4.5f;
    public static final float EDGE_HALF_PIXELS = 0.75f;
    public static final float SEAM_HALF_PIXELS = 1.5f;
    public static final float GUIDE_HALF_PIXELS = 1f;
    public static final float LOOP_CUT_SHARE_MARGIN = 0.01f;
    public static final int LOOP_CUT_CUTS_MAX = 16;
    public static final float EDGE_HOVER_HALF_PIXELS = 2f;
    public static final float GUIDE_NEAR_SCALE = 2f;
    public static final float AXIS_GUIDE_LENGTH = 4f;
    public static final int BRUSH_GUIDE_SEGMENTS = 32;
    public static final int PROPORTIONAL_GUIDE_SEGMENTS = 64;
    public static final int COLLIDER_GUIDE_SEGMENTS = 24;
    public static final float COLLIDER_GUIDE_EPSILON = 0.0001f;
    public static final float COLLIDER_GUIDE_UP_COSINE = 0.9f;
    public static final float ATTACH_HALF_PIXELS = 3.5f;
    public static final float ATTACH_ACTIVE_HALF_PIXELS = 6f;
    public static final float STAMP_EDGE_HALF_PIXELS = 0.75f;
    public static final float STRAND_HALF_PIXELS = 1.25f;
    public static final float STRAND_CARD_HALF_PIXELS = 0.6f;
    public static final float STRAND_ROOT_HALF_PIXELS = 2.5f;
    public static final float[] COLOR_VERTEX = { 0.05f, 0.05f, 0.08f, 1f };
    public static final float[] COLOR_SELECTED = { 1f, 0.55f, 0.1f, 1f };
    public static final float[] COLOR_ACTIVE = { 1f, 1f, 1f, 1f };
    public static final float[] COLOR_EDGE = { 0.08f, 0.08f, 0.1f, 0.75f };
    public static final float[] COLOR_EDGE_SELECTED = { 1f, 0.6f, 0.15f, 1f };
    public static final float[] COLOR_SEAM = { 0.95f, 0.15f, 0.15f, 1f };
    public static final float[] COLOR_HEAT_NONE = { 0.1f, 0.2f, 0.85f, 1f };
    public static final float[] COLOR_HEAT_HALF = { 0.15f, 0.85f, 0.2f, 1f };
    public static final float[] COLOR_HEAT_FULL = { 0.95f, 0.15f, 0.1f, 1f };
    public static final float SURFACE_HEAT_ALPHA = 0.6f;
    public static final float[] COLOR_MASK = { 0.02f, 0.02f, 0.04f, 0.5f };
    public static final float[] COLOR_FACE_SELECTED = { 1f, 0.55f, 0.1f, 0.25f };
    public static final float[] COLOR_GUIDE = { 1f, 1f, 1f, 0.85f };
    public static final float[] COLOR_EDGE_HOVER = { 0.3f, 0.95f, 1f, 1f };
    public static final float[] COLOR_STRAND = { 0.95f, 0.85f, 0.55f, 1f };
    public static final float[] COLOR_STRAND_CARD = { 1f, 1f, 1f, 0.35f };
    public static final float[] COLOR_COLLIDER = { 0.35f, 0.85f, 1f, 0.9f };
    public static final float[] COLOR_AXIS_NORMAL = { 1f, 0.85f, 0.2f, 1f };
    public static final float[] COLOR_ATTACH = { 1f, 0.85f, 0.1f, 0.9f };
    public static final float[] COLOR_ATTACH_ACTIVE = { 1f, 1f, 0.45f, 1f };
    public static final float[] COLOR_STAMP_VALID = { 0.2f, 0.95f, 0.35f, 0.55f };
    public static final float[] COLOR_STAMP_INVALID = { 0.95f, 0.2f, 0.2f, 0.55f };
    public static final float[][] COLOR_AXES = {
            { 0.95f, 0.25f, 0.25f, 1f },
            { 0.3f, 0.9f, 0.3f, 1f },
            { 0.3f, 0.5f, 1f, 1f } };

    // Character Editor Sculpt System
    public static final int KEY_PAGE_UP = 266;
    public static final int KEY_PAGE_DOWN = 267;
    public static final float CHARACTER_VIEW_CLICK_PICK_RADIUS_PIXELS = 75f;

    // Character Tool Context
    public static final FileMenuTableStruct FILE_MENU_CHARACTER = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CharacterEditorBranch")
            .with(FileMenuAction.NEW, "newModel")
            .with(FileMenuAction.OPEN, "openModel")
            .with(FileMenuAction.DUPLICATE, "copyCharacter")
            .with(FileMenuAction.SAVE, "saveCharacter")
            .with(FileMenuAction.REVERT, "revertCharacter")
            .with(FileMenuAction.DELETE, "deleteCharacter")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.IMPORT, "importModel")
            .with(FileMenuAction.EXPORT, "exportModel");
    public static final String VIEW_CAMERA_SHARE_NONE = "";
    public static final String CHARACTER_PROPERTIES_TITLE = "Properties";

    // Character Hair Context
    public static final FileMenuTableStruct FILE_MENU_HAIR = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CharacterEditorBranch")
            .with(FileMenuAction.NEW, "newHair")
            .with(FileMenuAction.OPEN, "openHair")
            .with(FileMenuAction.SAVE, "saveHair")
            .with(FileMenuAction.REVERT, "revertHair")
            .with(FileMenuAction.UNDO, "undoHair")
            .with(FileMenuAction.REDO, "redoHair")
            .with(FileMenuAction.IMPORT, "importHair")
            .with(FileMenuAction.EXPORT, "exportHair");

    // Character View Render System
    public static final String FBO_EDITOR_OVERLAY = "EditorOverlay";
    public static final String CHARACTER_VIEW_MESH_GRID = "editor/CharacterViewGrid";
    public static final String CHARACTER_VIEW_MATERIAL_CHARACTER = "editor/CharacterViewCharacterMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_GRID = "editor/CharacterViewGridMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_MARKER = "editor/CharacterViewMarkerMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_MARKER_SELECTED = "editor/CharacterViewMarkerSelectedMaterial";
    public static final String CHARACTER_VIEW_UNIFORM_MODEL = "u_model";
    public static final int CHARACTER_VIEW_DEPTH_GRID = 0;
    public static final int CHARACTER_VIEW_DEPTH_MARKER = 0;
    public static final int CHARACTER_VIEW_DEPTH_SELECTED = 1;
    public static final int CHARACTER_VIEW_LAYER_OVERLAY = RenderSetting.LAYER_WORLD + 1;
    public static final float CHARACTER_VIEW_JOINT_SIZE = 0.035f;
    public static final float CHARACTER_VIEW_JOINT_SELECTED_SIZE = 0.06f;
    public static final float CHARACTER_VIEW_STICK_MIN_LENGTH = 0.0001f;
    public static final float CHARACTER_VIEW_STICK_PARALLEL = 0.9f;
    public static final int CHARACTER_VIEW_MARKER_SPHERE = 2;
    public static final String[] CHARACTER_VIEW_MARKER_MESHES = {
            "editor/CharacterViewMarker", "editor/CharacterViewBoneOctahedral", "editor/CharacterViewBoneSphere" };
    public static final int CHARACTER_VIEW_MARKER_POOLS_PER_SHAPE = 2;
    public static final float[] CHARACTER_VIEW_MARKER_COLOR = { 0.55f, 0.75f, 1.0f, 0.35f };
    public static final String CHARACTER_VIEW_UNIFORM_COLOR = "u_color";
    public static final float BONE_DISPLAY_ENVELOPE_SIZE_SHARE = 0.5f;

    // Character Editor Overlay System
    public static final String MESH_EDITOR_OVERLAY_VAO = "editor/CharacterMeshOverlayVAO";

    // UV Editor View System
    public static final float FLAT_VIEW_FIT_SHARE = 0.85f;
    public static final float FLAT_VIEW_ZOOM_STEP = 1.15f;
    public static final float FLAT_VIEW_MIN_PIXELS_PER_UNIT = 32f;
    public static final float FLAT_VIEW_MAX_PIXELS_PER_UNIT = 65536f;
    public static final double FLAT_VIEW_FRAME_SPAN_MIN = 0.01;
    public static final int FLAT_VIEW_BUTTON_PAN = Buttons.RIGHT;
    public static final int FLAT_VIEW_BUTTON_HAND = Buttons.LEFT;

    // Character Gizmo System
    public static final float TRANSFORM_GIZMO_PIXELS = 72f;
    public static final float TRANSFORM_GIZMO_PICK_PIXELS = 8f;
    public static final float TRANSFORM_GIZMO_SHAFT_SHARE = 0.02f;
    public static final float TRANSFORM_GIZMO_HEAD_SHARE = 0.22f;
    public static final float TRANSFORM_GIZMO_HEAD_WIDTH_SHARE = 0.6f;
    public static final float TRANSFORM_GIZMO_CUBE_SHARE = 0.12f;
    public static final int TRANSFORM_GIZMO_RING_SEGMENTS = 32;
    public static final float[][] TRANSFORM_GIZMO_COLORS = {
            { 0.92f, 0.28f, 0.26f, 0.95f }, { 0.45f, 0.78f, 0.22f, 0.95f }, { 0.26f, 0.52f, 0.95f, 0.95f } };
    public static final float[] TRANSFORM_GIZMO_HOVER_COLOR = { 1f, 0.85f, 0.2f, 1f };

    // Character View Pose System
    public static final float CHARACTER_VIEW_FRAME_SIZE_SHARE = 0.55f;

    // Character View Panel System
    public static final int CHARACTER_VIEW_SLIDER_STEPS = 40;
    public static final String CHARACTER_VIEW_FOLD_ELEMENT = "row_fold_label";

    // Character View Utility
    public static final String CHARACTER_VIEW_KEY_SEPARATOR = ":";
    public static final int CHARACTER_VIEW_LABEL_SLACK = 4;
    public static final char CHARACTER_VIEW_WORD_SEPARATOR = ' ';
    public static final String CHARACTER_VIEW_ZERO_TEXT = "0";

    // Animation Editor Manager
    public static final char CHARACTER_VIEW_RESOURCE_SEPARATOR = '/';
    public static final String CHARACTER_VIEW_DIRTY_MARKER = "*";
    public static final String CHARACTER_VIEW_STATUS_SEPARATOR = "  |  ";
    public static final String CHARACTER_VIEW_MESSAGE_PREVIEW_REFUSED = "Preview not rebuilt: ";

    // Animation Editor Pose System
    public static final String[] CHARACTER_VIEW_AXIS_NAMES = { "x", "y", "z" };
    public static final int CHARACTER_VIEW_BUTTON_SELECT = Buttons.LEFT;
    public static final int CHARACTER_VIEW_BUTTON_CANCEL = Buttons.RIGHT;
    public static final int[] CHARACTER_VIEW_KEY_AXES = { 88, 89, 90 };
    public static final String CHARACTER_VIEW_AMOUNT_GAP = "  ";
    public static final String CHARACTER_VIEW_UNIT_METERS = " m";
    public static final String CHARACTER_VIEW_UNIT_DEGREES = " degrees";
    public static final String CHARACTER_VIEW_UNIT_TIMES = " times";
    public static final String CHARACTER_VIEW_UNIT_SHARE = " of the way";
    public static final int CHARACTER_VIEW_KEY_SLIDE = Keys.G;
    public static final float CHARACTER_VIEW_SCALE_MIN_PIXELS = 4f;
    public static final float CHARACTER_VIEW_SNAP_DEGREES = 15f;
    public static final float CHARACTER_VIEW_SNAP_SCALE = 0.1f;

    // Animation Row Branch
    public static final String[] CHARACTER_VIEW_AXIS_LABELS = { "X", "Y", "Z" };
    public static final String CHARACTER_VIEW_COUNT_SEPARATOR = " / ";

    // Animation Property Branch
    public static final String CHARACTER_VIEW_NONE = "none";
    public static final String CHARACTER_VIEW_YES = "Yes";
    public static final String CHARACTER_VIEW_NO = "No";

    // Row Palette System
    public static final CharacterViewTemplateStruct CHARACTER_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/CharacterEditor/character_editor_header_row",
            "editor/CharacterEditor/character_editor_item_row",
            "editor/CharacterEditor/character_editor_item_row_selected",
            "editor/CharacterEditor/character_editor_number_row",
            "editor/CharacterEditor/character_editor_text_row",
            "editor/CharacterEditor/character_editor_choice_row",
            "editor/CharacterEditor/character_editor_action_row",
            "editor/CharacterEditor/character_editor_pair_row",
            "editor/CharacterEditor/character_editor_eye_row",
            "editor/CharacterEditor/character_editor_eye_row_selected",
            "character_editor_row_label",
            "character_editor_row_value",
            "character_editor_row_value_button",
            "character_editor_row_decrease",
            "character_editor_row_increase",
            "character_editor_row_track",
            "character_editor_row_knob",
            "character_editor_row_pair_label",
            "character_editor_row_pair_value",
            "character_editor_row_pair_value_button",
            "character_editor_row_eye",
            "character_editor_row_eye_icon");

    // Character Editor Bone System
    public static final float CHARACTER_VIEW_PICK_RADIUS_PIXELS = 12f;

    // Character Bone Pick Utility
    public static final float CHARACTER_VIEW_PICK_SEGMENT_PIXELS = 7f;

    // Character Pose Utility
    public static final float CHARACTER_VIEW_GIMBAL_LIMIT = 0.99999f;
    public static final float CHARACTER_VIEW_HALF_TURN_DEGREES = 180f;

    // Character View History Struct
    public static final int CHARACTER_VIEW_HISTORY_MAX_STEPS = 64;

    // Character Clip Branch
    public static final String CHARACTER_RIG_FIELD_NAME = "name";

    // Character Region Frame System
    public static final float CHARACTER_REGION_FRAME_MARGIN = 1.35f;
    public static final float CHARACTER_REGION_FRAME_MIN_RADIUS = 0.08f;
    public static final float CHARACTER_REGION_FRAME_SIZE_SHARE = 0.5f;
    public static final float CHARACTER_REGION_PICKED_MIN_RADIUS = 0.02f;

    // Character Editor Stamp System
    public static final float CHARACTER_STAMP_LOOP_SNAP_PIXELS = 24f;
    public static final float CHARACTER_STAMP_TURN_DEGREES_PER_PIXEL = 0.5f;
    public static final String CHARACTER_STAMP_MESSAGE_BODY_ONLY = "A part joins the body in a still pose: pick the"
            + " Body or a body layer, a still pose under Pose and Preview Springs off, or press Esc to put the part"
            + " down";
    public static final String CHARACTER_STAMP_MESSAGE_ROOT = "A root part starts the body over at its centre;"
            + " click to replace the body with it (Undo brings it back)";

    // UV Editor Render System
    public static final String U_V_EDITOR_MATERIAL_BACKGROUND = "editor/UVEditorBackgroundMaterial";
    public static final String U_V_EDITOR_MATERIAL_OVERLAY = "editor/UVEditorOverlayMaterial";
    public static final String U_V_EDITOR_UNIFORM_VIEW_SIZE = "u_viewSize";
    public static final String U_V_EDITOR_UNIFORM_TILE_ID = "u_tileID";
    public static final int U_V_EDITOR_DEPTH_BACKGROUND = 0;
    public static final int U_V_EDITOR_DEPTH_OVERLAY = 1;
    public static final int U_V_EDITOR_OVERLAY_COLOR_FLOATS = 4;
    public static final float U_V_EDITOR_CORNER_HALF_PIXELS = 2.5f;
    public static final float U_V_EDITOR_CORNER_SELECTED_HALF_PIXELS = 3.5f;
    public static final float U_V_EDITOR_EDGE_HALF_PIXELS = 0.75f;
    public static final float U_V_EDITOR_SEAM_HALF_PIXELS = 1.5f;
    public static final int U_V_EDITOR_CORNER_FACES_MAX = 1024;
    public static final int U_V_EDITOR_MARKS_PER_CORNER = 2;
    public static final float U_V_EDITOR_BOX_HALF_PIXELS = 1f;
    public static final float[] U_V_EDITOR_COLOR_EDGE = { 0.2f, 0.45f, 0.9f, 0.9f };
    public static final float[] U_V_EDITOR_COLOR_SEAM = { 0.95f, 0.15f, 0.15f, 1f };
    public static final float[] U_V_EDITOR_COLOR_CORNER = { 0.05f, 0.05f, 0.08f, 1f };
    public static final float[] U_V_EDITOR_COLOR_SELECTED = { 1f, 0.55f, 0.1f, 1f };
    public static final float[] U_V_EDITOR_COLOR_PINNED = { 0.95f, 0.2f, 0.2f, 1f };
    public static final float[] U_V_EDITOR_COLOR_BOX = { 1f, 1f, 1f, 0.85f };

    // UV Editor Tool System
    public static final float U_V_EDITOR_PICK_RADIUS_PIXELS = 8f;
    public static final float U_V_EDITOR_BOX_THRESHOLD_PIXELS = 4f;
    public static final int U_V_EDITOR_BUTTON_SELECT = Buttons.LEFT;
    public static final int U_V_EDITOR_BUTTON_CANCEL = Buttons.RIGHT;
    public static final String U_V_EDITOR_SHORTCUT_SUBTRACT_SELECTION = "UVEditor/SubtractSelection";
    public static final String U_V_EDITOR_SHORTCUT_TOGGLE_SELECTION = "UVEditor/ToggleSelection";
    public static final String U_V_EDITOR_SHORTCUT_SNAP = "UVEditor/Snap";
    public static final String UV_KEY_GRAB = "uv_grab";
    public static final String UV_KEY_ROTATE = "uv_rotate";
    public static final String UV_KEY_SCALE = "uv_scale";
    public static final String UV_KEY_FRAME_ALL = "uv_frame_all";
    public static final String UV_KEY_FRAME_SELECTED = "uv_frame_selected";
}

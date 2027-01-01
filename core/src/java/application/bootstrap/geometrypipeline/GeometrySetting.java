package application.bootstrap.geometrypipeline;

import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;

public class GeometrySetting {

    /*
     * Every constant the geometry pipeline owns: sub-blocks, quad records, rigged meshes, sub-voxel models, mesh and
     * rig files, rig IK, bone sliders and the generated mesh kinds.
     */

    // Sub-Block
    public static final int CHUNK_VERTEX_FLOAT_COUNT = 16;
    public static final int GEOMETRY_EDGE_BITS_PER_CELL = 4;
    public static final int GEOMETRY_EDGE_CELLS_PER_WORD = 6;
    public static final int GEOMETRY_MAX_MERGE_EXTENT = 10;
    public static final int GEOMETRY_META_ENCODED_FACE_BITS = 6;
    public static final int GEOMETRY_META_FACE_BITS = 3;
    public static final int GEOMETRY_META_SIZE_BITS = 5;
    public static final int GEOMETRY_META_ENCODED_FACE_SHIFT = GEOMETRY_META_FACE_BITS;
    public static final int GEOMETRY_META_SIZE_A_SHIFT = GEOMETRY_META_ENCODED_FACE_SHIFT
            + GEOMETRY_META_ENCODED_FACE_BITS;
    public static final int GEOMETRY_META_SIZE_B_SHIFT = GEOMETRY_META_SIZE_A_SHIFT + GEOMETRY_META_SIZE_BITS;
    public static final int GEOMETRY_META_NATURAL_SHIFT = GEOMETRY_META_SIZE_B_SHIFT + GEOMETRY_META_SIZE_BITS;
    public static final int GEOMETRY_META_EDGE_UNIT_SHIFT = GEOMETRY_META_NATURAL_SHIFT + 1;
    public static final int GEOMETRY_META_CONTENT_SHIFT = GEOMETRY_META_EDGE_UNIT_SHIFT + 1;
    public static final int SUB_BLOCK_MASK_EMPTY = 0;
    public static final int SUB_BLOCK_OCTANT_COUNT = EngineSetting.SUB_BLOCK_DIVISIONS
            * EngineSetting.SUB_BLOCK_DIVISIONS
            * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int SUB_BLOCK_MASK_FULL = (1 << SUB_BLOCK_OCTANT_COUNT) - 1;
    public static final int SUB_BLOCK_MASK_REFUSED = -1;
    public static final float SUB_BLOCK_SIZE = EngineSetting.BLOCK_SIZE / EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final float SUB_BLOCK_SMOOTHING_THRESHOLD_BLOCKS = 0.5f;

    // Sub Cell Sample
    public static final int SUB_CELL_COLUMN_BEHIND_EMPTY = 0;
    public static final int SUB_CELL_COLUMN_BEHIND_SAME = 1;
    public static final int SUB_CELL_COLUMN_BEHIND_NATURAL = 2;
    public static final int SUB_CELL_COLUMN_BEHIND_ARTIFICIAL = 3;
    public static final int SUB_CELL_COLUMN_FRONT_EMPTY = 0;
    public static final int SUB_CELL_COLUMN_FRONT_NATURAL = 1;
    public static final int SUB_CELL_COLUMN_FRONT_ARTIFICIAL = 2;
    public static final int SUB_CELL_COLUMN_FRONT_SKY = 3;
    public static final int SUB_CELL_COLUMN_FRONT_SHIFT = 2;
    public static final int SUB_CELL_SIDE_SIGN_STEP = 2;
    public static final int SUB_CELL_FRONT_OCTANT = 0;
    public static final int SUB_CELL_GRID_BORDER_CELLS = 2;

    // Quad Records
    public static final String QUAD_VAO = "util/vao/QuadVAO";
    public static final String UNIFORM_QUAD_BUFFER = "u_quadBuffer";
    public static final int QUAD_PACKET_INITIAL_BUCKETS = 4;
    public static final int QUAD_BUFFER_SHRINK_DIVISOR = 4;
    public static final int QUAD_RECORD_POSITION_X_BITS = 10;
    public static final int QUAD_RECORD_POSITION_Z_BITS = 10;
    public static final int QUAD_RECORD_POSITION_Z_SHIFT = QUAD_RECORD_POSITION_X_BITS;
    public static final int QUAD_RECORD_POSITION_Y_SHIFT = QUAD_RECORD_POSITION_X_BITS + QUAD_RECORD_POSITION_Z_BITS;
    public static final int QUAD_RECORD_TEXEL_INTS = 4;
    public static final int QUAD_RECORD_SOLID_INTS = 12;
    public static final int QUAD_RECORD_TILE_SHIFT = 16;
    public static final int QUAD_RECORD_SKY_SHIFT = QUAD_RECORD_TILE_SHIFT - 1;
    public static final int QUAD_RECORD_STREAM_WORD_BITS = 24;
    public static final int QUAD_RECORD_STREAM_WORD_MASK = (1 << QUAD_RECORD_STREAM_WORD_BITS) - 1;
    public static final int QUAD_RECORD_STREAM_SECOND_LOW_SHIFT = Integer.SIZE - QUAD_RECORD_STREAM_WORD_BITS;
    public static final int QUAD_RECORD_STREAM_SECOND_HIGH_SHIFT = QUAD_RECORD_STREAM_WORD_BITS * 2 - Integer.SIZE;
    public static final int QUAD_RECORD_STREAM_THIRD_LOW_SHIFT = Integer.SIZE * 2 - QUAD_RECORD_STREAM_WORD_BITS * 2;
    public static final int QUAD_RECORD_STREAM_THIRD_HIGH_SHIFT = QUAD_RECORD_STREAM_WORD_BITS * 3 - Integer.SIZE * 2;
    public static final int QUAD_RECORD_LIQUID_INTS = 2;
    public static final int QUAD_RECORD_LIQUID_SIZE_A_SHIFT = GEOMETRY_META_FACE_BITS;
    public static final int QUAD_RECORD_LIQUID_SIZE_BITS = 4;
    public static final int QUAD_RECORD_LIQUID_SIZE_B_SHIFT = QUAD_RECORD_LIQUID_SIZE_A_SHIFT
            + QUAD_RECORD_LIQUID_SIZE_BITS;
    public static final int QUAD_RECORD_LIQUID_LEVEL_SHIFT = QUAD_RECORD_LIQUID_SIZE_B_SHIFT
            + QUAD_RECORD_LIQUID_SIZE_BITS;
    public static final int QUAD_RECORD_LIQUID_LEVEL_BITS = 7;
    public static final int QUAD_RECORD_LIQUID_TIDAL_SHIFT = QUAD_RECORD_LIQUID_LEVEL_SHIFT
            + QUAD_RECORD_LIQUID_LEVEL_BITS;
    public static final int QUAD_RECORD_LIQUID_FLOW_SHIFT = QUAD_RECORD_LIQUID_TIDAL_SHIFT + 1;
    public static final int QUAD_RECORD_LIQUID_FLOW_BITS = 5;
    public static final int QUAD_RECORD_LIQUID_FALL_SHIFT = QUAD_RECORD_LIQUID_FLOW_SHIFT
            + QUAD_RECORD_LIQUID_FLOW_BITS;

    // Rigged Mesh
    public static final int MAX_BONE_INFLUENCES = 4;
    public static final int SKINNED_BONE_TEXELS_PER_BONE = 3;
    public static final int SKINNED_NORMAL_FLOATS = 3;
    public static final float SKINNED_NORMAL_SMOOTH_COSINE = 0.5f;
    public static final int RIGGED_MESH_POSITION_FLOATS = 3;
    public static final int RIGGED_MESH_UV_FLOATS = 2;
    public static final int RIGGED_MESH_DECLARED_ATTRIBUTES = 2;
    public static final int RIGGED_MESH_POSITION_ATTRIBUTE = 0;
    public static final int RIGGED_MESH_UV_ATTRIBUTE = 1;
    public static final int RIGGED_MESH_UV_AUTHORED_BIT = 1;
    public static final int RIGGED_MESH_UV_PIN_SHIFT = 1;
    public static final int RIGGED_MESH_UV_PIN_MASK = 0xF;
    public static final int RIGGED_MESH_MORPH_FLOATS = 2;
    public static final int RIGGED_MESH_DETAIL_FLOATS = 2;
    public static final String[] RIGGED_MESH_MASK_CHANNELS = { "freckles", "blush", "lips", "liner" };
    public static final int RIGGED_MESH_MASK_FLOATS = 4;
    public static final int RIGGED_MESH_NORMAL_COMPONENTS = 4;
    public static final int[] RIGGED_MESH_ATTRIBUTE_SIZES = {
            RIGGED_MESH_POSITION_FLOATS, RIGGED_MESH_UV_FLOATS, MAX_BONE_INFLUENCES, MAX_BONE_INFLUENCES,
            RIGGED_MESH_NORMAL_COMPONENTS, RIGGED_MESH_MORPH_FLOATS, RIGGED_MESH_DETAIL_FLOATS,
            RIGGED_MESH_MASK_FLOATS };
    public static final int[] RIGGED_MESH_ATTRIBUTE_TYPES = {
            EngineSetting.GL_FLOAT, EngineSetting.GL_UNSIGNED_SHORT, EngineSetting.GL_UNSIGNED_BYTE,
            EngineSetting.GL_UNSIGNED_BYTE, EngineSetting.GL_INT_2_10_10_10_REV, EngineSetting.GL_UNSIGNED_INT,
            EngineSetting.GL_UNSIGNED_SHORT, EngineSetting.GL_UNSIGNED_BYTE };
    public static final boolean[] RIGGED_MESH_ATTRIBUTE_NORMALIZED = {
            false, true, false, true, true, false, false, true };
    public static final int RIGGED_MESH_VERTEX_INTS = 11;
    public static final int RIGGED_MESH_VERTEX_UV = 3;
    public static final int RIGGED_MESH_VERTEX_BONES = 4;
    public static final int RIGGED_MESH_VERTEX_WEIGHTS = 5;
    public static final int RIGGED_MESH_VERTEX_NORMAL = 6;
    public static final int RIGGED_MESH_VERTEX_MORPH_START = 7;
    public static final int RIGGED_MESH_VERTEX_MORPH_COUNT = 8;
    public static final int RIGGED_MESH_VERTEX_ZONE_TILE = 9;
    public static final int RIGGED_MESH_VERTEX_MASKS = 10;
    public static final int RIGGED_MESH_UV_SCALE = 65535;
    public static final int RIGGED_MESH_BYTE_SCALE = 255;
    public static final int RIGGED_MESH_NORMAL_SCALE = 511;
    public static final int RIGGED_MESH_NORMAL_MASK = 0x3FF;
    public static final int RIGGED_MESH_NORMAL_BITS = 10;
    public static final float REFLECTION_SHARE = 2f;
    public static final int RIGGED_MESH_TILE_LIMIT = 65536;
    public static final int RIGGED_MESH_BONE_LIMIT = 256;
    public static final int RIGGED_MESH_TILE_INTS = 2;
    public static final int RIGGED_MESH_TILE_SIZE = 1;
    public static final int RIGGED_MESH_VERT_LIMIT = 65536;
    public static final int RIGGED_MESH_SEAM_VERTICES = 2;
    public static final int RIGGED_MESH_VERTEX_TABLE_SPARSITY = 2;
    public static final int RIGGED_MESH_VERTEX_HASH_MIX_SHIFT = 16;
    public static final int RIGGED_MESH_MORPH_ENTRY_FLOATS = 4;
    public static final int RIGGED_MESH_MORPH_ENTRY_INDEX = 3;
    public static final String[] RIGGED_MESH_NO_MORPHS = {};
    public static final int RIGGED_MESH_MORPH_TEXTURE_WIDTH = 1024;
    public static final float RIGGED_MESH_MORPH_DELTA_EPSILON = 0.000001f;
    public static final float[] MESH_QUAD_DEFAULT_UVS = { 0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f };
    public static final int SKINNED_INSTANCE_INITIAL_CAPACITY = 64;
    public static final int SKINNED_INSTANCE_MODEL_FLOATS = 16;
    public static final int SKINNED_INSTANCE_FLOATS = SKINNED_INSTANCE_MODEL_FLOATS;
    public static final int SKINNED_MASK_NONE = 0;
    public static final int SKINNED_MASK_HIDE = 1;
    public static final int SKINNED_MASK_SHOW = 2;
    public static final int SKINNED_MASK_SEVERED = 3;
    public static final int SKINNED_INPUT_COLOR_SKIN = 0;
    public static final int SKINNED_INPUT_COLOR_EYE = 1;
    public static final int SKINNED_INPUT_COLOR_HAIR = 2;
    public static final int SKINNED_INPUT_COLOR_BROW = 3;
    public static final int SKINNED_INPUT_COLOR_TEETH = 4;
    public static final int SKINNED_INPUT_COLOR_MOUTH = 5;
    public static final int SKINNED_INPUT_COLOR_CLOTH = 6;
    public static final int SKINNED_INPUT_COLOR_COUNT = SKINNED_INPUT_COLOR_CLOTH + 1;
    public static final int SKINNED_INPUT_AMOUNT_IRIS_SIZE = 0;
    public static final int SKINNED_INPUT_AMOUNT_PUPIL_SIZE = 1;
    public static final int SKINNED_INPUT_AMOUNT_HAIR_SHINE = 2;
    public static final int SKINNED_INPUT_AMOUNT_COUNT = SKINNED_INPUT_AMOUNT_HAIR_SHINE + 1;
    public static final int SKINNED_LAYER_MAX = 32;
    public static final int SKINNED_LAYER_TEXELS = 4;
    public static final int SKINNED_LAYER_KIND_TEXEL = 0;
    public static final int SKINNED_LAYER_REGION_TEXEL = 1;
    public static final int SKINNED_LAYER_COLOR_TEXEL = 2;
    public static final int SKINNED_LAYER_IMAGE_TEXEL = 3;
    public static final int SKINNED_LAYER_SOURCE_CHANNEL = 0;
    public static final int SKINNED_LAYER_BLEND_CHANNEL = 1;
    public static final int SKINNED_LAYER_MASK_CHANNEL = 2;
    public static final int SKINNED_LAYER_TILE_CHANNEL = 0;
    public static final int SKINNED_LAYER_RELIEF_CHANNEL = 1;
    public static final int SKINNED_LAYER_CELLS_CHANNEL = 0;
    public static final int SKINNED_LAYER_DENSITY_CHANNEL = 1;
    public static final int SKINNED_LAYER_STRENGTH_CHANNEL = 2;
    public static final int SKINNED_LAYER_AMOUNT_CHANNEL = 3;
    public static final int SKINNED_LAYER_SOURCE_IMAGE = 0;
    public static final int SKINNED_LAYER_SOURCE_SPOTS = 1;
    public static final int SKINNED_LAYER_BLEND_PAINT = 0;
    public static final int SKINNED_LAYER_BLEND_TINT = 1;
    public static final int SKINNED_LAYER_MASK_NONE = -1;
    public static final int SKINNED_LAYER_COUNT_CHANNEL = 1;
    public static final int SKINNED_APPEARANCE_HEADER_TEXELS = 1;
    public static final int SKINNED_INPUT_AMOUNT_TEXELS = (SKINNED_INPUT_AMOUNT_COUNT
            + EngineSetting.COLOR_CHANNEL_COUNT - 1) / EngineSetting.COLOR_CHANNEL_COUNT;
    public static final int SKINNED_BONE_MASK_TEXELS = 4;
    public static final int SKINNED_BONE_MASK_BITS = 24;
    public static final int SKINNED_BONE_MASK_CAPACITY = SKINNED_BONE_MASK_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT
            * SKINNED_BONE_MASK_BITS;
    public static final int SKINNED_VARIANT_TEXELS = 1;
    public static final int SKINNED_TILE_SWAP_MAX = 2;
    public static final int SKINNED_TILE_SWAP_CHANNELS = 2;
    public static final int SKINNED_TILE_SWAP_PAINTED_CHANNEL = 1;
    public static final int SKINNED_CUT_COUNT_CHANNEL = 2;
    public static final int SKINNED_CUT_MAX = 6;
    public static final int SKINNED_CUT_TEXELS = 2;
    public static final int SKINNED_CUT_RADIUS_CHANNEL = 3;
    public static final int SKINNED_MORPH_WEIGHTS_PER_TEXEL = 4;
    public static final float BONE_WEIGHT_SUM_EPSILON = 0.001f;

    // Sub-Voxel Model
    public static final int SUB_VOXEL_CELL_COUNT = EngineSetting.SUB_VOXEL_RESOLUTION
            * EngineSetting.SUB_VOXEL_RESOLUTION
            * EngineSetting.SUB_VOXEL_RESOLUTION;
    public static final int SUB_VOXEL_EMPTY_CELL = 0;
    public static final int SUB_VOXEL_FACE_COUNT = 6;
    public static final int SUB_VOXEL_FACE_NEGATIVE_X = 3;
    public static final int SUB_VOXEL_FACE_NEGATIVE_Y = 5;
    public static final int SUB_VOXEL_FACE_NEGATIVE_Z = 2;
    public static final int SUB_VOXEL_FACE_POSITIVE_X = 1;
    public static final int SUB_VOXEL_FACE_POSITIVE_Y = 4;
    public static final int SUB_VOXEL_FACE_POSITIVE_Z = 0;
    public static final int[][] SUB_VOXEL_FACE_NORMALS = {
            { 0, 0, 1 }, { 1, 0, 0 }, { 0, 0, -1 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 } };
    public static final int[] SUB_VOXEL_FACE_AXES = { EngineSetting.AXIS_Z, EngineSetting.AXIS_X, EngineSetting.AXIS_Z,
            EngineSetting.AXIS_X, EngineSetting.AXIS_Y, EngineSetting.AXIS_Y };
    public static final int[][] SUB_VOXEL_AXIS_FACES = {
            { SUB_VOXEL_FACE_NEGATIVE_X, SUB_VOXEL_FACE_POSITIVE_X },
            { SUB_VOXEL_FACE_NEGATIVE_Y, SUB_VOXEL_FACE_POSITIVE_Y },
            { SUB_VOXEL_FACE_NEGATIVE_Z, SUB_VOXEL_FACE_POSITIVE_Z } };
    public static final int[][] SUB_VOXEL_FACE_CORNERS = {
            { 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1 },
            { 1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1 },
            { 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0 },
            { 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0 },
            { 0, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1 },
            { 0, 0, 1, 1, 0, 1, 1, 0, 0, 0, 0, 0 } };
    public static final int SUB_VOXEL_MAX_PARTS = 255;
    public static final int SUB_VOXEL_MAX_MODEL_BLOCKS = 8;
    public static final String SUB_VOXEL_VAO = "util/vao/SubVoxelVAO";
    public static final int SUB_VOXEL_VERTEX_STRIDE = 5;
    public static final int SUB_VOXEL_TILE_OFFSET = 4;
    public static final int SUB_VOXEL_AXIS_COUNT = 3;
    public static final float SUB_VOXEL_WALL_EDGE_SNAP = 0.25f;
    public static final String[] SUB_VOXEL_WALL_AXIS_KEYS = { "x", "y", "z" };
    public static final int SUB_VOXEL_WALL_AXIS_SHIFT = 60;
    public static final int SUB_VOXEL_WALL_X_SHIFT = 40;
    public static final int SUB_VOXEL_WALL_Y_SHIFT = 20;
    public static final long SUB_VOXEL_WALL_COORDINATE_MASK = (1L << SUB_VOXEL_WALL_Y_SHIFT) - 1;
    public static final int SUB_VOXEL_QUAD_FACE = 0;
    public static final int SUB_VOXEL_QUAD_PLANE = 1;
    public static final int SUB_VOXEL_QUAD_U = 2;
    public static final int SUB_VOXEL_QUAD_V = 3;
    public static final int SUB_VOXEL_QUAD_WIDTH = 4;
    public static final int SUB_VOXEL_QUAD_HEIGHT = 5;
    public static final int SUB_VOXEL_QUAD_PART = 6;
    public static final int SUB_VOXEL_QUAD_STRIDE = 7;
    public static final int SUB_VOXEL_PLANE_WORDS = EngineSetting.SUB_VOXEL_RESOLUTION
            * EngineSetting.SUB_VOXEL_RESOLUTION / Long.SIZE;
    public static final int SUB_VOXEL_BLOCK_PLANE_WORDS = EngineSetting.AXIS_COUNT * EngineSetting.SUB_VOXEL_RESOLUTION
            * SUB_VOXEL_PLANE_WORDS;
    public static final int SUB_VOXEL_WALL_CELL_STRIDE = 3;
    public static final int SUB_VOXEL_WALL_CELL_ENTRY = 2;

    // Mesh Files
    public static final String MESH_KEY_RIG = "rig";
    public static final String MESH_KEY_VAO = "vao";
    public static final String MESH_KEY_VBO = "vbo";
    public static final String MESH_KEY_IBO = "ibo";
    public static final String MESH_KEY_MESH = "mesh";
    public static final String MESH_KEY_SUB_VOXELS = "subvoxels";
    public static final String MESH_KEY_VERTICES = "vertices";
    public static final String MESH_KEY_QUADS = "quads";
    public static final String MESH_KEY_POSITIONS = "positions";
    public static final String MESH_KEY_BONES = "bones";
    public static final String MESH_KEY_INFLUENCE_COUNTS = "influence_counts";
    public static final String MESH_KEY_INFLUENCE_BONES = "influence_bones";
    public static final String MESH_KEY_INFLUENCE_WEIGHTS = "influence_weights";
    public static final String MESH_KEY_FACE_CORNERS = "face_corners";
    public static final String MESH_KEY_TEXTURES = "textures";
    public static final String MESH_KEY_QUAD_TEXTURES = "quad_textures";
    public static final String MESH_KEY_ZONES = "zones";
    public static final String MESH_KEY_QUAD_ZONES = "quad_zones";
    public static final String MESH_KEY_QUAD_UV_FLAGS = "quad_uv_flags";
    public static final String MESH_KEY_QUAD_UVS = "quad_uvs";
    public static final int MESH_QUAD_UV_FLOATS = RenderSetting.QUAD_VERTEX_COUNT * RIGGED_MESH_UV_FLOATS;
    public static final String MESH_KEY_SEAMS = "seams";
    public static final String MESH_KEY_MASKS = "masks";
    public static final String MESH_KEY_MORPHS = "morphs";
    public static final String MESH_KEY_VALUES = "values";
    public static final String MESH_KEY_DELTAS = "deltas";
    public static final String MESH_KEY_NORMALS = "normals";
    public static final String MESH_KEY_AUTHORED_NORMALS = "authored_normals";
    public static final String MESH_KEY_STAMPS = "stamps";
    public static final String MESH_KEY_QUAD_STAMPS = "quad_stamps";
    public static final String MESH_STAMP_KEY_NAME = "name";
    public static final String MESH_STAMP_KEY_SIDE = "side";
    public static final String MESH_STAMP_KEY_STAMP = "stamp";

    // Rig Files
    public static final String RIG_KEY_BONES = "bones";
    public static final String RIG_KEY_FOLLOWS = "follows";
    public static final String RIG_KEY_NAME = "name";
    public static final String RIG_KEY_POSITION = "position";
    public static final String RIG_KEY_ROTATION = "rotation";
    public static final String RIG_KEY_SLIDERS = "sliders";
    public static final String RIG_KEY_PARENT = "parent";
    public static final String RIG_KEY_IK = "ik";
    public static final String RIG_KEY_POLE = "pole";
    public static final String RIG_KEY_SPRINGS = "springs";
    public static final String RIG_KEY_STIFFNESS = "stiffness";
    public static final String RIG_KEY_DAMPING = "damping";
    public static final String RIG_KEY_GRAVITY = "gravity";
    public static final String RIG_KEY_DRAG = "drag";
    public static final String RIG_KEY_RADIUS = "radius";
    public static final String RIG_KEY_COLLIDERS = "colliders";
    public static final String RIG_KEY_BONE = "bone";
    public static final String RIG_KEY_SHAPE = "shape";
    public static final String RIG_KEY_OFFSET = "offset";
    public static final String RIG_KEY_START = "start";
    public static final String RIG_KEY_END = "end";
    public static final String RIG_KEY_PARTS = "parts";
    public static final String RIG_KEY_HOLDS = "holds";
    public static final String RIG_KEY_SHOWS = "shows";
    public static final String RIG_KEY_FACE = "face";
    public static final String RIG_KEY_POSES = "poses";
    public static final String RIG_KEY_SIZE = "size";
    public static final float DEFAULT_BONE_SIZE = 0.25f;

    // Rig IK
    public static final int RIG_IK_CHAIN_BONES = 3;
    public static final int RIG_IK_ROOT = 0;
    public static final int RIG_IK_MIDDLE = 1;
    public static final int RIG_IK_END = 2;

    // Bone Sliders
    public static final float BONE_SLIDER_MOVE_RANGE = 0.01f;
    public static final float BONE_SLIDER_TURN_RANGE = 15f;
    public static final float BONE_SLIDER_SIZE_RANGE = 0.25f;
    public static final int BONE_SLIDER_KIND_MOVE = 0;
    public static final int BONE_SLIDER_KIND_TURN = 1;
    public static final int BONE_SLIDER_KIND_SIZE = 2;
    public static final float[] BONE_SLIDER_DEFAULT_RANGES = {
            BONE_SLIDER_MOVE_RANGE, BONE_SLIDER_TURN_RANGE, BONE_SLIDER_SIZE_RANGE };

    // Skinned Variants
    public static final String SKINNED_VARIANT_KEY_NAME = "name";
    public static final String SKINNED_VARIANT_KEY_RELIEF = "relief";
    public static final String SKINNED_VARIANT_KEY_TEXTURE = "texture";
    public static final String SKINNED_VARIANT_KEY_DEFAULT = "default";

    // Sub-Voxel Files
    public static final String SUB_VOXEL_KEY_RESOLUTION = "resolution";
    public static final String SUB_VOXEL_KEY_SIZE = "size";
    public static final String SUB_VOXEL_KEY_PARTS = "parts";
    public static final String SUB_VOXEL_KEY_NAME = "name";
    public static final String SUB_VOXEL_KEY_TEXTURE = "texture";
    public static final String SUB_VOXEL_KEY_BOXES = "boxes";
    public static final String SUB_VOXEL_KEY_WALLS = "walls";
    public static final String SUB_VOXEL_KEY_FROM = "from";
    public static final String SUB_VOXEL_KEY_TO = "to";

    // Primitive Mesh
    public static final int PRIMITIVE_VERTEX_POSITION_FLOATS = 2;
    public static final int PRIMITIVE_RIBBON_VERTICES_PER_STEP = 2;
    public static final int[] PRIMITIVE_RIBBON_QUAD_CORNERS = { 0, 2, 3, 0, 3, 1 };

    // Shape Mesh
    public static final int SHAPE_MESH_SPHERE = 0;
    public static final int SHAPE_MESH_CUBE = 1;
    public static final int SHAPE_MESH_CYLINDER = 2;
    public static final int SHAPE_MESH_PLANE = 3;
    public static final int SHAPE_MESH_VERTEX_FLOATS = 8;
    public static final int SHAPE_MESH_SPHERE_SEGMENTS = 48;
    public static final int SHAPE_MESH_SPHERE_RINGS = 24;
    public static final float SHAPE_MESH_RADIUS = 0.5f;
    public static final float SHAPE_MESH_SPHERE_U_REPEAT = 2f;
    public static final float SHAPE_MESH_CUBE_HALF_EXTENT = 0.35f;
    public static final float[][] SHAPE_MESH_CUBE_FACES = {
            { 1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f },
            { -1f, 0f, 0f, 0f, 0f, 1f, 0f, 1f, 0f },
            { 0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f },
            { 0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f },
            { 0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, -1f },
            { 0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f } };
    public static final int SHAPE_MESH_FACE_NORMAL_OFFSET = 0;
    public static final int SHAPE_MESH_FACE_U_AXIS_OFFSET = 3;
    public static final int SHAPE_MESH_FACE_V_AXIS_OFFSET = 6;
    public static final float[][] SHAPE_MESH_QUAD_CORNERS = { { -1f, -1f }, { 1f, -1f }, { 1f, 1f }, { -1f, 1f } };
    public static final float SHAPE_MESH_CAP_UV_MIDDLE = 0.5f;
    public static final int SHAPE_MESH_CYLINDER_SEGMENTS = 48;
    public static final float SHAPE_MESH_CYLINDER_RADIUS = 0.35f;
    public static final float SHAPE_MESH_CYLINDER_HALF_HEIGHT = 0.35f;
    public static final float SHAPE_MESH_CYLINDER_U_REPEAT = 3f;
    public static final float SHAPE_MESH_PLANE_HALF_EXTENT = 0.5f;

    // Overlay Mesh
    public static final int OVERLAY_MESH_VERTEX_FLOATS = 12;

    // Macro Mesh
    public static final int MACRO_VERTEX_FLOAT_COUNT = 6;
    public static final int MACRO_VERTEX_X = 0;
    public static final int MACRO_VERTEX_Z = 2;
    public static final int MACRO_VERTEX_TOP_COLOR = 3;
    public static final int MACRO_VERTEX_SIDE_COLOR = 4;
    public static final int MACRO_VERTEX_COVER = 5;
    public static final int MACRO_TILE_EDGE_COUNT = 4;
    public static final int MACRO_SKIRT_VERTICES = 2;
    public static final float MACRO_SKIRT_DEPTH_CELLS = 1f;
    public static final int MACRO_STAND_IN_SHAPE_INTS = 2;

    // Vehicle Mesh Branch
    public static final int VEHICLE_QUAD_SIDES = 2;
    public static final float VEHICLE_CABLE_HALF_WIDTH = 0.06f;
    public static final int QUAD_TRIANGLE_COUNT = 2;

    // Rendering Pipeline
    public static final int COMPOSITE_BUFFER_INITIAL_CAPACITY = 64;
    public static final int[] DYNAMIC_PACKET_NO_OFFSET_INDICES = {};
    public static final float[] DYNAMIC_PACKET_NO_OFFSETS = {};
    public static final float MESH_UV_EDGE_INSET_TEXELS = 0.05f;
    public static final int[] QUAD_INDEX_CORNERS = { 0, 1, 2, 2, 3, 0 };
    public static final int[] QUAD_INDEX_CORNERS_REVERSED = { 0, 3, 2, 2, 1, 0 };
    public static final int QUAD_CORNER_FIRST = 0;
    public static final int QUAD_CORNER_SECOND = 1;
    public static final int QUAD_CORNER_THIRD = 2;
    public static final int QUAD_CORNER_FOURTH = 3;

    // Mesh Limits
    public static final int MESH_VERT_LIMIT = 32767;
    public static final int TRIANGLE_INDEX_COUNT = 3;

    // Partial Geometry Branch
    public static final int PARTIAL_CELLS_PER_EDGE_ENTRY = 1;
}

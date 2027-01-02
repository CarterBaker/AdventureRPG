package application.bootstrap.worldpipeline;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.oceanpipeline.OceanSetting;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;

public class WorldSetting {

    /*
     * Every constant the world pipeline owns: the globe, blocks, grids, chunks and their streaming, ticks, liquids,
     * coverings, world rendering, the generation, settlement, construct and away life values, particles, waterfall
     * spray, bubbles and the stream and flight benchmarks.
     */

    // Architecture
    public static final char ARCHITECTURE_SLOT_SEPARATOR = '/';
    public static final String ARCHITECTURE_KEY_DISPLAY_NAME = "display_name";
    public static final String ARCHITECTURE_KEY_LAYOUTS = "layouts";
    public static final String ARCHITECTURE_KEY_WALL = "wall";
    public static final String ARCHITECTURE_KEY_BLOCK = "block";
    public static final String ARCHITECTURE_KEY_CAP_BLOCK = "cap_block";
    public static final String ARCHITECTURE_KEY_HEIGHT_BLOCKS = "height_blocks";
    public static final String ARCHITECTURE_KEY_THICKNESS_BLOCKS = "thickness_blocks";
    public static final String ARCHITECTURE_KEY_BLOCKS = "blocks";
    public static final String ARCHITECTURE_KEY_FURNITURE = "furniture";

    // Architecture Builder View
    public static final short DEFAULT_BLOCK_ORIENTATION = (short) (ItemSetting.DEFAULT_BLOCK_DIRECTION * 4);

    // Away Life
    public static final float DEFAULT_AWAY_LIFE_SET_DOWN_DAYS = 1f;
    public static final String AWAY_LIFE_KEY_PERIL_PER_DAY = "peril_per_day";
    public static final String AWAY_LIFE_KEY_STAGES = "stages";
    public static final String AWAY_LIFE_KEY_RACES = "races";
    public static final String AWAY_LIFE_KEY_WARNING = "warning";
    public static final String AWAY_LIFE_KEY_SET_DOWN_DAYS = "set_down_days";
    public static final String AWAY_LIFE_KEY_SET_DOWN = "set_down";
    public static final String AWAY_LIFE_KEY_DAYS = "days";
    public static final String AWAY_LIFE_KEY_BUILDS = "builds";
    public static final String AWAY_LIFE_KEY_CONSTRUCT = "construct";
    public static final String AWAY_LIFE_KEY_WEIGHT = "weight";
    public static final String AWAY_LIFE_KEY_REPLACES = "replaces";
    public static final String AWAY_LIFE_RACE_NAME_OPEN = " (";
    public static final String AWAY_LIFE_RACE_NAME_CLOSE = ")";

    // Away Life Site
    public static final int AWAY_LIFE_SITE_REACH_BLOCKS = 72;
    public static final int AWAY_LIFE_SITE_STEP_BLOCKS = 3;
    public static final int CONSTRUCT_QUARTER_TURN_COUNT = 4;
    public static final long AWAY_LIFE_TURN_SALT = 0x9B05688C2B3E6C1FL;
    public static final long AWAY_LIFE_SITE_SALT = 0x510E527FADE682D1L;
    public static final double AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS = 4.0;
    public static final int AWAY_LIFE_SITE_SAMPLE_BLOCKS = 2;
    public static final int AWAY_LIFE_SITE_MAX_SLOPE_BLOCKS = 3;
    public static final int AWAY_LIFE_BESIDE_GAP_BLOCKS = 2;
    public static final int WORLD_PLACEMENT_LAYOUT_CELL = 0;
    public static final int AWAY_LIFE_SITE_MIN_RING_SAMPLES = 8;

    // Away Life Stay
    public static final double AWAY_LIFE_MIN_DAYS = 1.0;
    public static final double AWAY_LIFE_HOME_REACH_BLOCKS = 96.0;
    public static final double AWAY_LIFE_OWNED_HOME_REACH_BLOCKS = 128.0;
    public static final long AWAY_LIFE_PERIL_SALT = 0xA54FF53A5F1D36F1L;
    public static final long AWAY_LIFE_BUILD_SALT = 0x3C6EF372FE94F82BL;
    public static final long AWAY_LIFE_STAGE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final double BLOCK_CENTER_OFFSET = 0.5;

    // Batch
    public static final int CHUNK_WORK_BATCH = 4;

    // Biome Arpg
    public static final String BIOME_KEY_SURFACE_BLOCK = "surface_block";
    public static final String DEFAULT_SURFACE_BLOCK_NAME = "TerraArcanaBlocks/Dirt Block";
    public static final String BIOME_KEY_SUBSURFACE_BLOCK = "subsurface_block";
    public static final String DEFAULT_SUBSURFACE_BLOCK_NAME = "TerraArcanaBlocks/Dirt Block";
    public static final String BIOME_KEY_UNDERWATER_BLOCK = "underwater_block";
    public static final String DEFAULT_UNDERWATER_BLOCK_NAME = "TerraArcanaBlocks/Sand";
    public static final String DEFAULT_STONE_BLOCK_NAME = "TerraArcanaBlocks/Stone Block";
    public static final String BIOME_KEY_ROCK_BLOCK = "rock_block";
    public static final float DEFAULT_BIOME_ROCK_SLOPE = 1.3f;
    public static final String BIOME_KEY_ROCK_SLOPE = "rock_slope";
    public static final String BIOME_KEY_SURFACE_COVERING = "surface_covering";
    public static final String BIOME_KEY_ROCK_COVERING = "rock_covering";
    public static final String BIOME_KEY_UNDERWATER_COVERING = "underwater_covering";
    public static final String BIOME_KEY_OCEAN_WATER = "ocean_water";
    public static final String BIOME_KEY_CONTINENTALNESS_SPLINE = "continentalness_spline";
    public static final String BIOME_KEY_X = "x";
    public static final String BIOME_KEY_HEIGHT_BLOCKS = "height_blocks";
    public static final String BIOME_KEY_EROSION_SPLINE = "erosion_spline";
    public static final String BIOME_KEY_AMPLITUDE_BLOCKS = "amplitude_blocks";
    public static final String BIOME_KEY_PEAKS_VALLEYS_SPLINE = "peaks_valleys_spline";
    public static final String BIOME_KEY_CONTRIBUTION = "contribution";
    public static final float TERRAIN_DETAIL_AMPLITUDE_BLOCKS = 3.0f;
    public static final String BIOME_KEY_DETAIL_AMPLITUDE_BLOCKS = "detail_amplitude_blocks";
    public static final float TERRAIN_DETAIL_WAVELENGTH_BLOCKS = 40.0f;
    public static final String BIOME_KEY_DETAIL_WAVELENGTH_BLOCKS = "detail_wavelength_blocks";
    public static final float DEFAULT_BIOME_TERRAIN_HEIGHT_SCALE = 1.0f;
    public static final String BIOME_KEY_TERRAIN_HEIGHT_SCALE = "terrain_height_scale";
    public static final String BIOME_KEY_PLACE_NAMING = "place_naming";
    public static final int BIOME_MAX_VEINS = 12;
    public static final String BIOME_KEY_DISPLAY_NAME = "display_name";
    public static final int BIOME_MAP_COLOR_UNDEFINED = -1;
    public static final String BIOME_NAMING_NONE = "";
    public static final String BIOME_KEY_TONGUE = "tongue";
    public static final String BIOME_NAMING_OWNER = "Biome ";
    public static final String BIOME_KEY_WEATHERS = "weathers";
    public static final String BIOME_KEY_NAME = "name";
    public static final String BIOME_KEY_CHANCE = "chance";
    public static final String BIOME_KEY_MAP_COLOR = "map_color";
    public static final String DEFAULT_BIOME_COVERING_TINT = "#8CB85C";
    public static final String BIOME_KEY_COVERING_TINT = "covering_tint";
    public static final String BIOME_KEY_COVERING = "covering";
    public static final int COVERAGE_LEVEL_BITS = 4;
    public static final int COVERAGE_LEVEL_MAX = (1 << COVERAGE_LEVEL_BITS) - 1;
    public static final String BIOME_KEY_LEVEL = "level";
    public static final int DEFAULT_BIOME_COVERING_VARIANCE = 0;
    public static final String BIOME_KEY_VARIANCE = "variance";
    public static final String BIOME_KEY_PROBABLE_BIOMES = "probable_biomes";
    public static final float BIOME_PROBABLE_DEFAULT_MIN_SIZE_BLOCKS = 192f;
    public static final String BIOME_KEY_MIN_SIZE_BLOCKS = "min_size_blocks";
    public static final String BIOME_KEY_MAX_SIZE_BLOCKS = "max_size_blocks";
    public static final float BIOME_PROBABLE_DEFAULT_MAX_SIZE_BLOCKS = 1024f;
    public static final int BIOME_PROBABLE_DEFAULT_MIN_ARMS = 1;
    public static final String BIOME_KEY_MIN_ARMS = "min_arms";
    public static final int BIOME_PROBABLE_DEFAULT_MAX_ARMS = 3;
    public static final String BIOME_KEY_MAX_ARMS = "max_arms";
    public static final int BIOME_PROBABLE_SHAPE_MAX_ARMS = 6;
    public static final float BIOME_PROBABLE_DEFAULT_MIN_CORE_SCALE = 0.4f;
    public static final String BIOME_KEY_MIN_CORE_SCALE = "min_core_scale";
    public static final String BIOME_KEY_MAX_CORE_SCALE = "max_core_scale";
    public static final float BIOME_PROBABLE_DEFAULT_MAX_CORE_SCALE = 0.7f;
    public static final String BIOME_KEY_EDGE = "edge";
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_BAND = 0.3f;
    public static final String BIOME_KEY_SOFT_BAND = "soft_band";
    public static final String BIOME_KEY_SHARP_BAND = "sharp_band";
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_SHARE = 0f;
    public static final String BIOME_KEY_SHARP_SHARE = "sharp_share";
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_WAVELENGTH = 0.3f;
    public static final String BIOME_KEY_SHARP_WAVELENGTH = "sharp_wavelength";
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_RISE = 0.6f;
    public static final String BIOME_KEY_SHARP_RISE = "sharp_rise";
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_ROUGHNESS = 0.25f;
    public static final String BIOME_KEY_ROUGHNESS = "roughness";
    public static final String BIOME_KEY_PLACEMENT = "placement";
    public static final String BIOME_KEY_BEACH_BIOME = "beach_biome";
    public static final String AWAY_LIFE_NONE = "";
    public static final String BIOME_KEY_AWAY_LIFE = "away_life";
    public static final String BIOME_KEY_HABITABILITY = "habitability";
    public static final float DEFAULT_BIOME_HABITABILITY = 1f;
    public static final float BIOME_OCEAN_HABITABILITY = 0f;
    public static final float DEFAULT_BIOME_TEMPERATURE = 0f;
    public static final String BIOME_KEY_TEMPERATURE = "temperature";
    public static final String BIOME_KEY_WATER_LEVEL_BLOCKS = "water_level_blocks";
    public static final int LAKE_LEVEL_UNDEFINED = Integer.MIN_VALUE;
    public static final int TERRAIN_MIN_HEIGHT_BLOCKS = 24;
    public static final int TERRAIN_MAX_HEIGHT_BLOCKS = 900;
    public static final String BIOME_KEY_WATER_LEVEL_OFFSET_BLOCKS = "water_level_offset_blocks";
    public static final String BIOME_KEY_RELIEF = "relief";
    public static final String BIOME_KEY_RELATIVE = "relative";
    public static final float DEFAULT_BIOME_RELIEF_CROWN = 0f;
    public static final String BIOME_KEY_CROWN = "crown";
    public static final String BIOME_KEY_CLIFFS = "cliffs";
    public static final float DEFAULT_BIOME_CLIFF_STEP_BLOCKS = 10f;
    public static final String BIOME_KEY_STEP_BLOCKS = "step_blocks";
    public static final float DEFAULT_BIOME_CLIFF_STRENGTH = 0.85f;
    public static final String BIOME_KEY_STRENGTH = "strength";
    public static final float DEFAULT_BIOME_CLIFF_COVERAGE = 0.5f;
    public static final String BIOME_KEY_COVERAGE = "coverage";
    public static final String BIOME_KEY_RIDGES = "ridges";
    public static final float DEFAULT_BIOME_RIDGE_WAVELENGTH_BLOCKS = 220f;
    public static final String BIOME_KEY_WAVELENGTH_BLOCKS = "wavelength_blocks";
    public static final String BIOME_KEY_COAST = "coast";
    public static final String BIOME_KEY_CLIFF_HEIGHT_BLOCKS = "cliff_height_blocks";
    public static final float DEFAULT_BIOME_COAST_COVERAGE = 0.6f;
    public static final float DEFAULT_BIOME_COAST_OVERHANG_BLOCKS = 2f;
    public static final String BIOME_KEY_OVERHANG_BLOCKS = "overhang_blocks";
    public static final float DEFAULT_BIOME_COAST_SEA_CAVES = 0.4f;
    public static final String BIOME_KEY_SEA_CAVES = "sea_caves";
    public static final String BIOME_KEY_RIVER = "river";
    public static final float DEFAULT_BIOME_RIVER_RUNOFF = 1f;
    public static final String BIOME_KEY_RUNOFF = "runoff";
    public static final float DEFAULT_BIOME_RIVER_MEANDER = 0.5f;
    public static final String BIOME_KEY_MEANDER = "meander";
    public static final int DEFAULT_BIOME_RIVER_INCISION_BLOCKS = 2;
    public static final String BIOME_KEY_INCISION_BLOCKS = "incision_blocks";
    public static final float DEFAULT_BIOME_RIVER_WALL_SLOPE = 0.6f;
    public static final String BIOME_KEY_WALL_SLOPE = "wall_slope";
    public static final int DEFAULT_BIOME_RIVER_FLOODPLAIN_BLOCKS = 3;
    public static final String BIOME_KEY_FLOODPLAIN_BLOCKS = "floodplain_blocks";
    public static final float DEFAULT_BIOME_RIVER_WIDTH_SCALE = 1f;
    public static final String BIOME_KEY_WIDTH_SCALE = "width_scale";
    public static final float DEFAULT_BIOME_RIVER_DEPTH_SCALE = 1f;
    public static final String BIOME_KEY_DEPTH_SCALE = "depth_scale";
    public static final String BIOME_KEY_BED_BLOCK = "bed_block";
    public static final String BIOME_KEY_BANK_BLOCK = "bank_block";
    public static final String BIOME_KEY_WALL_BLOCK = "wall_block";
    public static final float DEFAULT_BIOME_RIVER_UNDERGROUND = 0f;
    public static final String BIOME_KEY_UNDERGROUND = "underground";
    public static final int DEFAULT_BIOME_RIVER_TUNNEL_HEADROOM_BLOCKS = 5;
    public static final String BIOME_KEY_TUNNEL_HEADROOM_BLOCKS = "tunnel_headroom_blocks";
    public static final int RIVER_MAX_INCISION_BLOCKS = 160;
    public static final int RIVER_MAX_FLOODPLAIN_BLOCKS = 24;
    public static final int RIVER_TUNNEL_MIN_HEADROOM_BLOCKS = 2;
    public static final String BIOME_KEY_CAVES = "caves";
    public static final float DEFAULT_BIOME_CAVE_TUNNELS = 0.6f;
    public static final String BIOME_KEY_TUNNELS = "tunnels";
    public static final float DEFAULT_BIOME_CAVE_CAVERNS = 0.4f;
    public static final String BIOME_KEY_CAVERNS = "caverns";
    public static final float DEFAULT_BIOME_CAVE_NOODLES = 0.4f;
    public static final String BIOME_KEY_NOODLES = "noodles";
    public static final float DEFAULT_BIOME_CAVE_LAKES = 0.35f;
    public static final String BIOME_KEY_LAKES = "lakes";
    public static final int CAVE_WORLD_FLOOR_BLOCKS = 6;
    public static final int DEFAULT_BIOME_CAVE_MIN_HEIGHT_BLOCKS = CAVE_WORLD_FLOOR_BLOCKS;
    public static final String BIOME_KEY_MIN_HEIGHT_BLOCKS = "min_height_blocks";
    public static final int DEFAULT_BIOME_CAVE_MAX_DEPTH_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final String BIOME_KEY_MAX_DEPTH_BLOCKS = "max_depth_blocks";
    public static final boolean DEFAULT_BIOME_CAVE_ENTRANCES = true;
    public static final String BIOME_KEY_ENTRANCES = "entrances";
    public static final String BIOME_KEY_CAVE_BIOMES = "cave_biomes";
    public static final int BIOME_MAX_CAVE_BIOMES = 6;
    public static final String BIOME_KEY_CAVE_BIOME = "cave_biome";
    public static final float DEFAULT_BIOME_CAVE_BIOME_CHANCE = 0.25f;
    public static final int DEFAULT_BIOME_CAVE_BIOME_MIN_HEIGHT_BLOCKS = 0;
    public static final int DEFAULT_BIOME_CAVE_BIOME_MAX_HEIGHT_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final String BIOME_KEY_MAX_HEIGHT_BLOCKS = "max_height_blocks";
    public static final int DEFAULT_BIOME_CAVE_BIOME_MAX_DEPTH_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final String BIOME_KEY_VEINS = "veins";
    public static final String BIOME_KEY_ARCHITECTURES = "architectures";
    public static final String BIOME_KEY_TREES = "trees";
    public static final int BIOME_MAX_TREE_KINDS = 8;
    public static final String BIOME_KEY_TREE = "tree";
    public static final String DEFAULT_BIOME_TREE_DISTRIBUTION = "scattered";
    public static final String BIOME_KEY_DISTRIBUTION = "distribution";
    public static final int DEFAULT_BIOME_TREE_SPACING_BLOCKS = 12;
    public static final String BIOME_KEY_SPACING_BLOCKS = "spacing_blocks";
    public static final float DEFAULT_BIOME_TREE_CHANCE = 0.5f;
    public static final float DEFAULT_BIOME_TREE_CLUSTER_RADIUS_BLOCKS = 8f;
    public static final String BIOME_KEY_CLUSTER_RADIUS_BLOCKS = "cluster_radius_blocks";
    public static final int DEFAULT_BIOME_TREE_MIN_CLUSTER_TREES = 3;
    public static final int DEFAULT_BIOME_TREE_MAX_CLUSTER_TREES = 6;
    public static final float DEFAULT_BIOME_TREE_PATCH_WAVELENGTH_BLOCKS = 96f;
    public static final String BIOME_KEY_PATCH_WAVELENGTH_BLOCKS = "patch_wavelength_blocks";
    public static final float DEFAULT_BIOME_TREE_PATCH_COVERAGE = 0.6f;
    public static final String BIOME_KEY_PATCH_COVERAGE = "patch_coverage";
    public static final String BIOME_KEY_CLUSTER_TREES = "cluster_trees";
    public static final int BIOME_MIN_TREE_SPACING_BLOCKS = 2;
    public static final int BIOME_MAX_TREE_CLUSTER_RADIUS_BLOCKS = 48;
    public static final int BIOME_MAX_CLUSTER_TREES = 24;
    public static final String BIOME_KEY_CONTENT = "content";
    public static final float DEFAULT_BIOME_VEIN_ABUNDANCE = 0.3f;
    public static final String BIOME_KEY_ABUNDANCE = "abundance";
    public static final float DEFAULT_BIOME_VEIN_THICKNESS_BLOCKS = 2f;
    public static final String BIOME_KEY_THICKNESS_BLOCKS = "thickness_blocks";
    public static final int DEFAULT_BIOME_VEIN_MIN_HEIGHT_BLOCKS = 0;
    public static final int DEFAULT_BIOME_VEIN_MAX_HEIGHT_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final int DEFAULT_BIOME_VEIN_MAX_DEPTH_BLOCKS = 48;

    // Biome Blend
    public static final int BIOME_FIELD_MAX_CONTRIBUTORS = 12;

    // Biome Field
    public static final int BIOME_MAP_SAMPLE_COUNT = 4;
    public static final float BIOME_BORDER_WARP_FREQUENCY = 0.5f;
    public static final float BIOME_BORDER_WARP_DETAIL_FREQUENCY = 2.7f;
    public static final float BIOME_BORDER_WARP_STRENGTH_PIXELS = 0.4f;
    public static final float BIOME_BORDER_WARP_DETAIL_STRENGTH_PIXELS = 0.11f;
    public static final int BIOME_FIELD_CORNER_LOW_LOW = 0;
    public static final int BIOME_FIELD_CORNER_HIGH_LOW = 1;
    public static final int BIOME_FIELD_CORNER_LOW_HIGH = 2;
    public static final int BIOME_FIELD_CORNER_HIGH_HIGH = 3;
    public static final double BIOME_FIELD_SHAPE_BOUND_RADIUS = 0.5;
    public static final float BIOME_PROBABLE_SHAPE_BODY_MAX_RADIUS = 0.28f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_RADIUS = 0.22f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_TAPER = 1.2f;
    public static final double BIOME_FIELD_SHAPE_MAX_CAPSULE_RADIUS = Math.max( BIOME_PROBABLE_SHAPE_BODY_MAX_RADIUS,
            BIOME_PROBABLE_SHAPE_ARM_MAX_RADIUS * BIOME_PROBABLE_SHAPE_ARM_MAX_TAPER);
    public static final float BIOME_PROBABLE_SHAPE_WARP_STRENGTH = 0.09f;
    public static final float BIOME_PROBABLE_MAX_CELL_OCCUPANCY = 0.45f;
    public static final int BIOME_FIELD_DRAW_CENTER_X = 1;
    public static final int BIOME_FIELD_DRAW_CENTER_Z = 2;
    public static final long BIOME_PROBABLE_SHAPE_SEED = 0x9C3B7E14A5D2068FL;
    public static final float BIOME_PROBABLE_NO_PATCH_SHAPE = Float.POSITIVE_INFINITY;
    public static final long BIOME_PROBABLE_CORE_SEED = 0x6B19E4D03C7A5F28L;
    public static final float BIOME_PROBABLE_EXCLUSIVE_DIVIDE = 0.35f;
    public static final int BIOME_FIELD_DRAW_DIAMETER = 3;
    public static final int BIOME_FIELD_DRAW_ARMS = 4;
    public static final int BIOME_PROBABLE_MAX_PATCHES_PER_CELL = 32;
    public static final long BIOME_PROBABLE_EDGE_SHARP_SEED = 0x71C4E9A03B5D28F6L;
    public static final float BIOME_PROBABLE_EDGE_SHARP_SPAN = 0.6f;
    public static final float BIOME_PROBABLE_EDGE_SHARP_FADE = 0.25f;
    public static final long BIOME_PROBABLE_SHAPE_WARP_SEED = 0x58D2A97E1F04C6B3L;
    public static final float BIOME_PROBABLE_SHAPE_WARP_FREQUENCY = 1.4f;
    public static final long BIOME_PROBABLE_EDGE_NOISE_SEED = 0x2E8A5C71D94B0F63L;
    public static final float BIOME_PROBABLE_EDGE_NOISE_FREQUENCY = 2.4f;
    public static final float BIOME_PROBABLE_EDGE_DETAIL_FREQUENCY = 6.5f;
    public static final float BIOME_PROBABLE_EDGE_DETAIL_WEIGHT = 0.45f;
    public static final float BIOME_PROBABLE_SHAPE_BODY_MIN_RADIUS = 0.16f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_CENTER_CHANCE = 0.15f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_CONTINUE_CHANCE = 0.35f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_BEND = 2.0f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_BRANCH_CHANCE = 0.3f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_BRANCH_MIN_POSITION = 0.35f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_RADIUS = 0.12f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_TAPER = 0.65f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_LENGTH = 0.2f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_LENGTH = 0.4f;
    public static final int BIOME_PROBABLE_SHAPE_AREA_RESOLUTION = 48;
    public static final int BIOME_PROBABLE_SHAPE_AREA_SAMPLES = 64;
    public static final double BIOME_FIELD_SHAPE_EXTENT_RADIUS = BIOME_FIELD_SHAPE_BOUND_RADIUS
            + BIOME_PROBABLE_SHAPE_WARP_STRENGTH;
    public static final float BIOME_SHORE_BUFFER_FULL_OCEAN_SHARE = 0.12f;
    public static final float BIOME_BLEND_BAND_PIXELS = 0.9f;

    // Biome
    public static final long BIOME_PROBABLE_SEED = 0x4F1D2C6E9A7B31F5L;
    public static final long BIOME_BORDER_WARP_SEED = 0x8B3C9F1E2A47D5B1L;
    public static final float BIOME_PROBABLE_INVERTED_COVERAGE = 0.5f;

    // Biome Tree
    public static final float TREE_NO_SPREAD = 0f;

    // Block
    public static final String AIR_BLOCK_NAME = "TerraArcanaBlocks/Air";
    public static final String COVERING_DROP_NONE = "";
    public static final String BLOCK_KEY_BLOCKS = "blocks";
    public static final String BLOCK_KEY_NAME = "name";
    public static final String BLOCK_KEY_TYPE = "type";
    public static final String BLOCK_KEY_ROTATION = "rotation";
    public static final String BLOCK_KEY_NATURAL = "natural";
    public static final int BLOCK_MATERIAL_NONE = -1;
    public static final String BLOCK_KEY_MATERIAL = "material";
    public static final int BLOCK_TEXTURE_UNDEFINED = -1;
    public static final String BLOCK_KEY_TEXTURE = "texture";
    public static final String[] BLOCK_KEY_FACE_TEXTURES =
            { "northTex", "eastTex", "southTex", "westTex", "upTex", "downTex" };
    public static final String BLOCK_KEY_BREAK_TIER = "break_tier";
    public static final String BLOCK_KEY_DURABILITY = "durability";
    public static final String BLOCK_KEY_REQUIRED_TOOL = "required_tool";
    public static final String BLOCK_KEY_ITEM_TEXTURE = "item_texture";
    public static final float BLOCK_VISCOSITY_UNDEFINED = -1.0f;
    public static final String BLOCK_KEY_VISCOSITY = "viscosity";
    public static final String BLOCK_KEY_MELTS = "melts";
    public static final String BLOCK_KEY_MELTS_TEMPERATURE = "temperature";
    public static final String BLOCK_KEY_MELTS_RATE = "octants_per_degree_day";
    public static final String BLOCK_KEY_SOUND = "sound";
    public static final String BLOCK_KEY_OUTSIDE = "outside";
    public static final String BLOCK_KEY_FACES = "faces";
    public static final String[] BLOCK_KEY_SIDED_FACES = { "north", "east", "south", "west", "up", "down" };
    public static final String BLOCK_KEY_INSIDE = "inside";
    public static final String BLOCK_SIDED_NAME_SEPARATOR = " ";
    public static final String BLOCK_SIDED_LINING_SEPARATOR = " Lined ";
    public static final int BLOCK_MAP_COLOR_UNDEFINED = -1;

    // Block Buffer
    public static final int ENCODED_FACE_SPIN_COUNT = 4;
    public static final int ENCODED_ORIENTATION_COUNT = GeometrySetting.SUB_VOXEL_FACE_COUNT * ENCODED_FACE_SPIN_COUNT;

    // Block Palette
    public static final int BLOCK_PALETTE_WORD_BITS = Long.SIZE;
    public static final int BLOCK_PALETTE_WORD_SHIFT = Integer.numberOfTrailingZeros(BLOCK_PALETTE_WORD_BITS);
    public static final int BLOCK_PALETTE_WORD_MASK = BLOCK_PALETTE_WORD_BITS - 1;
    public static final int CHUNK_COORDINATE_MASK = EngineSetting.CHUNK_SIZE - 1;

    // Block Placement
    public static final short LIQUID_LEVEL_MAX = 64;
    public static final short COVERAGE_NONE = 0;
    public static final Direction3Vector[] SIDED_RUN_DIRECTIONS = {
            Direction3Vector.DOWN, Direction3Vector.UP,
            Direction3Vector.NORTH, Direction3Vector.EAST, Direction3Vector.SOUTH, Direction3Vector.WEST };

    // Build
    public static final int CHUNK_WORK_BUILD = 1;

    // Camera Planner
    public static final float MENU_CAMERA_HEIGHT_MAX = 256f;
    public static final float MENU_CAMERA_YAW_TURN = 360f;

    // Cave Biome
    public static final String CAVE_BIOME_KEY_DISPLAY_NAME = "display_name";
    public static final String CAVE_BIOME_KEY_ROCK_BLOCK = "rock_block";
    public static final String CAVE_BIOME_KEY_FLOOR_BLOCK = "floor_block";
    public static final String CAVE_BIOME_KEY_CEILING_BLOCK = "ceiling_block";
    public static final String CAVE_BIOME_KEY_BED_BLOCK = "bed_block";
    public static final String CAVE_BIOME_KEY_FLOOR_COVERING = "floor_covering";
    public static final String CAVE_BIOME_KEY_WALL_COVERING = "wall_covering";
    public static final String CAVE_BIOME_KEY_CEILING_COVERING = "ceiling_covering";
    public static final int CAVE_BIOME_MAX_VEINS = 6;
    public static final int DEFAULT_CAVE_BIOME_SHELL_BLOCKS = 5;
    public static final String CAVE_BIOME_KEY_SHELL_BLOCKS = "shell_blocks";
    public static final int CAVE_BIOME_MAX_SHELL_BLOCKS = 12;
    public static final String CAVE_BIOME_KEY_SPELEOTHEMS = "speleothems";
    public static final String CAVE_BIOME_KEY_BLOCK = "block";
    public static final String CAVE_BIOME_KEY_STALACTITES = "stalactites";
    public static final float DEFAULT_SPELEOTHEM_STALACTITES = 0f;
    public static final String CAVE_BIOME_KEY_STALAGMITES = "stalagmites";
    public static final float DEFAULT_SPELEOTHEM_STALAGMITES = 0f;
    public static final float DEFAULT_SPELEOTHEM_GIANTS = 0f;
    public static final String CAVE_BIOME_KEY_GIANTS = "giants";
    public static final int DEFAULT_SPELEOTHEM_MAX_LENGTH_BLOCKS = 3;
    public static final String CAVE_BIOME_KEY_MAX_LENGTH_BLOCKS = "max_length_blocks";
    public static final int DEFAULT_SPELEOTHEM_MAX_GIANT_RADIUS_BLOCKS = 3;
    public static final String CAVE_BIOME_KEY_MAX_GIANT_RADIUS_BLOCKS = "max_giant_radius_blocks";
    public static final int SPELEOTHEM_MAX_LENGTH_BLOCKS = 4;
    public static final int SPELEOTHEM_GIANT_MAX_RADIUS_BLOCKS = 5;

    // Cave Carve
    public static final int CAVE_LATTICE_STEP_BLOCKS = 4;
    public static final int CAVE_LATTICE_SIDE = EngineSetting.CHUNK_SIZE / CAVE_LATTICE_STEP_BLOCKS + 1;
    public static final int CAVE_COLUMN_LATTICE_SIDE = 2;
    public static final int CAVE_CHANNELS = 8;
    public static final int CAVE_CHANNEL_SPAGHETTI_A = 0;
    public static final int CAVE_CHANNEL_SPAGHETTI_B = 1;
    public static final int CAVE_CHANNEL_SPAGHETTI_RADIUS = 2;
    public static final int CAVE_CHANNEL_CHEESE = 3;
    public static final int CAVE_CHANNEL_NOODLE_A = 4;
    public static final int CAVE_CHANNEL_NOODLE_B = 5;
    public static final int CAVE_CHANNEL_NOODLE_GATE = 6;
    public static final float CAVE_DENSITY_SOLID = -1024f;
    public static final double CAVE_SPAGHETTI_WAVELENGTH_BLOCKS = 72.0;
    public static final float CAVE_NOISE_GRADIENT = 2.6f;
    public static final float CAVE_SPAGHETTI_SCALE = (float) CAVE_SPAGHETTI_WAVELENGTH_BLOCKS / CAVE_NOISE_GRADIENT;
    public static final float CAVE_SPAGHETTI_MIN_RADIUS_BLOCKS = 1.8f;
    public static final float CAVE_SPAGHETTI_MAX_RADIUS_BLOCKS = 4.5f;
    public static final float CAVE_SPAGHETTI_CLOSE_SHARE = 0.15f;
    public static final float CAVE_SPAGHETTI_AMOUNT_FLOOR = 0.5f;
    public static final double CAVE_NOODLE_WAVELENGTH_BLOCKS = 40.0;
    public static final float CAVE_NOODLE_SCALE = (float) CAVE_NOODLE_WAVELENGTH_BLOCKS / CAVE_NOISE_GRADIENT;
    public static final float CAVE_NOODLE_MIN_RADIUS_BLOCKS = 0.9f;
    public static final float CAVE_NOODLE_MAX_RADIUS_BLOCKS = 1.5f;
    public static final float CAVE_NOODLE_GATE_THRESHOLD = 0.55f;
    public static final float CAVE_NOODLE_GATE_RANGE = 0.6f;
    public static final float CAVE_NOODLE_GATE_EDGE = 0.15f;
    public static final double CAVE_CHEESE_WAVELENGTH_BLOCKS = 128.0;
    public static final float CAVE_CHEESE_SCALE = (float) CAVE_CHEESE_WAVELENGTH_BLOCKS / CAVE_NOISE_GRADIENT;
    public static final int CAVE_CHEESE_MIN_DEPTH_BLOCKS = 16;
    public static final int CAVE_CHEESE_DEPTH_RAMP_BLOCKS = 72;
    public static final float CAVE_CHEESE_SHALLOW_SHARE = 0.2f;
    public static final float CAVE_CHEESE_THRESHOLD_MAX = 0.62f;
    public static final float CAVE_CHEESE_THRESHOLD_MIN = 0.18f;
    public static final int CAVE_FLOOR_FADE_BLOCKS = 8;
    public static final float CAVE_FLOOR_FADE_STRENGTH = 1.5f;
    public static final int CAVE_ROOF_TAPER_BLOCKS = 6;
    public static final float CAVE_ROOF_TAPER_STRENGTH = 1.0f;
    public static final int CAVE_SEA_BARRIER_RISE_BLOCKS = 6;
    public static final float CAVE_SEA_BARRIER_PENALTY_BLOCKS = 12f;
    public static final float CAVE_LAKE_SHORE_WOBBLE = 0.15f;
    public static final float CAVE_LAKE_GUARD_BLOCKS = 4f;
    public static final float CAVE_LAKE_TAPER_BLOCKS = 6f;
    public static final float CAVE_LAKE_TAPER_PENALTY_BLOCKS = 10f;
    public static final int CAVE_CHANNEL_SEA = 7;
    public static final int CAVE_VOLUME_MARGIN = SPELEOTHEM_MAX_LENGTH_BLOCKS + 1;
    public static final int CAVE_VOLUME_HEIGHT = EngineSetting.CHUNK_SIZE + 2 * CAVE_VOLUME_MARGIN;
    public static final int SPELEOTHEM_GIANT_MAX_SPAN_BLOCKS = 48;
    public static final int SPELEOTHEM_GIANT_FLARE_BLOCKS = 3;
    public static final int CAVE_VOLUME_SCAN_MARGIN = SPELEOTHEM_GIANT_MAX_SPAN_BLOCKS + SPELEOTHEM_GIANT_FLARE_BLOCKS
            + 1;
    public static final byte CAVE_VOLUME_STATE_OPEN = 5;
    public static final byte CAVE_VOLUME_STATE_SOLID = 0;
    public static final byte TERRAIN_COLUMN_SEA_ZONE_FLOOD = 2;
    public static final byte CAVE_VOLUME_STATE_LAKE = 3;
    public static final byte CAVE_VOLUME_STATE_SEA = 4;
    public static final float CAVE_SMOOTHING_MARGIN_BLOCKS = 0.9f;
    public static final byte CAVE_VOLUME_STATE_HOLLOW = 2;
    public static final int CAVE_VOLUME_CELL_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE
            * CAVE_VOLUME_HEIGHT;
    public static final int CAVE_DENSITY_POINT_CAPACITY = CAVE_VOLUME_CELL_COUNT;
    public static final byte CAVE_VOLUME_STATE_PARTIAL = 1;
    public static final int CAVE_CRUMB_MIN_OCTANTS = 3;
    public static final float CAVE_CRUMB_REACH_BLOCKS = 1.8f;
    public static final int CAVE_FLOOR_NONE = Integer.MIN_VALUE;

    // Cave Density
    public static final int CAVE_VOLUME_LATTICE_ROWS = (CAVE_VOLUME_HEIGHT + CAVE_LATTICE_STEP_BLOCKS - 1)
            / CAVE_LATTICE_STEP_BLOCKS + 2;
    public static final int CAVE_LATTICE_ROW_MARGIN = 2;
    public static final int TERRAIN_COLUMN_TIDE_LATTICE_ROWS =
            Math.floorDiv(OceanSetting.OCEAN_TIDE_BAND_MAX_Y, CAVE_LATTICE_STEP_BLOCKS)
            - Math.floorDiv(OceanSetting.OCEAN_TIDE_BAND_MIN_Y, CAVE_LATTICE_STEP_BLOCKS) + CAVE_LATTICE_ROW_MARGIN;
    public static final int TERRAIN_COLUMN_LATTICE_ROWS =
            Math.max(CAVE_VOLUME_LATTICE_ROWS, TERRAIN_COLUMN_TIDE_LATTICE_ROWS);
    public static final int TERRAIN_COLUMN_LATTICE_POINTS = TERRAIN_COLUMN_LATTICE_ROWS * CAVE_LATTICE_SIDE
            * CAVE_LATTICE_SIDE;
    public static final int CAVE_PROBE_COLUMN_LATTICE_ROWS = EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE
            / CAVE_LATTICE_STEP_BLOCKS + 2;
    public static final int CAVE_VOLUME_SCAN_HEIGHT = EngineSetting.CHUNK_SIZE + 2 * CAVE_VOLUME_SCAN_MARGIN;
    public static final int CAVE_VOLUME_SCAN_LATTICE_ROWS = (CAVE_VOLUME_SCAN_HEIGHT + CAVE_LATTICE_STEP_BLOCKS - 1)
            / CAVE_LATTICE_STEP_BLOCKS + 2;
    public static final int CAVE_DENSITY_LATTICE_CAPACITY = Math.max( TERRAIN_COLUMN_LATTICE_POINTS,
            CAVE_COLUMN_LATTICE_SIDE * CAVE_COLUMN_LATTICE_SIDE
            * Math.max(CAVE_PROBE_COLUMN_LATTICE_ROWS, CAVE_VOLUME_SCAN_LATTICE_ROWS)) * CAVE_CHANNELS;
    public static final int CAVE_LAKE_SITE_MAX = 16;
    public static final int CAVE_DENSITY_LAKE_FLOATS = 7;
    public static final int CAVE_DENSITY_LAKE_CAPACITY = CAVE_LAKE_SITE_MAX * CAVE_DENSITY_LAKE_FLOATS;
    public static final int CAVE_DENSITY_COLUMN_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE;

    // Cave Dressing
    public static final long SPELEOTHEM_GIANT_SITE_SALT = 0x3D8A61F2C9B04E57L;
    public static final int SPELEOTHEM_GIANT_SITES_PER_CHUNK = 2;
    public static final float SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS = 1.5f;
    public static final int SPELEOTHEM_GIANT_MIN_SPAN_BLOCKS = 8;
    public static final int SPELEOTHEM_GIANT_SPAN_MARGIN_BLOCKS = 2;
    public static final long SPELEOTHEM_GIANT_FORM_SALT = 0x6C1E9B3A0F4D7258L;
    public static final float SPELEOTHEM_GIANT_COLUMN_SHARE = 0.35f;
    public static final float SPELEOTHEM_GIANT_COLUMN_MIN_REACH = 0.5f;
    public static final float SPELEOTHEM_GIANT_WAIST_RATIO = 0.4f;
    public static final float SPELEOTHEM_GIANT_STALACTITE_SHARE = 0.5f;
    public static final float SPELEOTHEM_GIANT_STALAGMITE_SHARE = 0.6f;
    public static final float SPELEOTHEM_GIANT_MAX_REACH = 0.6f;
    public static final float SPELEOTHEM_GIANT_MIN_REACH = 0.25f;
    public static final long SPELEOTHEM_STALACTITE_SEED_SALT = 0xA1F06D38B5C2E794L;
    public static final long SPELEOTHEM_STALAGMITE_SEED_SALT = 0x5E2C7B91D0A4F368L;
    public static final float SPELEOTHEM_BLUNT_SHARE = 0.5f;
    public static final float SPELEOTHEM_STALACTITE_THICK_SHARE = 0.35f;
    public static final float SPELEOTHEM_STALAGMITE_THICK_SHARE = 0.55f;
    public static final int BIOME_COVERING_VARIANCE_PATCH_BLOCKS = 4;
    public static final long BIOME_COVERING_VARIANCE_SALT = 0x6F2A8D41C9B37E05L;
    public static final long CAVE_ROLL_STRIDE = 0x9E3779B97F4A7C15L;

    // Cave Formation
    public static final float SPELEOTHEM_GIANT_TAPER_EXPONENT = 0.85f;

    // Cave Lake
    public static final int CAVE_LAKE_CELL_BLOCKS = 96;
    public static final int CAVE_LAKE_CELL_HEIGHT_BLOCKS = 48;
    public static final float CAVE_LAKE_MAX_RADIUS_BLOCKS = 18f;
    public static final long CAVE_LAKE_SEED_SALT = 0x947C2E0B5A1D86F3L;
    public static final long CAVE_LAKE_OFFSET_X_SALT = 0x8F16C3B5D027A94EL;
    public static final long CAVE_LAKE_OFFSET_Z_SALT = 0xC4A0279D5E6B13F8L;
    public static final float CAVE_LAKE_MIN_RADIUS_BLOCKS = 7f;
    public static final long CAVE_LAKE_RADIUS_X_SALT = 0x5B93E1F0A7C24D86L;
    public static final long CAVE_LAKE_RADIUS_Z_SALT = 0x2D68A4C7F1093BE5L;
    public static final long CAVE_LAKE_CHANCE_SALT = 0x3A7D5E91C04B26F8L;
    public static final float CAVE_LAKE_MAX_DEPTH_BLOCKS = 7f;
    public static final float CAVE_LAKE_MIN_DEPTH_BLOCKS = 3f;
    public static final long CAVE_LAKE_DEPTH_SALT = 0x6E0B4C27A9F513D8L;
    public static final float CAVE_LAKE_MAX_HEADROOM_BLOCKS = 12f;
    public static final float CAVE_LAKE_MIN_HEADROOM_BLOCKS = 5f;
    public static final long CAVE_LAKE_HEADROOM_SALT = 0xB25F8D0369E1C7A4L;
    public static final long CAVE_LAKE_OFFSET_Y_SALT = 0x17E9A54C3B8F0D26L;
    public static final int CAVE_LAKE_ROOF_BLOCKS = 10;
    public static final int CAVE_LAKE_PROBE_CACHE_SIZE = 16;
    public static final int[] CAVE_LAKE_EDGE_STEP_X = { 1, -1, 0, 0 };
    public static final int[] CAVE_LAKE_EDGE_STEP_Z = { 0, 0, 1, -1 };

    // Cave Probe
    public static final int CAVE_REGION_CACHE_SIZE = 16;

    // Cave Region
    public static final int CAVE_REGION_CELL_BLOCKS = 80;
    public static final int CAVE_REGION_CELL_HEIGHT_BLOCKS = 40;
    public static final float CAVE_REGION_WARP_BLOCKS = 16f;
    public static final float CAVE_REGION_WARP_VERTICAL_BLOCKS = 8f;
    public static final long CAVE_REGION_SEED_SALT = 0x0E7B94A2D3C561F8L;

    // Cave Volume
    public static final int CAVE_VOLUME_FORMATION_MAX = SPELEOTHEM_GIANT_SITES_PER_CHUNK
            * (CAVE_VOLUME_SCAN_HEIGHT / (SPELEOTHEM_GIANT_MIN_SPAN_BLOCKS + 1) + 1);

    // Chunk Coordinate
    public static final int CHUNK_BLOCK_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE
            * EngineSetting.CHUNK_SIZE;
    public static final int CHUNK_BORDER_COUNT = 2;
    public static final int CHUNK_INTERIOR_SIZE = EngineSetting.CHUNK_SIZE - CHUNK_BORDER_COUNT;
    public static final int CHUNK_INTERIOR_BLOCK_COUNT = EngineSetting.CHUNK_SIZE * CHUNK_INTERIOR_SIZE
            * CHUNK_INTERIOR_SIZE;
    public static final int CHUNK_COORDINATE_MAX = EngineSetting.CHUNK_SIZE - 1;

    // Chunk Data
    public static final int CHUNK_WORK_COUNT = 6;

    // Chunk Edit
    public static final long SETTLE_MEND_SALT = 0xA2C3E46F8091B2D3L;
    public static final double SETTLE_MEND_MIN_DAYS = 2.0;
    public static final double SETTLE_MEND_MAX_DAYS = 10.0;
    public static final long SETTLEMENT_NONE = Long.MIN_VALUE;

    // Chunk Queue
    public static final int MAX_CHUNK_STREAM_PER_FRAME = 128;
    public static final int MAX_CHUNK_STREAM_PER_BATCH = 32;
    public static final int CHUNK_POOL_MAX_OVERFLOW = 32;
    public static final int MAX_CHUNK_UNLOADS_PER_FRAME = 64;
    public static final int MAX_CHUNK_STREAM_PER_QUEUE = 1024;
    public static final int MAX_CHUNK_GPU_UPLOADS_PER_FRAME = 16;
    public static final int GRID_SLOTS_SCAN_PER_FRAME = 32;
    public static final int CHUNK_WORK_LOAD = 0;
    public static final int CHUNK_WORK_MERGE = 2;
    public static final int CHUNK_WORK_ITEM_LOAD = 3;
    public static final int CHUNK_WORK_TREE = 5;

    // Chunk Stream
    public static final String CHUNK_VAO = "util/vao/ChunkVAO";

    // Chunk Write
    public static final short LIQUID_LEVEL_EMPTY = 0;

    // Complex Tick
    public static final int COMPLEX_TICK_INTERVAL_FRAMES = 60;
    public static final int COMPLEX_TICK_PHASE_FRAMES = 30;

    // Connections
    public static final String DEFAULT_CONSTRUCT_CONNECTOR_SOCKET = "door";

    // Construct Blueprint
    public static final String[] CONSTRUCT_DRAFT_DEFAULT_BLOCKS = {
            "TerraArcanaBlocks/White Plaster Wall Lined Oak Planks",
            "TerraArcanaBlocks/White Plaster Wall Lined White Plaster",
            "TerraArcanaBlocks/Leaded Window", "TerraArcanaBlocks/Dark Timber", "TerraArcanaBlocks/Oak Planks",
            "TerraArcanaBlocks/Thatch Roof Lined Oak Planks",
            "TerraArcanaBlocks/Oak Planks Floor Lined White Plaster" };
    public static final String[] CONSTRUCT_DRAFT_DEFAULT_SLOTS = {
            "shell/wall", "shell/partition", "siding/window", "siding/beam", "floor/boards", "shell/roof",
            "shell/floor" };
    public static final int CONSTRUCT_DRAFT_MAX_STOREYS = 16;
    public static final int DRAFT_BOUND_MIN_U = 0;
    public static final int DRAFT_BOUND_MIN_V = 1;
    public static final int DRAFT_BOUND_MAX_U = 2;
    public static final int DRAFT_BOUND_MAX_V = 3;
    public static final int DRAFT_BOUNDS = 4;

    // Construct
    public static final float DEFAULT_CONSTRUCT_WEIGHT = 1f;
    public static final int DEFAULT_CONSTRUCT_Y_OFFSET_BLOCKS = 0;
    public static final String CONSTRUCT_HOUSEHOLD_NONE = "";
    public static final int CONSTRUCT_TEACHER_NONE = 0;
    public static final int[] CONSTRUCT_DWELLING_MIN = { Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE };
    public static final int[] CONSTRUCT_DWELLING_END = { Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE };
    public static final float ROAD_MAX_WIDTH_BLOCKS = 12f;
    public static final int DEFAULT_ROAD_CLEARANCE_BLOCKS = 4;
    public static final float DEFAULT_ROAD_MAX_GRADE = 0.18f;
    public static final int DEFAULT_ROAD_PILLAR_SPACING_BLOCKS = 8;
    public static final int DEFAULT_ROAD_BRIDGE_MIN_HEIGHT_BLOCKS = 4;
    public static final int DEFAULT_ROAD_TUNNEL_HEIGHT_BLOCKS = 5;
    public static final int DEFAULT_ROAD_TUNNEL_MIN_DEPTH_BLOCKS = 8;
    public static final int ROAD_TUNNEL_MIN_HEIGHT_BLOCKS = 3;
    public static final float DEFAULT_PASSAGE_MAX_GRADE = 0.35f;
    public static final float DEFAULT_PASSAGE_ROUGH_BLOCKS = 1.5f;
    public static final int DEFAULT_PASSAGE_COVER_BLOCKS = 5;
    public static final int PASSAGE_MAX_WIDTH_BLOCKS = 48;
    public static final char CONSTRUCT_LAYER_SKIP_CHARACTER = ' ';
    public static final int CONSTRUCT_DRAWING_ROLE_BITS = 4;
    public static final int CONSTRUCT_DRAWING_ROLE_MASK = (1 << CONSTRUCT_DRAWING_ROLE_BITS) - 1;
    public static final int CONSTRUCT_MAX_BLOCK_COUNT = 262144;
    public static final int CONSTRUCT_MAX_EXTENT_BLOCKS = 1024;
    public static final int CONSTRUCT_ORIENTATION_SPIN_COUNT = 4;
    public static final String CONSTRUCT_COVERING_NONE = "";
    public static final String CONSTRUCT_CONTENT_NONE = "";
    public static final int CONSTRUCT_FOOTPRINT_EMPTY = Integer.MIN_VALUE;
    public static final int DEFAULT_CONSTRUCT_SEPARATION_BLOCKS = 0;
    public static final long CONSTRUCT_ROAD_DRAW_SALT = 0x71B4E29C0D5A86F3L;
    public static final String CONSTRUCT_KEY_TYPE = "type";
    public static final String CONSTRUCT_KEY_DRAWING = "drawing";
    public static final String CONSTRUCT_KEY_DISPLAY_NAME = "display_name";
    public static final String CONSTRUCT_KEY_MATERIALS = "materials";
    public static final String CONSTRUCT_KEY_BLOCK = "block";
    public static final String CONSTRUCT_KEY_SLOT = "slot";
    public static final String CONSTRUCT_KEY_WEIGHT = "weight";
    public static final String CONSTRUCT_KEY_Y_OFFSET_BLOCKS = "y_offset_blocks";
    public static final String CONSTRUCT_KEY_FOUNDATION_BLOCK = "foundation_block";
    public static final String CONSTRUCT_KEY_FOUNDATION_SLOT = "foundation_slot";
    public static final String CONSTRUCT_KEY_CLEAR_TERRAIN = "clear_terrain";
    public static final String CONSTRUCT_KEY_FURNISHINGS = "furnishings";
    public static final String CONSTRUCT_KEY_PARTS = "parts";
    public static final String CONSTRUCT_KEY_HOUSEHOLD = "household";
    public static final String CONSTRUCT_KEY_DWELLINGS = "dwellings";
    public static final String CONSTRUCT_KEY_SHOPS = "shops";
    public static final String CONSTRUCT_KEY_LODGING = "lodging";
    public static final String CONSTRUCT_KEY_STUDENTS = "students";
    public static final String CONSTRUCT_KEY_TEACHER = "teacher";
    public static final String CONSTRUCT_KEY_COMMONS = "commons";
    public static final String CONSTRUCT_KEY_TAGS = "tags";
    public static final String CONSTRUCT_KEY_ARCHITECTURES = "architectures";
    public static final String CONSTRUCT_KEY_ROAD = "road";
    public static final String CONSTRUCT_KEY_WIDTH_BLOCKS = "width_blocks";
    public static final String CONSTRUCT_KEY_SURFACE = "surface";
    public static final String CONSTRUCT_KEY_SMOOTH_SLOPES = "smooth_slopes";
    public static final String CONSTRUCT_KEY_SHOULDER = "shoulder";
    public static final String CONSTRUCT_KEY_BASE_BLOCK = "base_block";
    public static final String CONSTRUCT_KEY_BASE_SLOT = "base_slot";
    public static final String CONSTRUCT_KEY_CLEARANCE_BLOCKS = "clearance_blocks";
    public static final String CONSTRUCT_KEY_MAX_GRADE = "max_grade";
    public static final String CONSTRUCT_KEY_BRIDGE = "bridge";
    public static final String CONSTRUCT_KEY_PILLAR_SPACING_BLOCKS = "pillar_spacing_blocks";
    public static final String CONSTRUCT_KEY_MIN_HEIGHT_BLOCKS = "min_height_blocks";
    public static final String CONSTRUCT_KEY_ARCH = "arch";
    public static final String CONSTRUCT_KEY_DECK_BLOCK = "deck_block";
    public static final String CONSTRUCT_KEY_RAIL_BLOCK = "rail_block";
    public static final String CONSTRUCT_KEY_PILLAR_BLOCK = "pillar_block";
    public static final String CONSTRUCT_KEY_DECK_SLOT = "deck_slot";
    public static final String CONSTRUCT_KEY_RAIL_SLOT = "rail_slot";
    public static final String CONSTRUCT_KEY_PILLAR_SLOT = "pillar_slot";
    public static final String CONSTRUCT_KEY_TUNNEL = "tunnel";
    public static final String CONSTRUCT_KEY_HEIGHT_BLOCKS = "height_blocks";
    public static final String CONSTRUCT_KEY_MIN_DEPTH_BLOCKS = "min_depth_blocks";
    public static final String CONSTRUCT_KEY_LINING_BLOCK = "lining_block";
    public static final String CONSTRUCT_KEY_LINING_SLOT = "lining_slot";
    public static final String CONSTRUCT_KEY_PASSAGE = "passage";
    public static final String CONSTRUCT_KEY_ROUGH_BLOCKS = "rough_blocks";
    public static final String CONSTRUCT_KEY_BRANCH_SPACING_BLOCKS = "branch_spacing_blocks";
    public static final String CONSTRUCT_KEY_CLIFF = "cliff";
    public static final String CONSTRUCT_KEY_DEPTH_BLOCKS = "depth_blocks";
    public static final String CONSTRUCT_KEY_LEAN = "lean";
    public static final String CONSTRUCT_KEY_SHELF_SPACING_BLOCKS = "shelf_spacing_blocks";
    public static final String CONSTRUCT_KEY_SHELF_BLOCKS = "shelf_blocks";
    public static final String CONSTRUCT_KEY_ROOF = "roof";
    public static final String CONSTRUCT_KEY_CHAMBER_RADIUS_BLOCKS = "chamber_radius_blocks";
    public static final String CONSTRUCT_KEY_CHAMBER_HEIGHT_BLOCKS = "chamber_height_blocks";
    public static final String CONSTRUCT_KEY_COVER_BLOCKS = "cover_blocks";
    public static final String CONSTRUCT_KEY_STREAM = "stream";
    public static final String CONSTRUCT_KEY_POOL_RADIUS_BLOCKS = "pool_radius_blocks";
    public static final String CONSTRUCT_KEY_SOURCE_REACH_BLOCKS = "source_reach_blocks";
    public static final String CONSTRUCT_KEY_ARCHES = "arches";
    public static final String CONSTRUCT_KEY_THICKNESS_BLOCKS = "thickness_blocks";
    public static final String CONSTRUCT_KEY_LEDGE = "ledge";
    public static final String CONSTRUCT_KEY_ALCOVE_SPACING_BLOCKS = "alcove_spacing_blocks";
    public static final String CONSTRUCT_KEY_ALCOVE_LENGTH_BLOCKS = "alcove_length_blocks";
    public static final String CONSTRUCT_KEY_ALCOVE_DEPTH_BLOCKS = "alcove_depth_blocks";
    public static final String CONSTRUCT_KEY_ALCOVE_HEIGHT_BLOCKS = "alcove_height_blocks";
    public static final String CONSTRUCT_KEY_TIMBER = "timber";
    public static final String CONSTRUCT_KEY_POST_BLOCK = "post_block";
    public static final String CONSTRUCT_KEY_POST_SLOT = "post_slot";
    public static final String CONSTRUCT_KEY_BRIDGE_SPACING_BLOCKS = "bridge_spacing_blocks";
    public static final String CONSTRUCT_KEY_BOARDWALKS = "boardwalks";
    public static final String[] CONSTRUCT_KEYS_PASSAGE_OPEN = {
            CONSTRUCT_KEY_STREAM, CONSTRUCT_KEY_ARCHES, CONSTRUCT_KEY_LEDGE, CONSTRUCT_KEY_TIMBER };
    public static final String CONSTRUCT_KEY_ORIGIN = "origin";
    public static final String CONSTRUCT_KEY_PALETTE = "palette";
    public static final String CONSTRUCT_KEY_LAYERS = "layers";
    public static final String CONSTRUCT_KEY_Y = "y";
    public static final String CONSTRUCT_KEY_HEIGHT = "height";
    public static final String CONSTRUCT_KEY_ROWS = "rows";
    public static final String CONSTRUCT_KEY_BLOCKS = "blocks";
    public static final String CONSTRUCT_KEY_POSITION = "position";
    public static final String CONSTRUCT_KEY_FROM = "from";
    public static final String CONSTRUCT_KEY_TO = "to";
    public static final String CONSTRUCT_KEY_FACING = "facing";
    public static final String CONSTRUCT_KEY_SPIN = "spin";
    public static final String CONSTRUCT_KEY_COVERING = "covering";
    public static final String CONSTRUCT_KEY_COVERAGE = "coverage";
    public static final String CONSTRUCT_KEY_CONTENT = "content";
    public static final String CONSTRUCT_KEY_SHAPE = "shape";
    public static final String CONSTRUCT_KEY_MASK = "mask";
    public static final String CONSTRUCT_KEY_FRONT = "front";
    public static final String CONSTRUCT_KEY_RULES = "rules";
    public static final String CONSTRUCT_KEY_MIN_GROUND_HEIGHT_BLOCKS = "min_ground_height_blocks";
    public static final String CONSTRUCT_KEY_MAX_GROUND_HEIGHT_BLOCKS = "max_ground_height_blocks";
    public static final String CONSTRUCT_KEY_MAX_SLOPE_BLOCKS = "max_slope_blocks";
    public static final String CONSTRUCT_KEY_BIOMES = "biomes";
    public static final String CONSTRUCT_KEY_FREQUENCY = "frequency";
    public static final String CONSTRUCT_KEY_CHANCE = "chance";
    public static final String CONSTRUCT_KEY_SPACING_BLOCKS = "spacing_blocks";
    public static final String CONSTRUCT_KEY_SEPARATION_BLOCKS = "separation_blocks";
    public static final String CONSTRUCT_KEY_RANDOM_ROTATION = "random_rotation";
    public static final String CONSTRUCT_KEY_FIXED_PLACEMENTS = "fixed_placements";
    public static final String CONSTRUCT_KEY_X = "x";
    public static final String CONSTRUCT_KEY_Z = "z";
    public static final String CONSTRUCT_KEY_ROTATION = "rotation";
    public static final String CONSTRUCT_KEY_ENFORCE_RULES = "enforce_rules";
    public static final String CONSTRUCT_KEY_SPAWNS = "spawns";
    public static final String CONSTRUCT_KEY_NPC = "npc";
    public static final String CONSTRUCT_KEY_OFFSET = "offset";
    public static final String CONSTRUCT_KEY_CONNECTORS = "connectors";
    public static final String CONSTRUCT_KEY_NAME = "name";
    public static final String CONSTRUCT_KEY_SOCKET = "socket";
    public static final String CONSTRUCT_KEY_ROLE = "role";
    public static final int CONSTRUCT_FLOOR_TREAD_SUB_VOXELS = 2;
    public static final int CONSTRUCT_FLOOR_HEADROOM_BLOCKS = 2;

    // Construct Draft Edit
    public static final String CONSTRUCT_DRAFT_UNLOCK_PREFIX = "structure/";
    public static final float CONSTRUCT_DRAFT_DEFAULT_CHANCE = 1f;
    public static final int CONSTRUCT_DRAWING_CELL_BITS = 12;
    public static final int CONSTRUCT_DRAWING_CELL_MASK = (1 << CONSTRUCT_DRAWING_CELL_BITS) - 1;
    public static final int CONSTRUCT_DRAFT_BORDER_CELLS = 5;
    public static final int CONSTRUCT_DRAFT_MAX_CELL = CONSTRUCT_DRAWING_CELL_MASK - CONSTRUCT_DRAFT_BORDER_CELLS;
    public static final String CONSTRUCT_DRAFT_REFUSAL_EDGE = "The sheet ends here";
    public static final String CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE = "No furniture to set down";
    public static final String CONSTRUCT_DRAFT_PROBLEM_NO_FILLING = "No filling to mark furniture with";
    public static final String CONSTRUCT_DRAFT_PROBLEM_NOTHING_TO_FILL = "No furniture stands here";
    public static final String CONSTRUCT_DRAFT_PROBLEM_OCCUPIED = "Something already stands here";
    public static final String CONSTRUCT_DRAFT_UNLOCK_FURNITURE = "structure/furniture/";
    public static final String CONSTRUCT_DRAFT_PROBLEM_LOCKED = "Locked: needs ";
    public static final String CONSTRUCT_DRAFT_REFUSAL_STOREYS = "No more storeys fit";
    public static final String CONSTRUCT_DRAFT_REFUSAL_LAST_STOREY = "A structure keeps at least one storey";
    public static final String CONSTRUCT_DRAFT_REFUSAL_EDITOR_ONLY = "Only the editor's table has this tool";
    public static final float CONSTRUCT_DRAWING_MIN_PITCH = 0.25f;
    public static final float CONSTRUCT_DRAWING_MAX_PITCH = 4f;
    public static final float CONSTRUCT_DRAFT_PITCH_STEP = 0.25f;
    public static final int CONSTRUCT_DRAWING_WEAR_MAX = 255;
    public static final int CONSTRUCT_DRAFT_WEAR_STEP = 32;

    // Construct Draft Library
    public static final String CONSTRUCT_DRAFT_ASSET_FOLDER = "drawn";
    public static final int CONSTRUCT_DRAWING_DATA_SHIFT = 24;
    public static final int CONSTRUCT_DRAWING_POSITION_MASK = (1 << CONSTRUCT_DRAWING_DATA_SHIFT) - 1;
    public static final float CONSTRUCT_DRAWING_DEFAULT_PITCH = 1f;
    public static final String CONSTRUCT_DRAFT_STATUS_SAVE_FAILED = "The structure could not be written";
    public static final String CONSTRUCT_DRAFT_TYPE = "simple";

    // Construct Draft
    public static final String CONSTRUCT_DRAFT_FURNITURE_FOLDER = "";
    public static final String CONSTRUCT_SAVED_FOLDER = "saved/";
    public static final String CONSTRUCT_DRAFT_STATUS_NEW = "New structure";
    public static final String CONSTRUCT_DRAFT_STATUS_UNREADABLE = "Could not read ";
    public static final String CONSTRUCT_DRAFT_STATUS_OPENED = "Opened ";
    public static final String CONSTRUCT_DRAFT_STATUS_NOT_SAVED = "Not saved: ";
    public static final String CONSTRUCT_DRAFT_STATUS_SAVED = "Saved to ";
    public static final String CONSTRUCT_DRAFT_REFUSAL_NAME = "Name the structure before saving";
    public static final String CONSTRUCT_DRAFT_REFUSAL_NAME_TAKEN = "A structure of that name is already kept";
    public static final String CONSTRUCT_DRAFT_REFUSAL_EMPTY = "Draw something before saving";

    // Construct Draft Session
    public static final int CONSTRUCT_DRAFT_SHEET_TEXELS = 512;
    public static final int CONSTRUCT_DRAFT_DEFAULT_WEAR = 128;
    public static final int CONSTRUCT_DRAFT_MIN_SHEET_CELLS = 32;

    // Construct Draft Sheet
    public static final int CONSTRUCT_DRAFT_MIN_VIEW_CELLS = 8;
    public static final int CONSTRUCT_DRAFT_COLOR_BORDER = 0xC9B994FF;
    public static final int CONSTRUCT_DRAFT_COLOR_FURNITURE = 0x2F6B3AFF;
    public static final int CONSTRUCT_DRAFT_COLOR_FURNITURE_FILLED = 0x2F5F8FFF;
    public static final int CONSTRUCT_DRAFT_COLOR_STAIR_STEP = 0x3A2A1AFF;
    public static final int[] CONSTRUCT_DRAFT_LAYER_COLORS = {
            0xA88B5EFF, 0x3B3F4AFF, 0x5D6474FF, 0x7E8696FF, 0x6FA8D6FF, 0xE8DCC0FF, 0x6B4A2BFF, 0x00000000 };
    public static final int CONSTRUCT_DRAFT_COLOR_ROOF = 0x9C4A3AFF;
    public static final int CONSTRUCT_DRAFT_COLOR_BELOW = 0xBFB49AFF;
    public static final int CONSTRUCT_DRAFT_GRID_MIN_TEXELS = 4;
    public static final int CONSTRUCT_DRAFT_COLOR_PAPER = 0xE8DCC0FF;
    public static final int CONSTRUCT_DRAFT_COLOR_GRID = 0xD4C6A6FF;
    public static final float CONSTRUCT_DRAFT_WEAR_DARKEN = 0.6f;

    // Construct Drawing
    public static final long CONSTRUCT_DRAWING_WEAR_SALT = 0x62B9D04E7A1F3C85L;
    public static final int CONSTRUCT_DRAWING_STOREY_OCTANTS = 8;
    public static final int CONSTRUCT_DRAWING_FLOOR_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_HALF_WALL_OCTANTS = 3;
    public static final int CONSTRUCT_DRAWING_RAILING_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_WINDOW_SILL_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_WINDOW_HEIGHT_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_DOORWAY_OCTANTS = 5;
    public static final int[] CONSTRUCT_DRAWING_TURN_STEP_X = { 1, 0, -1, 0 };
    public static final int[] CONSTRUCT_DRAWING_TURN_STEP_Z = { 0, 1, 0, -1 };
    public static final int CONSTRUCT_DRAWING_STAIR_WIDTH_OCTANTS = 3;
    public static final int CONSTRUCT_DRAWING_STAIR_HEADROOM_OCTANTS = 2;
    public static final float CONSTRUCT_DRAWING_WEAR_FLOOR_SHARE = 0.35f;
    public static final float CONSTRUCT_DRAWING_WEAR_HEIGHT_SHARE = 0.65f;
    public static final int CONSTRUCT_DRAWING_DATA_MASK = 0xFF;
    public static final String CONSTRUCT_DRAWING_KEY_STOREYS = "storeys";
    public static final String CONSTRUCT_DRAWING_KEY_ROOFS = "roofs";
    public static final String CONSTRUCT_DRAWING_KEY_KIND = "kind";
    public static final String CONSTRUCT_DRAWING_KEY_PITCH = "pitch";
    public static final String CONSTRUCT_DRAWING_KEY_TURN = "turn";
    public static final String CONSTRUCT_DRAWING_KEY_CELLS = "cells";
    public static final String CONSTRUCT_DRAWING_KEY_FURNITURE = "furniture";
    public static final String CONSTRUCT_DRAWING_KEY_FURNISHING = "furnishing";
    public static final String CONSTRUCT_DRAWING_KEY_FILLING = "filling";
    public static final String CONSTRUCT_DRAWING_KEY_CELL = "cell";
    public static final String CONSTRUCT_DRAWING_KEY_SPIN = "spin";
    public static final String CONSTRUCT_DRAWING_KEY_CHANCE = "chance";
    public static final String CONSTRUCT_DRAWING_KEY_LOOT = "loot";
    public static final String CONSTRUCT_DRAWING_KEY_FLOORS = "floors";
    public static final String CONSTRUCT_DRAWING_KEY_WALLS = "walls";
    public static final String CONSTRUCT_DRAWING_KEY_HALF_WALLS = "half_walls";
    public static final String CONSTRUCT_DRAWING_KEY_RAILINGS = "railings";
    public static final String CONSTRUCT_DRAWING_KEY_WINDOWS = "windows";
    public static final String CONSTRUCT_DRAWING_KEY_DOORWAYS = "doorways";
    public static final String CONSTRUCT_DRAWING_KEY_STAIRS = "stairs";
    public static final String CONSTRUCT_DRAWING_KEY_WEAR = "wear";
    public static final String[] CONSTRUCT_DRAWING_BARRIER_KEYS = {
            CONSTRUCT_DRAWING_KEY_WALLS, CONSTRUCT_DRAWING_KEY_HALF_WALLS, CONSTRUCT_DRAWING_KEY_WINDOWS,
            CONSTRUCT_DRAWING_KEY_DOORWAYS };
    public static final int CONSTRUCT_DRAWING_FACING_NONE = 0;
    public static final int[] CONSTRUCT_DRAWING_TURN_FACINGS = { 2, 1, 4, 3 };
    public static final int CONSTRUCT_DRAWING_OPEN_BORDER = 1;
    public static final int CONSTRUCT_DRAWING_OPEN_BITS = CONSTRUCT_DRAWING_CELL_BITS + 1;
    public static final int CONSTRUCT_DRAWING_OPEN_MASK = (1 << CONSTRUCT_DRAWING_OPEN_BITS) - 1;
    public static final int CONSTRUCT_DRAWING_FACING_BITS = 3;
    public static final int CONSTRUCT_DRAWING_FACING_MASK = (1 << CONSTRUCT_DRAWING_FACING_BITS) - 1;
    public static final int CONSTRUCT_DRAWING_FACING_STATES = 5;

    // Construct Placement
    public static final long CONSTRUCT_CHANCE_SALT = 0x3E9A71C45B0D82F6L;
    public static final long CONSTRUCT_OFFSET_X_SALT = 0x5C1F8B2A7E94D063L;
    public static final long CONSTRUCT_OFFSET_Z_SALT = 0x8D47E0B3169AC52FL;
    public static final long CONSTRUCT_ROTATION_SALT = 0xA60C9E4F2D7B1853L;
    public static final long CONSTRUCT_PART_SALT = 0x1D84F6A2C97E305BL;
    public static final long CONSTRUCT_PLACEMENT_SEED = 0x1B7F3D95C28E46A0L;
    public static final long CONSTRUCT_NAME_SEED_MULTIPLIER = 0xD6E8FEB86659FD93L;
    public static final int FOOTPRINT_MIN_U = 0;
    public static final int FOOTPRINT_MAX_U = 1;
    public static final int FOOTPRINT_MIN_V = 2;
    public static final int FOOTPRINT_MAX_V = 3;
    public static final int FOOTPRINT_BOUNDS = 4;
    public static final int FOOTPRINT_CORNERS = 4;

    // Construct Stages
    public static final String CONSTRUCT_STAGES_PATH = "constructstages";
    public static final String CONSTRUCT_STAGES_KEY_STAGES = "stages";
    public static final String CONSTRUCT_STAGES_KEY_TITLE = "title";
    public static final String CONSTRUCT_STAGES_KEY_GROUND = "ground";
    public static final String CONSTRUCT_STAGES_KEY_SIDED = "sided";
    public static final String CONSTRUCT_STAGES_KEY_BLOCKS = "blocks";
    public static final String CONSTRUCT_STAGES_KEY_FURNITURE_SHARE = "furniture_share";

    // Construct Build
    public static final String CONSTRUCT_BUILD_PEG_BLOCK = "TerraArcanaBlocks/Dark Timber";
    public static final int CONSTRUCT_BUILD_STAGE_SHIFT = 56;
    public static final int CONSTRUCT_BUILD_HEIGHT_SHIFT = 40;
    public static final int CONSTRUCT_BUILD_MATERIAL_SHIFT = 32;
    public static final int CONSTRUCT_BUILD_COURSE_BLOCKS_MIN = 4;
    public static final int CONSTRUCT_BUILD_COURSES_WANTED = 60;
    public static final long CONSTRUCT_BUILD_COURSE_MASK =
            0xFFL << CONSTRUCT_BUILD_STAGE_SHIFT | 0xFFL << CONSTRUCT_BUILD_MATERIAL_SHIFT;
    public static final long CONSTRUCT_BUILD_COURSE_NONE = -1L;
    public static final float CONSTRUCT_BUILD_LOOK_MARGIN = 1f;

    // Construct Site
    public static final String CONSTRUCT_SITE_STATUS_SURVEYING = "Surveying the land about you";
    public static final String CONSTRUCT_SITE_UNLOCK_PREFIX = "structure/build/";
    public static final int CONSTRUCT_SITE_BLOCKS = 128;
    public static final String CONSTRUCT_SITE_STATUS_NOTHING = "No structure is unlocked to build yet";
    public static final int CONSTRUCT_SITE_MAX_SLOPE_BLOCKS = 3;
    public static final int CONSTRUCT_SITE_STOREY_BLOCKS = CONSTRUCT_DRAWING_STOREY_OCTANTS
            / EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final float CONSTRUCT_SITE_TINT = 0.3f;
    public static final int CONSTRUCT_SITE_COLOR_FITS = 0x3FAF4F;
    public static final int CONSTRUCT_SITE_COLOR_OWNED = 0x3F7FD8;
    public static final int CONSTRUCT_SITE_COLOR_REFUSED = 0xC8443A;
    public static final String CONSTRUCT_SITE_REFUSAL_UNCHOSEN = "Choose a structure to place";
    public static final String CONSTRUCT_SITE_REFUSAL_GROUND =
            "It needs level, open ground clear of other buildings, or room on a storey inside one of yours";
    public static final String CONSTRUCT_SITE_STATUS_PLACED =
            "Hammer it up piece by piece, or open it to build: laid out ";
    public static final String CONSTRUCT_SITE_STATUS_NOT_KEPT = "Laid out, but it could not be kept in your saves";
    public static final String CONSTRUCT_SITE_STATUS_PICKED_UP = "Picked up ";
    public static final String CONSTRUCT_SITE_STATUS_PLACE_AGAIN = ": place it anywhere it fits";
    public static final String CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN = "Taken down, but your saves could not be changed";
    public static final String CONSTRUCT_SITE_STATUS_TAKEN_DOWN = "Took down ";
    public static final String CONSTRUCT_SITE_REFUSAL_NOT_YOURS = "Only a structure you placed can be taken down";
    public static final String CONSTRUCT_SITE_REFUSAL_NOTHING_HERE = "Nothing you placed stands here";
    public static final String CONSTRUCT_SITE_REFUSAL_HOLDS = "Take down what stands inside it first";
    public static final int CONSTRUCT_SITE_RESTREAM_MARGIN_PIXELS = 1;
    public static final int CONSTRUCT_SITE_SURVEY_RUNNING = 1;
    public static final int CONSTRUCT_SITE_SURVEY_DONE = 2;

    // Construct Stamp
    public static final long CONSTRUCT_FURNISHING_SALT = 0x93B6D0E47A215C8FL;
    public static final int CONSTRUCT_CAVE_FOUNDATION_MAX_BLOCKS = 16;
    public static final long CONSTRUCT_FURNISHING_ITEM_SALT = 0x4F1C8A6E39D2B705L;
    public static final long CONSTRUCT_SPAWN_SALT = 0x6A3E91D75C08B24FL;
    public static final int WORLD_SPAWN_HOME = -1;
    public static final int CONSTRUCT_STAMP_COLUMN_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE;

    // Construct Weathering
    public static final int STORM_DAMAGE_CACHE_MAX = 4096;
    public static final long STORM_SITE_SALT = 0x5D7E9F1A3B4C6D8EL;
    public static final int STORM_MEND_MAX_DAYS = 6;
    public static final int STORM_KEPT_DAYS = 2;
    public static final int STORM_FORESEEN_DAYS = 1;
    public static final int STORM_LOGGED_DAYS =
            STORM_KEPT_DAYS + STORM_MEND_MAX_DAYS + STORM_FORESEEN_DAYS + 3;
    public static final int STORM_LOG_CACHE_MAX = 64;
    public static final long STORM_STRIKE_SALT = 0x7F90B13C5D6E8FA0L;
    public static final float STORM_STRIKE_CHANCE = 0.012f;
    public static final long AGE_STRIKE_SALT = 0x6E8FA02B4C5D7E9FL;
    public static final float AGE_STRIKE_CHANCE = 0.0016f;
    public static final long STORM_STREAM_STEP = 0x9E3779B97F4A7C15L;
    public static final long STORM_MEND_SALT = 0x91B2D35E7F80A1C2L;
    public static final int STORM_MEND_DELAY_DAYS = 3;
    public static final long STORM_MEND_UNKNOWN = Long.MAX_VALUE;
    public static final int STORM_MEND_BLOCKS_PER_HAND = 16;
    public static final int STORM_MEND_HANDS_MAX = 3;
    public static final double STORM_CLEAR_FROM_HOUR = 8.4;
    public static final double STORM_CLEAR_TO_HOUR = 9.0;
    public static final double STORM_MEND_FROM_HOUR = 10.5;
    public static final double STORM_MEND_TO_HOUR = 17.5;
    public static final double STORM_MEND_BLOCK_HOURS = 0.4;

    // Construct Storm Watch
    public static final float STORM_WATCH_SECONDS = 1f;
    public static final double STORM_WATCH_REACH_BLOCKS = 160.0;
    public static final int STORM_CELLS_PER_FRAME = 1;

    // Coverage Tick
    public static final int COVERAGE_TICK_INTERVAL_FRAMES = 20;
    public static final int COVERAGE_TICK_SAMPLES_PER_SUBCHUNK = 64;
    public static final int COVERAGE_TICK_PHASE_FRAMES = 10;
    public static final long COVERAGE_SAMPLE_SALT = 0x5E08C3B7F1A9246DL;
    public static final long COVERAGE_GROWTH_SALT = 0x93D50B7A2E1C648FL;
    public static final long COVERAGE_SPREAD_SALT = 0x4A9F3D61C07E2B85L;
    public static final int COVERAGE_SPREAD_REACH_Y = 1;
    public static final long COVERAGE_SPREAD_DIRECTION_SALT = 0x2C7B19E05D3F8A64L;
    public static final long COVERAGE_SPREAD_HEIGHT_SALT = 0x71E4A0C58B26D39FL;

    // Coverage
    public static final int COVERAGE_VERTEX_ID_SHIFT = COVERAGE_LEVEL_BITS + 1;
    public static final int COVERAGE_VERTEX_SIDE_BIT = 1 << COVERAGE_LEVEL_BITS;
    public static final int COVERAGE_SHARE_BITS = Byte.SIZE;
    public static final int COVERAGE_SHARES_PER_WORD = Integer.SIZE / COVERAGE_SHARE_BITS;
    public static final int COVERAGE_SHARE_MAX = (1 << COVERAGE_SHARE_BITS) - 1;

    // Covering Buffer
    public static final int COVERING_ID_COUNT = 64;
    public static final float COVERING_TILE_NONE = -1f;
    public static final int COVERING_FACES_PER_COVERING = 2;
    public static final int COVERING_FACE_COUNT = COVERING_ID_COUNT * COVERING_FACES_PER_COVERING;
    public static final String COVERING_DATA_UBO = "CoveringData";
    public static final String UNIFORM_COVERING_TILES = "u_coveringTiles";
    public static final String UNIFORM_COVERING_STYLE = "u_coveringStyle";
    public static final String UNIFORM_COVERING_REVEAL_COLOR = "u_coveringRevealColor";
    public static final String UNIFORM_COVERING_REVEAL_TINTABLE = "u_coveringRevealTintable";
    public static final String UNIFORM_COVERING_REVEAL_SHARES = "u_coveringRevealShares";

    // Covering
    public static final String COVERING_KEY_SOUND = "sound";
    public static final String COVERING_KEY_TOP_TEXTURE = "top_texture";
    public static final String COVERING_TEXTURE_NONE = "";
    public static final String COVERING_KEY_SIDE_TEXTURE = "side_texture";
    public static final float DEFAULT_COVERING_TINT_STRENGTH = 1f;
    public static final String COVERING_KEY_TINT_STRENGTH = "tint_strength";
    public static final float DEFAULT_COVERING_GROWTH_CHANCE = 0.05f;
    public static final String COVERING_KEY_GROWTH_CHANCE = "growth_chance";
    public static final float DEFAULT_COVERING_SPREAD_CHANCE = 0f;
    public static final String COVERING_KEY_SPREAD_CHANCE = "spread_chance";
    public static final boolean DEFAULT_COVERING_REQUIRES_OPEN_TOP = true;
    public static final String COVERING_KEY_REQUIRES_OPEN_TOP = "requires_open_top";
    public static final String COVERING_KEY_DROP = "drop";
    public static final String COVERING_KEY_GATHERS = "gathers";
    public static final String COVERING_GATHERS_NONE = "";
    public static final String COVERING_KEY_HOSTS = "hosts";
    public static final String COVERING_KEY_SPREAD_LEVEL = "spread_level";
    public static final int DEFAULT_COVERING_SPREAD_LEVEL = COVERAGE_LEVEL_MAX;
    public static final int DEFAULT_COVERING_MOISTURE_RADIUS = 0;
    public static final String COVERING_KEY_MOISTURE_RADIUS = "moisture_radius";

    // Dev Info
    public static final int TERRAIN_SEA_LEVEL_BLOCKS = 160;

    // Dev Recorder Export
    public static final String MACRO_STREAMING_THREAD_NAME = "MacroStreaming";

    // Editor Setting
    public static final int TREE_IMPOSTOR_FRAMES = 8;

    // Engine Setting
    public static final String STARTING_WORLD = "TerraArcana";

    // Falling Leaf
    public static final float TREE_ROOT_CENTER_BLOCKS = 0.5f;
    public static final int TREE_PART_LEAF = 2;
    public static final int TREE_PART_ACCENT = 3;

    // Frame Transform
    public static final int GLOBE_FACE_STRIDE_SPANS = 3;

    // Frustum Culling
    public static final float FRUSTUM_PITCH_POWER_ANGLE = 1f;
    public static final float FRUSTUM_PITCH_POWER_DISTANCE = 6f;
    public static final float FRUSTUM_ALWAYS_VISIBLE_DIST_SQ = 4.5f;
    public static final float FRUSTUM_MIN_BLEED = 0.1f;
    public static final float FRUSTUM_CHUNK_BLEED_SCALE = 0.75f;
    public static final float FRUSTUM_PI = (float) Math.PI;
    public static final float FRUSTUM_HALF_PI = (float) (Math.PI / 2f);
    public static final float FRUSTUM_PITCH_MIN_DIST_SQ = 25f;

    // Full Tick
    public static final int FULL_TICK_INTERVAL_FRAMES = 60;
    public static final int FULL_TICK_PHASE_FRAMES = 0;

    // Generation Cache
    public static final int TERRAIN_COLUMN_COLUMN_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE;
    public static final int GENERATION_CACHE_COLUMN_COUNT = TERRAIN_COLUMN_COLUMN_COUNT;
    public static final int TERRAIN_VEIN_PALETTE_MAX = 48;

    // Globe
    public static final int GLOBE_FACE_MARGIN_SPANS = 1;
    public static final int[][] GLOBE_FACE_NORMAL =
            { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
    public static final int[][] GLOBE_FACE_S =
            { { 0, 0, -1 }, { 0, 0, 1 }, { 1, 0, 0 }, { 1, 0, 0 }, { 1, 0, 0 }, { -1, 0, 0 } };
    public static final int[][] GLOBE_FACE_T =
            { { 0, -1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, -1, 0 }, { 0, -1, 0 } };
    public static final int GLOBE_FACE_COUNT = 6;
    public static final double GLOBE_QUARTER_PI = Math.PI * 0.25;
    public static final int GLOBE_FACE_POSITIVE_X = 0;
    public static final int GLOBE_FACE_NEGATIVE_X = 1;
    public static final int GLOBE_FACE_POSITIVE_Y = 2;
    public static final int GLOBE_FACE_NEGATIVE_Y = 3;
    public static final int GLOBE_FACE_POSITIVE_Z = 4;
    public static final int GLOBE_FACE_NEGATIVE_Z = 5;

    // Grid Build
    public static final String UBO_TIME_DATA_NAME = "TimeData";
    public static final String SUN_LIGHT_UBO = "SunLightData";
    public static final String MOON_LIGHT_UBO = "MoonLightData";
    public static final String SKY_COLOR_UBO = "SkyColorData";
    public static final String CELESTIAL_DATA_UBO = "CelestialData";
    public static final String SPACE_DATA_UBO = "SpaceData";
    public static final String GRID_COORDINATE_UBO = "GridCoordinateData";
    public static final String UNIFORM_RENDER_DISTANCE = "u_renderDistance";
    public static final String UNIFORM_DETAIL_RADIUS = "u_detailRadius";
    public static final String UNIFORM_GRID_POSITION = "u_gridPosition";
    public static final String UNIFORM_DISTANCE_FROM_CENTER = "u_distanceFromCenter";

    // Image Edit
    public static final double PIXEL_CENTER_OFFSET = 0.5;

    // Layout Arpg
    public static final int DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS = 161;
    public static final int DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS = 20;
    public static final float DEFAULT_SETTLEMENT_STREET_BEND = 0.3f;
    public static final int DEFAULT_SETTLEMENT_SETBACK_BLOCKS = 1;
    public static final int DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS = 32;
    public static final int SETTLEMENT_RING_MAX_RADIUS_BLOCKS = 48;
    public static final int SETTLEMENT_REACH_MARGIN_BLOCKS = 24;
    public static final int SETTLEMENT_MAX_REACH_BLOCKS = 448;
    public static final float LAYOUT_CENTER_SITE_MAX_FRACTION = 0.6f;
    public static final String LAYOUT_KEY_PLACEMENT = "placement";
    public static final String LAYOUT_KEY_WEIGHT = "weight";
    public static final String LAYOUT_KEY_SEAT = "seat";
    public static final String LAYOUT_KEY_RADIUS_BLOCKS = "radius_blocks";
    public static final String LAYOUT_KEY_GROUND = "ground";
    public static final String LAYOUT_KEY_MIN_HEIGHT_BLOCKS = "min_height_blocks";
    public static final String LAYOUT_KEY_MAX_HEIGHT_BLOCKS = "max_height_blocks";
    public static final String LAYOUT_KEY_MAX_SLOPE_BLOCKS = "max_slope_blocks";
    public static final String LAYOUT_KEY_BEND = "bend";
    public static final String LAYOUT_KEY_SETBACK_BLOCKS = "setback_blocks";
    public static final String LAYOUT_KEY_MAX_LOTS = "max_lots";
    public static final String LAYOUT_KEY_FILL = "fill";
    public static final String LAYOUT_KEY_COUNT = "count";
    public static final String LAYOUT_KEY_CHANCE = "chance";
    public static final String LAYOUT_KEY_DISPLAY_NAME = "display_name";
    public static final String LAYOUT_KEY_NAMING = "naming";
    public static final String LAYOUT_NAMING_NONE = "";
    public static final String LAYOUT_NAMING_OWNER = "Layout ";
    public static final String LAYOUT_KEY_LINK = "link";
    public static final String LAYOUT_KEY_ROLES = "roles";
    public static final String LAYOUT_KEY_ROLE = "role";
    public static final String LAYOUT_KEY_STEPS = "steps";
    public static final String LAYOUT_KEY_PART = "part";
    public static final String LAYOUT_KEY_ODDS = "odds";
    public static final String LAYOUT_KEY_SITE = "site";
    public static final String LAYOUT_KEY_LENGTH_BLOCKS = "length_blocks";
    public static final String LAYOUT_KEY_SPACING_BLOCKS = "spacing_blocks";
    public static final String LAYOUT_KEY_SPREAD_DEGREES = "spread_degrees";
    public static final String LAYOUT_KEY_TERRACE = "terrace";
    public static final String LAYOUT_KEY_STAND = "stand";
    public static final String LAYOUT_KEY_FROM_BLOCKS = "from_blocks";
    public static final String LAYOUT_KEY_TO_BLOCKS = "to_blocks";
    public static final String LAYOUT_KEY_STRAIGHT = "straight";

    // Layout Draft
    public static final int LAYOUT_TILE_SHIFT = 3;
    public static final int LAYOUT_TILE_BLOCKS = 1 << LAYOUT_TILE_SHIFT;

    // Layout Lot
    public static final double LAYOUT_LOT_GAP_BLOCKS = 2.0;
    public static final double LAYOUT_LOT_SAMPLE_STEP_BLOCKS = 2.0;
    public static final int LAYOUT_LOT_COVER_BLOCKS = 3;
    public static final int LAYOUT_LOT_MAX_SLOPE_BLOCKS = 4;
    public static final int LAYOUT_LOT_GROUND_SAMPLES = 5;
    public static final int LAYOUT_GROUND_FLOODED = Integer.MIN_VALUE;
    public static final long LAYOUT_PLAN_KEY_NONE = Long.MIN_VALUE;
    public static final int LAYOUT_LOT_MAX_STEP_BLOCKS = 4;
    public static final float LAYOUT_LOT_TERRACE_BLOCKS = 1.5f;
    public static final int LAYOUT_LOT_CORNER_BIT_X = 1;
    public static final int LAYOUT_LOT_CORNER_BIT_Z = 2;
    public static final int LAYOUT_LOT_CENTER_SAMPLE = 4;

    // Layout Yard
    public static final int LAYOUT_YARD_COLUMN_QUARTER_COUNT = EngineSetting.SUB_BLOCK_DIVISIONS
            * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int LAYOUT_YARD_CHUNK_QUARTER_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE
            * LAYOUT_YARD_COLUMN_QUARTER_COUNT;
    public static final double LAYOUT_YARD_REACH_BLOCKS = 8.0;

    // Layout Random
    public static final long LAYOUT_RANDOM_STEP_SALT = 0x9E3779B97F4A7C15L;

    // Layout Road Kind
    public static final String CONSTRUCT_TAG_STREET = "street";
    public static final String CONSTRUCT_TAG_ROAD = "road";
    public static final String CONSTRUCT_TAG_PATH = "path";

    // Layout Stamp
    public static final double LAYOUT_WALL_CRENEL_DEPTH_BLOCKS = 1.0;
    public static final float LAYOUT_WALL_CRENEL_SPACING_BLOCKS = 2f;

    // Liquid Basin
    public static final int LIQUID_BASIN_SCAN_LIMIT = 1024;
    public static final int LIQUID_PERMANENCE_THRESHOLD = 512;
    public static final int LIQUID_BASIN_MIN_DEPTH = 8;
    public static final short LIQUID_LEVEL_BLOCKED = -1;

    // Liquid Column
    public static final float LIQUID_NO_SURFACE = Float.NaN;

    // Liquid Fall
    public static final int LIQUID_FALL_FOOT_CAPACITY_INITIAL = 8;
    public static final int LIQUID_FALL_FOOT_NONE = 0;

    // Liquid Flow
    public static final int LIQUID_BASIN_TRIGGER_LEVEL = 32;
    public static final int LIQUID_SPREAD_LOSS = 1;
    public static final int LIQUID_SPREAD_RATE = 4;
    public static final int LIQUID_WET_MIN_LEVEL = 4;
    public static final int LIQUID_SPREAD_MIN_DIFFERENCE = 2;
    public static final int LIQUID_EVAPORATION_LEVEL = 3;
    public static final float LIQUID_EVAPORATION_CHANCE = 0.125f;
    public static final int LIQUID_EVAPORATION_RATE = 1;
    public static final byte LIQUID_FLOW_STILL = 0;
    public static final int LIQUID_FLOW_DIRECTIONS = 16;
    public static final byte LIQUID_FLOW_CHURN = (byte) (LIQUID_FLOW_DIRECTIONS + 1);
    public static final byte LIQUID_FLOW_FALL = (byte) (LIQUID_FLOW_DIRECTIONS + 2);
    public static final int LIQUID_FALL_FOOT_CELL_BITS = 4;
    public static final int LIQUID_FALL_FOOT_Y_SHIFT = LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_Z_SHIFT = LIQUID_FALL_FOOT_Y_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_SIZE_X_SHIFT = LIQUID_FALL_FOOT_Z_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_SIZE_Z_SHIFT = LIQUID_FALL_FOOT_SIZE_X_SHIFT
            + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_DROP_SHIFT = LIQUID_FALL_FOOT_SIZE_Z_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_DROP_BITS = 8;
    public static final int LIQUID_FALL_FOOT_SIDE_SHIFT = LIQUID_FALL_FOOT_DROP_SHIFT + LIQUID_FALL_DROP_BITS;
    public static final int LIQUID_FALL_MAX_BLOCKS = (1 << LIQUID_FALL_DROP_BITS) - 1;
    public static final int LIQUID_FALL_FOOT_CELL_MASK = (1 << LIQUID_FALL_FOOT_CELL_BITS) - 1;
    public static final int LIQUID_FALL_FOOT_SIDE_MASK = 3;

    // Liquid Tick
    public static final int LIQUID_TICK_INTERVAL_FRAMES = 6;
    public static final int LIQUID_TICK_PHASE_FRAMES = 3;
    public static final float LIQUID_FLOW_INTERVAL_MIN_SECONDS = 0.1f;
    public static final float LIQUID_FLOW_INTERVAL_MAX_SECONDS = 20.0f;
    public static final float LIQUID_VISCOSITY_TO_FLOW_SECONDS = 2.0f;

    // Liquid Tide
    public static final String DEFAULT_WATER_BLOCK_NAME = "TerraArcanaBlocks/Water";

    // Liquid Visited
    public static final int LIQUID_SCAN_SUBCHUNK_LIMIT = 32;

    // Macro Build
    public static final int MACRO_CELLS_PER_SIDE_MAX = 32;
    public static final int MACRO_MAX_SAMPLES_PER_SIDE = MACRO_CELLS_PER_SIDE_MAX + 1;
    public static final int MACRO_MAX_SAMPLE_COUNT = MACRO_MAX_SAMPLES_PER_SIDE * MACRO_MAX_SAMPLES_PER_SIDE;
    public static final int TREE_IMPOSTOR_CROWN_FLOATS = 5;
    public static final int TREE_IMPOSTOR_CONE_TIERS = 3;
    public static final int TREE_IMPOSTOR_LUMP_FLOATS = 3;
    public static final int TREE_IMPOSTOR_LUMPS_MAX_FLOATS = TREE_IMPOSTOR_CONE_TIERS * TREE_IMPOSTOR_LUMP_FLOATS;
    public static final int TREE_IMPOSTOR_INSTANCE_FLOATS = 10;
    public static final int MACRO_TILE_SIZE_BLOCKS = EngineSetting.MACRO_CHUNK_SIZE * EngineSetting.CHUNK_SIZE;
    public static final float MACRO_SURFACE_OFFSET_BLOCKS = EngineSetting.BLOCK_SIZE;
    public static final float SETTLEMENT_MACRO_SINK_BLOCKS = 2f;
    public static final float TREE_CANOPY_SINK_BLOCKS = 2f;
    public static final int MACRO_WATER_MASK_TEXELS_PER_TILE = 16;

    // Macro Canopy
    public static final float TREE_CANOPY_MIN_COVERAGE = 0.3f;
    public static final long TREE_CANOPY_SALT = 0x6C2F94A1E8D3075BL;
    public static final float TREE_CANOPY_JITTER = 0.35f;
    public static final float TREE_CANOPY_SIDE_SHADE = 0.7f;

    // Macro Chunk
    public static final int MACRO_COVERAGE_BITS_PER_WORD = Integer.SIZE;
    public static final int MACRO_COVERAGE_MASK_WORDS = EngineSetting.MACRO_CHUNK_SIZE * EngineSetting.MACRO_CHUNK_SIZE
            / MACRO_COVERAGE_BITS_PER_WORD;
    public static final int MACRO_COVERAGE_WORD_COUNT = MACRO_COVERAGE_MASK_WORDS * 2;

    // Macro Mesh
    public static final float MACRO_COVER_OWN_CHUNK = -1f;
    public static final float MACRO_RENDER_DISTANCE_BLOCKS = 8192f;
    public static final int MACRO_RING_REACH_TILES = (int) Math.ceil(MACRO_RENDER_DISTANCE_BLOCKS
            / MACRO_TILE_SIZE_BLOCKS) + 1;
    public static final int MACRO_WATER_MASK_TILES = MACRO_RING_REACH_TILES * 2 + 1;

    // Macro Queue
    public static final int MACRO_POOL_MAX_OVERFLOW = 16;
    public static final int MACRO_ADMISSIONS_PER_FRAME = 16;
    public static final int MACRO_ASSESS_PER_FRAME = 128;
    public static final int MAX_MACRO_GPU_UPLOADS_PER_FRAME = 16;

    // Macro Render
    public static final int MACRO_COVERAGE_VECTOR_COUNT = MACRO_COVERAGE_WORD_COUNT
            / EngineSetting.VECTOR4_COMPONENT_COUNT;
    public static final String MACRO_COVERAGE_UBO = "MacroCoverageData";
    public static final String MACRO_VAO = "util/vao/MacroVAO";
    public static final String MACRO_MATERIAL = "surface/MacroTerrainMaterial";
    public static final String UNIFORM_TREE_FADE = "u_treeFade";
    public static final float TREE_FADE_SHOWN = 0f;
    public static final String UNIFORM_TREE_FAR = "u_treeFar";
    public static final float TREE_FAR_ON = 1f;
    public static final int TREE_FADE_STEPS = 16;
    public static final int MACRO_COVERAGE_TREE_BIT_OFFSET = EngineSetting.MACRO_CHUNK_SIZE
            * EngineSetting.MACRO_CHUNK_SIZE;
    public static final String UNIFORM_MACRO_COVERAGE = "u_macroCoverage";

    // Macro Settlement
    public static final float SETTLEMENT_MACRO_MAX_CELL_BLOCKS = 32f;

    // Macro Terrain
    public static final int MACRO_STREAMING_MARGIN_CHUNKS = EngineSetting.MACRO_CHUNK_SIZE;
    public static final float MACRO_ANCHOR_CENTER_CHUNKS = 0.5f;
    public static final float MACRO_CELL_ANGLE_RADIANS = 0.03f;
    public static final int MACRO_CELLS_PER_SIDE_MIN = 1;

    // Macro Tree
    public static final int TREE_STAND_IN_MIN_CELLS_PER_SIDE = 4;
    public static final int TREE_STAND_IN_FACETED_CELLS_PER_SIDE = 32;
    public static final int TREE_STAND_IN_PLAIN_CELLS_PER_SIDE = 16;
    public static final float TREE_STAND_IN_FACETED_CROWN_CELLS = 0.75f;
    public static final float TREE_STAND_IN_PLAIN_CROWN_CELLS = 0.35f;
    public static final int TREE_LOD_IMPOSTOR = EngineSetting.TREE_LOD_LEVEL_COUNT;
    public static final int TREE_PART_BARK = 0;
    public static final int TREE_IMPOSTOR_CROWN_RADIUS = 2;
    public static final int TREE_IMPOSTOR_TRUNK_HALF_WIDTH = 4;
    public static final int TREE_IMPOSTOR_TRUNK_TOP = 3;
    public static final int TREE_IMPOSTOR_FADE_START_FLOAT = 8;
    public static final float TREE_IMPOSTOR_WHOLE_START = -1000000f;
    public static final int TREE_IMPOSTOR_FADE_DIRECTION_FLOAT = 9;
    public static final float TREE_IMPOSTOR_RISING = 1f;

    // Macro Water Render
    public static final int MACRO_WATER_MASK_SPAN_CHUNKS = MACRO_WATER_MASK_TILES * EngineSetting.MACRO_CHUNK_SIZE;
    public static final int MACRO_WATER_COVERAGE_SIZE = EngineSetting.RENDER_DISTANCE_MAX;
    public static final String MACRO_WATER_VAO = "util/vao/MacroWaterVAO";
    public static final String MACRO_WATER_MATERIAL = "liquid/MacroWaterMaterial";
    public static final int MACRO_WATER_MASK_SIZE = MACRO_WATER_MASK_TILES * MACRO_WATER_MASK_TEXELS_PER_TILE;
    public static final String UNIFORM_MACRO_WATER_MASK = "u_macroWaterMask";
    public static final String UNIFORM_MACRO_WATER_COVERAGE = "u_macroWaterCoverage";
    public static final String UNIFORM_MACRO_WATER_ANCHOR = "u_macroWaterAnchor";

    // Map Generation
    public static final double SETTLEMENT_MAP_MAX_SPACING_BLOCKS = 32.0;

    // Map
    public static final int MAP_EDIT_MARGIN_PIXELS = 2;

    // Mega Data
    public static final int MEGA_WORK_COUNT = 1;

    // Mega Queue
    public static final int MEGA_POOL_MAX_OVERFLOW = 8;
    public static final int MEGA_ASSESS_PER_FRAME = GRID_SLOTS_SCAN_PER_FRAME / EngineSetting.MEGA_CHUNK_SIZE;
    public static final int MAX_MEGA_GPU_UPLOADS_PER_FRAME = 4;
    public static final int MEGA_WORK_TREE = 0;

    // Ocean Setting
    public static final float BIOME_OCEAN_FLOOD_THRESHOLD = 0.5f;

    // Melt Tick Branch
    public static final int MELT_TICK_INTERVAL_FRAMES = 15;
    public static final int MELT_TICK_PHASE_FRAMES = 7;
    public static final int MELT_PHASES = 1 << 4;
    public static final int MELT_EDITS_PER_TICK = 32;
    public static final int MELT_AWAY_SAMPLES = 1 << 3;
    public static final double MELT_AWAY_DAYS = 0.5;
    public static final int MELT_SALT = 0x4D454C54;

    // Partial Tick
    public static final int PARTIAL_TICK_INTERVAL_FRAMES = 60;
    public static final int PARTIAL_TICK_PHASE_FRAMES = 15;

    // Place Spread
    public static final int PLACE_SPREAD_SIDES = 4;
    public static final int[] PLACE_SPREAD_STEP_X = { 1, -1, 0, 0 };
    public static final int[] PLACE_SPREAD_STEP_Z = { 0, 0, 1, -1 };

    // Place Heart
    public static final int PLACE_HEART_REACH_CELLS = 2;
    public static final double PLACE_HEART_SCATTER = 0.8;

    // Place Stretch
    public static final long PLACE_PIXEL_SALT = 0x3D9F72C4B15E8A07L;
    public static final long PLACE_STRETCH_SALT = 0x6A51E3D80F94B72CL;
    public static final double PLACE_STRETCH_CELL_BLOCKS = 8192.0;
    public static final double PLACE_STRETCH_SEA_CELL_BLOCKS = 131072.0;
    public static final int PLACE_STRETCH_MIN_PIXELS = 16;

    // Place Ocean
    public static final long PLACE_OCEAN_SALT = 0x45D2A98E6C1F370BL;
    public static final double PLACE_OCEAN_CELL_BLOCKS = 524288.0;
    public static final int PLACE_OCEAN_LEAST_PIXELS = 8192;
    public static final String PLACE_OCEAN_NAMING = "waters/Ocean";

    // Place Legend
    public static final long PLACE_LEGEND_SALT = 0x2BE7910FD46A58C3L;
    public static final double PLACE_LEGEND_CELL_BLOCKS = 262144.0;
    public static final float PLACE_LEGEND_CHANCE = 0.6f;
    public static final double PLACE_LEGEND_MIN_RADIUS_BLOCKS = 12000.0;
    public static final double PLACE_LEGEND_MAX_RADIUS_BLOCKS = 28000.0;
    public static final String PLACE_LEGEND_NAMING = "waters/Legend";

    // Place Province
    public static final long PLACE_PROVINCE_SALT = 0x1C84B6F92E7D530AL;
    public static final double PLACE_PROVINCE_CELL_BLOCKS = 16384.0;
    public static final String PLACE_PROVINCE_LAND_NAMING = "provinces/Land";
    public static final String PLACE_PROVINCE_ISLES_NAMING = "provinces/Isles";

    // Place Town
    public static final long PLACE_TOWN_SALT = 0x52E9A7C31D8B640FL;

    // Place Cache
    public static final String PLACE_UNNAMED = "";
    public static final int PLACE_CACHE_CAPACITY = 16384;

    // Placement Noise
    public static final int PLACEMENT_NOISE_TILE_TEXELS = 256;
    public static final int PLACEMENT_NOISE_TILE_MASK = PLACEMENT_NOISE_TILE_TEXELS - 1;
    public static final int PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH = 8;
    public static final int PLACEMENT_NOISE_PERIOD_WAVELENGTHS =
            PLACEMENT_NOISE_TILE_TEXELS / PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH;
    public static final double PLACEMENT_NOISE_SEAM_MARGIN_WAVELENGTHS = 1.0;
    public static final long PLACEMENT_NOISE_SEED = 0x5D1E8A73C40B29F6L;
    public static final long PLACEMENT_NOISE_OFFSET_SALT = 0x9A3F17C5E26B048DL;
    public static final double PLACEMENT_NOISE_OFFSET_SCALE = 1.0 / 0x10000;
    public static final float PLACEMENT_NOISE_SPREAD = 1.0616f;
    public static final float PLACEMENT_NOISE_PLANE_THRESHOLD = 0.5f;

    // River Cache
    public static final int RIVER_CACHE_CAPACITY = 768;

    // River Column
    public static final int RIVER_NETWORK_NEAR_RADIUS_CELLS = 2;
    public static final float RIVER_TRACE_CORRIDOR = 0.45f;
    public static final double RIVER_TRACE_STEP_BLOCKS = 32.0;
    public static final float RIVER_MEANDER_MAX_AMPLITUDE_BLOCKS = 160f;
    public static final float RIVER_MAX_HALF_WIDTH_BLOCKS = 40f;
    public static final float RIVER_MAX_VALLEY_BLOCKS = 128f;
    public static final int RIVER_MOUTH_SEARCH_BLOCKS = 384;
    public static final int RIVER_MOUTH_TRENCH_BLOCKS = 48;
    public static final byte RIVER_PATH_ZONE_OPEN = 0;
    public static final byte RIVER_COLUMN_ZONE_NONE = 0;
    public static final byte RIVER_COLUMN_ZONE_WALL = 3;
    public static final int RIVER_LEVEL_NONE = Short.MIN_VALUE;
    public static final byte RIVER_COLUMN_ZONE_CHANNEL = 1;
    public static final byte RIVER_COLUMN_ZONE_BANK = 2;
    public static final int RIVER_CAVE_GUARD_BLOCKS = 3;
    public static final int RIVER_CAVE_GUARD_DEPTH_BLOCKS = 6;
    public static final byte RIVER_PATH_ZONE_TUNNEL = 1;
    public static final byte RIVER_COLUMN_ZONE_TUNNEL = 4;
    public static final byte RIVER_PATH_ZONE_CURTAIN = 2;
    public static final byte RIVER_COLUMN_ZONE_CURTAIN = 5;
    public static final byte RIVER_COLUMN_ZONE_TRENCH = 6;
    public static final float RIVER_COARSE_WIDTH_GAIN = 16f;
    public static final int RIVER_MIN_BANK_BLOCKS = 1;
    public static final float RIVER_RIM_WIDTH_BLOCKS = 16f;
    public static final float RIVER_RIM_SLOPE = 6f;
    public static final int RIVER_COLUMN_CAVE_FLOOR_FREE = Integer.MIN_VALUE;
    public static final int RIVER_COLUMN_CAVE_CEILING_FREE = Integer.MAX_VALUE;

    // River
    public static final double RIVER_CELL_MIN_BLOCKS = 1024.0;
    public static final int RIVER_MAX_CELLS_PER_SIDE = 1024;
    public static final int RIVER_CELL_MAX_TAPS_PER_SIDE = 4;
    public static final double RIVER_PLANNED_SPACING_BLOCKS = 32.0;

    // River Network
    public static final byte RIVER_NETWORK_DIRECTION_NONE = -1;
    public static final int RIVER_FILL_QUANTA_PER_BLOCK = 16;
    public static final float RIVER_ROUGHNESS_BLOCKS = 8f;
    public static final byte RIVER_NETWORK_UNVISITED = -2;
    public static final float RIVER_DISCHARGE_THRESHOLD = 24f;
    public static final int RIVER_STRENGTH_STEPS_PER_DOUBLING = 16;
    public static final long RIVER_FLAT_SALT = 0x4E8A1D3F96C27B05L;
    public static final int RIVER_FLAT_TIE_BITS = 15;
    public static final int[] RIVER_NETWORK_DIRECTION_X = { 1, 1, 0, -1, -1, -1, 0, 1 };
    public static final int[] RIVER_NETWORK_DIRECTION_Z = { 0, 1, 1, 1, 0, -1, -1, -1 };
    public static final long RIVER_NODE_SALT = 0x71C3E5A90B2D4F68L;
    public static final float RIVER_NODE_JITTER = 0.3f;

    // River Path
    public static final float RIVER_MIN_HALF_WIDTH_BLOCKS = 1f;
    public static final float RIVER_SOURCE_HALF_WIDTH_BLOCKS = 1.5f;
    public static final float RIVER_WIDTH_FLOW_EXPONENT = 0.5f;
    public static final float RIVER_MIN_DEPTH_BLOCKS = 1f;
    public static final float RIVER_MAX_DEPTH_BLOCKS = 10f;
    public static final float RIVER_SOURCE_DEPTH_BLOCKS = 1.2f;
    public static final float RIVER_DEPTH_FLOW_EXPONENT = 0.4f;
    public static final double RIVER_SWELL_WIDTHS = 9.0;
    public static final double RIVER_SWELL_DOUBLINGS = 0.9;
    public static final long RIVER_POOL_SALT = 0x3D7A0C95E1B8426FL;
    public static final double RIVER_POOL_WIDTHS = 5.0;
    public static final double RIVER_POOL_DOUBLINGS = 0.6;
    public static final double RIVER_SWELL_DEPTH_EXPONENT = -0.6;

    // River Plan
    public static final double RIVER_POINT_SPACING_BLOCKS = 4.0;
    public static final int RIVER_CURTAIN_BLOCKS = 2;
    public static final byte RIVER_PATH_ZONE_TRENCH = 3;
    public static final int RIVER_TUNNEL_MIN_COVER_BLOCKS = 4;
    public static final int RIVER_TUNNEL_MIN_POINTS = 6;
    public static final long RIVER_SWELL_SALT = 0x5F16B3D84C92E07AL;
    public static final long RIVER_TUNNEL_SALT = 0x2B9F47D1C6E03A85L;
    public static final int RIVER_TRACE_HEADINGS = 5;
    public static final float RIVER_TRACE_MAX_STEP_FACTOR = 4f;
    public static final double RIVER_PLAN_FINISH_STEPS = 1.5;
    public static final float RIVER_TRACE_PULL_BLOCKS = 24f;
    public static final double RIVER_TRACE_TURN_RADIANS = 0.35;
    public static final int RIVER_SMOOTHING_PASSES = 3;
    public static final int RIVER_SMOOTH_MIN_POINTS = 3;
    public static final float RIVER_MEANDER_RELIEF_BLOCKS = 24f;
    public static final long RIVER_MEANDER_SALT = 0xD5486C2E19F7B3A0L;
    public static final int RIVER_MEANDER_PASSES = 60;
    public static final int RIVER_MEANDER_SLOPE_REACH_POINTS = 4;
    public static final float RIVER_MEANDER_SLOPE_LIMIT = 0.08f;
    public static final float[] RIVER_MEANDER_ROOM_STEPS_BLOCKS = { 8f, 16f, 32f, 64f, 128f };
    public static final float RIVER_MEANDER_ROOM_RISE_BLOCKS = 3f;

    // River Meander
    public static final double RIVER_MEANDER_WANDER_WIDTHS = 10.0;
    public static final double RIVER_MEANDER_WANDER_SHARE = 0.6;
    public static final double RIVER_MEANDER_WANDER_OCTAVE_SHARE = 0.45;
    public static final double RIVER_MEANDER_WANDER_OCTAVE_RATIO = 2.37;
    public static final double RIVER_MEANDER_CURVATURE_WIDTHS = 2.0;
    public static final double RIVER_MEANDER_MEMORY_WIDTHS = 3.0;
    public static final double RIVER_MEANDER_LOCAL_WEIGHT = -1.0;
    public static final double RIVER_MEANDER_UPSTREAM_WEIGHT = 2.5;
    public static final double RIVER_MEANDER_STEP_SHARE = 0.25;
    public static final double RIVER_MEANDER_MERGE_SHARE = 0.5;
    public static final double RIVER_MEANDER_SPLIT_SHARE = 1.5;
    public static final double RIVER_MEANDER_RELAX_SHARE = 0.25;
    public static final double RIVER_MEANDER_NECK_WIDTHS = 1.5;
    public static final int RIVER_MEANDER_NECK_MIN_NODES = 12;
    public static final int RIVER_MEANDER_NECK_MAX_NODES = 120;
    public static final double RIVER_MEANDER_TAPER_WIDTHS = 6.0;

    // Road Path
    public static final int ROAD_RUN_SEGMENTS = 8;
    public static final int ROAD_RUN_MIN_X = 0;
    public static final int ROAD_RUN_MAX_X = 1;
    public static final int ROAD_RUN_MIN_Z = 2;
    public static final int ROAD_RUN_MAX_Z = 3;
    public static final int ROAD_RUN_BOUND_FIELDS = 4;
    public static final double ROAD_POINT_SPACING_BLOCKS = 2.0;
    public static final double ROAD_CURVE_HARMONIC_FALLOFF = 0.5;
    public static final double ROAD_CURVE_BEND_SCALE = 0.25;
    public static final int ROAD_RING_MIN_POINTS = 16;
    public static final int ROAD_CURVE_ROLL_ROW = 0x5A17;
    public static final int ROAD_CURVE_FIRST_ROLL = 1;
    public static final int ROAD_CURVE_SECOND_ROLL = 2;
    public static final int ROAD_CURVE_THIRD_ROLL = 3;
    public static final double ROAD_CURVE_SECOND_HARMONIC = 2.0;
    public static final double ROAD_CURVE_THIRD_HARMONIC = 3.0;
    public static final int ROAD_RING_FIRST_PHASE_ROLL = 3;
    public static final int ROAD_RING_SECOND_PHASE_ROLL = 4;
    public static final double ROAD_RING_FIRST_HARMONIC = 2.0;
    public static final double ROAD_RING_SECOND_HARMONIC = 3.0;

    // Road Plan
    public static final float ROAD_WATER_CLEARANCE_BLOCKS = 2f;
    public static final int ROAD_SMOOTHING_RADIUS_POINTS = 4;
    public static final float ROAD_MAX_FILL_BLOCKS = 1f;
    public static final float ROAD_MAX_CUT_BLOCKS = 3f;
    public static final int ROAD_MIN_SPAN_POINTS = 4;

    // Road Stamp
    public static final long ROAD_SURFACE_SALT = 0x2D8F61B3C40E9A57L;
    public static final float ROAD_HALF_STEP_FRACTION = 0.5f;
    public static final int ROAD_SHOULDER_MAX_STEP_BLOCKS = 1;
    public static final double ROAD_RAIL_WIDTH_BLOCKS = 1.0;
    public static final float ROAD_PILLAR_DEPTH_BLOCKS = 1.5f;
    public static final int ROAD_ARCH_RING_BLOCKS = 1;
    public static final double ROAD_TUNNEL_ARCH_DROP_BLOCKS = 2.0;
    public static final int ROAD_HALF_STEP_CLEAR_OFFSET_BLOCKS = 2;

    // Passage Plan
    public static final double PASSAGE_SURVEY_STEP_BLOCKS = 16.0;
    public static final int PASSAGE_SITE_ATTEMPTS = 6;
    public static final int PASSAGE_HEADINGS = 16;
    public static final int PASSAGE_SITE_SHIFTS = 4;
    public static final double PASSAGE_SITE_SHIFT_BLOCKS = 45.0;
    public static final double[] PASSAGE_SITE_LENGTH_SHARES = { 1.0, 0.8, 0.6 };
    public static final double PASSAGE_SURVEY_SIDE_BLOCKS = 40.0;
    public static final float PASSAGE_SURVEY_WET_WEIGHT = 10f;
    public static final float PASSAGE_SURVEY_SPREAD_WEIGHT = 0.05f;
    public static final float PASSAGE_SURVEY_SOURCE_WEIGHT = 3f;
    public static final float PASSAGE_SURVEY_SHORT_WEIGHT = 20f;
    public static final double PASSAGE_EDGE_BLOCKS = 40.0;
    public static final int PASSAGE_LINE_ATTEMPTS = 4;
    public static final double PASSAGE_MIN_LENGTH_SHARE = 0.55;
    public static final double PASSAGE_MIN_WANDER_BLOCKS = 40.0;
    public static final double PASSAGE_WANDER_WIDTHS = 5.0;
    public static final double PASSAGE_WANDER_RAMP_BLOCKS = 24.0;
    public static final double PASSAGE_END_STRAIGHT_BLOCKS = 12.0;
    public static final double PASSAGE_END_TURN_BLOCKS = 28.0;
    public static final double PASSAGE_LOOP_TANGENT_SHARE = 1.3;
    public static final int PASSAGE_LOOP_STEPS_PER_POINT = 4;
    public static final int PASSAGE_SIDE_SAMPLE_POINTS = 4;
    public static final double PASSAGE_WET_MARGIN_BLOCKS = 44.0;
    public static final int PASSAGE_RIM_WINDOW_POINTS = 6;
    public static final float PASSAGE_FLOOR_FALL = 0.025f;
    public static final float PASSAGE_MIN_FLOOR_Y = 24f;
    public static final float PASSAGE_END_FLAT_BLOCKS = 40f;
    public static final float PASSAGE_START_FLAT_BLOCKS = 8f;
    public static final float PASSAGE_MIN_DEEP_BLOCKS = 90f;
    public static final float PASSAGE_SURFACE_RUN_BLOCKS = 10f;
    public static final float PASSAGE_CLIMB_BLOCKS = 7f;
    public static final double PASSAGE_CLIMB_WAVELENGTH_BLOCKS = 48.0;
    public static final double PASSAGE_WIDTH_WAVELENGTH_BLOCKS = 56.0;
    public static final double PASSAGE_ROOF_WAVELENGTH_BLOCKS = 28.0;
    public static final double PASSAGE_BOUNDS_MARGIN_BLOCKS = 8.0;
    public static final long PASSAGE_WANDER_SALT = 0x5D2C8E61F09B43A7L;
    public static final long PASSAGE_WIDTH_SALT = 0x31F7A9640CE82BD5L;
    public static final long PASSAGE_CLIMB_SALT = 0x7A9E04D3B1658FC2L;
    public static final long PASSAGE_STREAM_SALT = 0x4B83D61E97F0AC25L;
    public static final int PASSAGE_WALL_BELOW_BLOCKS = 8;
    public static final int PASSAGE_WALL_ABOVE_BLOCKS = 32;
    public static final int PASSAGE_LEDGE_SHELF_GAP_BLOCKS = 7;
    public static final int PASSAGE_LEDGE_COVER_BLOCKS = 16;
    public static final int PASSAGE_LEDGE_LOWEST_BLOCKS = 8;
    public static final int PASSAGE_LEDGE_NONE = Integer.MIN_VALUE;
    public static final float PASSAGE_WALL_LEAN_VARIANCE = 0.5f;
    public static final float PASSAGE_WALL_BAND_BLOCKS = 0.8f;

    // Passage Feature
    public static final int PASSAGE_LANE_FLOOR = 0;
    public static final int PASSAGE_LANE_LEDGE = 1;
    public static final int PASSAGE_LANE_RIM = 2;
    public static final int PASSAGE_LANES = 3;
    public static final float PASSAGE_END_KEEP_BLOCKS = 36f;
    public static final float PASSAGE_FALL_HALF_LENGTH_BLOCKS = 4f;
    public static final float PASSAGE_FALL_START_BLOCKS = 14f;
    public static final float PASSAGE_FALL_SPRING_SHARE = 0.72f;
    public static final float PASSAGE_FALL_WALL_BLOCKS = 3f;
    public static final int PASSAGE_SOURCE_MAX_SINK_BLOCKS = 16;
    public static final int PASSAGE_SOURCE_MAX_CUT_BLOCKS = 14;
    public static final float PASSAGE_SOURCE_BEND = 0.35f;
    public static final float PASSAGE_SOURCE_LAST_SHARE = 0.6f;
    public static final int PASSAGE_ARCH_MAX_DROP_BLOCKS = 12;
    public static final int PASSAGE_ARCH_MAX_RISE_BLOCKS = 16;
    public static final int PASSAGE_ARCH_MIN_RISE_BLOCKS = 4;
    public static final int PASSAGE_ARCH_CLEARANCE_BLOCKS = 12;
    public static final float PASSAGE_BOARDWALK_GRADE = 0.5f;
    public static final float PASSAGE_BRIDGE_SHIFT_BLOCKS = 4f;
    public static final int PASSAGE_FEATURE_ATTEMPTS = 12;
    public static final float PASSAGE_FEATURE_GAP_BLOCKS = 3f;
    public static final float PASSAGE_STAND_SPACING_BLOCKS = 11f;
    public static final float PASSAGE_STAND_DEPTH_SHARE = 0.4f;
    public static final float PASSAGE_FLOOR_STAND_SPACING_BLOCKS = 46f;
    public static final float PASSAGE_FLOOR_STAND_SHARE = 0.55f;
    public static final float PASSAGE_EXIT_HALF_LENGTH_BLOCKS = 6f;
    public static final float PASSAGE_EXIT_INSET_BLOCKS = 3f;
    public static final int PASSAGE_LEDGE_EXIT_EVERY = 3;
    public static final double PASSAGE_STREAM_WAVELENGTH_BLOCKS = 46.0;
    public static final float PASSAGE_STREAM_BANK_BLOCKS = 3f;
    public static final float PASSAGE_STREAM_BLEND_BLOCKS = 26f;
    public static final float PASSAGE_POOL_FROM_END_BLOCKS = 24f;
    public static final float PASSAGE_POOL_BANK_BLOCKS = 4f;

    // Passage Stamp
    public static final double PASSAGE_WALL_COARSE_WAVELENGTH_BLOCKS = 19.0;
    public static final double PASSAGE_WALL_FINE_WAVELENGTH_BLOCKS = 6.0;
    public static final float PASSAGE_WALL_FINE_SHARE = 0.45f;
    public static final long PASSAGE_WALL_FINE_SALT = 0x19C4E7B52D8AF063L;
    public static final long PASSAGE_FLOOR_SALT = 0x62A1D9F38E457BC0L;
    public static final float PASSAGE_WALL_SKIN_BLOCKS = 2.5f;
    public static final int PASSAGE_FLOOR_SKIN_BLOCKS = 3;
    public static final float PASSAGE_TALUS_SHARE = 0.45f;
    public static final float PASSAGE_TALUS_BLOCKS = 2.6f;
    public static final double PASSAGE_FLOOR_WAVELENGTH_BLOCKS = 9.0;
    public static final float PASSAGE_FLOOR_ROCK_LEVEL = 0.55f;
    public static final float PASSAGE_SHELF_SOIL_RUN_BLOCKS = 1f;
    public static final float PASSAGE_SHELF_SOIL_LEVEL = -0.2f;
    public static final float PASSAGE_BANK_BLOCKS = 1.8f;
    public static final int PASSAGE_POOL_EXTRA_DEPTH_BLOCKS = 2;
    public static final float PASSAGE_FALL_HALF_WIDTH_BLOCKS = 1.6f;
    public static final int PASSAGE_SPRING_HEIGHT_BLOCKS = 3;
    public static final float PASSAGE_SPRING_DEPTH_BLOCKS = 5f;
    public static final int PASSAGE_FALL_WALK_HEIGHT_BLOCKS = 4;
    public static final float PASSAGE_FALL_WALK_BLOCKS = 4f;
    public static final double PASSAGE_CHANNEL_HALF_WIDTH_BLOCKS = 1.9;
    public static final double PASSAGE_CHANNEL_BANK_BLOCKS = 1.6;
    public static final int PASSAGE_CHANNEL_DEPTH_BLOCKS = 2;
    public static final float PASSAGE_ARCH_FLARE = 0.7f;
    public static final float PASSAGE_ARCH_ROUGH_BLOCKS = 1.5f;
    public static final float PASSAGE_ALCOVE_CEILING_FALL = 0.45f;
    public static final float PASSAGE_ROOF_ROUGH_SHARE = 0.22f;
    public static final float PASSAGE_ROOF_FLOOR_RISE_BLOCKS = 1.6f;
    public static final float PASSAGE_BRIDGE_SAG = 0.06f;
    public static final float PASSAGE_BRIDGE_MAX_SAG_BLOCKS = 2f;
    public static final float PASSAGE_POST_SPACING_BLOCKS = 5f;
    public static final int PASSAGE_POST_HEIGHT_BLOCKS = 2;
    public static final int PASSAGE_DECK_HEADROOM_BLOCKS = 3;

    // Save Library
    public static final String CONSTRUCT_DRAFT_SAVE_DIRECTORY = "Structures";

    // Settlement Cache
    public static final long SETTLEMENT_LINK_SALT = 0xC4D90A37E6812F5BL;
    public static final int SETTLEMENT_LINK_SIDES = 4;
    public static final int SETTLEMENT_PLAN_OWN = SETTLEMENT_LINK_SIDES;
    public static final int SETTLEMENT_PLAN_COUNT = SETTLEMENT_LINK_SIDES + 1;
    public static final float SETTLEMENT_LINK_CHANCE = 0.75f;
    public static final int SETTLEMENT_LINK_EAST = 0;
    public static final int SETTLEMENT_LINK_SOUTH = 1;
    public static final int SETTLEMENT_LINK_DIRECTIONS = 2;
    public static final long SETTLEMENT_CELL_NONE = Long.MIN_VALUE;
    public static final int SETTLEMENT_CACHE_CAPACITY = 1024;
    public static final int SETTLEMENT_CELL_SIZE_BLOCKS = 1024;

    // Road Route
    public static final double ROAD_ROUTE_MIN_MARGIN_BLOCKS = 24.0;
    public static final double ROAD_ROUTE_MARGIN_SHARE = 0.35;
    public static final double ROAD_ROUTE_CELL_BLOCKS = 4.0;
    public static final long ROAD_ROUTE_MAX_CELLS = 65536L;
    public static final int[] ROAD_ROUTE_STEP_X = { 1, 1, 0, -1, -1, -1, 0, 1 };
    public static final int[] ROAD_ROUTE_STEP_Z = { 0, 1, 1, 1, 0, -1, -1, -1 };
    public static final double[] ROAD_ROUTE_STEP_LENGTH = {
            1.0, Math.sqrt(2.0), 1.0, Math.sqrt(2.0), 1.0, Math.sqrt(2.0), 1.0, Math.sqrt(2.0) };
    public static final float ROAD_ROUTE_GRADE_WEIGHT = 0.5f;
    public static final float ROAD_ROUTE_STEEP_WEIGHT = 40f;
    public static final float ROAD_ROUTE_WATER_WEIGHT = 6f;
    public static final int ROAD_ROUTE_SMOOTHING_PASSES = 3;

    // Path Line
    public static final double PATH_CHAIKIN_NEAR_SHARE = 0.75;
    public static final double PATH_CHAIKIN_FAR_SHARE = 0.25;

    // Settlement Seat
    public static final long SETTLEMENT_SEAT_UNSETTLED = Long.MAX_VALUE;
    public static final int SETTLEMENT_SEAT_ANY = 1;
    public static final int SETTLEMENT_SEAT_OF_POWER = 2;
    public static final int SETTLEMENT_SEAT_RINGS = 5;

    // Settlement Center
    public static final int SETTLEMENT_SITE_RINGS = 3;
    public static final int SETTLEMENT_SITE_ANGLES = 12;
    public static final int SETTLEMENT_SITE_SPOT_COUNT = SETTLEMENT_SITE_RINGS * SETTLEMENT_SITE_ANGLES;
    public static final int SETTLEMENT_SITE_SPOT_FIELDS = 4;
    public static final int SETTLEMENT_SITE_FIELD_X = 0;
    public static final int SETTLEMENT_SITE_FIELD_Z = 1;
    public static final int SETTLEMENT_SITE_FIELD_GROUND = 2;
    public static final int SETTLEMENT_SITE_FIELD_DISTANCE = 3;
    public static final double SETTLEMENT_SITE_WATER_REACH_BLOCKS = 8.0;
    public static final double SETTLEMENT_SITE_EDGE_DISTANCE_WEIGHT = 0.25;

    // Settlement Grid
    public static final int SETTLEMENT_GRID_SETS = 2;
    public static final float SETTLEMENT_GRID_BEND = 0.05f;
    public static final double SETTLEMENT_GRID_MIN_STREET_BLOCKS = 12.0;

    // Settlement Collect
    public static final int SETTLEMENT_LINK_WINDOW_CELLS = 2;
    public static final double SETTLEMENT_LINK_REACH_BLOCKS = 768.0;

    // Settlement Travel
    public static final int SETTLEMENT_NEAREST_REACH_CELLS = 4096;
    public static final int SETTLEMENT_NEAREST_RINGS = 16;
    public static final int SETTLEMENT_NEAREST_OUTER_RING = SETTLEMENT_NEAREST_RINGS / 2 + 1;

    // Settlement Dungeon
    public static final int DUNGEON_PIECE_ATTEMPTS = 8;
    public static final int DUNGEON_PASSAGE_ATTEMPTS = 10;
    public static final double DUNGEON_LOOP_MIN_BLOCKS = 40.0;
    public static final double DUNGEON_LOOP_GRADE_SHARE = 0.8;
    public static final double DUNGEON_PASSAGE_CLEAR_BLOCKS = 16.0;
    public static final int DUNGEON_PASSAGE_HEIGHT_BLOCKS = 5;

    // Settlement Link
    public static final int SETTLEMENT_LINK_MAX_TRAILS = 2;
    public static final float SETTLEMENT_LINK_TRAIL_START_FRACTION = 0.2f;
    public static final float SETTLEMENT_LINK_TRAIL_END_FRACTION = 0.8f;
    public static final double SETTLEMENT_BRANCH_TILT_RADIANS = 0.35;
    public static final int SETTLEMENT_LINK_TRAIL_MIN_BLOCKS = 30;
    public static final int SETTLEMENT_LINK_TRAIL_MAX_BLOCKS = 110;
    public static final float SETTLEMENT_LINK_OUTPOST_CHANCE = 0.6f;

    // Settlement Plan
    public static final int SETTLEMENT_RING_MIN_RADIUS_BLOCKS = 12;
    public static final float SETTLEMENT_RING_WOBBLE = 0.08f;
    public static final double SETTLEMENT_SPOKE_JITTER = 0.35;
    public static final float ROAD_HEIGHT_FREE = Float.NaN;
    public static final float SETTLEMENT_BRANCH_END_FRACTION = 0.85f;
    public static final float SETTLEMENT_BRANCH_START_FRACTION = 0.3f;
    public static final float SETTLEMENT_WALL_WOBBLE = 0.06f;
    public static final double LAYOUT_LOT_ROAD_GAP_BLOCKS = 1.0;
    public static final float SETTLEMENT_GATE_MARGIN_BLOCKS = 1f;
    public static final String SETTLEMENT_ROLE_GATEHOUSE = "gatehouse";
    public static final float SETTLEMENT_TOWER_GATE_CLEARANCE_BLOCKS = 6f;
    public static final String SETTLEMENT_ROLE_WALL_TOWER = "wall_tower";
    public static final String SETTLEMENT_ROLE_OVERPASS = "overpass";
    public static final float SETTLEMENT_OVERPASS_END_FRACTION = 0.6f;
    public static final float SETTLEMENT_OVERPASS_START_FRACTION = 0.25f;
    public static final int SETTLEMENT_LOT_EDGE_BLOCKS = 4;
    public static final int SETTLEMENT_LOT_STEP_BLOCKS = 3;
    public static final int SETTLEMENT_ROLE_ATTEMPTS = 120;
    public static final double SETTLEMENT_TRAIL_MAX_TURN_RADIANS = 0.8;

    // Settlement Planner
    public static final int WORLD_PLACEMENT_LAYOUT_MAX = 9999;

    // Settlement Site
    public static final long SETTLEMENT_SITE_SALT = 0x57E2C9A0B3F6184DL;
    public static final float SETTLEMENT_CELL_CHANCE = 0.55f;
    public static final long SETTLEMENT_CHANCE_SALT = 0x1F7A4C93E25B60D8L;
    public static final int SETTLEMENT_CELL_MARGIN_BLOCKS = 256;
    public static final long SETTLEMENT_OFFSET_X_SALT = 0x8E35B27C10F94DA6L;
    public static final long SETTLEMENT_OFFSET_Z_SALT = 0x3A60F8D51B2E97C4L;
    public static final long SETTLEMENT_ARCHITECTURE_SALT = 0x6B2E91F04D7C38A5L;
    public static final long SETTLEMENT_TYPE_SALT = 0xA98D3C6F207E51B4L;
    public static final double SETTLEMENT_SLOPE_PROBE_FRACTION = 0.6;
    public static final int SETTLEMENT_SLOPE_PROBES = 6;
    public static final long SETTLEMENT_PLAN_SALT = 0xD1B84F2763AC059EL;
    public static final long SETTLEMENT_LAYOUT_SALT = 0x2C7E5A93D1F04B68L;

    // Settlement Trail
    public static final String SETTLEMENT_ROLE_OUTPOST = "outpost";

    // Settlement Works
    public static final long SETTLEMENT_KEY_SALT = 0xB3D4F5708192A3C4L;
    public static final double SETTLEMENT_WORKS_REACH_BLOCKS = 64.0;
    public static final int QUARRY_WIDTH_BLOCKS = 8;
    public static final long QUARRY_SITE_SALT = 0xC4E5068192A3B4D5L;
    public static final int WOOD_LOT_BLOCKS_PER_TREE = 8;
    public static final double WOOD_LOT_AREA_PER_TREE = 36.0;
    public static final long WOOD_LOT_SITE_SALT = 0xD5F617A2B3C4E5F6L;
    public static final double SETTLEMENT_WORKS_MARGIN_BLOCKS = 24.0;

    // Still Water
    public static final int LAKE_LEVEL_CACHE_SIZE = 16;

    // Structure Bench Render
    public static final int STRUCTURE_BENCH_ENTRY_MAP = 0;

    // Structure Bench
    public static final String STRUCTURE_BENCH_MENU = "StructureBench/Bench";
    public static final int STRUCTURE_BENCH_ENTRY_LIST = 1;
    public static final String STRUCTURE_BENCH_TEMPLATE_ROW = "StructureBench/structure_bench_row";
    public static final String STRUCTURE_BENCH_ELEMENT_ROW_LABEL = "structure_bench_row_label";
    public static final int STRUCTURE_BENCH_ENTRY_CHOSEN = 2;
    public static final int STRUCTURE_BENCH_ENTRY_STATUS = 3;
    public static final int STRUCTURE_BENCH_ENTRY_INSPECT = 4;
    public static final String STRUCTURE_BENCH_TEXT_NONE = "Nothing to build";
    public static final String[] STRUCTURE_TABLE_FACINGS = { "facing east", "facing north", "facing west",
            "facing south" };
    public static final String STRUCTURE_TABLE_TEXT_STOREY = "Storey ";
    public static final String STRUCTURE_BENCH_TEXT_BLOCK = "Block ";
    public static final String STRUCTURE_BENCH_TEXT_PICKS_UP = " picks it up to move";
    public static final String STRUCTURE_BENCH_TEXT_JOINS = " joins it to your piece here, to build with ";
    public static final String STRUCTURE_BENCH_TEXT_PLACES = " lays it out here, to build with ";

    // Structure Table Dialog
    public static final String STRUCTURE_TABLE_MENU_STRUCTURES = "StructureTable/Structures";
    public static final String STRUCTURE_TABLE_STATUS_NONE_KEPT = "No structures are kept here yet";
    public static final int STRUCTURE_TABLE_ENTRY_LIST = 0;
    public static final String STRUCTURE_TABLE_TEMPLATE_ROW = "StructureTable/structure_table_row";
    public static final String STRUCTURE_TABLE_ELEMENT_ROW_LABEL = "structure_table_row_label";
    public static final String STRUCTURE_TABLE_MENU_CONFIRM = "StructureTable/Confirm";
    public static final String STRUCTURE_TABLE_NAME_UNNAMED_STRUCTURE = "This structure";
    public static final String STRUCTURE_TABLE_MENU_NOTICE = "StructureTable/Notice";
    public static final int STRUCTURE_TABLE_ENTRY_DIALOG_MESSAGE = 0;

    // Structure Table Render
    public static final int STRUCTURE_TABLE_ENTRY_SHEET = 0;

    // Structure Table
    public static final String STRUCTURE_TABLE_MENU_TABLE = "StructureTable/Table";
    public static final String STRUCTURE_TABLE_MENU_AUTHORING = "StructureTable/Authoring";
    public static final String STRUCTURE_TABLE_MENU_LEAVE = "StructureTable/Leave";
    public static final int CONSTRUCT_DRAFT_NAME_MAX_LENGTH = 24;
    public static final int STRUCTURE_TABLE_ENTRY_NAME = 1;
    public static final int STRUCTURE_TABLE_ENTRY_STATUS = 2;
    public static final int STRUCTURE_TABLE_ENTRY_TOOL = 3;
    public static final int STRUCTURE_TABLE_ENTRY_STOREY = 4;
    public static final int STRUCTURE_TABLE_ENTRY_HAND = 6;
    public static final int STRUCTURE_TABLE_ENTRY_INSPECT = 5;
    public static final String STRUCTURE_TABLE_NAME_UNNAMED = "Unnamed structure - click to name";
    public static final String[] STRUCTURE_TABLE_TOOL_NAMES = { "Floor", "Wall", "Half wall", "Railing", "Window",
            "Doorway", "Stair", "Roof", "Furniture", "Wear", "Fill" };
    public static final String[] STRUCTURE_TABLE_TOOL_HINTS = {
            "lays floor, a cell a click, every cell along a drag",
            "raises walls a whole storey high",
            "raises walls half a storey high",
            "sets railings along an edge",
            "sets windows into walls",
            "cuts doorways through walls",
            "sets a stair climbing the way it is turned",
            "paints a roof of the kind, pitch and turn in hand",
            "sets the furniture in hand down",
            "crumbles cells by the wear in hand",
            "marks furniture with what the world fills it with" };
    public static final String[] STRUCTURE_TABLE_ROOF_NAMES = { "Flat roof", "Shed roof", "Gable roof", "Hip roof" };
    public static final String STRUCTURE_TABLE_FORMAT_PITCH = "pitch %.2f";
    public static final String STRUCTURE_TABLE_FORMAT_WEAR = "Wear %d of %d";
    public static final String STRUCTURE_TABLE_TEXT_NOTHING_TO_CHOOSE = "Nothing to choose";
    public static final String STRUCTURE_TABLE_TEXT_CELL = "Cell ";
    public static final String STRUCTURE_TABLE_TEXT_FILLED_WITH = "filled with ";
    public static final String STRUCTURE_TABLE_TEXT_LAYS = " lays";
    public static final String STRUCTURE_TABLE_TEXT_TAKES_AWAY = " takes away";
    public static final int STRUCTURE_TABLE_ENTRY_AUTHORING_TOOLS = 0;
    public static final int STRUCTURE_TABLE_ENTRY_TOOLS = 7;

    // Sub Chunk Rebuild
    public static final int WORLD_TICK_REBUILDS_PER_FRAME = 4;

    // Surface Emission
    public static final int ENCODED_FACE_NATURAL_FULL_OFFSET = 24;

    // Swim
    public static final float SWIM_VISCOSITY_REFERENCE = 1.0f;
    public static final float SWIM_DEPTH_FRACTION = 0.75f;
    public static final float SWIM_VISCOSITY_DRAG_SCALE = 0.12f;
    public static final float SWIM_MIN_SPEED_MULTIPLIER = 0.15f;
    public static final float WADE_DEEP_SPEED_MULTIPLIER = 0.55f;
    public static final float WADE_RUN_SPEED_MULTIPLIER = 0.4f;
    public static final float SWIM_WAVE_CURRENT_SCALE = 0.75f;
    public static final float WATER_JUMP_DEEP_MULTIPLIER = 0.4f;
    public static final float WATER_JUMP_MIN_HEIGHT = 0.35f;
    public static final float WATER_ENTRY_LEAP_MIN_DEPTH_FACTOR = 0.3f;
    public static final float WATER_ENTRY_LEAP_MAX_FALL_SPEED = 5.0f;
    public static final float WATER_ENTRY_LEAP_MULTIPLIER = 0.6f;
    public static final float SWIM_DEEP_THRESHOLD = 0.1f;
    public static final float SWIM_LEAP_REST_TOLERANCE = 0.1f;
    public static final float SWIM_VERTICAL_STATE_SPEED = 0.8f;
    public static final float WADE_SHALLOW_DEPTH_FACTOR = 0.4f;
    public static final float SWIM_VERTICAL_RESPONSIVENESS = 4.0f;
    public static final float SWIM_SURFACE_HOLD_DEPTH = 0.6f;
    public static final float SWIM_TREAD_SPEED = 2.0f;
    public static final float SWIM_TREAD_RESPONSIVENESS = 6.0f;
    public static final float SWIM_UP_SPEED = 2.4f;
    public static final float SWIM_DIVE_SPEED = 2.0f;
    public static final float SWIM_SINK_SPEED = 0.15f;
    public static final float SWIM_DIVE_PITCH_THRESHOLD = 0.5f;
    public static final float SWIM_HEAD_CLEARANCE = 0.12f;
    public static final float SWIM_CLIMB_OUT_MAX_VISCOSITY = 1.0f;
    public static final float SWIM_CLIMB_OUT_HEIGHT_FRACTION = 0.6f;
    public static final float SWIM_CLIMB_OUT_LIFT = 0.05f;
    public static final int SWIM_CLIMB_OUT_SCAN_DEPTH = 4;

    // Terrain Carve
    public static final long CAVE_SPAGHETTI_SEED_SALT_A = 0x63D1A0F4B7E2C958L;
    public static final float CAVE_SPAGHETTI_VERTICAL_SCALE = 1.4f;
    public static final long CAVE_SPAGHETTI_SEED_SALT_B = 0x2B97E5C10D4A3F86L;
    public static final long CAVE_SPAGHETTI_RADIUS_SEED_SALT = 0x4E81C3A62F9D07B5L;
    public static final double CAVE_SPAGHETTI_RADIUS_WAVELENGTH_BLOCKS = 64.0;
    public static final long CAVE_CHEESE_SEED_SALT = 0x1A6F3C8E5B92D074L;
    public static final float CAVE_CHEESE_VERTICAL_SCALE = 2.2f;
    public static final long CAVE_NOODLE_SEED_SALT_A = 0x5D2A97C0E1F3B468L;
    public static final float CAVE_NOODLE_VERTICAL_SCALE = 1.0f;
    public static final long CAVE_NOODLE_SEED_SALT_B = 0x91E4B07D3C6A25F8L;
    public static final long CAVE_NOODLE_GATE_SEED_SALT = 0x2C5E8A1F70B94D36L;
    public static final double CAVE_NOODLE_GATE_WAVELENGTH_BLOCKS = 140.0;
    public static final float CAVE_CHEESE_SWELL_DETAIL = 0.2f;
    public static final float CAVE_CHEESE_FINE_DETAIL = 0.12f;
    public static final long CAVE_SEA_SEED_SALT = 0x4C8B1E7D20F5A963L;
    public static final float CAVE_SEA_VERTICAL_SCALE = 0.2f;
    public static final double CAVE_SEA_WAVELENGTH_BLOCKS = 44.0;
    public static final int CAVE_VEIN_CHANNELS_PER_VEIN = 2;
    public static final long TERRAIN_VEIN_SEED_SALT = 0x95A3D7E04C1B6F28L;
    public static final int CAVE_CHANNEL_VEIN_RIBBON = 0;
    public static final double TERRAIN_VEIN_WAVELENGTH_BLOCKS = 36.0;
    public static final int CAVE_CHANNEL_VEIN_GATE = 1;
    public static final long TERRAIN_VEIN_GATE_SEED_SALT = 0x0F5E9A27C3B81D64L;
    public static final double TERRAIN_VEIN_GATE_WAVELENGTH_BLOCKS = 96.0;
    public static final int CAVE_ROOF_MAX_BLOCKS = 28;
    public static final int CAVE_ROOF_BLOCKS = 6;
    public static final float CAVE_ROOF_SLOPE_BLOCKS = 10f;
    public static final float CAVE_SEA_BARRIER_EDGE = 0.04f;
    public static final float CAVE_SEA_BARRIER_WEIGHT = 0.12f;
    public static final float CAVE_SEA_FLOOD_WEIGHT = 0.2f;
    public static final float CAVE_SEA_REACH_BLOCKS = 36f;
    public static final int CAVE_SEA_HEADROOM_BLOCKS = 2;
    public static final float CAVE_SEA_MAX_WIDTH = 0.14f;
    public static final int TERRAIN_COAST_NOTCH_SPLASH_BLOCKS = 1;
    public static final long CAVE_ENTRANCE_SEED_SALT = 0x7B3E19C5A24D8F60L;
    public static final double CAVE_ENTRANCE_WAVELENGTH_BLOCKS = 160.0;
    public static final int TERRAIN_FEATURE_MASK_OCTAVES = 2;
    public static final float TERRAIN_FEATURE_MASK_PERSISTENCE = 0.5f;
    public static final float TERRAIN_FEATURE_MASK_LACUNARITY = 2.0f;
    public static final float CAVE_ENTRANCE_THRESHOLD = 0.42f;
    public static final float TERRAIN_VEIN_GATE_THRESHOLD = 0.6f;
    public static final float TERRAIN_VEIN_GATE_RANGE = 0.8f;
    public static final float TERRAIN_VEIN_SHEET_GRADIENT = 0.8f;
    public static final long CAVE_HASH_Y_MULTIPLIER = 0xD6E8FEB86659FD93L;

    // Terrain Column
    public static final int TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS = 8;
    public static final int TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS =
            (EngineSetting.CHUNK_SIZE / TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS) + 1;
    public static final int TERRAIN_COLUMN_MACRO_SAMPLE_COUNT = TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS
            * TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS;
    public static final int TERRAIN_DETAIL_SAMPLE_STRIDE_BLOCKS = 4;
    public static final int TERRAIN_COLUMN_DETAIL_SAMPLES_PER_AXIS =
            (EngineSetting.CHUNK_SIZE / TERRAIN_DETAIL_SAMPLE_STRIDE_BLOCKS) + 1;
    public static final int TERRAIN_COLUMN_DETAIL_SAMPLE_COUNT = TERRAIN_COLUMN_DETAIL_SAMPLES_PER_AXIS
            * TERRAIN_COLUMN_DETAIL_SAMPLES_PER_AXIS;
    public static final int TERRAIN_COLUMN_CORNERS_PER_AXIS = EngineSetting.CHUNK_SIZE + 1;
    public static final int TERRAIN_COLUMN_CORNER_COUNT = TERRAIN_COLUMN_CORNERS_PER_AXIS
            * TERRAIN_COLUMN_CORNERS_PER_AXIS;

    // Terrain Feature
    public static final int TERRAIN_FEATURE_LAYERS_MAX = 4;
    public static final float CAVE_ENTRANCE_SHARE = 0.5f;

    // Terrain Noise
    public static final long TERRAIN_OCTAVE_HASH_SALT = 0x9E3779B97F4A7C15L;
    public static final long TERRAIN_OCTAVE_SEED_STRIDE = 2L;

    // Terrain Shape
    public static final float[] TERRAIN_CONTINENTALNESS_SPLINE_X = { -1.0f, -0.55f, -0.25f, -0.05f, 0.0f, 0.10f,
        0.30f, 0.60f, 1.0f };
    public static final float[] TERRAIN_CONTINENTALNESS_SPLINE_HEIGHT_BLOCKS = { 40f, 60f, 100f, 145f, 160f,
        168f, 190f, 230f, 290f };
    public static final float[] TERRAIN_EROSION_SPLINE_X = { -1.0f, -0.6f, -0.2f, 0.2f, 0.6f, 1.0f };
    public static final float[] TERRAIN_EROSION_SPLINE_AMPLITUDE_BLOCKS = { 220f, 150f, 70f, 30f, 10f, 4f };
    public static final float[] TERRAIN_PV_SPLINE_X = { 0.0f, 0.5f, 0.75f, 0.9f, 1.0f };
    public static final float[] TERRAIN_PV_SPLINE_CONTRIBUTION = { -1.0f, -0.1f, 0.3f, 0.7f, 1.0f };
    public static final long TERRAIN_CONTINENTALNESS_SEED_SALT = 0x6C4F3A2E9D1B8F73L;
    public static final double TERRAIN_CONTINENTALNESS_WAVELENGTH_BLOCKS = 2400.0;
    public static final int TERRAIN_CONTINENTALNESS_OCTAVES = 4;
    public static final float TERRAIN_CONTINENTALNESS_PERSISTENCE = 0.5f;
    public static final float TERRAIN_CONTINENTALNESS_LACUNARITY = 2.0f;
    public static final long TERRAIN_EROSION_SEED_SALT = 0x2F8E4C7A19D3B650L;
    public static final double TERRAIN_EROSION_WAVELENGTH_BLOCKS = 1100.0;
    public static final int TERRAIN_EROSION_OCTAVES = 3;
    public static final float TERRAIN_EROSION_PERSISTENCE = 0.5f;
    public static final float TERRAIN_EROSION_LACUNARITY = 2.0f;
    public static final long TERRAIN_PV_SEED_SALT = 0xA37D1E9C5B2F8064L;
    public static final double TERRAIN_PV_WAVELENGTH_BLOCKS = 380.0;
    public static final int TERRAIN_PV_OCTAVES = 4;
    public static final float TERRAIN_PV_PERSISTENCE = 0.5f;
    public static final float TERRAIN_PV_LACUNARITY = 2.0f;
    public static final long RIVER_ROUGHNESS_SALT = 0x9A2C5F70E31B8D46L;
    public static final double RIVER_ROUGHNESS_WAVELENGTH_BLOCKS = 5000.0;
    public static final int RIVER_ROUGHNESS_OCTAVES = 2;
    public static final float RIVER_ROUGHNESS_PERSISTENCE = 0.5f;
    public static final float RIVER_ROUGHNESS_LACUNARITY = 2.0f;
    public static final float RIVER_PROXY_RIDGE = 0.7f;
    public static final float TERRAIN_ELEVATION_SHORE_FADE_START = 0.5f;
    public static final float TERRAIN_ELEVATION_LAND_RAISE_SHARE = 0.5f;
    public static final float TERRAIN_ELEVATION_LAND_FLOOR_BLOCKS = 6f;
    public static final float TERRAIN_ELEVATION_LAND_LOWER_SHARE = 0.9f;
    public static final float TERRAIN_ELEVATION_OCEAN_CEILING_BLOCKS = 6f;
    public static final float TERRAIN_ELEVATION_OCEAN_RAISE_SHARE = 0.9f;
    public static final float TERRAIN_ELEVATION_OCEAN_DEEPEN_SHARE = 0.9f;
    public static final long TERRAIN_CLIFF_MASK_SEED_SALT = 0x5D3A9E71C2B84F06L;
    public static final double TERRAIN_CLIFF_MASK_WAVELENGTH_BLOCKS = 340.0;
    public static final float TERRAIN_CLIFF_MASK_EDGE = 0.2f;
    public static final long TERRAIN_COAST_MASK_SEED_SALT = 0x31C7E5A94D0B2F68L;
    public static final double TERRAIN_COAST_MASK_WAVELENGTH_BLOCKS = 280.0;
    public static final float TERRAIN_COAST_MASK_EDGE = 0.2f;
    public static final float TERRAIN_FEATURE_MASK_SPAN = 0.6f;
    public static final long TERRAIN_DETAIL_SEED_SALT = 0x4B9F2D6E8C1A3075L;
    public static final int TERRAIN_DETAIL_OCTAVES = 3;
    public static final float TERRAIN_DETAIL_PERSISTENCE = 0.5f;
    public static final float TERRAIN_DETAIL_LACUNARITY = 2.0f;
    public static final long TERRAIN_RIDGE_SEED_SALT = 0x7E2B04D9A6C3851FL;
    public static final int TERRAIN_RIDGE_OCTAVES = 3;
    public static final float TERRAIN_RIDGE_GAIN = 0.55f;
    public static final float TERRAIN_RIDGE_LACUNARITY = 2.1f;
    public static final float TERRAIN_RIDGE_BIAS = 0.3f;
    public static final float TERRAIN_CLIFF_RISER_FRACTION = 0.2f;
    public static final float TERRAIN_COAST_CLIFF_MIN_HEIGHT_BLOCKS = 1f;
    public static final float TERRAIN_COAST_ZONE_OCEAN_WEIGHT = 0.05f;
    public static final float TERRAIN_COAST_CLIFF_RISE_BLOCKS = 1f;
    public static final float TERRAIN_COAST_PLATEAU_RELIEF = 0.6f;
    public static final float TERRAIN_COAST_TOE_DROP_BLOCKS = 1f;
    public static final int TERRAIN_COAST_TOE_CLEARANCE_BLOCKS = 3;
    public static final float LAKE_SHORE_WEIGHT = 0.5f;
    public static final float LAKE_BED_DEPTH_PER_WEIGHT = 24f;
    public static final int LAKE_RIM_BLOCKS = 1;
    public static final float LAKE_RIM_FULL_WEIGHT = 0.3f;
    public static final float TERRAIN_COAST_MIN_SLOPE = 0.02f;

    // Texture Bake
    public static final float COVERAGE_ALPHA_CUTOFF = 0.5f;
    public static final float COVERAGE_TINT_CHROMA_HIGH = 0.3f;
    public static final float COVERAGE_TINT_CHROMA_LOW = 0.08f;

    // Tree Arpg
    public static final String TREE_KEY_TRUNK = "trunk";
    public static final String TREE_KEY_BRANCHES = "branches";
    public static final String TREE_KEY_LEAVES = "leaves";
    public static final String TREE_KEY_WOOD = "wood";
    public static final String TREE_KEY_GROWTH = "growth";
    public static final String TREE_KEY_DISPLAY_NAME = "display_name";
    public static final int TREE_DEFAULT_LOD_SEED = 0;
    public static final String TREE_KEY_LOD_SEED = "lod_seed";
    public static final int TREE_MAX_LOD_SEED = 9999;
    public static final String TREE_DEFAULT_FORM = "broadleaf";
    public static final String TREE_KEY_FORM = "form";
    public static final String TREE_KEY_HEIGHT_BLOCKS = "height_blocks";
    public static final float TREE_DEFAULT_MAX_HEIGHT_BLOCKS = 16f;
    public static final float TREE_DEFAULT_MIN_HEIGHT_BLOCKS = 10f;
    public static final float TREE_DEFAULT_TRUNK_RADIUS_BLOCKS = 0.45f;
    public static final String TREE_KEY_RADIUS_BLOCKS = "radius_blocks";
    public static final float TREE_DEFAULT_TRUNK_TAPER = 0.4f;
    public static final String TREE_KEY_TAPER = "taper";
    public static final float TREE_DEFAULT_TRUNK_FLARE = 0.3f;
    public static final String TREE_KEY_FLARE = "flare";
    public static final float TREE_DEFAULT_TRUNK_LEADER = 0.6f;
    public static final String TREE_KEY_LEADER = "leader";
    public static final float TREE_DEFAULT_TRUNK_LEAN_DEGREES = 4f;
    public static final String TREE_KEY_LEAN_DEGREES = "lean_degrees";
    public static final float TREE_DEFAULT_TRUNK_WOBBLE = 0.04f;
    public static final String TREE_KEY_WOBBLE = "wobble";
    public static final int TREE_DEFAULT_TRUNK_STEMS = 1;
    public static final String TREE_KEY_STEMS = "stems";
    public static final float TREE_DEFAULT_TRUNK_STEM_SPREAD_BLOCKS = 0f;
    public static final String TREE_KEY_STEM_SPREAD_BLOCKS = "stem_spread_blocks";
    public static final float TREE_MAX_HEIGHT_BLOCKS = 240f;
    public static final float TREE_MAX_TRUNK_RADIUS_BLOCKS = 16f;
    public static final int TREE_MAX_STEMS = 12;
    public static final float TREE_DEFAULT_CROWN_START = 0.35f;
    public static final String TREE_KEY_CROWN_START = "crown_start";
    public static final String TREE_KEY_COUNT = "count";
    public static final int TREE_DEFAULT_MAX_BRANCH_COUNT = 6;
    public static final int TREE_DEFAULT_MIN_BRANCH_COUNT = 4;
    public static final float TREE_DEFAULT_BRANCH_ANGLE_DEGREES = 50f;
    public static final String TREE_KEY_ANGLE_DEGREES = "angle_degrees";
    public static final float TREE_DEFAULT_BRANCH_LENGTH = 0.4f;
    public static final String TREE_KEY_LENGTH = "length";
    public static final int TREE_DEFAULT_BRANCH_LEVELS = 2;
    public static final String TREE_KEY_LEVELS = "levels";
    public static final int TREE_DEFAULT_BRANCH_CHILDREN = 3;
    public static final String TREE_KEY_CHILDREN = "children";
    public static final float TREE_DEFAULT_BRANCH_CHILD_LENGTH = 0.6f;
    public static final String TREE_KEY_CHILD_LENGTH = "child_length";
    public static final float TREE_DEFAULT_BRANCH_CHILD_ANGLE_DEGREES = 35f;
    public static final String TREE_KEY_CHILD_ANGLE_DEGREES = "child_angle_degrees";
    public static final float TREE_DEFAULT_BRANCH_RADIUS_RATIO = 0.6f;
    public static final String TREE_KEY_RADIUS_RATIO = "radius_ratio";
    public static final float TREE_DEFAULT_BRANCH_GRAVITY = -0.05f;
    public static final String TREE_KEY_GRAVITY = "gravity";
    public static final float TREE_DEFAULT_BRANCH_TWIST_DEGREES = 137.5f;
    public static final String TREE_KEY_TWIST_DEGREES = "twist_degrees";
    public static final int TREE_DEFAULT_BRANCH_SEGMENTS = 4;
    public static final String TREE_KEY_SEGMENTS = "segments";
    public static final int TREE_MAX_BRANCH_COUNT = 48;
    public static final int TREE_MAX_BRANCH_LEVELS = 5;
    public static final int TREE_MAX_BRANCH_CHILDREN = 8;
    public static final int TREE_MAX_BRANCH_SEGMENTS = 12;
    public static final float TREE_DEFAULT_LEAF_RADIUS_BLOCKS = 2f;
    public static final float TREE_DEFAULT_LEAF_SQUASH = 0.75f;
    public static final String TREE_KEY_SQUASH = "squash";
    public static final float TREE_DEFAULT_LEAF_DENSITY = 0.8f;
    public static final String TREE_KEY_DENSITY = "density";
    public static final String TREE_DEFAULT_LEAF_TEXTURE = "items/standard/LeavesBroad";
    public static final String TREE_KEY_TEXTURE = "texture";
    public static final String TREE_DEFAULT_LEAF_COLOR = "#FFFFFF";
    public static final String TREE_KEY_COLOR = "color";
    public static final String TREE_KEY_ACCENT_TEXTURE = "accent_texture";
    public static final String TREE_KEY_ACCENT_COLOR = "accent_color";
    public static final float TREE_DEFAULT_ACCENT_CHANCE = 0f;
    public static final String TREE_KEY_ACCENT_CHANCE = "accent_chance";
    public static final float TREE_DEFAULT_HANG_BLOCKS = 0f;
    public static final String TREE_KEY_HANG_BLOCKS = "hang_blocks";
    public static final String TREE_DEFAULT_BARK_TEXTURE = "items/standard/OakBark";
    public static final String TREE_KEY_BARK_TEXTURE = "bark_texture";
    public static final String TREE_DEFAULT_WOOD_TEXTURE = "items/standard/OakHeartwood";
    public static final String TREE_KEY_WOOD_TEXTURE = "wood_texture";
    public static final String TREE_DEFAULT_BARK_COLOR = "#FFFFFF";
    public static final String TREE_KEY_BARK_COLOR = "bark_color";
    public static final int TREE_DEFAULT_BARK_SUB_VOXELS = 2;
    public static final String TREE_KEY_BARK_SUB_VOXELS = "bark_sub_voxels";
    public static final String TREE_DEFAULT_TOOL = "Standard/Axe";
    public static final String TREE_KEY_TOOL = "tool";
    public static final String TREE_KEY_TOOL_TIER = "tool_tier";
    public static final String TREE_KEY_LOGS = "logs";
    public static final int TREE_MAX_LOG_KINDS = 8;
    public static final String TREE_KEY_ITEM = "item";
    public static final String TREE_KEY_MIN_RADIUS_SUB_VOXELS = "min_radius_sub_voxels";
    public static final float TREE_DEFAULT_LOG_LENGTH_BLOCKS = 1f;
    public static final String TREE_KEY_LENGTH_BLOCKS = "length_blocks";
    public static final float TREE_DEFAULT_GROWTH_DAYS = 20f;
    public static final String TREE_KEY_DAYS = "days";
    public static final String TREE_KEY_WILD_AGE = "wild_age";
    public static final float TREE_DEFAULT_WILD_MAX_AGE = 1f;
    public static final float TREE_DEFAULT_WILD_MIN_AGE = 0.6f;
    public static final String TREE_KEY_SEED = "seed";
    public static final float TREE_DEFAULT_SEED_CHANCE = 0.2f;
    public static final String TREE_KEY_SEED_CHANCE = "seed_chance";
    public static final float TREE_REACH_MARGIN_BLOCKS = 1f;
    public static final int TREE_PART_COUNT = 4;
    public static final int TREE_PART_WOOD = 1;

    // Tree Carve
    public static final float TREE_CHOP_WEDGE_TAPER = 0.5f;

    // Tree Chop
    public static final long TREE_SEED_DROP_SALT = 0x4B9D1E6372C0A85FL;
    public static final int TREE_MIN_NODE_RADIUS = 1;
    public static final float TREE_CHOP_BITE_SUB_VOXELS = 3f;
    public static final float TREE_CHOP_TIER_BITE_SUB_VOXELS = 1f;
    public static final float TREE_CHOP_MOUTH_SUB_VOXELS = 1f;
    public static final int TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS = 2;
    public static final float TREE_CHOP_HALF_HEIGHT_SUB_VOXELS = 4f;
    public static final float TREE_CHOP_LEVEL_EPSILON = 0.05f;
    public static final float TREE_SEVER_REMAINING_SHARE = 0.25f;

    // Tree Detail
    public static final float TREE_DETAIL_CHECK_SECONDS = 1f;
    public static final int TREE_DETAIL_KEEP_CHUNKS = 1;
    public static final int TREE_LOD_NONE = -1;
    public static final int TREE_LOD_FULL = 0;

    // Tree Distribution
    public static final long TREE_PATCH_SALT = 0xC24F6A1D93E05B78L;
    public static final float TREE_CLEARANCE_TRUNK_MARGIN_BLOCKS = 1f;
    public static final float TREE_CLEARANCE_CROWN_SHARE = 0.5f;

    // Tree Fall
    public static final float TREE_FALL_STUMP_WAIT_SECONDS = 1.5f;
    public static final float TREE_FALL_START_RADIANS = 0.02f;
    public static final float TREE_FALL_DROP_BLOCKS = 3f;
    public static final float TREE_FALL_MIN_LENGTH_BLOCKS = 1f;
    public static final float TREE_FALL_HINGE_ACCELERATION = 1.5f;
    public static final float TREE_FALL_REST_RADIANS = 1.48f;
    public static final float TREE_FALL_REST_SECONDS = 1.5f;
    public static final int TREE_MAX_LOG_DROPS = 40;
    public static final int TREE_MAX_SEED_DROPS = 4;
    public static final long TREE_DROP_ANGLE_SALT = 0x8E2C47B05A1F96D3L;
    public static final float TREE_DROP_LIFT_BLOCKS = 0.5f;
    public static final float TREE_DROP_SPREAD_SPEED = 1.5f;
    public static final float TREE_DROP_LIFT_SPEED = 3f;
    public static final float TREE_DROP_SPIN_RATE = 4f;

    // Tree Fall Render
    public static final String TREE_BARK_FALLING_MATERIAL = "trees/TreeBarkFallingMaterial";
    public static final String TREE_LEAF_FALLING_MATERIAL = "trees/TreeLeafFallingMaterial";

    // Tree Geometry
    public static final int TREE_GEOMETRY_MARGIN_BLOCKS = 1;
    public static final int TREE_WOOD_PART_COUNT = 2;

    // Tree Growth
    public static final float TREE_GROWTH_CHECK_SECONDS = 1f;
    public static final int TREE_GROWTH_REBUILDS_PER_CHECK = 2;

    // Tree Impostor Arpg
    public static final String TREE_IMPOSTOR_PATH = "bakedimpostors";
    public static final int TREE_IMPOSTOR_BAKE_VERSION = 1;
    public static final int TREE_IMPOSTOR_FRAME_TEXELS = 64;
    public static final String TREE_IMPOSTOR_KEY_SOURCE = "source";
    public static final String TREE_IMPOSTOR_KEY_FRAMES = "frames";
    public static final String TREE_IMPOSTOR_KEY_FRAME_TEXELS = "frame_texels";
    public static final String TREE_IMPOSTOR_KEY_ALBEDO = "albedo";
    public static final String TREE_IMPOSTOR_KEY_NORMAL = "normal";
    public static final int TREE_IMPOSTOR_ATLAS_TEXELS = TREE_IMPOSTOR_FRAMES * TREE_IMPOSTOR_FRAME_TEXELS;
    public static final String TREE_IMPOSTOR_KEY_HEIGHT = "height";
    public static final String TREE_IMPOSTOR_KEY_CENTER_Y = "center_y";
    public static final String TREE_IMPOSTOR_KEY_RADIUS = "radius";

    // Tree Impostor Render
    public static final String TREE_IMPOSTOR_MESH = "trees/TreeImpostorQuad";
    public static final int[] TREE_IMPOSTOR_INSTANCE_ATTR_SIZES = { 4, 4, 2 };
    public static final String TREE_IMPOSTOR_MATERIAL = "trees/TreeImpostorMaterial";
    public static final String UNIFORM_TREE_IMPOSTOR_ALBEDO = "u_impostorAlbedo";
    public static final String UNIFORM_TREE_IMPOSTOR_NORMAL = "u_impostorNormal";
    public static final float TREE_IMPOSTOR_CUTOFF = 0.5f;
    public static final float TREE_IMPOSTOR_LAY_SECONDS = 0.2f;
    public static final float TREE_IMPOSTOR_FALLING = -1f;
    public static final float TREE_IMPOSTOR_HOLD_SECONDS = 2f;
    public static final float TREE_IMPOSTOR_FADE_SECONDS = 0.3f;
    public static final int TREE_IMPOSTOR_CHUNK_X_FLOAT = 0;
    public static final int TREE_IMPOSTOR_LOCAL_X_FLOAT = 2;
    public static final int TREE_IMPOSTOR_CHUNK_Z_FLOAT = 1;
    public static final int TREE_IMPOSTOR_LOCAL_Z_FLOAT = 3;
    public static final int TREE_IMPOSTOR_LAYER_FLOAT = 7;

    // Tree Impostor
    public static final int TREE_IMPOSTOR_CROWN_BOTTOM = 0;
    public static final int TREE_IMPOSTOR_CROWN_TOP = 1;
    public static final float TREE_IMPOSTOR_TRUNK_REACH_SHARE = 0.5f;
    public static final float TREE_IMPOSTOR_CONIFER_TAPER = 0.9f;
    public static final float TREE_IMPOSTOR_COLUMNAR_TAPER = 0.45f;
    public static final float TREE_IMPOSTOR_PALM_SQUASH = 0.35f;
    public static final float TREE_MIN_LEAF_RADIUS_BLOCKS = 0.125f;
    public static final float TREE_IMPOSTOR_TIER_RADIUS_SHARE = 0.75f;
    public static final int TREE_IMPOSTOR_LUMP_CENTER_Y = 0;
    public static final int TREE_IMPOSTOR_LUMP_RADIUS_H = 1;
    public static final int TREE_IMPOSTOR_LUMP_RADIUS_V = 2;

    // Tree
    public static final float TREE_SHAPE_IDLE_SECONDS = 30f;
    public static final int TREE_GROWTH_STAGES = 24;
    public static final String TREE_BARK_MATERIAL = "trees/TreeBarkMaterial";
    public static final String TREE_LEAF_MATERIAL = "trees/TreeLeafMaterial";

    // Tree Lod
    public static final float[] TREE_LOD_START_BLOCKS = { 0f, 0f, 64f, 128f, 192f, 288f, 416f, 576f };
    public static final int TREE_LOD_KEEP_BLOCKS = 16;
    public static final float TREE_LOD_MIN_GIRTH_BLOCKS = 0.1f;
    public static final float TREE_LOD_GIRTH_PER_BLOCK = 0.0015f;
    public static final int TREE_IMPOSTOR_CENTER_Y_FLOAT = 4;
    public static final int TREE_IMPOSTOR_RADIUS_FLOAT = 5;
    public static final int TREE_IMPOSTOR_TURN_FLOAT = 6;
    public static final long TREE_IMPOSTOR_TURN_SALT = 0x2F6B1D93C47E05A8L;
    public static final float TREE_IMPOSTOR_FULL_TURN = (float) (Math.PI * 2.0);
    public static final long TREE_LOD_SHARED_SEED_SALT = 0x5C1D7E93A04B26F1L;

    // Tree Mesh
    public static final int TREE_META_EDGE_SHIFT = 3;
    public static final int TREE_TILE_PADDING_FLOATS = 1;
    public static final int TREE_WOOD_PADDING_FLOATS = 5;
    public static final int TREE_EDGE_BITS = 2;
    public static final int TREE_EDGE_HIGH_U_SHIFT = TREE_EDGE_BITS;
    public static final int TREE_EDGE_LOW_V_SHIFT = TREE_EDGE_BITS * 2;
    public static final int TREE_EDGE_HIGH_V_SHIFT = TREE_EDGE_BITS * 3;
    public static final int TREE_EDGE_CONVEX = 1;
    public static final int TREE_EDGE_FLAT = 0;
    public static final int TREE_EDGE_CONCAVE = 2;
    public static final float TREE_LEAF_HIDE_SHARE = 0.66f;
    public static final int TREE_HIDER_FLOATS = 5;
    public static final int TREE_HIDER_RADIUS_H = 3;
    public static final int TREE_HIDER_RADIUS_V = 4;
    public static final int TREE_LEAF_UPRIGHT_CARDS = 3;
    public static final int TREE_LEAF_PADDING_FLOATS = 1;

    // Tree Model
    public static final int TREE_MAX_SEGMENTS = 8192;
    public static final int TREE_MAX_LEAF_CLUSTERS = 4096;
    public static final int TREE_LOD_MAX_CELLS = 8 * 8 * 8;
    public static final int TREE_MODEL_CELL_FLOATS = 9;
    public static final int TREE_MODEL_BOX_VECTORS = 3;
    public static final float TREE_LOD_COVER_SHARE = 0.5f;
    public static final float TREE_MODEL_JOIN_BLOCKS = 0.05f;
    public static final float TREE_MODEL_RUN_DRIFT_SHARE = 0.5f;
    public static final float TREE_MODEL_RUN_GIRTH_SHARE = 0.7f;
    public static final float TREE_SHARE_EPSILON = 0.001f;
    public static final float TREE_TRUNK_SINK_BLOCKS = 1f;
    public static final int TREE_MODEL_LIMB_PIECES = 2;
    public static final int[] TREE_LOD_CELLS_PER_AXIS = { 0, 8, 6, 5, 4, 3, 3, 2 };
    public static final int[] TREE_LOD_MAX_TIERS = { 0, 8, 6, 5, 4, 4, 3, 2 };
    public static final float TREE_MODEL_MIN_CELL_BLOCKS = 1f;
    public static final int TREE_MODEL_CELL_COUNT = 6;
    public static final int TREE_MODEL_CELL_MIN_X = 0;
    public static final int TREE_MODEL_CELL_MIN_Y = 1;
    public static final int TREE_MODEL_CELL_MIN_Z = 2;
    public static final int TREE_MODEL_CELL_MAX_X = 3;
    public static final int TREE_MODEL_CELL_MAX_Y = 4;
    public static final int TREE_MODEL_CELL_MAX_Z = 5;
    public static final int TREE_MODEL_CELL_SEED = 8;
    public static final int TREE_MODEL_CELL_ACCENTS = 7;
    public static final float TREE_MODEL_MERGE_REACH_SHARE = 0.85f;
    public static final int TREE_VERTEX_COVER_OFFSET = GeometrySetting.CHUNK_VERTEX_FLOAT_COUNT - 1;

    // Tree Node Box
    public static final int TREE_NODE_BOX_CENTER = EngineSetting.SUB_VOXEL_RESOLUTION / 2;

    // Tree Node
    public static final int TREE_MAX_NODE_RADIUS = 256;

    // Tree Placement
    public static final int TREE_GROUND_UNKNOWN = Integer.MAX_VALUE;
    public static final int TREE_GROUND_CACHE_MAX = 16384;
    public static final int TREE_GROUND_FLOODED = Integer.MIN_VALUE;

    // Tree Plant
    public static final long TREE_PLANTED_SEED_SALT = 0x6D03A9F1C85B2E47L;

    // Tree Raster
    public static final int TREE_NODE_MAX_BOXES = 7;

    // Tree Shape Mesh
    public static final long TREE_FULL_SHAPE_MAX_CELLS = 64L * 1024L * 1024L;

    // Tree Shape
    public static final float TREE_MIN_RADIUS_BLOCKS = 1f / 32f;
    public static final long TREE_LEAF_ACCENT_SALT = 0x2C5E8A13F07D49B6L;
    public static final long TREE_LEAF_SEED_SALT = 0x51E3B7A90C4D682FL;
    public static final long TREE_LEAF_KEEP_SALT = 0x7A4D1C93E5B2068FL;
    public static final float TREE_SAPLING_HEIGHT_BLOCKS = 0.75f;
    public static final float TREE_MIN_SEGMENT_BLOCKS = 0.05f;
    public static final float TREE_GROWTH_CURVE = 0.7f;
    public static final float TREE_IMPOSTOR_CROWN_REACH_SHARE = 0.55f;
    public static final float TREE_BRANCH_GROW_SPAN = 0.06f;

    // Tree Site
    public static final int TREE_BIOME_SAMPLE_SPACING_BLOCKS = 16;
    public static final long TREE_OFFSET_X_SALT = 0xA7193F5C0E2D84B6L;
    public static final long TREE_OFFSET_Z_SALT = 0x5D8E2B07F6C1A943L;
    public static final long TREE_CHANCE_SALT = 0x6F2A9D04C7B3E851L;
    public static final long TREE_CLUSTER_COUNT_SALT = 0x94D0B62E5F1A7C38L;
    public static final long TREE_CLUSTER_SPREAD_SALT = 0x2E6C1F8A4B93D705L;
    public static final long TREE_CLUSTER_ANGLE_SALT = 0x0B57E3C9A1D86F24L;
    public static final double SETTLEMENT_TREE_CLEARANCE_BLOCKS = 3.0;
    public static final long TREE_SEED_SALT = 0xE3A05C8B17F4296DL;
    public static final long TREE_AGE_SALT = 0x3C81E5A7D20F96B4L;
    public static final long TREE_PLACEMENT_SALT = 0x1F9B4E72A8C6D035L;

    // Tree Skeleton
    public static final float TREE_STEM_MIN_SPREAD_SHARE = 0.5f;
    public static final float TREE_LEAN_MIN_SHARE = 0.5f;
    public static final float TREE_STEM_MIN_HEIGHT_SHARE = 0.7f;
    public static final float TREE_FLARE_HEIGHT_RADII = 2.5f;
    public static final float TREE_FLARE_MAX_SHARE = 0.3f;
    public static final int TREE_MIN_TRUNK_SEGMENTS = 3;
    public static final int TREE_MAX_TRUNK_SEGMENTS = 32;
    public static final float TREE_TRUNK_SEGMENT_BLOCKS = 3f;
    public static final float TREE_PALM_BEND = 0.06f;
    public static final float TREE_TUFT_RADIUS_SHARE = 0.7f;
    public static final float TREE_LIMB_JITTER_MAX = 0.9f;
    public static final float TREE_LIMB_JITTER_MIN = 0.1f;
    public static final float TREE_WHORL_TOP_SHARE = 0.96f;
    public static final float TREE_LIMB_TOP_SHARE = 0.2f;
    public static final float TREE_LIMB_TOP_ANGLE_SHARE = 0.55f;
    public static final float TREE_ANGLE_JITTER_MAX = 1.15f;
    public static final float TREE_ANGLE_JITTER_MIN = 0.85f;
    public static final float TREE_SPINDLE_BASE_SHARE = 0.55f;
    public static final float TREE_LIMB_LENGTH_FALLOFF = 0.35f;
    public static final float TREE_LENGTH_JITTER_MAX = 1.2f;
    public static final float TREE_LENGTH_JITTER_MIN = 0.8f;
    public static final float TREE_LIMB_AZIMUTH_JITTER = 0.26f;
    public static final int TREE_WHORL_MAX_BOUGHS = 6;
    public static final int TREE_WHORL_MIN_BOUGHS = 3;
    public static final float TREE_CONE_TIP_SHARE = 0.08f;
    public static final float TREE_LIMB_BIRTH_MAX = 0.06f;
    public static final float TREE_LIMB_BIRTH_MIN = 0.02f;
    public static final float TREE_BRANCH_TIP_RADIUS_SHARE = 0.35f;
    public static final float TREE_WEEPING_DROOP = 0.35f;
    public static final float TREE_BRANCH_WANDER = 0.12f;
    public static final float TREE_ALONG_LEAF_TIP_SHARE = 0.35f;
    public static final float TREE_CHILD_FIRST_SHARE = 0.3f;
    public static final float TREE_PINNATE_FIRST_SHARE = 0.12f;
    public static final float TREE_CHILD_LENGTH_FALLOFF = 0.4f;
    public static final float TREE_LEVEL_BIRTH_STEP = 0.05f;
    public static final int TREE_MID_LEAF_MIN_SEGMENTS = 3;
    public static final float TREE_MID_LEAF_SHARE = 0.65f;
    public static final float TREE_STRAND_SWAY = 0.12f;
    public static final int TREE_STRAND_SEGMENTS = 3;
    public static final float TREE_STRAND_LEAF_SHARE = 0.45f;
    public static final int TREE_STRAND_DEPTH = TREE_MAX_BRANCH_LEVELS + 1;
    public static final float TREE_STRAND_STRETCH = 2f;
    public static final float TREE_UPRIGHT_LIMIT = 0.95f;

    // Tree Space
    public static final int TREE_SPACE_REGION_END_PAD_BLOCKS = 2;
    public static final float TREE_LEAF_CAST_SHARE = 0.86f;

    // Tree Stand In
    public static final long TREE_STAND_IN_TURN_SALT = 0x5B17E2D94C08A63FL;
    public static final int TREE_STAND_IN_FACETED_SIDES = 6;
    public static final int TREE_STAND_IN_PLAIN_SIDES = 4;
    public static final float[] TREE_STAND_IN_CONE_LEVELS = { -1f };
    public static final float[] TREE_STAND_IN_CONE_REACHES = { 1f };
    public static final float TREE_STAND_IN_CONE_FOOT = -0.6f;
    public static final float TREE_STAND_IN_CONE_TIP = 1.4f;
    public static final float[] TREE_STAND_IN_DOME_LEVELS = { 0.55f, -0.25f };
    public static final float[] TREE_STAND_IN_DOME_REACHES = { 0.83f, 0.97f };
    public static final float TREE_STAND_IN_DOME_FOOT = -0.85f;
    public static final float TREE_STAND_IN_DOME_TIP = 1f;
    public static final float[] TREE_STAND_IN_DIAMOND_LEVELS = { 0f };
    public static final float[] TREE_STAND_IN_DIAMOND_REACHES = { 1f };
    public static final float TREE_STAND_IN_DIAMOND_FOOT = -1f;
    public static final float TREE_STAND_IN_DIAMOND_TIP = 1f;
    public static final float TREE_STAND_IN_SPIRE_POINTED_WAIST = 0.15f;
    public static final float TREE_STAND_IN_SPIRE_ROUND_WAIST = 0.5f;
    public static final int TREE_STAND_IN_FACETED_TRUNK_SIDES = 4;
    public static final int TREE_STAND_IN_PLAIN_TRUNK_SIDES = 3;
    public static final float TREE_STAND_IN_TRUNK_REACH = 1.41f;
    public static final float TREE_STAND_IN_TRUNK_TAPER = 0.55f;

    // World
    public static final float DEFAULT_GRAVITY_MULTIPLIER = 1.0f;
    public static final float DEFAULT_GRAVITY_X = 0.0f;
    public static final float DEFAULT_GRAVITY_Y = -1.0f;
    public static final float DEFAULT_GRAVITY_Z = 0.0f;
    public static final float DEFAULT_WORLD_ROTATION_SPEED = 1.0f;
    public static final float DEFAULT_AXIAL_TILT_DEGREES = 23.5f;
    public static final float DEFAULT_PLANETARY_OFFSET = 0.0f;
    public static final String WORLD_KEY_GRAVITY_MULTIPLIER = "gravity_multiplier";
    public static final String WORLD_KEY_GRAVITY_DIRECTION = "gravity_direction";
    public static final String WORLD_KEY_ROTATION = "rotation";
    public static final String WORLD_KEY_AXIAL_TILT = "axial_tilt";
    public static final String WORLD_KEY_PLANETARY_OFFSET = "planetary_offset";
    public static final boolean DEFAULT_NATURAL_SETTLEMENTS = true;
    public static final String WORLD_KEY_NATURAL_SETTLEMENTS = "natural_settlements";
    public static final boolean DEFAULT_TICK_TIME = true;
    public static final String WORLD_KEY_TICK_TIME = "tick_time";
    public static final String DEFAULT_AWAY_LIFE_NAME = "Temperate";
    public static final String WORLD_KEY_AWAY_LIFE = "away_life";
    public static final String WORLD_KEY_SNOW = "snow";
    public static final String WORLD_KEY_SHAPE = "shape";
    public static final String WORLD_KEY_CUBE_ROTATION = "cube_rotation";
    public static final float GLOBE_CUBE_ROTATION_MAX_DEGREES = 180f;
    public static final String WORLD_KEY_SEED = "seed";
    public static final String WORLD_KEY_SIZE = "size";
    public static final int WORLD_PERIOD_BLOCKS = EngineSetting.WORLD_PERIOD_CHUNKS * EngineSetting.CHUNK_SIZE;
    public static final double VIRTUAL_WORLD_BLOCKS_PER_PIXEL = WORLD_PERIOD_BLOCKS;

    // World Map
    public static final String WORLD_MAP_FILE_PREFIX = "Map_";
    public static final String WORLD_HEIGHT_FILE_PREFIX = "Height_";
    public static final String WORLD_OVERVIEW_FILE_NAME = "Overview";
    public static final int WORLD_MAP_PAGE_TEXELS = 256;
    public static final int WORLD_MAP_PAGE_TAPS_PER_SIDE = 4;
    public static final float WORLD_MAP_IDLE_SECONDS = 30f;

    // World Editor
    public static final int WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL = 128;

    // World Elevation
    public static final int WORLD_HEIGHT_LAYER_MAX_LEVEL = 255;
    public static final int WORLD_ELEVATION_SPLINE_TAPS = 4;

    // World Generation
    public static final int TERRAIN_COLUMN_MACRO_CENTER_INDEX = (TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS / 2)
            * TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS + (TERRAIN_COLUMN_MACRO_SAMPLES_PER_AXIS / 2);
    public static final int RIVER_WALL_DRESS_BLOCKS = 2;
    public static final int TERRAIN_BEACH_HEIGHT_RANGE_BLOCKS = 3;
    public static final float TERRAIN_BEACH_MAX_SLOPE = 0.55f;
    public static final byte TERRAIN_COLUMN_SEA_ZONE_NONE = 0;
    public static final byte TERRAIN_COLUMN_SEA_ZONE_BARRIER = 1;
    public static final int CAVE_WATER_ROOF_BLOCKS = 6;
    public static final float CAVE_SURFACE_LAKE_GUARD_WEIGHT = 0.25f;
    public static final int CAVE_SURFACE_LAKE_GUARD_DEPTH_BLOCKS = 44;
    public static final int TERRAIN_COLUMN_NO_CARVE = Integer.MIN_VALUE;
    public static final int TERRAIN_COLUMN_NO_TIDE = Integer.MAX_VALUE;
    public static final long BIOME_MATERIAL_DITHER_SEED = 0x7D2B5E0C93A6F418L;
    public static final int TERRAIN_SURFACE_DEPTH_BLOCKS = 4;

    // World Item
    public static final float[] WORLD_ITEM_SETTLEMENT_LINGER_DAYS = { 2f, 12f };
    public static final float[] WORLD_ITEM_WILD_LINGER_DAYS = { 20f, 120f };
    public static final long WORLD_ITEM_LINGER_SALT = 0xA3B5C7D9E1F30517L;
    public static final String WORLD_ITEM_KEY_ITEMS = "items";
    public static final String WORLD_ITEM_KEY_ITEM = "item";
    public static final String WORLD_ITEM_KEY_KIND = "kind";
    public static final String WORLD_ITEM_KEY_X = "x";
    public static final String WORLD_ITEM_KEY_Z = "z";
    public static final String WORLD_ITEM_KEY_SUB_X = "sub_x";
    public static final String WORLD_ITEM_KEY_SUB_Y = "sub_y";
    public static final String WORLD_ITEM_KEY_SUB_Z = "sub_z";
    public static final String WORLD_ITEM_KEY_TURN = "turn";
    public static final String WORLD_ITEM_KEY_KEPT = "kept";
    public static final String WORLD_ITEM_KEY_GONE = "gone";

    // World Item Placement
    public static final int WORLD_ITEM_POSITION_HIGH_SHIFT = 32;

    // World Item Render
    public static final int[] WORLD_ITEM_INSTANCE_ATTRIBUTE_SIZES = { 4, 2 };
    public static final int WORLD_ITEM_INSTANCE_CHUNK_X = 0;
    public static final int WORLD_ITEM_INSTANCE_CHUNK_Z = 1;
    public static final int WORLD_ITEM_INSTANCE_X = 2;
    public static final int WORLD_ITEM_INSTANCE_Z = 3;
    public static final int WORLD_ITEM_INSTANCE_Y = 4;
    public static final int WORLD_ITEM_INSTANCE_ORIENTATION = 5;

    // World Item Space
    public static final int WORLD_ITEM_SHAPE_REACH_MODELS = 2;

    // World Placement Arpg
    public static final int WORLD_PLACEMENT_ANCHOR_Y_GROUND = Integer.MIN_VALUE;
    public static final String WORLD_PLACEMENT_KEY_PLACEMENTS = "placements";
    public static final String WORLD_PLACEMENT_KEY_KIND = "kind";
    public static final String WORLD_PLACEMENT_KEY_NAME = "name";
    public static final String WORLD_PLACEMENT_KEY_ROTATION = "rotation";
    public static final String WORLD_PLACEMENT_KEY_LAYOUT = "layout";
    public static final String WORLD_PLACEMENT_KEY_HEIGHT = "height";
    public static final String WORLD_PLACEMENT_KEY_YAW = "yaw";
    public static final String WORLD_PLACEMENT_KEY_PITCH = "pitch";
    public static final String WORLD_PLACEMENT_KEY_ARCHITECTURE = "architecture";
    public static final String WORLD_PLACEMENT_KEY_X = "x";
    public static final String WORLD_PLACEMENT_KEY_Z = "z";
    public static final String WORLD_PLACEMENT_KEY_Y = "y";

    // World Render
    public static final int WORLD_RENDER_ENTRY_POOL_MAX_PER_MATERIAL = 256;
    public static final float TREE_FADE_SECONDS = 0.6f;
    public static final float TREE_FADE_NONE = -1f;

    // World Shape Buffer
    public static final String WORLD_SHAPE_UBO = "WorldShapeData";
    public static final String UNIFORM_HORIZON_CURVATURE = "u_horizonCurvature";

    // World Stream
    public static final float WORLD_LIVE_REBUILD_DELAY_SECONDS = 0.4f;

    // World Wrap
    public static final int GLOBE_GREAT_CIRCLE_FACES = 4;

    // Sub Block Utility
    public static final int SUB_BLOCK_AXIS_SHIFT_Z = 1;
    public static final int SUB_BLOCK_AXIS_SHIFT_Y = 2;
    public static final int SUB_BLOCK_AXIS_BIT_X = 1;
    public static final int SUB_BLOCK_AXIS_BIT_Y = 4;
    public static final int SUB_BLOCK_AXIS_BIT_Z = 2;

    // Tree Fall Branch
    public static final String SOUND_CUE_TREE_FALL = "trees/Fall";
    public static final String SOUND_CUE_TREE_LAND = "trees/Land";

    // Tree Chop Branch
    public static final String SOUND_SURFACE_LEAVES = "leaves";
    public static final String SOUND_CUE_CHOP = "trees/Chop";

    // World Render Manager
    public static final int DEFAULT_RENDER_DEPTH = 0;

    // Particles
    public static final String PARTICLE_VAO = "util/vao/ParticleVAO";
    public static final String PARTICLE_QUAD_MESH = "particles/ParticleQuad";
    public static final String PARTICLE_RIBBON_MESH = "particles/ParticleRibbon";
    public static final int PARTICLE_RIBBON_SEGMENTS = 64;
    public static final float PARTICLE_GUST_START = 3f;
    public static final float PARTICLE_GUST_FULL = 9f;
    public static final float PARTICLE_FULL_TURN = (float) (Math.PI * 2.0);

    // Puff System
    public static final int PUFF_RING = 1 << 8;
    public static final int PUFF_RING_MASK = PUFF_RING - 1;
    public static final String PUFF_MATERIAL = "particles/PuffMaterial";
    public static final long PUFF_RANDOM_SEED = 0x534E4F57L;
    public static final int PUFF_CAPACITY = 1024;
    public static final float PUFF_REACH = 48f;
    public static final float PUFF_DRAG = 1.8f;
    public static final float PUFF_SIZE_MIN = 1f / 32f;
    public static final float PUFF_SIZE_MAX = 1f / 14f;
    public static final float PUFF_LIFE_MIN = 0.35f;
    public static final float PUFF_LIFE_MAX = 0.95f;
    public static final float PUFF_FADE_SECONDS = 0.2f;
    public static final float PUFF_SPREAD = 0.6f;
    public static final float PUFF_UP_MIN = 0.35f;
    public static final int PUFF_AGE = 0;
    public static final int PUFF_LIFE = 1;
    public static final int PUFF_SIZE = 2;
    public static final int PUFF_FLOOR = 3;
    public static final int PUFF_VELOCITY_X = 4;
    public static final int PUFF_VELOCITY_Y = 5;
    public static final int PUFF_VELOCITY_Z = 6;
    public static final int PUFF_RED = 7;
    public static final int PUFF_GREEN = 8;
    public static final int PUFF_BLUE = 9;
    public static final int PUFF_GRAVITY = 10;
    public static final int PUFF_GLOW = 11;
    public static final int PUFF_FLOATS = 12;
    public static final int[] PUFF_INSTANCE_ATTR_SIZES = { 4, 4 };
    public static final int PUFF_INSTANCE_FLOATS = 8;

    // Waterfall Spray System
    public static final String SPRAY_MATERIAL = "particles/WaterfallSprayMaterial";
    public static final long SPRAY_RANDOM_SEED = 0x53505241L;
    public static final int SPRAY_CAPACITY = 1536;
    public static final int SPRAY_SOURCE_CAPACITY = 96;
    public static final int SPRAY_SOURCE_CHUNKS = 3;
    public static final float SPRAY_SOURCE_REACH = 64f;
    public static final float SPRAY_SOURCE_SECONDS = 1f;
    public static final float SPRAY_RETIRE_REACH = 80f;
    public static final int SPRAY_KINDS = 3;
    public static final float[] SPRAY_RATE_PER_BLOCK = { 4f, 0.7f, 0.9f };
    public static final float[] SPRAY_RATE_PER_DROP = { 0.35f, 0.12f, 0.2f };
    public static final float[] SPRAY_RATE_MAX_PER_BLOCK = { 40f, 6f, 6f };
    public static final float[] SPRAY_SIZE_MIN = { 0.05f, 0.18f, 0.9f };
    public static final float[] SPRAY_SIZE_MAX = { 0.12f, 0.34f, 1.6f };
    public static final float[] SPRAY_SIZE_PER_DROP = { 0.012f, 0.03f, 0.18f };
    public static final float[] SPRAY_SIZE_LIMIT = { 0.3f, 1.2f, 6f };
    public static final float[] SPRAY_LIFE_MIN = { 0.6f, 2.5f, 2.2f };
    public static final float[] SPRAY_LIFE_MAX = { 1.4f, 5f, 4.2f };
    public static final float[] SPRAY_GRAVITY = { 22f, 0f, -0.6f };
    public static final float[] SPRAY_DRAG = { 0.4f, 0.6f, 1.2f };
    public static final float[] SPRAY_FADE_IN_SECONDS = { 0.05f, 0.3f, 0.6f };
    public static final float[] SPRAY_FADE_OUT_SECONDS = { 0.15f, 1.2f, 1.6f };
    public static final float[] SPRAY_DROP_MIN = { 0f, 0f, 2f };
    public static final float[] SPRAY_DROP_FULL = { 1f, 1f, 14f };
    public static final float[] SPRAY_SPEED_BASE = { 2.2f, 0.8f, 0.5f };
    public static final float[] SPRAY_SPEED_PER_ROOT_DROP = { 1.6f, 0.35f, 0.25f };
    public static final float[] SPRAY_SPEED_LIMIT = { 11f, 3f, 3f };
    public static final float[] SPRAY_UPWARD = { 1f, 0f, 0.6f };
    public static final float[] SPRAY_AWAY = { 0.3f, 1f, 0.8f };
    public static final float[] SPRAY_SCATTER = { 0.55f, 0.45f, 0.5f };
    public static final float[] SPRAY_LIFT = { 0.05f, 0.06f, 0.2f };
    public static final float SPRAY_SPEED_JITTER_MIN = 0.5f;
    public static final int SPRAY_AGE = 0;
    public static final int SPRAY_LIFE = 1;
    public static final int SPRAY_KIND = 2;
    public static final int SPRAY_SIZE = 3;
    public static final int SPRAY_SEED = 4;
    public static final int SPRAY_VELOCITY_X = 5;
    public static final int SPRAY_VELOCITY_Y = 6;
    public static final int SPRAY_VELOCITY_Z = 7;
    public static final int SPRAY_FLOOR = 8;
    public static final int SPRAY_FLOATS = 9;
    public static final int[] SPRAY_INSTANCE_ATTR_SIZES = { 4, 4 };
    public static final int SPRAY_INSTANCE_FLOATS = 8;

    // Bubble System
    public static final String BUBBLE_MATERIAL = "particles/BubbleMaterial";
    public static final String SPRITE_WATER_BUBBLE = "water/Bubble";
    public static final String UNIFORM_BUBBLE_TEXTURE = "u_bubbleTexture";
    public static final long BUBBLE_RANDOM_SEED = 0x42554242L;
    public static final int BUBBLE_CAPACITY = 48;
    public static final float BUBBLE_DEPTH_MIN = 0.15f;
    public static final float BUBBLE_DEPTH_SHALLOW = 0.4f;
    public static final float BUBBLE_DEPTH_DEEP = 4f;
    public static final float BUBBLE_BREATH_SHALLOW_SECONDS = 7f;
    public static final float BUBBLE_BREATH_DEEP_SECONDS = 2.6f;
    public static final float BUBBLE_BREATH_JITTER = 0.25f;
    public static final float BUBBLE_PUFF_SHALLOW = 1f;
    public static final float BUBBLE_PUFF_DEEP = 4f;
    public static final float BUBBLE_PUFF_EXTRA_SHALLOW = 1f;
    public static final float BUBBLE_PUFF_EXTRA_DEEP = 4f;
    public static final float BUBBLE_PUFF_GAP_SECONDS = 0.07f;
    public static final float BUBBLE_FORWARD_MIN = 0.25f;
    public static final float BUBBLE_FORWARD_MAX = 0.5f;
    public static final float BUBBLE_SIDE_MIN = 0.28f;
    public static final float BUBBLE_SIDE_MAX = 0.5f;
    public static final float BUBBLE_DROP = 0.22f;
    public static final float BUBBLE_RADIUS_MIN = 0.025f;
    public static final float BUBBLE_RADIUS_MAX = 0.07f;
    public static final float BUBBLE_RISE_BASE = 0.6f;
    public static final float BUBBLE_RISE_PER_RADIUS = 12f;
    public static final float BUBBLE_RISE_ACCELERATION = 0.4f;
    public static final float BUBBLE_SPREAD_SPEED = 0.35f;
    public static final float BUBBLE_DRAG = 2.5f;
    public static final float BUBBLE_LIFE_MAX = 6f;
    public static final float BUBBLE_RETIRE_REACH = 10f;
    public static final float BUBBLE_FADE_IN_SECONDS = 0.12f;
    public static final float BUBBLE_POP_BLOCKS = 0.08f;
    public static final int BUBBLE_AGE = 0;
    public static final int BUBBLE_RADIUS = 1;
    public static final int BUBBLE_SEED = 2;
    public static final int BUBBLE_RISE = 3;
    public static final int BUBBLE_VELOCITY_X = 4;
    public static final int BUBBLE_VELOCITY_Z = 5;
    public static final int BUBBLE_FLOATS = 6;
    public static final int[] BUBBLE_INSTANCE_ATTR_SIZES = { 4, 4 };
    public static final int BUBBLE_INSTANCE_FLOATS = 8;

    // Stream Benchmark System
    public static final String BENCHMARK_WORLD_NAME = STARTING_WORLD;
    public static final int[] BENCHMARK_CHUNK_COORDINATES = {
            27664, 20496, 38928, 27664, 18192, 46096, 26640, 42512,
            109072, 34320, 106000, 13328, 36368, 53264, 57360, 11792
    };
    public static final int BENCHMARK_CHUNK_COORDINATE_STRIDE = 2;
    public static final int BENCHMARK_WARMUP_PASSES = 20;
    public static final int BENCHMARK_MEASURED_PASSES = 40;
    public static final double BENCHMARK_PERCENTILE = 0.95;
    public static final long BENCHMARK_HASH_SEED = 0xCBF29CE484222325L;
    public static final long BENCHMARK_HASH_PRIME = 0x100000001B3L;
    public static final String BENCHMARK_ROUTINE_GENERATION_FORMAT = "Generation (kernel v%d)";
    public static final String BENCHMARK_ROUTINE_MESHING = "Meshing (Java)";
    public static final String BENCHMARK_HEADER_FORMAT = "%nWorld %s: %d corpus chunks, %d generated, "
            + "%d warm-up and %d measured passes, kernels at x86-64-v%d. Times are per chunk.%n"
            + "Routine                    Median ms     P95 ms   Bytes/call   Checksum%n";
    public static final String BENCHMARK_ROW_FORMAT = "%-24s %11.3f %10.3f %12d   %016x%n";

    // Flight Benchmark System
    public static final int BENCHMARK_FLIGHT_START_CHUNK_X = 24717;
    public static final int BENCHMARK_FLIGHT_START_CHUNK_Z = 19170;
    public static final int BENCHMARK_FLIGHT_START_BLOCK_X = 0;
    public static final int BENCHMARK_FLIGHT_START_BLOCK_Z = 0;
    public static final int BENCHMARK_FLIGHT_SETTLE_FRAMES = 240;
    public static final float BENCHMARK_FLIGHT_ALTITUDE_METERS = 24f;
    public static final float BENCHMARK_FLIGHT_YAW_DEGREES = 90f;
    public static final float BENCHMARK_FLIGHT_PITCH_DEGREES = -12f;
    public static final int BENCHMARK_FLIGHT_MEASURED_FRAMES = 1200;
    public static final float BENCHMARK_FLIGHT_STEP_METERS = 0.5f;
    public static final double BENCHMARK_FLIGHT_PERCENTILE_MEDIAN = 0.5;
    public static final double BENCHMARK_FLIGHT_PERCENTILE_HIGH = 0.99;
    public static final String BENCHMARK_FLIGHT_HEADER_FORMAT = "%nFlight over %s from chunk (%d, %d): %d settle and "
            + "%d measured frames, %.2f m a frame at %.0f m above the ground, kernels at x86-64-v%d.%n"
            + "Frame                      Median ms     P95 ms     P99 ms     Max ms  Bytes/frame    GCs  GC ms%n";
    public static final String BENCHMARK_FLIGHT_ROW_FORMAT = "%-24s %11.3f %10.3f %10.3f %10.3f %12d %6d %6d%n";
    public static final String BENCHMARK_FLIGHT_ROUTINE = "Whole frame";
}

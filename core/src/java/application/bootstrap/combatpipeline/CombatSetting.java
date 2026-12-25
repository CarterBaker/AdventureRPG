package application.bootstrap.combatpipeline;

public class CombatSetting {

    /*
     * Every constant the combat pipeline owns: weapon keys, combat timing and damage, gestures, throwing and
     * projectiles.
     */

    // Weapon Builder
    public static final String WEAPON_KEY_ATTACKS = "attacks";
    public static final String WEAPON_KEY_GUARD = "guard";
    public static final String WEAPON_KEY_RIGS = "rigs";
    public static final String WEAPON_KEY_DIRECTIONS = "directions";
    public static final String WEAPON_KEY_RAISE = "raise";
    public static final String WEAPON_KEY_SHIFT = "shift";
    public static final String WEAPON_KEY_CATCH = "catch";
    public static final String WEAPON_KEY_MASS = "mass";
    public static final String WEAPON_KEY_WINDUP = "windup";
    public static final String WEAPON_KEY_RECOVERY = "recovery";
    public static final String WEAPON_KEY_DAMAGE = "damage";
    public static final String WEAPON_KEY_REACH = "reach";
    public static final String WEAPON_KEY_ARC = "arc";
    public static final String WEAPON_KEY_DAMAGE_TYPE = "damage_type";
    public static final String WEAPON_KEY_STRIKE = "strike";
    public static final String WEAPON_KEY_CLIP = "clip";

    // Combat
    public static final float AIM_RAISE_SECONDS = 0.3f;
    public static final float ARM_MASS = 1.5f;
    public static final float ARMOR_MITIGATION_SCALE = 50f;
    public static final float ATTACK_ARC_MAX = 180f;
    public static final int ATTACK_ARC_RAYS = 5;
    public static final float ATTACK_BUFFER_SECONDS = 0.3f;
    public static final float ATTACK_CHAIN_FRACTION = 0.5f;
    public static final float ATTACK_COMMIT_SECONDS = 0.12f;
    public static final float BLOCK_ARC_COSINE = 0.5f;
    public static final float BLOCK_MITIGATION_MAX = 0.9f;
    public static final float BLOCK_MITIGATION_PER_ARMOR = 0.05f;
    public static final float BLOCK_MITIGATION_PER_WEIGHT = 0.06f;
    public static final float BLOW_DAMAGE_MIN = 1f;
    public static final float BLOW_DAMAGE_PER_MOMENTUM = 0.2f;
    public static final float BLOW_MOMENTUM_PER_DURABILITY = 20f;
    public static final float CRIT_DAMAGE_MULTIPLIER = 2f;
    public static final String DAMAGE_TYPE_ASPHYXIATION = "asphyxiation";
    public static final String DAMAGE_TYPE_BLUNT = "blunt";
    public static final String DAMAGE_TYPE_COLD = "cold";
    public static final String DAMAGE_TYPE_DROWNING = "drowning";
    public static final String DAMAGE_TYPE_FALL = "fall";
    public static final String DAMAGE_TYPE_HEAT = "heat";
    public static final String DAMAGE_TYPE_POISON = "poison";
    public static final String DAMAGE_TYPE_PRESSURE = "pressure";
    public static final float DEFAULT_ATTACK_ARC = 0f;
    public static final float DEFAULT_ATTACK_DAMAGE = 1f;
    public static final float DEFAULT_ATTACK_REACH = 1f;
    public static final float DEFAULT_ATTACK_STRIKE = 0.5f;
    public static final float DEFAULT_GUARD_CATCH = 0.5f;
    public static final float DEFAULT_GUARD_RAISE_SECONDS = 0.14f;
    public static final float DEFAULT_GUARD_SHIFT_SECONDS = 0.1f;
    public static final float GESTURE_IMPACT = 0.5f;
    public static final float GUARD_LOOK_SCALE = 0.4f;
    public static final float KNOCKBACK_SPEED = 4f;
    public static final float PICK_UP_GESTURE_SECONDS = 0.4f;
    public static final float PLACE_GESTURE_SECONDS = 0.3f;
    public static final float REACTION_IMPACT = 1f;
    public static final float RECOIL_SECONDS = 0.4f;
    public static final float STAGGER_SECONDS = 0.35f;
    public static final float SWING_IMPULSE = 31.5f;

    // Combat Gestures
    public static final float COMBAT_STEP_DEADZONE = 0.5f;
    public static final float LOOK_SCALE_FULL = 1f;

    // Weapons
    public static final String DEFAULT_ENTITY_WEAPON = "Unarmed";
    public static final String DEFAULT_ITEM_WEAPON = "Improvised";
    public static final float DEFAULT_WEAPON_MASS = 0.5f;
    public static final String ITEM_WEAPON_NONE = "";
    public static final short WEAPON_NONE = 0;

    // Throwing
    public static final float THROW_IMPULSE = 36f;
    public static final float THROW_RELEASE = 0.3f;
    public static final float THROW_RELEASE_DISTANCE = 0.6f;
    public static final float THROW_RELEASE_MARGIN = 0.05f;
    public static final float THROW_SECONDS = 0.35f;
    public static final float THROW_SPIN_RATE = 18f;

    // Projectiles
    public static final float DROP_LIFT_BLOCKS = 0.5f;
    public static final float DROP_LIFT_SPEED = 3f;
    public static final float DROP_SPIN_RATE = 4f;
    public static final float DROP_SPREAD_SPEED = 1.5f;
    public static final float PROJECTILE_AIR_DRAG = 0.05f;
    public static final float PROJECTILE_BOUNCE_FRICTION = 0.6f;
    public static final float PROJECTILE_BOUNCE_RESTITUTION = 0.25f;
    public static final float PROJECTILE_BOUNCE_SPIN_DAMPING = 0.5f;
    public static final float PROJECTILE_DEBRIS_SCATTER = 3f;
    public static final float PROJECTILE_DEBRIS_SPEED_SHARE = 0.4f;
    public static final float PROJECTILE_DEBRIS_SPIN_RATE = 9f;
    public static final float PROJECTILE_LAND_SPEED = 2.5f;
    public static final float PROJECTILE_LIQUID_DRAG = 3f;
    public static final float PROJECTILE_MAX_FLIGHT_SECONDS = 20f;
    public static final int PROJECTILE_PIECE_CLIMB_LIMIT = 8;
    public static final int PROJECTILE_PIECE_RING_LIMIT = 2;
    public static final int PROJECTILE_RENDER_CHUNK_RADIUS = 2;
    public static final float PROJECTILE_SNAP_EPSILON = 0.001f;
    public static final float PROJECTILE_STRIKE_REBOUND = 0.2f;
    public static final int PROJECTILE_SHATTER_FLAKES = 26;
    public static final float PROJECTILE_SHATTER_FLAKE_SPEED = 3f;
    public static final float PROJECTILE_SURFACE_OFFSET = 0.001f;

    // Attack Branch
    public static final String SOUND_CUE_SWING = "combat/Swing";

    // Throw Branch
    public static final String SOUND_CUE_THROW = "combat/Throw";

    // Damage Branch
    public static final String SOUND_CUE_HIT = "combat/Hit";
    public static final String SOUND_CUE_GUARD = "combat/Guard";
    public static final String SOUND_CUE_DEFEAT = "combat/Defeat";
    public static final float SOUND_HIT_VOLUME_MIN = 0.6f;

    // Projectile Flight Branch
    public static final String SOUND_CUE_PROJECTILE_BOUNCE = "combat/ProjectileBounce";
    public static final float SOUND_PROJECTILE_SPEED_LOUD = 20f;
}

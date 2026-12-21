package editor.bootstrap.charactereditorpipeline.charactereditor;

import application.bootstrap.entitypipeline.entity.EntityState;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;

public enum CharacterEditorPose {

    /*
     * How the character editor's preview stands: Rest holds the bind pose,
     * and the others play the template's own animation tree in a movement
     * state at a speed, so a look can be judged in motion.
     */

    REST(CharacterEditorSetting.CHARACTER_EDITOR_POSE_REST, null, 0f),
    IDLE(CharacterEditorSetting.CHARACTER_EDITOR_POSE_IDLE, EntityState.IDLE, 0f),
    WALK(
            CharacterEditorSetting.CHARACTER_EDITOR_POSE_WALK, EntityState.WALKING,
            CharacterEditorSetting.CHARACTER_EDITOR_WALK_SPEED),
    RUN(
            CharacterEditorSetting.CHARACTER_EDITOR_POSE_RUN, EntityState.RUNNING,
            CharacterEditorSetting.CHARACTER_EDITOR_RUN_SPEED);

    // Values
    public static final CharacterEditorPose[] VALUES = values();

    // Internal
    private final String label;
    private final EntityState movementState;
    private final float speed;

    // Constructor \\

    CharacterEditorPose(String label, EntityState movementState, float speed) {

        this.label = label;
        this.movementState = movementState;
        this.speed = speed;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public boolean isPlayed() {
        return movementState != null;
    }

    public EntityState getMovementState() {
        return movementState;
    }

    public float getSpeed() {
        return speed;
    }
}

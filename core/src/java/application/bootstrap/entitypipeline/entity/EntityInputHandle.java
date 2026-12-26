package application.bootstrap.entitypipeline.entity;

import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector3;

public class EntityInputHandle extends HandlePackage {

    /*
     * Game-semantic input container owned by every entity. Holds movement
     * booleans, action booleans, and facing direction. Written each frame by
     * PlayerManager for the player entity or by AI for NPCs. MovementManager
     * reads from this and never cares about the source.
     * Disconnected from RawInputHandle by design — the translation from raw
     * hardware state to game intent happens in PlayerManager. strafe holds
     * the body to the facing direction instead of letting it turn toward
     * wherever the entity is heading; twist lets a strafing entity standing
     * still turn its head and chest first, its feet following only once the
     * look swings past the twist limit. primaryAction is held for as long as
     * the entity keeps attacking, and activateAction is the moment it
     * activates what it faces or sets down what it holds. aimAction is the
     * moment an aim is raised and throwAction the moment a raised aim is let
     * fly; blockAction is held for as long as the guard stays up.
     * attackAction is the moment a weapon attack is called for, from
     * attackDirection, and guardDirection the side a guard is held toward —
     * the player reads both from its step, an AI sets them outright.
     */

    // Movement
    private boolean forward;
    private boolean back;
    private boolean left;
    private boolean right;
    private boolean jump;
    private boolean walk;
    private boolean sprint;
    private boolean strafe;
    private boolean twist;

    // Actions
    private boolean primaryAction;
    private boolean activateAction;
    private boolean dragAction;
    private boolean aimAction;
    private boolean throwAction;
    private boolean blockAction;
    private boolean attackAction;

    // Combat
    private CombatDirection attackDirection;
    private CombatDirection guardDirection;

    // Facing
    private Vector3 facingDirection;

    // Internal \\

    @Override
    protected void create() {

        // Combat
        this.attackDirection = CombatDirection.NEUTRAL;
        this.guardDirection = CombatDirection.NEUTRAL;

        // Facing
        this.facingDirection = new Vector3(0f, 0f, 1f);
    }

    // Utility \\

    public int getHorizontalX() {
        return (right ? 1 : 0) - (left ? 1 : 0);
    }

    public int getHorizontalZ() {
        return (forward ? 1 : 0) - (back ? 1 : 0);
    }

    public int getVertical() {
        return jump ? 1 : 0;
    }

    public boolean hasHorizontalInput() {
        return forward || back || left || right;
    }

    public void clear() {

        forward = back = left = right = false;
        jump = walk = sprint = strafe = false;
        primaryAction = activateAction = dragAction = false;
        aimAction = throwAction = blockAction = attackAction = false;
        attackDirection = guardDirection = CombatDirection.NEUTRAL;
    }

    // Accessible \\

    public boolean isForward() {
        return forward;
    }

    public boolean isBack() {
        return back;
    }

    public boolean isJump() {
        return jump;
    }

    public boolean isWalk() {
        return walk;
    }

    public boolean isSprint() {
        return sprint;
    }

    public void setForward(boolean v) {
        forward = v;
    }

    public void setBack(boolean v) {
        back = v;
    }

    public void setLeft(boolean v) {
        left = v;
    }

    public void setRight(boolean v) {
        right = v;
    }

    public void setJump(boolean v) {
        jump = v;
    }

    public void setWalk(boolean v) {
        walk = v;
    }

    public void setSprint(boolean v) {
        sprint = v;
    }

    public boolean isStrafe() {
        return strafe;
    }

    public void setStrafe(boolean v) {
        strafe = v;
    }

    public boolean isTwist() {
        return twist;
    }

    public void setTwist(boolean v) {
        twist = v;
    }

    public boolean isPrimaryAction() {
        return primaryAction;
    }

    public boolean isActivateAction() {
        return activateAction;
    }

    public void setPrimaryAction(boolean v) {
        primaryAction = v;
    }

    public void setActivateAction(boolean v) {
        activateAction = v;
    }

    public boolean isDragAction() {
        return dragAction;
    }

    public void setDragAction(boolean v) {
        dragAction = v;
    }

    public boolean isAimAction() {
        return aimAction;
    }

    public void setAimAction(boolean v) {
        aimAction = v;
    }

    public boolean isThrowAction() {
        return throwAction;
    }

    public void setThrowAction(boolean v) {
        throwAction = v;
    }

    public boolean isBlockAction() {
        return blockAction;
    }

    public void setBlockAction(boolean v) {
        blockAction = v;
    }

    public boolean isAttackAction() {
        return attackAction;
    }

    public void setAttackAction(boolean v) {
        attackAction = v;
    }

    public CombatDirection getAttackDirection() {
        return attackDirection;
    }

    public void setAttackDirection(CombatDirection direction) {
        attackDirection = direction;
    }

    public CombatDirection getGuardDirection() {
        return guardDirection;
    }

    public void setGuardDirection(CombatDirection direction) {
        guardDirection = direction;
    }

    public Vector3 getFacingDirection() {
        return facingDirection;
    }

    public void setFacingDirection(float x, float y, float z) {
        facingDirection.set(x, y, z);
    }

}
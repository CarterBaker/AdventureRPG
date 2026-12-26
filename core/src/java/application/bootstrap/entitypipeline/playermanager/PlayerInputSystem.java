package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.kernel.inputpipeline.input.RawInputHandle;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;

class PlayerInputSystem extends SystemPackage {

    /*
     * Translates raw hardware state into game-semantic entity input once per
     * player per frame, before movement. The only place physical bindings map
     * to game actions; while input is locked the entity input is cleared to
     * neutral. Primary attacks with whatever is held, Secondary raises a
     * guard, and the side of each is read from the player's step by
     * PlayerGestureSystem. Activate opens what it
     * faces or sets down what is held. Sprint doubles as the aim: pressed
     * while standing still it raises the held item, Primary then throws it and
     * letting Sprint go lowers it, while held on the move it sprints.
     */

    // Internal
    private PlayerGestureSystem playerGestureSystem;

    // Lock
    private boolean inputLocked;

    // Internal \\

    @Override
    protected void create() {

        // Lock
        this.inputLocked = false;
    }

    @Override
    protected void get() {
        this.playerGestureSystem = get(PlayerGestureSystem.class);
    }

    // Translate \\

    void translate(RawInputHandle rawInputHandle, EntityInputHandle entityInputHandle) {

        if (inputLocked) {
            entityInputHandle.clear();
            return;
        }

        entityInputHandle.setForward(rawInputHandle.isBindingHeld(KeyBindings.MOVE_FORWARD));
        entityInputHandle.setBack(rawInputHandle.isBindingHeld(KeyBindings.MOVE_BACK));
        entityInputHandle.setLeft(rawInputHandle.isBindingHeld(KeyBindings.MOVE_LEFT));
        entityInputHandle.setRight(rawInputHandle.isBindingHeld(KeyBindings.MOVE_RIGHT));
        entityInputHandle.setJump(rawInputHandle.isBindingHeld(KeyBindings.JUMP));
        entityInputHandle.setWalk(rawInputHandle.isBindingHeld(KeyBindings.WALK));
        entityInputHandle.setSprint(rawInputHandle.isBindingHeld(KeyBindings.SPRINT));
        entityInputHandle.setPrimaryAction(rawInputHandle.isBindingHeld(KeyBindings.PRIMARY));
        entityInputHandle.setActivateAction(rawInputHandle.isBindingClicked(KeyBindings.ACTIVATE));
        entityInputHandle.setDragAction(rawInputHandle.isBindingClicked(KeyBindings.DRAG));
        entityInputHandle.setAimAction(rawInputHandle.isBindingClicked(KeyBindings.SPRINT)
                && !entityInputHandle.hasHorizontalInput());
        entityInputHandle.setThrowAction(rawInputHandle.isBindingClicked(KeyBindings.PRIMARY));
        entityInputHandle.setBlockAction(rawInputHandle.isBindingHeld(KeyBindings.SECONDARY));

        playerGestureSystem.read(rawInputHandle, entityInputHandle);
    }

    // Lock \\

    void setInputLocked(boolean locked) {
        this.inputLocked = locked;
    }
}

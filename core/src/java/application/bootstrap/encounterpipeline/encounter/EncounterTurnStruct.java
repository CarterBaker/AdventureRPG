package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.StructPackage;

public class EncounterTurnStruct extends StructPackage {

    /*
     * Whom an encounter is between at the moment something is asked or done of it: the resident and its body, the
     * player, and the talk whose matters say how things stand between the two. Every fact is read from one and every
     * effect is done to one.
     */

    // Parties
    private int resident;
    private EntityInstance beingEntityInstance;
    private EntityInstance playerEntityInstance;

    // Talk
    private DialogueExchangeInstance dialogueExchangeInstance;

    // Management \\

    public EncounterTurnStruct set(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {

        // Parties
        this.resident = resident;
        this.beingEntityInstance = beingEntityInstance;
        this.playerEntityInstance = playerEntityInstance;

        // Talk
        this.dialogueExchangeInstance = dialogueExchangeInstance;

        return this;
    }

    // Accessible \\

    public int getResident() {
        return resident;
    }

    public EntityInstance getBeing() {
        return beingEntityInstance;
    }

    public long getBeingIdentity() {
        return beingEntityInstance.getConductHandle().getIdentity();
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public long getPlayerIdentity() {
        return playerEntityInstance.getConductHandle().getIdentity();
    }

    public DialogueExchangeInstance getExchange() {
        return dialogueExchangeInstance;
    }
}

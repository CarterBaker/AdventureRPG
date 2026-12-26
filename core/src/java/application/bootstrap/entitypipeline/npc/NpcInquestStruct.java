package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.StructPackage;

public class NpcInquestStruct extends StructPackage {

    /*
     * One resident going to look at a body it was told of or heard fall: who goes, whose body it is, how long it has
     * been about it and how long it has stood over the body.
     */

    // Inquest
    private final EntityInstance inspectorEntityInstance;
    private final long deadIdentity;

    // State
    private float seconds;
    private float examinedSeconds;

    // Constructor \\

    public NpcInquestStruct(EntityInstance inspectorEntityInstance, long deadIdentity) {

        // Inquest
        this.inspectorEntityInstance = inspectorEntityInstance;
        this.deadIdentity = deadIdentity;
    }

    // Management \\

    public void advance(float deltaTime) {
        this.seconds += deltaTime;
    }

    public void examine(float deltaTime) {
        this.examinedSeconds += deltaTime;
    }

    // Accessible \\

    public EntityInstance getInspector() {
        return inspectorEntityInstance;
    }

    public long getDeadIdentity() {
        return deadIdentity;
    }

    public float getSeconds() {
        return seconds;
    }

    public float getExaminedSeconds() {
        return examinedSeconds;
    }
}

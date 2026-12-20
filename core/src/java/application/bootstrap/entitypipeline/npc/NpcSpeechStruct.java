package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.StructPackage;

public class NpcSpeechStruct extends StructPackage {

    /*
     * One line hanging over a being's head: who said it, the words, how long
     * it still hangs and a count that moves whenever new words are put in it,
     * so whatever shows it rewrites its text only then. NpcManager keeps a
     * fixed number of them and reuses each as lines come and go.
     */

    // Speaker
    private EntityInstance speakerEntityInstance;

    // Line
    private final StringBuilder stringBuilder;
    private float seconds;
    private int revision;

    // Constructor \\

    public NpcSpeechStruct() {
        this.stringBuilder = new StringBuilder();
    }

    // Management \\

    public void say(EntityInstance speakerEntityInstance, CharSequence line, float seconds) {

        this.speakerEntityInstance = speakerEntityInstance;
        this.seconds = seconds;
        this.revision++;

        stringBuilder.setLength(0);
        stringBuilder.append(line);
    }

    public void silence() {

        this.speakerEntityInstance = null;
        this.seconds = 0f;
    }

    public void advance(float deltaTime) {

        if (speakerEntityInstance == null)
            return;

        this.seconds -= deltaTime;

        if (seconds <= 0f)
            this.speakerEntityInstance = null;
    }

    // Accessible \\

    public EntityInstance getSpeaker() {
        return speakerEntityInstance;
    }

    public boolean isShown() {
        return speakerEntityInstance != null;
    }

    public CharSequence getText() {
        return stringBuilder;
    }

    public float getSeconds() {
        return seconds;
    }

    public int getRevision() {
        return revision;
    }
}

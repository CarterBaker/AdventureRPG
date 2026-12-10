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
    private EntityInstance speaker;

    // Line
    private final StringBuilder text;
    private float seconds;
    private int revision;

    // Constructor \\

    public NpcSpeechStruct() {
        this.text = new StringBuilder();
    }

    // Management \\

    public void say(EntityInstance speaker, CharSequence line, float seconds) {

        this.speaker = speaker;
        this.seconds = seconds;
        this.revision++;

        text.setLength(0);
        text.append(line);
    }

    public void silence() {
        this.speaker = null;
        this.seconds = 0f;
    }

    // The line ages, and lets its speaker go once it has hung its time
    public void advance(float deltaTime) {

        if (speaker == null)
            return;

        this.seconds -= deltaTime;

        if (seconds <= 0f)
            this.speaker = null;
    }

    // Accessible \\

    public EntityInstance getSpeaker() {
        return speaker;
    }

    public boolean isShown() {
        return speaker != null;
    }

    public CharSequence getText() {
        return text;
    }

    public float getSeconds() {
        return seconds;
    }

    public int getRevision() {
        return revision;
    }
}

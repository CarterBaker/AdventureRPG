package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class EncounterMeetingInstance extends InstancePackage {

    /*
     * One encounter going on between a resident and a player: the one that was opened, every one whose answers stand in
     * the talk, whether the being has said what it came to say, whether the two are talking, and how long it will still
     * wait. Kept only while it goes on, and used again for the next.
     */

    // Parties
    private EntityInstance beingEntityInstance;
    private EntityInstance playerEntityInstance;

    // Encounters
    private short openedEncounterID;
    private ShortArrayList standingEncounterIDs;

    // State
    private StringBuilder lineStringBuilder;
    private boolean said;
    private boolean talking;
    private float seconds;

    // Constructor \\

    public void constructor() {

        // Encounters
        this.standingEncounterIDs = new ShortArrayList();

        // State
        this.lineStringBuilder = new StringBuilder();
    }

    // Management \\

    public void begin(EntityInstance beingEntityInstance, EntityInstance playerEntityInstance, float seconds) {

        // Parties
        this.beingEntityInstance = beingEntityInstance;
        this.playerEntityInstance = playerEntityInstance;

        // Encounters
        this.openedEncounterID = EngineSetting.REGISTRY_RESERVED_ID;
        standingEncounterIDs.clear();

        // State
        this.said = false;
        this.talking = false;
        this.seconds = seconds;
    }

    public void open(short encounterID) {

        this.openedEncounterID = encounterID;
        stand(encounterID);
    }

    public void stand(short encounterID) {
        if (!standingEncounterIDs.contains(encounterID))
            standingEncounterIDs.add(encounterID);
    }

    public void settle(short encounterID) {

        standingEncounterIDs.rem(encounterID);
        answer(encounterID);
    }

    public void answer(short encounterID) {
        if (openedEncounterID == encounterID)
            this.openedEncounterID = EngineSetting.REGISTRY_RESERVED_ID;
    }

    public void say(CharSequence line, float seconds) {

        lineStringBuilder.setLength(0);
        lineStringBuilder.append(line);
        this.said = true;
        this.seconds = seconds;
    }

    public void talk() {
        this.talking = true;
    }

    public void advance(float deltaTime) {
        this.seconds -= deltaTime;
    }

    public void end() {

        this.beingEntityInstance = null;
        this.playerEntityInstance = null;
    }

    // Accessible \\

    public boolean isGoingOn() {
        return beingEntityInstance != null;
    }

    public EntityInstance getBeing() {
        return beingEntityInstance;
    }

    public EntityInstance getPlayer() {
        return playerEntityInstance;
    }

    public boolean isOpened() {
        return openedEncounterID != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public short getOpenedEncounterID() {
        return openedEncounterID;
    }

    public ShortArrayList getStandingEncounterIDs() {
        return standingEncounterIDs;
    }

    public CharSequence getLine() {
        return lineStringBuilder;
    }

    public boolean isSaid() {
        return said;
    }

    public boolean isTalking() {
        return talking;
    }

    public boolean isOver() {
        return !talking && seconds <= 0f;
    }
}

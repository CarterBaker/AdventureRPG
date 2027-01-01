package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.StructPackage;

public class NpcWitnessStruct extends StructPackage {

    /*
     * One thing a resident saw that it means to tell: who saw it, who did it, if anybody was seen doing it, to whom,
     * which crime it is, where it was done and whether there is no doubt of who did it. It counts how long the resident
     * has been out of the sight of whoever did it and how long until it looks again for somebody to tell, and holds who
     * that is. Caught up with, it stands cornered for a while, and then cannot be again until it has bolted. One that
     * was hushed tells nobody but on the day it was drawn to, if there is one.
     */

    // Witness
    private final EntityInstance witnessEntityInstance;

    // Crime
    private final EntityInstance offenderEntityInstance;
    private final long wrongedIdentity;
    private final short crimeID;
    private final double worldX;
    private final double worldZ;
    private final boolean certain;
    private final long outfit;

    // Telling
    private EntityInstance listenerEntityInstance;
    private float unseenSeconds;
    private float searchSeconds;
    private float corneredSeconds;
    private float boltSeconds;

    // Hush
    private boolean hushed;
    private double tellDay;

    // Constructor \\

    public NpcWitnessStruct(
            EntityInstance witnessEntityInstance,
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            boolean certain,
            long outfit,
            float boltSeconds) {

        // Witness
        this.witnessEntityInstance = witnessEntityInstance;

        // Crime
        this.offenderEntityInstance = offenderEntityInstance;
        this.wrongedIdentity = wrongedIdentity;
        this.crimeID = crimeID;
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.certain = certain;
        this.outfit = outfit;

        // Telling
        this.boltSeconds = boltSeconds;

        // Hush
        this.tellDay = Double.MAX_VALUE;
    }

    // Management \\

    public void advance(float deltaTime, boolean seen) {

        this.unseenSeconds = seen ? 0f : unseenSeconds + deltaTime;
        this.searchSeconds -= deltaTime;
        this.corneredSeconds -= deltaTime;
        this.boltSeconds -= deltaTime;
    }

    public void seek(EntityInstance listenerEntityInstance, float searchSeconds) {

        this.listenerEntityInstance = listenerEntityInstance;
        this.searchSeconds = searchSeconds;
    }

    public void corner(float corneredSeconds, float boltSeconds) {

        this.corneredSeconds = corneredSeconds;
        this.boltSeconds = corneredSeconds + boltSeconds;
    }

    public void hush(double tellDay) {

        this.hushed = true;
        this.tellDay = tellDay;
    }

    // Accessible \\

    public EntityInstance getWitness() {
        return witnessEntityInstance;
    }

    public boolean hasOffender() {
        return offenderEntityInstance != null;
    }

    public EntityInstance getOffender() {
        return offenderEntityInstance;
    }

    public long getWrongedIdentity() {
        return wrongedIdentity;
    }

    public short getCrimeID() {
        return crimeID;
    }

    public double getWorldX() {
        return worldX;
    }

    public double getWorldZ() {
        return worldZ;
    }

    public long getOutfit() {
        return outfit;
    }

    public boolean isCertain() {
        return certain;
    }

    public EntityInstance getListener() {
        return listenerEntityInstance;
    }

    public float getUnseenSeconds() {
        return unseenSeconds;
    }

    public boolean isSearchDue() {
        return searchSeconds <= 0f;
    }

    public boolean isCornered() {
        return corneredSeconds > 0f;
    }

    public boolean isCatchable() {
        return boltSeconds <= 0f;
    }

    public boolean isHushed() {
        return hushed;
    }

    public double getTellDay() {
        return tellDay;
    }
}

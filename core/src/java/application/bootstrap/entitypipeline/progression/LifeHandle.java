package application.bootstrap.entitypipeline.progression;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class LifeHandle extends HandlePackage {

    /*
     * Per-being life. The calendar day it was born on and the day it dies on,
     * each counted in days, and fractions of a day, from the first day of the
     * calendar's starting age, which every age, birthday and death falls out
     * of; the generation of the spot it holds, 0 for the spot's first holder;
     * and the identity of the parent it took the spot from, none for a
     * newcomer. A being nothing gave a life to, as a player, has none known.
     * Never saved: a resident's life is traced again from its spot each time
     * it comes into the world. Only NpcManager sets it. Lives on
     * EntityInstance.
     */

    // Life
    private boolean known;
    private double birthDay;
    private double deathDay;

    // Lineage
    private int generation;
    private long parentIdentity;

    // Management \\

    public void reset() {

        // Life
        this.known = false;
        this.birthDay = 0.0;
        this.deathDay = 0.0;

        // Lineage
        this.generation = 0;
        this.parentIdentity = EngineSetting.IDENTITY_NONE;
    }

    public void live(double birthDay, double deathDay, int generation, long parentIdentity) {

        // Life
        this.known = true;
        this.birthDay = birthDay;
        this.deathDay = deathDay;

        // Lineage
        this.generation = generation;
        this.parentIdentity = parentIdentity;
    }

    // Accessible \\

    public boolean isKnown() {
        return known;
    }

    public double getBirthDay() {
        return birthDay;
    }

    public double getDeathDay() {
        return deathDay;
    }

    public int getGeneration() {
        return generation;
    }

    public long getParentIdentity() {
        return parentIdentity;
    }

    // True when the being took its spot from its parent, false for a newcomer or a spot's first holder
    public boolean isBornToSpot() {
        return parentIdentity != EngineSetting.IDENTITY_NONE;
    }

    // Its age in whole years on a calendar day, as a birthday counts it
    public int resolveAgeYears(double calendarDay, int daysPerYear) {
        return (int) Math.floor((calendarDay - birthDay) / daysPerYear);
    }
}

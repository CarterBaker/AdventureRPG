package application.bootstrap.entitypipeline.npc;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcStayStruct extends StructPackage {

    /*
     * One stay of a being that left the home it was born in, as NpcManager
     * works out the stay a day falls in: its first and last day, the living
     * it took up and the place that took it to (none on the road), or none
     * at all before the being left or once its life has run out. Made once
     * and refilled for every stay asked about; a being's lineage keeps the
     * last one worked out, so it is drawn again only once the stay is over.
     */

    // Stay
    private boolean found;
    private double start;
    private double end;
    private short livingID;
    private int place;

    // Management \\

    // No stay: the being has not left home, or no longer lives
    public void clear() {
        this.found = false;
        this.livingID = EngineSetting.REGISTRY_RESERVED_ID;
        this.place = NpcPlaceTableStruct.NONE;
    }

    public void copyFrom(NpcStayStruct other) {
        this.found = other.found;
        this.start = other.start;
        this.end = other.end;
        this.livingID = other.livingID;
        this.place = other.place;
    }

    public void set(double start, double end, short livingID, int place) {
        this.found = true;
        this.start = start;
        this.end = end;
        this.livingID = livingID;
        this.place = place;
    }

    // Accessible \\

    public boolean isFound() {
        return found;
    }

    // True when a stay was found and a day falls within it
    public boolean holds(double day) {
        return found && start <= day && day < end;
    }

    public double getStart() {
        return start;
    }

    public double getEnd() {
        return end;
    }

    public short getLivingID() {
        return livingID;
    }

    // The place the stay took the being to, NpcPlaceTableStruct.NONE on the road
    public int getPlace() {
        return place;
    }
}

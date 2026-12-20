package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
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

    public void clear() {

        this.found = false;
        this.livingID = EngineSetting.REGISTRY_RESERVED_ID;
        this.place = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    public void copyFrom(NpcStayStruct npcStayStruct) {

        this.found = npcStayStruct.found;
        this.start = npcStayStruct.start;
        this.end = npcStayStruct.end;
        this.livingID = npcStayStruct.livingID;
        this.place = npcStayStruct.place;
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

    public int getPlace() {
        return place;
    }
}

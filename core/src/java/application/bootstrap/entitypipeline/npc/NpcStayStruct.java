package application.bootstrap.entitypipeline.npc;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class NpcStayStruct extends StructPackage {

    /*
     * The stays of one being that left the home it was born in, as walked so
     * far from the day it left: each stay's first and last day, the living
     * it took up and the place that took it to (none on the road). A stay is
     * walked only once a later day is asked about, and the walk is done once
     * the being's life has run out.
     */

    private final DoubleArrayList starts;
    private final DoubleArrayList ends;
    private final ShortArrayList livingIDs;
    private final IntArrayList places;
    private boolean done;

    public NpcStayStruct() {
        this.starts = new DoubleArrayList();
        this.ends = new DoubleArrayList();
        this.livingIDs = new ShortArrayList();
        this.places = new IntArrayList();
    }

    public void add(double start, double end, short livingID, int place) {
        starts.add(start);
        ends.add(end);
        livingIDs.add(livingID);
        places.add(place);
    }

    public void finish() {
        this.done = true;
    }

    public int getCount() {
        return starts.size();
    }

    public boolean isDone() {
        return done;
    }

    public double getStart(int index) {
        return starts.getDouble(index);
    }

    public double getEnd(int index) {
        return ends.getDouble(index);
    }

    public short getLivingID(int index) {
        return livingIDs.getShort(index);
    }

    // The place a stay took the being to, NpcPlaceTableStruct.NONE on the road
    public int getPlace(int index) {
        return places.getInt(index);
    }

    // The day after which nothing is yet walked
    public double getWalkedThrough() {
        return starts.isEmpty() ? Double.NEGATIVE_INFINITY : ends.getDouble(ends.size() - 1);
    }
}

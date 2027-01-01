package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.trip.TripHandle;
import engine.root.StructPackage;

public class NpcTripStruct extends StructPackage {

    /*
     * One trip one of a household makes, as NpcTripBranch works it out from the home, the planet's seeds and the days
     * it falls in, never changed once made: who goes and why, how far its home's clock runs from the calendar's, the
     * route it takes (none for a trip on foot to kin near by), and for each leg, out and back, the place it ends at and
     * the windows of that clock it sets out in, comes to the road in, leaves the road in and has settled in at. Between
     * the first time it comes to the road and the last time it leaves it, it is away from home; between legs it stays
     * where the last one ended.
     */

    // Identity
    private final int home;
    private final TripHandle tripHandle;
    private final NpcLineageStruct npcLineageStruct;
    private final double leadSeconds;

    // Way
    private final NpcRouteStruct npcRouteStruct;
    private final int[] stops;

    // Legs
    private final long[] setOutWindows;
    private final long[] departWindows;
    private final long[] arriveWindows;
    private final long[] settleWindows;

    // Constructor \\

    public NpcTripStruct(
            int home,
            TripHandle tripHandle,
            NpcLineageStruct npcLineageStruct,
            double leadSeconds,
            NpcRouteStruct npcRouteStruct,
            int[] stops) {

        // Identity
        this.home = home;
        this.tripHandle = tripHandle;
        this.npcLineageStruct = npcLineageStruct;
        this.leadSeconds = leadSeconds;

        // Way
        this.npcRouteStruct = npcRouteStruct;
        this.stops = stops;

        // Legs
        this.setOutWindows = new long[stops.length];
        this.departWindows = new long[stops.length];
        this.arriveWindows = new long[stops.length];
        this.settleWindows = new long[stops.length];
    }

    // Management \\

    public void setLeg(int leg, long setOutWindow, long departWindow, long arriveWindow, long settleWindow) {

        setOutWindows[leg] = setOutWindow;
        departWindows[leg] = departWindow;
        arriveWindows[leg] = arriveWindow;
        settleWindows[leg] = settleWindow;
    }

    // Legs \\

    public int findLeg(long window) {

        int leg = stops.length - 1;

        while (leg >= 0 && window < setOutWindows[leg])
            leg--;

        return leg;
    }

    public boolean isAway(long window) {
        return window >= departWindows[0] && window < arriveWindows[stops.length - 1];
    }

    public boolean isUnderWay(long startWindow, long endWindow) {
        return startWindow < settleWindows[stops.length - 1] && endWindow > setOutWindows[0];
    }

    public boolean isOnRoad(long window) {

        int leg = findLeg(window);

        return leg >= 0 && window >= departWindows[leg] && window < arriveWindows[leg];
    }

    public boolean isWalking(long window) {

        int leg = findLeg(window);

        return leg >= 0 && window < settleWindows[leg];
    }

    public int findStop(long window) {

        if (!isAway(window) || isOnRoad(window))
            return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        int leg = findLeg(window);

        return stops[window < arriveWindows[leg] ? leg - 1 : leg];
    }

    // Accessible \\

    public int getHome() {
        return home;
    }

    public TripHandle getTripHandle() {
        return tripHandle;
    }

    public NpcLineageStruct getLineage() {
        return npcLineageStruct;
    }

    public long getIdentity() {
        return npcLineageStruct.getIdentity();
    }

    public double getLeadSeconds() {
        return leadSeconds;
    }

    public NpcRouteStruct getRoute() {
        return npcRouteStruct;
    }

    public int getLegCount() {
        return stops.length;
    }

    public int getStop(int leg) {
        return stops[leg];
    }

    public int getRoadIndex(int leg) {
        return Math.min(leg, stops.length - 1 - leg);
    }

    public boolean isForward(int leg) {
        return npcRouteStruct.isForward(getRoadIndex(leg)) == (leg << 1 < stops.length);
    }

    public long getSetOutWindow(int leg) {
        return setOutWindows[leg];
    }

    public long getDepartWindow(int leg) {
        return departWindows[leg];
    }

    public long getArriveWindow(int leg) {
        return arriveWindows[leg];
    }

    public long getSettleWindow(int leg) {
        return settleWindows[leg];
    }
}

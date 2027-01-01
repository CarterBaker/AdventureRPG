package application.bootstrap.savepipeline.worldmemory;

import application.bootstrap.encounterpipeline.encounter.EncounterRecordStruct;
import application.bootstrap.itempipeline.tooltype.MaterialSource;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.rankpipeline.holding.HoldingRecordStruct;
import application.bootstrap.reputepipeline.repute.BountyRecordStruct;
import application.bootstrap.reputepipeline.repute.RenownRecordStruct;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMemoryInstance extends InstancePackage {

    /*
     * Everything play changed in one world that code would otherwise derive, kept once per world and shared by every
     * character in it: what play changed in each being, by identity, and the day each being felled by a blow fell, by
     * identity, which every trace of its life ends it on, and every thing a household keeps that a player took, by its
     * identity, with the day it was taken and the day its household has another in its place, every thing a household
     * lacked that a player brought it, with the day, and what play added to each shop's till or took from it, by the
     * shop, until the day the till is filled again, every vehicle left standing, every wrong that somebody knows of,
     * every shop and piece of land a player owns, and how much each settlement has used of every source of material
     * mending what players broke, by the settlement, which the derived world digs and fells and spends by. Changed only
     * on the main thread, but for the tallies, which mending on any thread adds to, as it asks on any thread whether a
     * place is owned.
     */

    // Beings
    private Long2ObjectOpenHashMap<BeingMemoryStruct> identity2Being;

    // Fallen
    private Long2DoubleOpenHashMap identity2FallenDay;

    // Taken
    private Long2DoubleOpenHashMap identity2TakenDay;
    private Long2DoubleOpenHashMap identity2ReplacedDay;

    // Given
    private Long2DoubleOpenHashMap identity2GivenDay;

    // Tills
    private Long2IntOpenHashMap identity2TillChange;
    private Long2DoubleOpenHashMap identity2TillDay;

    // Remains
    private Long2ObjectOpenHashMap<ObjectArrayList<RemainsRecordStruct>> chunk2Remains;
    private ObjectArrayList<RemainsRecordStruct> nearRemains;

    // Vehicles
    private Long2ObjectOpenHashMap<ObjectArrayList<VehicleRecordStruct>> chunk2Vehicles;
    private ObjectArrayList<VehicleRecordStruct> nearVehicles;

    // Crimes
    private ObjectArrayList<CrimeRecordStruct> crimes;
    private ObjectArrayList<CrimeRecordStruct> untoldCrimes;

    // Encounters
    private ObjectArrayList<EncounterRecordStruct> encounters;

    // Repute
    private ObjectArrayList<RenownRecordStruct> renowns;
    private ObjectArrayList<BountyRecordStruct> bounties;

    // Holdings
    private ObjectArrayList<HoldingRecordStruct> holdings;
    private LongOpenHashSet ownedPlaces;

    // Materials
    private Long2ObjectOpenHashMap<int[]> settlement2Materials;

    // Constructor \\

    public void constructor() {

        // Beings
        this.identity2Being = new Long2ObjectOpenHashMap<>();

        // Fallen
        this.identity2FallenDay = new Long2DoubleOpenHashMap();
        this.identity2FallenDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_FALLEN);

        // Taken
        this.identity2TakenDay = new Long2DoubleOpenHashMap();
        this.identity2TakenDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_TAKEN);
        this.identity2ReplacedDay = new Long2DoubleOpenHashMap();
        this.identity2ReplacedDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_TAKEN);

        // Given
        this.identity2GivenDay = new Long2DoubleOpenHashMap();
        this.identity2GivenDay.defaultReturnValue(SaveSetting.WORLD_MEMORY_NEVER_GIVEN);

        // Tills
        this.identity2TillChange = new Long2IntOpenHashMap();
        this.identity2TillDay = new Long2DoubleOpenHashMap();

        // Remains
        this.chunk2Remains = new Long2ObjectOpenHashMap<>();
        this.nearRemains = new ObjectArrayList<>();

        // Vehicles
        this.chunk2Vehicles = new Long2ObjectOpenHashMap<>();
        this.nearVehicles = new ObjectArrayList<>();

        // Crimes
        this.crimes = new ObjectArrayList<>();
        this.untoldCrimes = new ObjectArrayList<>();

        // Encounters
        this.encounters = new ObjectArrayList<>();

        // Repute
        this.renowns = new ObjectArrayList<>();
        this.bounties = new ObjectArrayList<>();

        // Holdings
        this.holdings = new ObjectArrayList<>();
        this.ownedPlaces = new LongOpenHashSet();

        // Materials
        this.settlement2Materials = new Long2ObjectOpenHashMap<>();
    }

    // Beings \\

    public BeingMemoryStruct getBeing(long identity) {
        return identity2Being.get(identity);
    }

    public BeingMemoryStruct takeBeing(long identity) {

        BeingMemoryStruct beingMemoryStruct = identity2Being.get(identity);

        if (beingMemoryStruct == null) {
            beingMemoryStruct = new BeingMemoryStruct();
            identity2Being.put(identity, beingMemoryStruct);
        }

        return beingMemoryStruct;
    }

    public void dropBeing(long identity) {
        identity2Being.remove(identity);
    }

    public Long2ObjectOpenHashMap<BeingMemoryStruct> getBeings() {
        return identity2Being;
    }

    // Fallen \\

    public double getFallenDay(long identity) {
        return identity2FallenDay.get(identity);
    }

    public void fall(long identity, double day) {
        identity2FallenDay.put(identity, Math.min(day, identity2FallenDay.get(identity)));
    }

    public Long2DoubleOpenHashMap getFallenDays() {
        return identity2FallenDay;
    }

    // Taken \\

    public void take(long identity, double day, double replacedDay) {

        identity2TakenDay.put(identity, day);
        identity2ReplacedDay.put(identity, replacedDay);
    }

    public void forgetTaken(long identity) {

        identity2TakenDay.remove(identity);
        identity2ReplacedDay.remove(identity);
    }

    public double getTakenDay(long identity) {
        return identity2TakenDay.get(identity);
    }

    public double getReplacedDay(long identity) {
        return identity2ReplacedDay.get(identity);
    }

    public Long2DoubleOpenHashMap getTakenDays() {
        return identity2TakenDay;
    }

    // Given \\

    public void give(long identity, double day) {
        identity2GivenDay.put(identity, day);
    }

    public double getGivenDay(long identity) {
        return identity2GivenDay.get(identity);
    }

    public Long2DoubleOpenHashMap getGivenDays() {
        return identity2GivenDay;
    }

    // Tills \\

    public int getTillChange(long identity, double day) {
        return day < identity2TillDay.get(identity) ? identity2TillChange.get(identity) : 0;
    }

    public void changeTill(long identity, int change, double untilDay) {

        identity2TillChange.put(identity, change);
        identity2TillDay.put(identity, untilDay);
    }

    public double getTillDay(long identity) {
        return identity2TillDay.get(identity);
    }

    public Long2IntOpenHashMap getTillChanges() {
        return identity2TillChange;
    }

    // Remains \\

    public void addRemains(RemainsRecordStruct remainsRecordStruct) {

        ObjectArrayList<RemainsRecordStruct> remains = chunk2Remains.get(remainsRecordStruct.getChunkCoordinate());

        if (remains == null) {
            remains = new ObjectArrayList<>();
            chunk2Remains.put(remainsRecordStruct.getChunkCoordinate(), remains);
        }

        remains.add(remainsRecordStruct);
    }

    public ObjectArrayList<RemainsRecordStruct> takeRemains(long chunkCoordinate) {
        return chunk2Remains.remove(chunkCoordinate);
    }

    public Long2ObjectOpenHashMap<ObjectArrayList<RemainsRecordStruct>> getRemains() {
        return chunk2Remains;
    }

    public ObjectArrayList<RemainsRecordStruct> getNearRemains() {
        return nearRemains;
    }

    // Vehicles \\

    public void addVehicle(VehicleRecordStruct vehicleRecordStruct) {

        ObjectArrayList<VehicleRecordStruct> vehicles = chunk2Vehicles.get(vehicleRecordStruct.getChunkCoordinate());

        if (vehicles == null) {
            vehicles = new ObjectArrayList<>();
            chunk2Vehicles.put(vehicleRecordStruct.getChunkCoordinate(), vehicles);
        }

        vehicles.add(vehicleRecordStruct);
    }

    public ObjectArrayList<VehicleRecordStruct> takeVehicles(long chunkCoordinate) {
        return chunk2Vehicles.remove(chunkCoordinate);
    }

    public Long2ObjectOpenHashMap<ObjectArrayList<VehicleRecordStruct>> getVehicles() {
        return chunk2Vehicles;
    }

    public ObjectArrayList<VehicleRecordStruct> getNearVehicles() {
        return nearVehicles;
    }

    // Crimes \\

    public void addCrime(CrimeRecordStruct crimeRecordStruct) {

        for (int i = 0; i < crimes.size(); i++) {

            CrimeRecordStruct knownCrimeRecordStruct = crimes.get(i);

            if (!knownCrimeRecordStruct.isOf(
                    crimeRecordStruct.getOffenderIdentity(), crimeRecordStruct.getWrongedIdentity(),
                    crimeRecordStruct.getCrimeID()))
                continue;

            if (crimeRecordStruct.getDay() >= knownCrimeRecordStruct.getDay()) {
                knownCrimeRecordStruct.join(crimeRecordStruct);
                return;
            }

            crimeRecordStruct.join(knownCrimeRecordStruct);
            crimes.set(i, crimeRecordStruct);
            return;
        }

        crimes.add(crimeRecordStruct);
    }

    public ObjectArrayList<CrimeRecordStruct> getCrimes() {
        return crimes;
    }

    public ObjectArrayList<CrimeRecordStruct> getUntoldCrimes() {
        return untoldCrimes;
    }

    // Encounters \\

    public ObjectArrayList<EncounterRecordStruct> getEncounters() {
        return encounters;
    }

    // Repute \\

    public ObjectArrayList<RenownRecordStruct> getRenowns() {
        return renowns;
    }

    public ObjectArrayList<BountyRecordStruct> getBounties() {
        return bounties;
    }

    // Holdings \\

    public void addHolding(HoldingRecordStruct holdingRecordStruct) {

        holdings.add(holdingRecordStruct);

        if (holdingRecordStruct.isLand())
            return;

        synchronized (ownedPlaces) {
            ownedPlaces.add(holdingRecordStruct.getPlaceIdentity());
        }
    }

    public boolean isPlaceOwned(long placeIdentity) {
        synchronized (ownedPlaces) {
            return ownedPlaces.contains(placeIdentity);
        }
    }

    public ObjectArrayList<HoldingRecordStruct> getHoldings() {
        return holdings;
    }

    // Materials \\

    public void tally(long settlement, MaterialSource source, int amount) {
        synchronized (settlement2Materials) {
            resolveMaterials(settlement)[source.ordinal()] += amount;
        }
    }

    public int getTally(long settlement, MaterialSource source) {
        synchronized (settlement2Materials) {

            int[] materials = settlement2Materials.get(settlement);

            return materials != null ? materials[source.ordinal()] : 0;
        }
    }

    private int[] resolveMaterials(long settlement) {

        int[] materials = settlement2Materials.get(settlement);

        if (materials == null) {
            materials = new int[MaterialSource.VALUES.length];
            settlement2Materials.put(settlement, materials);
        }

        return materials;
    }

    public Long2ObjectOpenHashMap<int[]> getSettlementMaterials() {
        return settlement2Materials;
    }
}

package application.bootstrap.entitypipeline.npc;

import java.util.Arrays;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.StructPackage;

public class NpcRoamStruct extends StructPackage {

    /*
     * The beings who roam the world found at a place and a moment, as
     * NpcManager works them out from where, when and the planet's seeds, as
     * packed component arrays: the living each roams and the stream of it, the
     * point of its spread it starts from, its identity and the span of years
     * it holds that point, the days it was born and dies on and the day its
     * span ends, and the world block it stands on then. Made once and refilled
     * for every place asked about; it grows only the first time a place holds
     * more than any before it.
     */

    // Roamers
    private int count;
    private short[] livingIDs;
    private int[] streams;
    private double[] pointX;
    private double[] pointZ;
    private long[] identities;
    private int[] tenures;
    private double[] birthDays;
    private double[] deathDays;
    private double[] ends;
    private double[] positionX;
    private double[] positionZ;

    // Constructor \\

    public NpcRoamStruct() {
        allocate(EntitySetting.NPC_ROAM_FOUND_CAPACITY);
    }

    private void allocate(int capacity) {

        this.livingIDs = livingIDs == null ? new short[capacity] : Arrays.copyOf(livingIDs, capacity);
        this.streams = streams == null ? new int[capacity] : Arrays.copyOf(streams, capacity);
        this.pointX = pointX == null ? new double[capacity] : Arrays.copyOf(pointX, capacity);
        this.pointZ = pointZ == null ? new double[capacity] : Arrays.copyOf(pointZ, capacity);
        this.identities = identities == null ? new long[capacity] : Arrays.copyOf(identities, capacity);
        this.tenures = tenures == null ? new int[capacity] : Arrays.copyOf(tenures, capacity);
        this.birthDays = birthDays == null ? new double[capacity] : Arrays.copyOf(birthDays, capacity);
        this.deathDays = deathDays == null ? new double[capacity] : Arrays.copyOf(deathDays, capacity);
        this.ends = ends == null ? new double[capacity] : Arrays.copyOf(ends, capacity);
        this.positionX = positionX == null ? new double[capacity] : Arrays.copyOf(positionX, capacity);
        this.positionZ = positionZ == null ? new double[capacity] : Arrays.copyOf(positionZ, capacity);
    }

    // Management \\

    public void clear() {
        this.count = 0;
    }

    public void add(
            short livingID,
            int stream,
            double startX,
            double startZ,
            long identity,
            int tenure,
            double birthDay,
            double deathDay,
            double end,
            double atX,
            double atZ) {

        if (count == identities.length)
            allocate(identities.length * EntitySetting.NPC_TABLE_GROWTH_FACTOR);

        livingIDs[count] = livingID;
        streams[count] = stream;
        pointX[count] = startX;
        pointZ[count] = startZ;
        identities[count] = identity;
        tenures[count] = tenure;
        birthDays[count] = birthDay;
        deathDays[count] = deathDay;
        ends[count] = end;
        positionX[count] = atX;
        positionZ[count] = atZ;
        count++;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public short getLivingID(int index) {
        return livingIDs[index];
    }

    public int getStream(int index) {
        return streams[index];
    }

    public double getPointX(int index) {
        return pointX[index];
    }

    public double getPointZ(int index) {
        return pointZ[index];
    }

    public long getIdentity(int index) {
        return identities[index];
    }

    public int getTenure(int index) {
        return tenures[index];
    }

    public double getBirthDay(int index) {
        return birthDays[index];
    }

    public double getDeathDay(int index) {
        return deathDays[index];
    }

    public double getEnd(int index) {
        return ends[index];
    }

    public double getPositionX(int index) {
        return positionX[index];
    }

    public double getPositionZ(int index) {
        return positionZ[index];
    }
}

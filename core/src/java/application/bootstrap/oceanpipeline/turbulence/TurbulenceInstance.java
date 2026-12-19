package application.bootstrap.oceanpipeline.turbulence;

import application.bootstrap.oceanpipeline.OceanSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.curves.CurveUtility;

public class TurbulenceInstance extends InstancePackage {

    /*
     * One grid's ocean turbulence field: a baseline strength from local weather
     * plus nearby weather cells, blended by weighted mean. Rewritten by
     * TurbulenceManager each frame and mirrored into the grid's OceanData UBO,
     * where it is the weather term of the sea state.
     */

    // Baseline
    private float ambientStrength;

    // Cells
    private int cellCount;
    private float[] cellCenterX;
    private float[] cellCenterZ;
    private float[] cellRadius;
    private float[] cellWeight;
    private float[] cellStrength;

    // Internal \\

    @Override
    protected void create() {

        int capacity = OceanSetting.OCEAN_TURBULENCE_UBO_MAX_ENTRIES;

        // Cells
        this.cellCenterX = new float[capacity];
        this.cellCenterZ = new float[capacity];
        this.cellRadius = new float[capacity];
        this.cellWeight = new float[capacity];
        this.cellStrength = new float[capacity];
    }

    // Constructor \\

    public void constructor() {

        this.ambientStrength = 0f;
        this.cellCount = 0;
    }

    // Management \\

    public void beginField(float ambientStrength) {

        this.ambientStrength = ambientStrength;
        this.cellCount = 0;
    }

    public boolean addCell(float centerX, float centerZ, float radius, float weight, float strength) {

        if (cellCount >= cellCenterX.length)
            return false;

        cellCenterX[cellCount] = centerX;
        cellCenterZ[cellCount] = centerZ;
        cellRadius[cellCount] = radius;
        cellWeight[cellCount] = weight;
        cellStrength[cellCount] = strength;
        cellCount++;

        return true;
    }

    // Sample \\

    public float sampleStrength(float relativeX, float relativeZ) {

        float weightedStrength = ambientStrength;
        float totalWeight = 1f;

        for (int i = 0; i < cellCount; i++) {

            float dx = relativeX - cellCenterX[i];
            float dz = relativeZ - cellCenterZ[i];
            float t = 1f - (float) Math.sqrt(dx * dx + dz * dz) / cellRadius[i];

            if (t <= 0f)
                continue;

            float influence = CurveUtility.smoothstep(t) * cellWeight[i];

            weightedStrength += cellStrength[i] * influence;
            totalWeight += influence;
        }

        return weightedStrength / totalWeight;
    }

    // Accessible \\

    public float getAmbientStrength() {
        return ambientStrength;
    }

    public int getCellCount() {
        return cellCount;
    }

    public float getCellCenterX(int index) {
        return cellCenterX[index];
    }

    public float getCellCenterZ(int index) {
        return cellCenterZ[index];
    }

    public float getCellRadius(int index) {
        return cellRadius[index];
    }

    public float getCellWeight(int index) {
        return cellWeight[index];
    }

    public float getCellStrength(int index) {
        return cellStrength[index];
    }
}

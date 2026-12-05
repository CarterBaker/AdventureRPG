package application.bootstrap.progressionpipeline.profession;

import engine.root.StructPackage;

public class RequirementStruct extends StructPackage {

    /*
     * One condition a profession or a recipe is unlocked by: what it reads,
     * the trade, skill, deed or profession it names by ID when it names one,
     * the discovery path it names when it reads discoveries, and the range
     * the value read must lie in, both ends included.
     */

    // Condition
    private final RequirementKind kind;
    private final short targetID;
    private final String targetName;
    private final float min;
    private final float max;

    // Constructor \\

    public RequirementStruct(
            RequirementKind kind,
            short targetID,
            String targetName,
            float min,
            float max) {

        // Condition
        this.kind = kind;
        this.targetID = targetID;
        this.targetName = targetName;
        this.min = min;
        this.max = max;
    }

    // Accessible \\

    public boolean accepts(float value) {
        return value >= min && value <= max;
    }

    public RequirementKind getKind() {
        return kind;
    }

    public short getTargetID() {
        return targetID;
    }

    // The discovery path a DISCOVERED requirement counts under, null for every other kind
    public String getTargetName() {
        return targetName;
    }

    public float getMin() {
        return min;
    }

    public float getMax() {
        return max;
    }
}

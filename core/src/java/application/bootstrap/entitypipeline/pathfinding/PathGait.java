package application.bootstrap.entitypipeline.pathfinding;

public enum PathGait {

    /*
     * What a search over the ground is for, and so what stands in its way. One WALKING goes round furniture and trees,
     * one SQUEEZING past furniture, and up and down a bank too high for others, and one LOOKING for ground to stand on
     * goes past furniture as well but keeps in mind where it stands.
     */

    WALKING,
    SQUEEZING,
    LOOKING
}

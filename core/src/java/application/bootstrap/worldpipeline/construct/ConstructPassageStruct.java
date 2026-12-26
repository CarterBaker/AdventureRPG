package application.bootstrap.worldpipeline.construct;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.passage.PassageArchStruct;
import application.bootstrap.worldpipeline.passage.PassageCliffStruct;
import application.bootstrap.worldpipeline.passage.PassageLedgeStruct;
import application.bootstrap.worldpipeline.passage.PassageRoofStruct;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.passage.PassageTimberStruct;
import engine.root.StructPackage;

public class ConstructPassageStruct extends StructPackage {

    /*
     * The passage a passage construct cuts, built from its "passage" by ConstructBuilder: how wide its floor is,
     * how steeply it may run, how rough its walls are, how far apart further passages may leave it and the socket
     * rooms join its end through. It is either open to the sky, with cliffs and all that may stand along them, a
     * stream, natural arches, a ledge and timber, each null where it has none, or roofed under the ground.
     */

    // Floor
    private final LayoutRangeStruct widthBlocksLayoutRangeStruct;
    private final float maxGrade;
    private final float roughBlocks;

    // Exits
    private final int branchSpacingBlocks;
    private final String socket;

    // Open
    private final PassageCliffStruct passageCliffStruct;
    private final PassageStreamStruct passageStreamStruct;
    private final PassageArchStruct passageArchStruct;
    private final PassageLedgeStruct passageLedgeStruct;
    private final PassageTimberStruct passageTimberStruct;

    // Roofed
    private final PassageRoofStruct passageRoofStruct;

    // Constructor \\

    public ConstructPassageStruct(
            LayoutRangeStruct widthBlocksLayoutRangeStruct,
            float maxGrade,
            float roughBlocks,
            int branchSpacingBlocks,
            String socket,
            PassageCliffStruct passageCliffStruct,
            PassageStreamStruct passageStreamStruct,
            PassageArchStruct passageArchStruct,
            PassageLedgeStruct passageLedgeStruct,
            PassageTimberStruct passageTimberStruct,
            PassageRoofStruct passageRoofStruct) {

        // Floor
        this.widthBlocksLayoutRangeStruct = widthBlocksLayoutRangeStruct;
        this.maxGrade = maxGrade;
        this.roughBlocks = roughBlocks;

        // Exits
        this.branchSpacingBlocks = branchSpacingBlocks;
        this.socket = socket;

        // Open
        this.passageCliffStruct = passageCliffStruct;
        this.passageStreamStruct = passageStreamStruct;
        this.passageArchStruct = passageArchStruct;
        this.passageLedgeStruct = passageLedgeStruct;
        this.passageTimberStruct = passageTimberStruct;

        // Roofed
        this.passageRoofStruct = passageRoofStruct;
    }

    // Accessible \\

    public LayoutRangeStruct getWidthBlocks() {
        return widthBlocksLayoutRangeStruct;
    }

    public float getMaxGrade() {
        return maxGrade;
    }

    public float getRoughBlocks() {
        return roughBlocks;
    }

    public int getBranchSpacingBlocks() {
        return branchSpacingBlocks;
    }

    public String getSocket() {
        return socket;
    }

    public PassageCliffStruct getCliff() {
        return passageCliffStruct;
    }

    public PassageStreamStruct getStream() {
        return passageStreamStruct;
    }

    public PassageArchStruct getArches() {
        return passageArchStruct;
    }

    public PassageLedgeStruct getLedge() {
        return passageLedgeStruct;
    }

    public PassageTimberStruct getTimber() {
        return passageTimberStruct;
    }

    public PassageRoofStruct getRoof() {
        return passageRoofStruct;
    }

    public boolean isOpenToSky() {
        return passageCliffStruct != null;
    }
}

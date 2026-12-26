package application.bootstrap.rankpipeline.rank;

import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import engine.root.StructPackage;

public class RankTestStruct extends StructPackage {

    /*
     * One thing a rank asks of whoever seeks it, and what is said to be wanting while it is not met.
     */

    // Test
    private final RequirementStruct requirementStruct;
    private final String wanting;

    // Constructor \\

    public RankTestStruct(RequirementStruct requirementStruct, String wanting) {

        // Test
        this.requirementStruct = requirementStruct;
        this.wanting = wanting;
    }

    // Accessible \\

    public RequirementStruct getRequirement() {
        return requirementStruct;
    }

    public String getWanting() {
        return wanting;
    }
}

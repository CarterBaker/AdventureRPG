package application.bootstrap.progressionpipeline.profession;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class ProfessionData extends DataPackage {

    /*
     * Immutable profession definition loaded from ARPG. A starting profession can be chosen when a character is made;
     * any other is unlocked by meeting every requirement of any one of its groups. While active, it adds its stat
     * bonuses, multiplies how fast the trades it names are learned, and gives an NPC holding it the weights its
     * attribute points are spent by. A being taking it up for the first time starts its trades at least at the starting
     * values named, or at most where those are below zero. A title may replace the display name for a gender. Owned by
     * ProfessionHandle for the engine lifetime.
     */

    // Identity
    private final String professionName;
    private final short professionID;

    // Presentation
    private final String displayName;
    private final String description;
    private final short[] titleGenderIDs;
    private final String[] titles;
    private final short socialClassID;

    // Access
    private final boolean starting;
    private final RequirementGroupStruct[] requirementGroups;

    // Effects
    private final ValueMapStruct statBonusesValueMapStruct;
    private final ValueMapStruct tradeLearningValueMapStruct;
    private final ValueMapStruct startingTradesValueMapStruct;
    private final ValueMapStruct attributeWeightsValueMapStruct;

    // Constructor \\

    public ProfessionData(
            String professionName,
            short professionID,
            String displayName,
            String description,
            short[] titleGenderIDs,
            String[] titles,
            short socialClassID,
            boolean starting,
            RequirementGroupStruct[] requirementGroups,
            ValueMapStruct statBonusesValueMapStruct,
            ValueMapStruct tradeLearningValueMapStruct,
            ValueMapStruct startingTradesValueMapStruct,
            ValueMapStruct attributeWeightsValueMapStruct) {

        // Identity
        this.professionName = professionName;
        this.professionID = professionID;

        // Presentation
        this.displayName = displayName;
        this.description = description;
        this.titleGenderIDs = titleGenderIDs;
        this.titles = titles;
        this.socialClassID = socialClassID;

        // Access
        this.starting = starting;
        this.requirementGroups = requirementGroups;

        // Effects
        this.statBonusesValueMapStruct = statBonusesValueMapStruct;
        this.tradeLearningValueMapStruct = tradeLearningValueMapStruct;
        this.startingTradesValueMapStruct = startingTradesValueMapStruct;
        this.attributeWeightsValueMapStruct = attributeWeightsValueMapStruct;
    }

    // Accessible \\

    public String getProfessionName() {
        return professionName;
    }

    public short getProfessionID() {
        return professionID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getTitle(short genderID) {

        for (int i = 0; i < titleGenderIDs.length; i++)
            if (titleGenderIDs[i] == genderID)
                return titles[i];

        return displayName;
    }

    public boolean hasTitle(short genderID) {

        for (int i = 0; i < titleGenderIDs.length; i++)
            if (titleGenderIDs[i] == genderID)
                return true;

        return false;
    }

    public short getSocialClassID() {
        return socialClassID;
    }

    public boolean isStarting() {
        return starting;
    }

    public int getRequirementGroupCount() {
        return requirementGroups.length;
    }

    public RequirementGroupStruct getRequirementGroup(int index) {
        return requirementGroups[index];
    }

    public ValueMapStruct getStatBonuses() {
        return statBonusesValueMapStruct;
    }

    public ValueMapStruct getTradeLearning() {
        return tradeLearningValueMapStruct;
    }

    public ValueMapStruct getStartingTrades() {
        return startingTradesValueMapStruct;
    }

    public ValueMapStruct getAttributeWeights() {
        return attributeWeightsValueMapStruct;
    }
}

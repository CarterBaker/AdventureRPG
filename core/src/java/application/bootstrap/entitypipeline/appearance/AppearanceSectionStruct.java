package application.bootstrap.entitypipeline.appearance;

import engine.root.StructPackage;

public class AppearanceSectionStruct extends StructPackage {

    /*
     * One section of a creator tab: the name its header shows, how the
     * camera looks at the character when one of its options changes, null to
     * look as the tab does, and the options it lists, in order. A section with nothing to offer the character being
     * made is left out of the creator, header and all.
     */

    // Identity
    private final String sectionName;

    // View
    private final AppearanceViewStruct appearanceViewStruct;

    // Options
    private final AppearanceOptionStruct[] options;

    // Constructor \\

    public AppearanceSectionStruct(
            String sectionName,
            AppearanceViewStruct appearanceViewStruct,
            AppearanceOptionStruct[] options) {

        // Identity
        this.sectionName = sectionName;

        // View
        this.appearanceViewStruct = appearanceViewStruct;

        // Options
        this.options = options;
    }

    // Accessible \\

    public String getSectionName() {
        return sectionName;
    }

    public AppearanceViewStruct getView() {
        return appearanceViewStruct;
    }

    public int getOptionCount() {
        return options.length;
    }

    public AppearanceOptionStruct getOption(int index) {
        return options[index];
    }
}

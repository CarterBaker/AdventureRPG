package application.bootstrap.entitypipeline.appearance;

import engine.root.StructPackage;

public class AppearanceTabStruct extends StructPackage {

    /*
     * One tab of a race's character creator: the name its button shows, how
     * the camera looks at the character while it is open, and its sections, in
     * the order the race lists them.
     */

    // Identity
    private final String tabName;

    // View
    private final AppearanceViewStruct appearanceViewStruct;

    // Sections
    private final AppearanceSectionStruct[] sections;

    // Constructor \\

    public AppearanceTabStruct(
            String tabName,
            AppearanceViewStruct appearanceViewStruct,
            AppearanceSectionStruct[] sections) {

        // Identity
        this.tabName = tabName;

        // View
        this.appearanceViewStruct = appearanceViewStruct;

        // Sections
        this.sections = sections;
    }

    // Accessible \\

    public String getTabName() {
        return tabName;
    }

    public AppearanceViewStruct getView() {
        return appearanceViewStruct;
    }

    public int getSectionCount() {
        return sections.length;
    }

    public AppearanceSectionStruct getSection(int index) {
        return sections[index];
    }
}

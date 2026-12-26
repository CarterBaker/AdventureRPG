package application.bootstrap.menupipeline.menueventsmanager.menus.workshop;

import application.bootstrap.craftingpipeline.work.WorkKind;
import application.bootstrap.menupipeline.MenuSetting;

public enum WorkshopTab {

    /*
     * The three things a workshop station is opened for: making things, putting worn ones right, and taking things
     * apart for their materials.
     */

    MAKE(WorkKind.MAKE, MenuSetting.WORKSHOP_TAB_MAKE, MenuSetting.WORKSHOP_ACTION_MAKE),
    MEND(WorkKind.MEND, MenuSetting.WORKSHOP_TAB_MEND, MenuSetting.WORKSHOP_ACTION_MEND),
    PART(WorkKind.PART, MenuSetting.WORKSHOP_TAB_PART, MenuSetting.WORKSHOP_ACTION_PART);

    // Values
    public static final WorkshopTab[] VALUES = values();

    // Kind
    private final WorkKind workKind;

    // Text
    private final String title;
    private final String action;

    // Constructor \\

    WorkshopTab(WorkKind workKind, String title, String action) {

        // Kind
        this.workKind = workKind;

        // Text
        this.title = title;
        this.action = action;
    }

    // Accessible \\

    public WorkKind getWorkKind() {
        return workKind;
    }

    public String getTitle() {
        return title;
    }

    public String getAction() {
        return action;
    }
}

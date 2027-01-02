package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.menupipeline.MenuSetting;

public enum CreatorTab {

    /*
     * The kinds of page the character creator lists, in the order their tabs
     * are listed. First comes who the character is, its gender, race, origin
     * and profession, then the attribute points creation grants, the same for
     * every race. The look is the race's own: one tab per tab of its creator
     * layout, each titled and filled as the race lays it out.
     */

    BACKGROUND(MenuSetting.CREATOR_TAB_BACKGROUND),
    ATTRIBUTES(MenuSetting.CREATOR_TAB_ATTRIBUTES),
    LOOK(null);

    // Values
    public static final CreatorTab[] VALUES = values();

    // Internal
    private final String title;

    // Constructor \\

    CreatorTab(String title) {
        this.title = title;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }
}

package application.bootstrap.entitypipeline.appearance;

import application.bootstrap.entitypipeline.EntitySetting;

public enum AppearanceOptionKind {

    /*
     * What one entry of a race's creator layout offers the player: the race,
     * picked among the playable races, the gender, the build (height and
     * weight), the head's shape, one of the race's colors with its tones,
     * one of its amounts, one of its painted layers in the style it is
     * painted in with how far it shows, one feature with its variant, or
     * every slider of one group. A kind that names one of a set names it by
     * name (a feature by its slot's lower-case enum name), is offered only
     * while the race's "player" block holds it so (true unless it says
     * otherwise), and has a section of its own the layout gains when it
     * leaves an offered member out; the sliders name their group and keep
     * their own "player".
     */

    RACE(null, null),
    GENDER(null, null),
    BUILD(null, null),
    HEAD(null, null),
    COLOR(EntitySetting.APPEARANCE_PLAYER_COLORS, EntitySetting.APPEARANCE_CREATOR_SECTION_COLORS),
    DETAIL(EntitySetting.APPEARANCE_PLAYER_DETAILS, EntitySetting.APPEARANCE_CREATOR_SECTION_DETAILS),
    OVERLAY(EntitySetting.APPEARANCE_PLAYER_OVERLAYS, EntitySetting.APPEARANCE_CREATOR_SECTION_OVERLAYS),
    FEATURE(EntitySetting.APPEARANCE_PLAYER_FEATURES, EntitySetting.APPEARANCE_CREATOR_SECTION_FEATURES),
    SLIDERS(null, null);

    // Values
    public static final AppearanceOptionKind[] VALUES = values();

    // Internal
    private final String flagBlock;
    private final String leftoverSection;

    // Constructor \\

    AppearanceOptionKind(String flagBlock, String leftoverSection) {

        this.flagBlock = flagBlock;
        this.leftoverSection = leftoverSection;
    }

    // Accessible \\

    public boolean isFlagged() {
        return flagBlock != null;
    }

    public String getFlagBlock() {
        return flagBlock;
    }

    public String getLeftoverSection() {
        return leftoverSection;
    }
}

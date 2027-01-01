package editor.bootstrap.worldeditorpipeline.worldeditor;

import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;

public enum WorldMapLayer {

    /*
     * The World Map's layers, bottom first, as the Layers tab stacks them: on a globe the Stars, the Sun and the Moon
     * behind the world and the Kingdoms in the colors of their banners, then Day And Night, the shared darkness laid
     * over the night side, Weather, the shared cloud and rain over the land, on a globe its Atmosphere, and Player, the
     * arrow marking the character. Each is shown or hidden by its eye, the overlays hidden and the character and the
     * space layers shown when the map opens; the space layers (GlobeSpaceRenderSystem) and the Kingdoms are listed only
     * on a globe.
     */

    STARS(WorldEditorSetting.GLOBE_SPACE_LAYER_STARS, true, true),
    SUN(WorldEditorSetting.GLOBE_SPACE_LAYER_SUN, true, true),
    MOON(WorldEditorSetting.GLOBE_SPACE_LAYER_MOON, true, true),
    KINGDOMS(WorldEditorSetting.WORLD_MAP_LAYER_KINGDOMS, false, true),
    DAY_NIGHT(WorldEditorSetting.WORLD_MAP_LAYER_DAY_NIGHT, false, false),
    WEATHER(WorldEditorSetting.WORLD_MAP_LAYER_WEATHER, false, false),
    ATMOSPHERE(WorldEditorSetting.GLOBE_SPACE_LAYER_ATMOSPHERE, true, true),
    PLAYER(WorldEditorSetting.WORLD_MAP_LAYER_PLAYER, true, false);

    // Values
    public static final WorldMapLayer[] VALUES = values();

    // Internal
    private final String label;
    private final boolean shownByDefault;
    private final boolean globe;

    // Constructor \\

    WorldMapLayer(String label, boolean shownByDefault, boolean globe) {

        this.label = label;
        this.shownByDefault = shownByDefault;
        this.globe = globe;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public boolean isShownByDefault() {
        return shownByDefault;
    }

    public boolean isOnGlobe() {
        return globe;
    }
}

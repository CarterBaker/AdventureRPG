package editor.runtime.worldmap.layer;

import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.runtime.worldmap.WorldMapSetting;

public enum WorldMapLayer {

    /*
     * The World Map's layers, bottom first, as the Layers tab stacks them:
     * on a globe the Stars, the Sun and the Moon behind the world, then
     * Day And Night, the shared darkness laid over the night side, Weather,
     * the shared cloud and rain over the land, on a globe its Atmosphere, and
     * Player, the arrow marking the character. Each is shown or hidden by its
     * eye, the overlays hidden and the character and the space layers shown
     * when the map opens; the space layers (GlobeSpaceRenderSystem) are
     * listed only on a globe.
     */

    STARS(WorldEditorSetting.GLOBE_SPACE_LAYER_STARS, true, true),
    SUN(WorldEditorSetting.GLOBE_SPACE_LAYER_SUN, true, true),
    MOON(WorldEditorSetting.GLOBE_SPACE_LAYER_MOON, true, true),
    DAY_NIGHT(WorldMapSetting.LAYER_DAY_NIGHT, false, false),
    WEATHER(WorldMapSetting.LAYER_WEATHER, false, false),
    ATMOSPHERE(WorldEditorSetting.GLOBE_SPACE_LAYER_ATMOSPHERE, true, true),
    PLAYER(WorldMapSetting.LAYER_PLAYER, true, false);

    // Values
    public static final WorldMapLayer[] VALUES = values();

    // Internal
    private final String label;
    private final boolean shownByDefault;
    private final boolean space;

    // Constructor \\

    WorldMapLayer(String label, boolean shownByDefault, boolean space) {
        this.label = label;
        this.shownByDefault = shownByDefault;
        this.space = space;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public boolean isShownByDefault() {
        return shownByDefault;
    }

    // True for a layer of the world in space around a globe, listed only on a globe
    public boolean isSpace() {
        return space;
    }
}

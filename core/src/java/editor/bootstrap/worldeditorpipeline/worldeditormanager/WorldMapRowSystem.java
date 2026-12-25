package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMapRowSystem extends SystemPackage implements PropertyRowSource {

    /*
     * Lists the world map's own settings in the Properties tab: whether its view stays on the player.
     */

    // Internal
    private WorldMapViewSystem worldMapViewSystem;

    // Internal \\

    @Override
    protected void get() {
        this.worldMapViewSystem = get(WorldMapViewSystem.class);
    }

    // Rows \\

    @Override
    public int getRowRevision() {
        return worldMapViewSystem.isFollowing() ? 1 : 0;
    }

    @Override
    public String getRowTitle() {
        return WorldEditorSetting.WORLD_MAP_ROWS_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        rows.add(CharacterViewRowStruct.choice(
                WorldEditorSetting.WORLD_MAP_KEY_FOLLOW,
                WorldEditorSetting.WORLD_MAP_LABEL_FOLLOW,
                worldMapViewSystem.isFollowing()
                        ? WorldEditorSetting.WORLD_MAP_FOLLOW_ON
                        : WorldEditorSetting.WORLD_MAP_FOLLOW_OFF));
    }

    @Override
    public void stepRow(String key, int steps) {
        worldMapViewSystem.toggleFollow();
    }

    @Override
    public String getRowText(String key) {
        return "";
    }

    @Override
    public boolean isRowTextValid(String key, String text) {
        return false;
    }

    @Override
    public void setRowText(String key, String text) {
        throwException("The world map has no value to type: \"" + key + "\"");
    }
}

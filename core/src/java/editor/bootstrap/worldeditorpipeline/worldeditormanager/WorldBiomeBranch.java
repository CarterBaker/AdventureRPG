package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.BranchPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class WorldBiomeBranch extends BranchPackage {

    /*
     * Carries biome edits from the Info Panel into the engine as they are
     * made, saved or not: an edited, created or reverted biome is rebuilt
     * live and a deleted one retired from the world map, so every map view
     * and window updates at once. An edit the engine refuses leaves the biome
     * as it was and reports why, in the world editor's status and the log.
     * Biome selection runs both ways: a biome chosen in the world editor or
     * clicked on a map is selected in the hierarchy, and a biome selected
     * there becomes the world editor's brush when it paints the world. The
     * biomes a world paints with are its own list (the world's biomes field),
     * the palette taken again whenever the world's entry changes. A biome a
     * delete replaces in a world's list is replaced on its image as well.
     */

    // Internal
    private InfoManager infoManager;
    private BiomeManager biomeManager;
    private WorldEditorManager worldEditorManager;

    // Scratch
    private BiomeBlendStruct biomeBlendStruct;

    // Internal \\

    @Override
    protected void create() {
        this.biomeBlendStruct = new BiomeBlendStruct();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_BIOMES, this::rebuildBiome);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_BIOMES, this::retireBiome);
        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_BIOMES,
                entry -> worldEditorManager.applyBiomeSelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_PLANETS, entry -> worldEditorManager.invalidatePalette());
        infoManager.addReplaceListener(InfoSetting.INFO_SCHEMA_PLANETS, this::replaceWorldBiome);
    }

    // Delete \\

    private void replaceWorldBiome(InfoLinkStruct infoLinkStruct, String replacementName) {

        if (!infoLinkStruct.getTargetName().equals(InfoSetting.INFO_SCHEMA_BIOMES)
                || !biomeManager.hasBiome(infoLinkStruct.getName()) || !biomeManager.hasBiome(replacementName))
            return;

        worldEditorManager.replaceMapColor(
                infoLinkStruct.getEntryName(),
                biomeManager.getMapColor(biomeManager.getBiomeHandleFromBiomeName(infoLinkStruct.getName())),
                biomeManager.getMapColor(biomeManager.getBiomeHandleFromBiomeName(replacementName)));
    }

    // Palette \\

    void collectWorldBiomes(WorldHandle worldHandle, ObjectOpenHashSet<String> outNames) {

        outNames.clear();

        if (worldHandle == null)
            return;

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_PLANETS, worldHandle.getWorldName(), worldHandle.getWorldName());

        if (infoEntryStruct == null
                || !ArpgUtility.hasArray(infoEntryStruct.getArpg(), WorldEditorSetting.WORLD_EDITOR_KEY_BIOMES))
            return;

        ArpgArrayStruct biomesArpg = infoEntryStruct.getArpg().getAsArray(WorldEditorSetting.WORLD_EDITOR_KEY_BIOMES);

        for (int i = 0; i < biomesArpg.size(); i++)
            outNames.add(biomesArpg.get(i).getAsString());
    }

    void showInHierarchy(String biomeName) {
        if (!infoManager.isSelected(InfoSetting.INFO_SCHEMA_BIOMES, biomeName))
            selectInHierarchy(biomeName);
    }

    // Selection \\

    void selectInHierarchy(String biomeName) {
        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_BIOMES, biomeName, biomeName);
    }

    void selectBiomeAt(WorldHandle worldHandle, double worldX, double worldZ) {

        biomeManager.sampleBiomeField(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle, worldX),
                WorldWrapUtility.wrapBlockZ(worldHandle, worldZ),
                biomeBlendStruct);

        selectInHierarchy(biomeBlendStruct.getDominantBiome().getBiomeName());
    }

    // Live Edit \\

    private void rebuildBiome(InfoEntryStruct infoEntryStruct) {
        try {
            biomeManager.rebuildBiome(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
            worldEditorManager.setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_BIOME_LIVE + infoEntryStruct.getEntryName());
        } catch (InternalException e) {
            refuse(e);
        }
    }

    private void retireBiome(InfoEntryStruct infoEntryStruct) {
        try {
            biomeManager.retireBiome(infoEntryStruct.getEntryName());
            worldEditorManager.setStatusMessage(
                    WorldEditorSetting.WORLD_EDITOR_MESSAGE_BIOME_RETIRED + infoEntryStruct.getEntryName());
        } catch (InternalException e) {
            refuse(e);
        }
    }

    private void refuse(InternalException e) {

        errorLog(e.getMessage());
        worldEditorManager.setStatusMessage(WorldEditorSetting.WORLD_EDITOR_MESSAGE_BIOME_REFUSED + e.getMessage());
    }
}

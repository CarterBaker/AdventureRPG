package editor.bootstrap.biomeplannerpipeline.biomeplannermanager;

import java.util.Arrays;
import java.util.Objects;

import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomePlannerManager extends ManagerPackage {

    /*
     * Owns the biome planner's grid and the palette the Biome Planner and
     * Biome Viewer share: every biome a map can paint, by name, the one
     * chosen being the Hierarchy's selection both ways. The grid is a square
     * of cells, each standing for a patch of world, whose centre is always
     * the chosen biome. A cell painted with a biome keeps it; every other
     * cell follows the centre, so a fresh grid is the chosen biome alone,
     * filling the world to show how it spawns, and painting the cells around
     * it shows how it meets its neighbours. Whenever the choice, a painted
     * cell or any biome changes, the grid is laid again on its world through
     * BiomeWorldBranch, which the Biome Viewer flies over; a painted cell
     * whose biome is gone follows the centre again.
     */

    // Internal
    private InfoManager infoManager;
    private WorldEditorManager worldEditorManager;
    private BiomeManager biomeManager;
    private BiomeWorldBranch biomeWorldBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private ObjectArrayList<WorldBiomeEntryStruct> palette;
    private ObjectArrayList<String> paintedNames;
    private IntArrayList paintedColors;
    private String chosenBiomeName;
    private int paletteBiomeRevision;
    private int paletteRevision;

    // Grid
    private String[] cellBiomeNames;
    private int[] cellColors;
    private String shownCentreName;
    private int shownBiomeRevision;
    private int shownPaletteRevision;

    // Status
    private String statusMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        int cells = BiomePlannerSetting.BIOME_PLANNER_GRID_SIDE * BiomePlannerSetting.BIOME_PLANNER_GRID_SIDE;

        // Internal
        this.biomeWorldBranch = create(BiomeWorldBranch.class);

        // Palette
        this.palette = new ObjectArrayList<>();
        this.paintedNames = new ObjectArrayList<>();
        this.paintedColors = new IntArrayList();
        this.paletteBiomeRevision = EngineSetting.INDEX_NOT_FOUND;

        // Grid
        this.cellBiomeNames = new String[cells];
        this.cellColors = new int[cells];
        this.shownBiomeRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownPaletteRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {
        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_BIOMES, entry -> applyChoice(entry.getEntryName()));
    }

    // Update \\

    @Override
    protected void update() {

        syncPalette();

        int biomeRevision = biomeManager.getRevision();

        if (Objects.equals(chosenBiomeName, shownCentreName) && biomeRevision == shownBiomeRevision
                && paletteRevision == shownPaletteRevision)
            return;

        this.shownCentreName = chosenBiomeName;
        this.shownBiomeRevision = biomeRevision;
        this.shownPaletteRevision = paletteRevision;
        layGrid();
    }

    // Palette \\

    private void syncPalette() {

        int biomeRevision = biomeManager.getRevision();

        if (biomeRevision == paletteBiomeRevision)
            return;

        this.paletteBiomeRevision = biomeRevision;
        biomeManager.collectPaintedBiomes(paintedNames, paintedColors);
        palette.clear();

        for (int i = 0; i < paintedNames.size(); i++)
            palette.add(new WorldBiomeEntryStruct(
                    paintedNames.get(i),
                    biomeManager.getDisplayName(biomeManager.getBiomeHandleFromBiomeName(paintedNames.get(i))),
                    paintedColors.getInt(i)));

        palette.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getDisplayName(), b.getDisplayName()));

        if (findEntry(chosenBiomeName) == null)
            this.chosenBiomeName = findEntry(worldEditorManager.getSelectedBiomeName()) != null
                    ? worldEditorManager.getSelectedBiomeName()
                    : palette.isEmpty() ? null : palette.get(0).getBiomeName();

        paletteRevision++;
    }

    private WorldBiomeEntryStruct findEntry(String biomeName) {

        if (biomeName == null)
            return null;

        for (int i = 0; i < palette.size(); i++)
            if (palette.get(i).getBiomeName().equals(biomeName))
                return palette.get(i);

        return null;
    }

    public void chooseBiome(String biomeName) {
        if (findEntry(biomeName) != null)
            infoManager.selectEntry(InfoSetting.INFO_SCHEMA_BIOMES, biomeName, biomeName);
    }

    public void showChosenBiome() {
        if (chosenBiomeName != null && !infoManager.isSelected(InfoSetting.INFO_SCHEMA_BIOMES, chosenBiomeName))
            infoManager.selectEntry(InfoSetting.INFO_SCHEMA_BIOMES, chosenBiomeName, chosenBiomeName);
    }

    private void applyChoice(String biomeName) {

        syncPalette();

        if (findEntry(biomeName) == null || biomeName.equals(chosenBiomeName))
            return;

        this.chosenBiomeName = biomeName;
        paletteRevision++;
    }

    // Grid \\

    public void paintCell(int cell) {

        if (cell < 0 || cell >= cellBiomeNames.length)
            return;

        if (cell == getCentreCell()) {
            setStatusMessage(BiomePlannerSetting.BIOME_PLANNER_MESSAGE_CENTRE);
            return;
        }

        cellBiomeNames[cell] = chosenBiomeName;
        setStatusMessage(BiomePlannerSetting.BIOME_PLANNER_MESSAGE_PAINTED + getBiomeDisplayName(cellBiomeNames[cell]));
        layGrid();
    }

    public void resetGrid() {

        Arrays.fill(cellBiomeNames, null);
        setStatusMessage(BiomePlannerSetting.BIOME_PLANNER_MESSAGE_RESET);
        layGrid();
    }

    private void layGrid() {

        for (int cell = 0; cell < cellBiomeNames.length; cell++) {

            if (cellBiomeNames[cell] != null && findEntry(cellBiomeNames[cell]) == null)
                cellBiomeNames[cell] = null;

            int mapColor = getCellMapColor(cell);

            cellColors[cell] = mapColor != EngineSetting.INDEX_NOT_FOUND
                    ? worldEditorManager.toImageColor(mapColor)
                    : BiomePlannerSetting.BIOME_PLANNER_EMPTY_COLOR;
        }

        biomeWorldBranch.paint(cellColors);
        notifyChanged();
    }

    // Biomes \\

    public boolean focusCentre() {

        if (chosenBiomeName == null)
            return false;

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_BIOMES, chosenBiomeName, chosenBiomeName);

        return true;
    }

    private String getBiomeDisplayName(String biomeName) {

        WorldBiomeEntryStruct worldBiomeEntryStruct = findEntry(biomeName);

        return worldBiomeEntryStruct != null
                ? worldBiomeEntryStruct.getDisplayName()
                : WorldEditorSetting.WORLD_EDITOR_STATUS_NO_BIOME;
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    // Accessible \\

    public String getCellBiomeName(int cell) {
        return cellBiomeNames[cell] != null ? cellBiomeNames[cell] : chosenBiomeName;
    }

    public boolean isCellPainted(int cell) {
        return cellBiomeNames[cell] != null;
    }

    public int getCellMapColor(int cell) {

        WorldBiomeEntryStruct worldBiomeEntryStruct = findEntry(getCellBiomeName(cell));

        return worldBiomeEntryStruct != null ? worldBiomeEntryStruct.getMapColor() : EngineSetting.INDEX_NOT_FOUND;
    }

    public int getCellCount() {
        return cellBiomeNames.length;
    }

    public int getCentreCell() {
        return cellBiomeNames.length / EngineSetting.HALVES_PER_WHOLE;
    }

    public WorldHandle getWorldHandle() {
        return biomeWorldBranch.getWorldHandle();
    }

    public String getStatusText() {

        String centre = BiomePlannerSetting.BIOME_PLANNER_STATUS_CENTRE + getBiomeDisplayName(chosenBiomeName);

        return statusMessage != null
                ? centre + WorldEditorSetting.WORLD_EDITOR_STATUS_SEPARATOR + statusMessage
                : centre;
    }

    public ObjectArrayList<WorldBiomeEntryStruct> getPalette() {
        return palette;
    }

    public String getChosenBiomeName() {
        return chosenBiomeName;
    }

    public int getPaletteRevision() {
        return paletteRevision;
    }

    public int getRevision() {
        return revision;
    }
}

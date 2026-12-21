package application.bootstrap.worldpipeline.cavebiome;

import application.bootstrap.worldpipeline.biome.BiomeCoveringStruct;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CaveBiomeData extends DataPackage {

    /*
     * Persistent cave biome record: registry and display names, the rock it
     * lines its caves with and how deep that lining runs into the walls, the
     * blocks its floors, ceilings and still water beds are made of, the
     * coverings it lays over floors, walls and ceilings, the stalactites and
     * stalagmites it grows and the mineral veins threading its rock. A null
     * covering lays none.
     */

    // Identity
    private final String caveBiomeName;
    private final String displayName;
    private final short caveBiomeID;

    // Block
    private final String rockBlockName;
    private final String floorBlockName;
    private final String ceilingBlockName;
    private final String bedBlockName;
    private final int shellBlocks;

    // Coverings
    private final BiomeCoveringStruct floorBiomeCoveringStruct;
    private final BiomeCoveringStruct wallBiomeCoveringStruct;
    private final BiomeCoveringStruct ceilingBiomeCoveringStruct;

    // Cave
    private final CaveSpeleothemStruct caveSpeleothemStruct;
    private final ObjectArrayList<BiomeVeinStruct> veins;

    public CaveBiomeData(
            String caveBiomeName,
            String displayName,
            short caveBiomeID,
            String rockBlockName,
            String floorBlockName,
            String ceilingBlockName,
            String bedBlockName,
            int shellBlocks,
            BiomeCoveringStruct floorBiomeCoveringStruct,
            BiomeCoveringStruct wallBiomeCoveringStruct,
            BiomeCoveringStruct ceilingBiomeCoveringStruct,
            CaveSpeleothemStruct caveSpeleothemStruct,
            ObjectArrayList<BiomeVeinStruct> veins) {

        this.caveBiomeName = caveBiomeName;
        this.displayName = displayName;
        this.caveBiomeID = caveBiomeID;

        this.rockBlockName = rockBlockName;
        this.floorBlockName = floorBlockName;
        this.ceilingBlockName = ceilingBlockName;
        this.bedBlockName = bedBlockName;
        this.shellBlocks = shellBlocks;

        this.floorBiomeCoveringStruct = floorBiomeCoveringStruct;
        this.wallBiomeCoveringStruct = wallBiomeCoveringStruct;
        this.ceilingBiomeCoveringStruct = ceilingBiomeCoveringStruct;

        this.caveSpeleothemStruct = caveSpeleothemStruct;
        this.veins = veins;
    }

    // Accessible \\

    public String getCaveBiomeName() {
        return caveBiomeName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public short getCaveBiomeID() {
        return caveBiomeID;
    }

    public String getRockBlockName() {
        return rockBlockName;
    }

    public String getFloorBlockName() {
        return floorBlockName;
    }

    public String getCeilingBlockName() {
        return ceilingBlockName;
    }

    public String getBedBlockName() {
        return bedBlockName;
    }

    public int getShellBlocks() {
        return shellBlocks;
    }

    public BiomeCoveringStruct getFloorCovering() {
        return floorBiomeCoveringStruct;
    }

    public BiomeCoveringStruct getWallCovering() {
        return wallBiomeCoveringStruct;
    }

    public BiomeCoveringStruct getCeilingCovering() {
        return ceilingBiomeCoveringStruct;
    }

    public CaveSpeleothemStruct getSpeleothems() {
        return caveSpeleothemStruct;
    }

    public ObjectArrayList<BiomeVeinStruct> getVeins() {
        return veins;
    }
}

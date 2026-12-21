package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.LatticePointStruct;
import engine.root.StructPackage;

class CaveFrameStruct extends StructPackage {

    /*
     * Where cave density is read from: a filled cave lattice, its size, the
     * world height of its first row and where its first point sits within the
     * frame's own horizontal coordinates, plus the underground lakes reaching
     * the frame in those same coordinates. A chunk's frame is the chunk
     * itself; a single column's frame starts at the lattice point at or below
     * it. A lattice read resolves its cell once into the frame's lattice point,
     * and CaveCarveBranch copies the whole frame into a density field for the
     * CaveDensity kernel.
     */

    // Lattice
    float[] lattice;
    int side;
    int rows;
    int originY;
    float latticeOffsetX;
    float latticeOffsetZ;
    final LatticePointStruct latticePointStruct;

    // Lakes
    final CaveLakeSiteStruct[] lakeSites;
    int lakeSiteCount;

    // Constructor \\

    CaveFrameStruct() {

        this.latticePointStruct = new LatticePointStruct();
        this.lakeSites = new CaveLakeSiteStruct[WorldSetting.CAVE_LAKE_SITE_MAX];

        for (int i = 0; i < lakeSites.length; i++)
            this.lakeSites[i] = new CaveLakeSiteStruct();
    }

    // Accessible \\

    void setLattice(float[] lattice, int side, int rows, int originY, float latticeOffsetX, float latticeOffsetZ) {

        this.lattice = lattice;
        this.side = side;
        this.rows = rows;
        this.originY = originY;
        this.latticeOffsetX = latticeOffsetX;
        this.latticeOffsetZ = latticeOffsetZ;
    }

    CaveLakeSiteStruct addLakeSite() {

        if (lakeSiteCount >= lakeSites.length)
            return null;

        return lakeSites[lakeSiteCount++];
    }

    void clearLakeSites() {
        lakeSiteCount = 0;
    }
}

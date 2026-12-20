package application.bootstrap.worldpipeline.layout;

import engine.root.StructPackage;

public class LayoutDungeonStruct extends StructPackage {

    /*
     * The formula a dungeon layout grows by, each piece a partial construct
     * drawn by tag: the start it is entered through, stood on the ground at
     * its site, the role every later piece is drawn for, how many of those it
     * joins on, the share of a piece's exits past its first it follows, so
     * the dungeon branches, and the end piece set at its deepest open exit
     * and the cap piece closing every exit left open, each empty for none.
     */

    // Roles
    private final String startRole;
    private final String pieceRole;
    private final String endRole;
    private final String capRole;

    // Growth
    private final LayoutRangeStruct piecesLayoutRangeStruct;
    private final float branchChance;

    // Constructor \\

    public LayoutDungeonStruct(
            String startRole,
            String pieceRole,
            String endRole,
            String capRole,
            LayoutRangeStruct piecesLayoutRangeStruct,
            float branchChance) {

        // Roles
        this.startRole = startRole;
        this.pieceRole = pieceRole;
        this.endRole = endRole;
        this.capRole = capRole;

        // Growth
        this.piecesLayoutRangeStruct = piecesLayoutRangeStruct;
        this.branchChance = branchChance;
    }

    // Accessible \\

    public String getStartRole() {
        return startRole;
    }

    public String getPieceRole() {
        return pieceRole;
    }

    public String getEndRole() {
        return endRole;
    }

    public boolean hasEnd() {
        return !endRole.isEmpty();
    }

    public String getCapRole() {
        return capRole;
    }

    public boolean hasCap() {
        return !capRole.isEmpty();
    }

    public LayoutRangeStruct getPieces() {
        return piecesLayoutRangeStruct;
    }

    public float getBranchChance() {
        return branchChance;
    }
}

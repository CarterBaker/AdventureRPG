package application.bootstrap.worldpipeline.constructdraft;

import application.bootstrap.worldpipeline.construct.ConstructRoofKind;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

public class ConstructDraftRoofStruct extends StructPackage {

    /*
     * One roof drawn over a storey: its kind, its pitch in octants risen for
     * every octant it runs, the quarter turn its ridge lies at and the packed
     * cells it covers (u in the low bits, v above).
     */

    // Roof
    private final ConstructRoofKind kind;
    private final float pitch;
    private final int turn;
    private final IntOpenHashSet cells;

    // Constructor \\

    public ConstructDraftRoofStruct(ConstructRoofKind kind, float pitch, int turn) {

        this.kind = kind;
        this.pitch = pitch;
        this.turn = turn;
        this.cells = new IntOpenHashSet();
    }

    public ConstructDraftRoofStruct copy() {

        ConstructDraftRoofStruct constructDraftRoofStruct = new ConstructDraftRoofStruct(kind, pitch, turn);

        constructDraftRoofStruct.cells.addAll(cells);

        return constructDraftRoofStruct;
    }

    // Accessible \\

    public ConstructRoofKind getKind() {
        return kind;
    }

    public float getPitch() {
        return pitch;
    }

    public int getTurn() {
        return turn;
    }

    public IntOpenHashSet getCells() {
        return cells;
    }
}

package application.bootstrap.worldpipeline.layout;

public enum LayoutProduct {

    /*
     * What a layout's steps leave behind for the steps after them: a centre construct standing, streets laid, streets
     * running out from the heart, the exits roads and trails leave by, a dungeon's first piece, and the places its
     * passages leave for constructs to stand. Each part names what it needs from the steps before it and what it gives,
     * one bit to a product by its ordinal, and a layout whose step needs what no step before it gives fails to load.
     */

    CENTER,
    STREETS,
    SPOKES,
    EXITS,
    DUNGEON,
    STANDS;

    // Accessible \\

    public int getBit() {
        return 1 << ordinal();
    }
}

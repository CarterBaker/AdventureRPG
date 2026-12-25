package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class ConstructTagStruct extends StructPackage {

    /*
     * Every construct of one type carrying one tag, pooled by the architecture building it. An architecture one of
     * them names draws from those naming it and those naming none, any other architecture only from those naming none,
     * and a draw with no architecture from them all. A pool nothing occurs in is null. ConstructManager builds one per
     * type and tag each time the palette changes, so a layout asking for a role draws only what occurs in its
     * architecture.
     */

    // Pools
    private final ConstructPoolStruct wholeConstructPoolStruct;
    private final Short2ObjectOpenHashMap<ConstructPoolStruct> architectureID2Pool;

    // Constructor \\

    public ConstructTagStruct(
            ConstructPoolStruct wholeConstructPoolStruct,
            Short2ObjectOpenHashMap<ConstructPoolStruct> architectureID2Pool) {

        // Pools
        this.wholeConstructPoolStruct = wholeConstructPoolStruct;
        this.architectureID2Pool = architectureID2Pool;
    }

    // Accessible \\

    public ConstructPoolStruct getWholePool() {
        return wholeConstructPoolStruct;
    }

    public ConstructPoolStruct getPool(short architectureID) {
        return architectureID2Pool.get(architectureID);
    }
}

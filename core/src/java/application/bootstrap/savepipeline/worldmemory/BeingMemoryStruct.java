package application.bootstrap.savepipeline.worldmemory;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class BeingMemoryStruct extends StructPackage {

    /*
     * What play changed in one being, laid over what code derives of it each
     * time it comes into the world: its regard for every other being it has
     * one for, and the name it calls each other being that asked to be called
     * by one, both by the other's identity.
     */

    private final Long2FloatOpenHashMap identity2Regard;
    private final Long2ObjectOpenHashMap<String> identity2CalledName;

    public BeingMemoryStruct() {
        this.identity2Regard = new Long2FloatOpenHashMap();
        this.identity2CalledName = new Long2ObjectOpenHashMap<>();
    }

    // True when play changed nothing in the being
    public boolean isEmpty() {
        return identity2Regard.isEmpty() && identity2CalledName.isEmpty();
    }

    public Long2FloatOpenHashMap getRegards() {
        return identity2Regard;
    }

    public Long2ObjectOpenHashMap<String> getCalledNames() {
        return identity2CalledName;
    }
}

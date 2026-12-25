package application.bootstrap.worldpipeline.worlditem;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemCompositeInstance extends InstancePackage {

    /*
     * Every placed item drawn with one mesh in one material: the material, the buffer their instances lie in, and
     * beside each instance the item it belongs to and which of its meshes this is, so taking one out tells the item
     * whose instance filled its slot where it went. Owned by WorldItemRenderSystem.
     */

    // Material
    private MaterialInstance materialInstance;
    private CompositeBufferInstance compositeBufferInstance;

    // Slots
    private ObjectArrayList<WorldItemInstance> slot2WorldItemInstance;
    private IntArrayList slot2MeshIndex;

    // Constructor \\

    public void constructor(MaterialInstance materialInstance, CompositeBufferInstance compositeBufferInstance) {

        // Material
        this.materialInstance = materialInstance;
        this.compositeBufferInstance = compositeBufferInstance;

        // Slots
        this.slot2WorldItemInstance = new ObjectArrayList<>();
        this.slot2MeshIndex = new IntArrayList();
    }

    // Slots \\

    public void add(WorldItemInstance worldItemInstance, int meshIndex, float[] instanceData) {

        worldItemInstance.setComposite(meshIndex, this);
        worldItemInstance.setSlot(meshIndex, compositeBufferInstance.addInstance(instanceData));
        slot2WorldItemInstance.add(worldItemInstance);
        slot2MeshIndex.add(meshIndex);
    }

    public void remove(WorldItemInstance worldItemInstance, int meshIndex) {

        int slot = worldItemInstance.getSlot(meshIndex);
        int last = compositeBufferInstance.removeInstance(slot);
        WorldItemInstance lastWorldItemInstance = slot2WorldItemInstance.remove(last);
        int lastMeshIndex = slot2MeshIndex.removeInt(last);

        worldItemInstance.setComposite(meshIndex, null);

        if (slot == last)
            return;

        lastWorldItemInstance.setSlot(lastMeshIndex, slot);
        slot2WorldItemInstance.set(slot, lastWorldItemInstance);
        slot2MeshIndex.set(slot, lastMeshIndex);
    }

    // Accessible \\

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public CompositeBufferInstance getCompositeBuffer() {
        return compositeBufferInstance;
    }
}

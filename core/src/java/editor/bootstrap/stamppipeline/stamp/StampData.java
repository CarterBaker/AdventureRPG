package editor.bootstrap.stamppipeline.stamp;

import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.stamppipeline.util.StampCategory;
import engine.root.DataPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.vectors.Vector3;

public class StampData extends DataPackage {

    /*
     * Immutable definition of one stamp, a body part a character is built
     * from: its name, which is its file's path, and its registry ID; the name
     * it is listed by and its kind; its own rig, the host placeholder first
     * and the stamp's bones under it, with the bones' and layers' entries as
     * the file holds them, to be written into a character's rig when the part
     * joins it; the partial animations it brings, by the clip each joins,
     * keyed on its own bones; its skinned mesh on that rig, in the stamp's
     * own space; the
     * plug it joins a host by, null for a root part placed alone; the
     * sockets other parts may join it at; how a fur stamp lays its card,
     * null for any other; and the bounds of its mesh.
     */

    // Identity
    private final String stampName;
    private final int stampID;
    private final String displayName;
    private final StampCategory category;

    // Rig
    private final RigHandle rigHandle;
    private final ArpgArrayStruct bonesArpg;
    private final ArpgArrayStruct partsArpg;

    // Animations
    private final ArpgObjectStruct animationsArpg;

    // Mesh
    private final RiggedMeshStruct riggedMeshStruct;
    private final Vector3 boundsMin;
    private final Vector3 boundsMax;

    // Sockets
    private final StampSocketStruct plugStampSocketStruct;
    private final StampSocketStruct[] sockets;

    // Fur
    private final StampFurStruct stampFurStruct;

    // Constructor \\

    public StampData(
            String stampName,
            int stampID,
            String displayName,
            StampCategory category,
            RigHandle rigHandle,
            ArpgArrayStruct bonesArpg,
            ArpgArrayStruct partsArpg,
            ArpgObjectStruct animationsArpg,
            RiggedMeshStruct riggedMeshStruct,
            StampSocketStruct plugStampSocketStruct,
            StampSocketStruct[] sockets,
            StampFurStruct stampFurStruct) {

        // Identity
        this.stampName = stampName;
        this.stampID = stampID;
        this.displayName = displayName;
        this.category = category;

        // Rig
        this.rigHandle = rigHandle;
        this.bonesArpg = bonesArpg;
        this.partsArpg = partsArpg;

        // Animations
        this.animationsArpg = animationsArpg;

        // Mesh
        this.riggedMeshStruct = riggedMeshStruct;
        this.boundsMin = new Vector3();
        this.boundsMax = new Vector3();
        resolveBounds();

        // Sockets
        this.plugStampSocketStruct = plugStampSocketStruct;
        this.sockets = sockets;

        // Fur
        this.stampFurStruct = stampFurStruct;
    }

    private void resolveBounds() {

        if (riggedMeshStruct.getVertexCount() == 0)
            return;

        boundsMin.set(riggedMeshStruct.getX(0), riggedMeshStruct.getY(0), riggedMeshStruct.getZ(0));
        boundsMax.set(boundsMin);

        for (int v = 1; v < riggedMeshStruct.getVertexCount(); v++) {
            boundsMin.set(
                    Math.min(boundsMin.x, riggedMeshStruct.getX(v)),
                    Math.min(boundsMin.y, riggedMeshStruct.getY(v)),
                    Math.min(boundsMin.z, riggedMeshStruct.getZ(v)));
            boundsMax.set(
                    Math.max(boundsMax.x, riggedMeshStruct.getX(v)),
                    Math.max(boundsMax.y, riggedMeshStruct.getY(v)),
                    Math.max(boundsMax.z, riggedMeshStruct.getZ(v)));
        }
    }

    // Accessible \\

    public String getStampName() {
        return stampName;
    }

    public int getStampID() {
        return stampID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public StampCategory getCategory() {
        return category;
    }

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public ArpgArrayStruct getBonesArpg() {
        return bonesArpg;
    }

    public ArpgArrayStruct getPartsArpg() {
        return partsArpg;
    }

    public ArpgObjectStruct getAnimationsArpg() {
        return animationsArpg;
    }

    public RiggedMeshStruct getMesh() {
        return riggedMeshStruct;
    }

    public Vector3 getBoundsMin() {
        return boundsMin;
    }

    public Vector3 getBoundsMax() {
        return boundsMax;
    }

    public boolean hasPlug() {
        return plugStampSocketStruct != null;
    }

    public StampSocketStruct getPlug() {
        return plugStampSocketStruct;
    }

    public int getSocketCount() {
        return sockets.length;
    }

    public StampSocketStruct getSocket(int index) {
        return sockets[index];
    }

    public boolean hasFur() {
        return stampFurStruct != null;
    }

    public StampFurStruct getFur() {
        return stampFurStruct;
    }
}

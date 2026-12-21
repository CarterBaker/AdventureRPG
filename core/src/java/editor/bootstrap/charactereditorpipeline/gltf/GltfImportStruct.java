package editor.bootstrap.charactereditorpipeline.gltf;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GltfImportStruct extends StructPackage {

    /*
     * What a .glb file holds for Import, read before anything is made
     * from it so the user can confirm the choices it needs: the model's name,
     * its materials with the texture and zone each one names in its extras
     * (null where it names none, as outside art does), the joints its skin
     * weighs onto with the joint each hangs from and where each stands in
     * the world, whether it is skinned at all, its morph names, and its
     * geometry as glTF vertices with its faces rebuilt from its triangles:
     * four vertex slots each (a triangle's fourth repeating its third), its
     * corner count and its material.
     */

    // Model
    public String meshName;
    public boolean skinned;
    public ObjectArrayList<String> materialNames;
    public ObjectArrayList<String> materialTextures;
    public ObjectArrayList<String> materialZones;
    public ObjectArrayList<String> jointNames;
    public ObjectArrayList<String> jointParents;
    public float[] jointPoints;
    public ObjectArrayList<String> morphNames;

    // Geometry
    public float[] positions;
    public float[] uvs;
    public float[] weights;
    public float[] masks;
    public int[] joints;
    public float[][] morphDeltas;
    public int[] quads;
    public int[] quadCorners;
    public int[] quadMaterials;

    // Constructor \\

    public GltfImportStruct() {

        // Model
        this.materialNames = new ObjectArrayList<>();
        this.materialTextures = new ObjectArrayList<>();
        this.materialZones = new ObjectArrayList<>();
        this.jointNames = new ObjectArrayList<>();
        this.jointParents = new ObjectArrayList<>();
        this.morphNames = new ObjectArrayList<>();
    }

    // Accessible \\

    public String getMeshName() {
        return meshName;
    }

    public boolean isSkinned() {
        return skinned;
    }

    public int getMaterialCount() {
        return materialNames.size();
    }

    public boolean isMaterialUsed(int material) {

        for (int quadMaterial : quadMaterials)
            if (quadMaterial == material)
                return true;

        return false;
    }

    public String getMaterialName(int material) {
        return materialNames.get(material);
    }

    public String getMaterialTexture(int material) {
        return materialTextures.get(material);
    }

    public String getMaterialZone(int material) {
        return materialZones.get(material);
    }

    public String getJointParent(String jointName) {
        return jointParents.get(jointNames.indexOf(jointName));
    }

    public float[] getJointPoints() {
        return jointPoints;
    }

    public int getJointPointOffset(String jointName) {
        return jointNames.indexOf(jointName) * EngineSetting.AXIS_COUNT;
    }
}

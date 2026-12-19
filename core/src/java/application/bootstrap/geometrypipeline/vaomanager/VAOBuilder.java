package application.bootstrap.geometrypipeline.vaomanager;

import java.io.File;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class VAOBuilder extends BuilderPackage {

    /*
     * Parses the vao field of a mesh ARPG file and constructs a VAOHandle layout template. It takes a direct array of
     * attribute sizes or the name of another registered VAO; an empty array is an attribute-less layout, for meshes
     * whose shader pulls its data by vertex index. A mesh that names a rig takes the packed skinned layout the rigged
     * mesh attribute settings describe: the position, the UV, bone indices and bone weights, the smooth normal, the
     * morph entry run, the zone with its tile and the mask channels MeshManager builds for every shared vertex.
     * Bootstrap only.
     */

    // Internal
    private VAOManager vaoManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.vaoManager = get(VAOManager.class);
    }

    // Build \\

    public void build(
            String resourceName,
            File file,
            Object2ObjectOpenHashMap<String, File> registry) {

        if (vaoManager.hasVAO(resourceName))
            return;

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        if (!arpg.has(GeometrySetting.MESH_KEY_VAO) || arpg.get(GeometrySetting.MESH_KEY_VAO).isNull())
            return;

        ArpgElementStruct vaoEl = arpg.get(GeometrySetting.MESH_KEY_VAO);
        boolean hasBones = hasRig(arpg);

        if (vaoEl.isValue() && vaoEl.getAsValue().isString()) {

            if (hasBones)
                throwException("Bone-weighted mesh must declare its own inline \"vao\" array — "
                        + "cannot reference a shared VAO template, since that would change the "
                        + "stride for every other mesh sharing it. File: " + file.getName());

            String refName = vaoEl.getAsString();

            resolveRef(refName, file, registry);
            vaoManager.registerVAO(resourceName, vaoManager.getVAOHandleDirect(refName));
            return;
        }

        if (vaoEl.isArray()) {
            vaoManager.registerVAO(resourceName, buildLayout(vaoEl.getAsArray(), file, hasBones));
            return;
        }

        throwException("VAO must be a string reference or int array in file: " + file.getName());
    }

    // Resolution \\

    private void resolveRef(
            String refName,
            File sourceFile,
            Object2ObjectOpenHashMap<String, File> registry) {

        if (vaoManager.hasVAO(refName))
            return;

        File refFile = registry.get(refName);

        if (refFile == null)
            throwException("Referenced VAO '" + refName + "' not found. Source: " + sourceFile.getName());

        ArpgObjectStruct refArpg = ArpgUtility.loadObject(refFile);

        if (!refArpg.has(GeometrySetting.MESH_KEY_VAO) || refArpg.get(GeometrySetting.MESH_KEY_VAO).isNull())
            throwException("Referenced VAO file '" + refName + "' has no 'vao' field.");

        ArpgElementStruct refEl = refArpg.get(GeometrySetting.MESH_KEY_VAO);

        if (!refEl.isArray())
            throwException("Referenced VAO '" + refName + "' must contain an int array.");

        vaoManager.registerVAO(refName, buildLayout(refEl.getAsArray(), refFile, hasRig(refArpg)));
    }

    // Creation \\

    private VAOHandle buildLayout(ArpgArrayStruct arpgArray, File file, boolean hasBones) {

        int declaredCount = arpgArray.size();
        int[] attrSizes = new int[declaredCount];

        for (int i = 0; i < declaredCount; i++) {
            attrSizes[i] = arpgArray.get(i).getAsInt();

            if (attrSizes[i] <= 0)
                throwException("VAO attribute size must be positive in file: " + file.getName());
        }

        VAOHandle vaoHandle = create(VAOHandle.class);

        if (!hasBones) {
            vaoHandle.constructor(attrSizes);
            return vaoHandle;
        }

        if (declaredCount != GeometrySetting.RIGGED_MESH_DECLARED_ATTRIBUTES
                || attrSizes[GeometrySetting.RIGGED_MESH_POSITION_ATTRIBUTE]
                        != GeometrySetting.RIGGED_MESH_POSITION_FLOATS
                || attrSizes[GeometrySetting.RIGGED_MESH_UV_ATTRIBUTE] != GeometrySetting.RIGGED_MESH_UV_FLOATS)
            throwException("Rigged mesh must declare the \"vao\" [" + GeometrySetting.RIGGED_MESH_POSITION_FLOATS
                    + ", " + GeometrySetting.RIGGED_MESH_UV_FLOATS
                    + "] — a position and a UV for every corner. File: " + file.getName());

        vaoHandle.constructor(
                GeometrySetting.RIGGED_MESH_ATTRIBUTE_SIZES,
                GeometrySetting.RIGGED_MESH_ATTRIBUTE_TYPES,
                GeometrySetting.RIGGED_MESH_ATTRIBUTE_NORMALIZED);

        return vaoHandle;
    }

    // Utility \\

    private boolean hasRig(ArpgObjectStruct arpg) {
        return arpg.has(GeometrySetting.MESH_KEY_RIG) && !arpg.get(GeometrySetting.MESH_KEY_RIG).isNull();
    }
}
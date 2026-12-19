package application.bootstrap.geometrypipeline.ibomanager;

import java.io.File;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.ibo.IBOHandle;
import application.bootstrap.geometrypipeline.vao.VAOInstance;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class IBOBuilder extends BuilderPackage {

    /*
     * Parses the 'ibo' field from mesh ARPG and uploads index data into an
     * IBOHandle. Supports direct index arrays and string references to other
     * registered meshes. Skips files that contain quad objects — those are
     * handled by quad expansion in the mesh builder. Bootstrap-only.
     */

    // Internal
    private IBOManager iboManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.iboManager = get(IBOManager.class);
    }

    // Build \\

    public void build(
            String resourceName,
            File file,
            Object2ObjectOpenHashMap<String, File> registry,
            VAOInstance vaoInstance) {

        if (iboManager.hasIBO(resourceName))
            return;

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        if (hasQuadEntries(arpg))
            return;

        if (!arpg.has(GeometrySetting.MESH_KEY_IBO) || arpg.get(GeometrySetting.MESH_KEY_IBO).isNull())
            return;

        ArpgElementStruct iboEl = arpg.get(GeometrySetting.MESH_KEY_IBO);

        if (iboEl.isValue() && iboEl.getAsValue().isString()) {
            String refName = iboEl.getAsString();

            resolveRef(refName, resourceName, file, registry, vaoInstance);
            iboManager.registerIBO(resourceName, iboManager.getIBOHandleDirect(refName));
            return;
        }

        if (iboEl.isArray()) {
            iboManager.registerIBO(resourceName, buildFromData(iboEl.getAsArray(), vaoInstance, file));
            return;
        }

        throwException("IBO must be a string reference or index array in file: " + file.getName());
    }

    // Resolution \\

    private void resolveRef(
            String refName,
            String sourceResourceName,
            File sourceFile,
            Object2ObjectOpenHashMap<String, File> registry,
            VAOInstance vaoInstance) {

        if (iboManager.hasIBO(refName))
            return;

        File refFile = registry.get(refName);

        if (refFile == null)
            throwException("Referenced IBO '" + refName + "' not found. Source: " + sourceFile.getName());

        ArpgObjectStruct refArpg = ArpgUtility.loadObject(refFile);

        if (!refArpg.has(GeometrySetting.MESH_KEY_IBO) || refArpg.get(GeometrySetting.MESH_KEY_IBO).isNull())
            throwException("Referenced IBO file '" + refName + "' has no 'ibo' field.");

        ArpgElementStruct refEl = refArpg.get(GeometrySetting.MESH_KEY_IBO);

        if (!refEl.isArray())
            throwException("Referenced IBO '" + refName + "' must contain an index array.");

        iboManager.registerIBO(refName, buildFromData(refEl.getAsArray(), vaoInstance, refFile));
    }

    // Creation \\

    private IBOHandle buildFromData(
            ArpgArrayStruct indicesArray,
            VAOInstance vaoInstance,
            File file) {

        if (indicesArray.size() == 0)
            throwException("Index data array cannot be empty in file: " + file.getName());

        short[] indices = new short[indicesArray.size()];
        int index = 0;

        for (ArpgElementStruct indexEl : indicesArray) {
            int value = indexEl.getAsInt();

            if (value < 0 || value > EngineSetting.UNSIGNED_SHORT_MASK)
                throwException("Index out of 16-bit range: " + value + " in file: " + file.getName());

            indices[index++] = (short) value;
        }

        return IBOGLSLUtility.uploadIndexData(
                vaoInstance,
                create(IBOHandle.class),
                indices);
    }

    // Utility \\

    private boolean hasQuadEntries(ArpgObjectStruct arpg) {

        if (!arpg.has(GeometrySetting.MESH_KEY_VBO) || arpg.get(GeometrySetting.MESH_KEY_VBO).isNull())
            return false;

        ArpgElementStruct vboEl = arpg.get(GeometrySetting.MESH_KEY_VBO);

        if (!vboEl.isArray())
            return false;

        for (ArpgElementStruct el : vboEl.getAsArray())
            if (el.isObject())
                return true;

        return false;
    }
}
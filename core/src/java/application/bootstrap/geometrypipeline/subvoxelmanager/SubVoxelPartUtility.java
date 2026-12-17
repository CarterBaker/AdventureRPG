package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.subvoxel.SubVoxelModelStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelPartStruct;
import engine.root.EngineUtility;

class SubVoxelPartUtility extends EngineUtility {

    /*
     * Creates parts by texture. A part created for a texture is
     * named after the texture's last path segment, numbered when that name is
     * already taken, so every part of a model keeps a unique name.
     */

    // Parts \\

    static int addTexturePart(SubVoxelModelStruct subVoxelModelStruct, String textureName) {
        return subVoxelModelStruct.addPart(new SubVoxelPartStruct(resolvePartName(subVoxelModelStruct, textureName),
                textureName));
    }

    // Naming \\

    private static String resolvePartName(SubVoxelModelStruct subVoxelModelStruct, String textureName) {

        String baseName = textureName.substring(textureName.lastIndexOf('/') + 1);
        String partName = baseName;
        int suffix = 1;

        while (hasPartName(subVoxelModelStruct, partName))
            partName = baseName + (++suffix);

        return partName;
    }

    private static boolean hasPartName(SubVoxelModelStruct subVoxelModelStruct, String partName) {

        for (int partIndex = 0; partIndex < subVoxelModelStruct.getPartCount(); partIndex++)
            if (subVoxelModelStruct.getPart(partIndex).getPartName().equals(partName))
                return true;

        return false;
    }
}

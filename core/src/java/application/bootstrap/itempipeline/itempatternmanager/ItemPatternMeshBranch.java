package application.bootstrap.itempipeline.itempatternmanager;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.PaintedMeshBranch;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itempattern.ItemPatternChoiceStruct;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import engine.root.BranchPackage;

class ItemPatternMeshBranch extends BranchPackage {

    /*
     * Builds the mesh one part of an item pattern is drawn with under a look: the part's painted mesh, every texture
     * a finish paints over put in place of the one it was painted with. Reading the mesh first tells which finishes
     * it wears at all, so the looks that differ only in the others find the same mesh.
     */

    // Internal
    private PaintedMeshBranch paintedMeshBranch;

    // Internal \\

    @Override
    protected void get() {
        this.paintedMeshBranch = get(PaintedMeshBranch.class);
    }

    // Build \\

    MeshHandle build(ItemPatternHandle itemPatternHandle, int part, long look) {

        String meshPath = itemPatternHandle.getOption(look, part).getResourceName();
        RiggedMeshStruct riggedMeshStruct = paintedMeshBranch.parse(meshPath, itemPatternHandle.getItemPatternName());

        itemPatternHandle.setOptionLookMask(part, look, resolveLookMask(itemPatternHandle, riggedMeshStruct, part));

        MeshHandle meshHandle = itemPatternHandle.findMeshHandle(part, look);

        if (meshHandle != null)
            return meshHandle;

        String[] textureNames = new String[riggedMeshStruct.getTextureCount()];
        StringBuilder meshNameStringBuilder = new StringBuilder(meshPath);

        for (int i = 0; i < textureNames.length; i++) {
            textureNames[i] = resolveTexture(itemPatternHandle, riggedMeshStruct.getTextureName(i), look);
            meshNameStringBuilder.append(ItemSetting.ITEM_PATTERN_MESH_SEPARATOR).append(textureNames[i]);
        }

        meshHandle = paintedMeshBranch.build(
                riggedMeshStruct, textureNames, meshNameStringBuilder.toString(), itemPatternHandle.getItemPatternName());
        itemPatternHandle.addMeshHandle(part, look, meshHandle);

        return meshHandle;
    }

    private long resolveLookMask(ItemPatternHandle itemPatternHandle, RiggedMeshStruct riggedMeshStruct, int part) {

        long lookMask = itemPatternHandle.toChoiceMask(part);

        for (int i = 0; i < riggedMeshStruct.getTextureCount(); i++)
            for (int choice = itemPatternHandle.getPartCount(); choice < itemPatternHandle.getChoiceCount(); choice++)
                if (isPainted(itemPatternHandle.getChoice(choice), riggedMeshStruct.getTextureName(i)))
                    lookMask |= itemPatternHandle.toChoiceMask(choice);

        return lookMask;
    }

    private String resolveTexture(ItemPatternHandle itemPatternHandle, String textureName, long look) {

        for (int choice = itemPatternHandle.getPartCount(); choice < itemPatternHandle.getChoiceCount(); choice++)
            if (isPainted(itemPatternHandle.getChoice(choice), textureName))
                return itemPatternHandle.getOption(look, choice).getResourceName();

        return textureName;
    }

    private boolean isPainted(ItemPatternChoiceStruct itemPatternChoiceStruct, String textureName) {
        return itemPatternChoiceStruct.getPaintedTextureName().equals(textureName);
    }
}

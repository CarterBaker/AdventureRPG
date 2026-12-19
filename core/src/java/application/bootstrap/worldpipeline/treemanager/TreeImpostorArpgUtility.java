package application.bootstrap.worldpipeline.treemanager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32C;

import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;

public final class TreeImpostorArpgUtility extends EngineUtility {

    /*
     * Reads and writes a species' baked impostor, one file per species under
     * the impostor directory named as the species is: its source checksum,
     * the shared tree's height and framing sphere, and its albedo and normal
     * chains. The source is the CRC32C of the bake's version and layout and of
     * the species' file as compact text, so a species whose file changed, or a
     * bake of another layout, reads as stale. A file that is missing, of
     * another layout or whose maps are not whole reads as none.
     */

    // Files \\

    public static File resolveFile(String treeName) {
        return ArpgUtility.resolveFile(new File(WorldSetting.TREE_IMPOSTOR_PATH), treeName);
    }

    // Source \\

    public static long computeSource(ArpgObjectStruct treeArpg) {

        CRC32C crc = new CRC32C();

        crc.update(WorldSetting.TREE_IMPOSTOR_BAKE_VERSION);
        crc.update(WorldSetting.TREE_IMPOSTOR_FRAMES);
        crc.update(WorldSetting.TREE_IMPOSTOR_FRAME_TEXELS);
        crc.update(ArpgUtility.formatCompactText(treeArpg).getBytes(StandardCharsets.UTF_8));

        return crc.getValue();
    }

    // Read \\

    public static TreeImpostorStruct tryRead(String treeName) {

        File file = resolveFile(treeName);

        if (!file.isFile())
            return null;

        ArpgObjectStruct impostorArpg = ArpgUtility.tryLoadObject(file);

        if (impostorArpg == null
                || !ArpgUtility.hasNumber(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_SOURCE)
                || !ArpgUtility.hasNumber(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_FRAMES)
                || !ArpgUtility.hasNumber(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_FRAME_TEXELS)
                || !ArpgUtility.hasBytes(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_ALBEDO)
                || !ArpgUtility.hasBytes(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_NORMAL))
            return null;

        if (impostorArpg.get(WorldSetting.TREE_IMPOSTOR_KEY_FRAMES).getAsInt() != WorldSetting.TREE_IMPOSTOR_FRAMES
                || impostorArpg.get(WorldSetting.TREE_IMPOSTOR_KEY_FRAME_TEXELS).getAsInt()
                != WorldSetting.TREE_IMPOSTOR_FRAME_TEXELS)
            return null;

        byte[] albedo = impostorArpg.get(WorldSetting.TREE_IMPOSTOR_KEY_ALBEDO).getAsBytes();
        byte[] normal = impostorArpg.get(WorldSetting.TREE_IMPOSTOR_KEY_NORMAL).getAsBytes();
        int chainBytes = TextureCompressionUtility.getChainBytes(WorldSetting.TREE_IMPOSTOR_ATLAS_TEXELS);

        if (albedo.length != chainBytes || normal.length != chainBytes)
            return null;

        return new TreeImpostorStruct(
                impostorArpg.get(WorldSetting.TREE_IMPOSTOR_KEY_SOURCE).getAsLong(),
                ArpgUtility.getFloat(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_HEIGHT, 0f),
                ArpgUtility.getFloat(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_CENTER_Y, 0f),
                ArpgUtility.getFloat(impostorArpg, WorldSetting.TREE_IMPOSTOR_KEY_RADIUS, 0f),
                albedo,
                normal);
    }

    // Write \\

    public static boolean tryWrite(String treeName, TreeImpostorStruct treeImpostorStruct) {

        ArpgObjectStruct impostorArpg = new ArpgObjectStruct();

        impostorArpg.addProperty(WorldSetting.TREE_IMPOSTOR_KEY_SOURCE, treeImpostorStruct.getSource());
        impostorArpg.addProperty(WorldSetting.TREE_IMPOSTOR_KEY_FRAMES, WorldSetting.TREE_IMPOSTOR_FRAMES);
        impostorArpg.addProperty(WorldSetting.TREE_IMPOSTOR_KEY_FRAME_TEXELS, WorldSetting.TREE_IMPOSTOR_FRAME_TEXELS);
        impostorArpg.add(WorldSetting.TREE_IMPOSTOR_KEY_HEIGHT, new ArpgValueStruct(treeImpostorStruct.getHeight()));
        impostorArpg.add(WorldSetting.TREE_IMPOSTOR_KEY_CENTER_Y, new ArpgValueStruct(treeImpostorStruct.getCenterY()));
        impostorArpg.add(WorldSetting.TREE_IMPOSTOR_KEY_RADIUS, new ArpgValueStruct(treeImpostorStruct.getRadius()));
        impostorArpg.add(WorldSetting.TREE_IMPOSTOR_KEY_ALBEDO, new ArpgValueStruct(treeImpostorStruct.getAlbedo()));
        impostorArpg.add(WorldSetting.TREE_IMPOSTOR_KEY_NORMAL, new ArpgValueStruct(treeImpostorStruct.getNormal()));

        File file = resolveFile(treeName);
        File directory = file.getParentFile();

        if (directory != null && !directory.isDirectory() && !directory.mkdirs())
            return false;

        return ArpgUtility.tryWriteObject(file, impostorArpg);
    }
}

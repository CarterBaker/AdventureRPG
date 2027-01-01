package application.bootstrap.worldpipeline.coveringmanager;

import java.io.File;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.covering.CoveringData;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class CoveringBuilder extends BuilderPackage {

    /*
     * Parses covering ARPG into CoveringData wrapped in a CoveringHandle, under the ID CoveringManager assigns its
     * name. Every host must be a whole FULL-geometry block, and the top and optional side tiles must live in the same
     * texture array as each host's own faces, since the surface shader reads both from the one array it draws the host
     * with. Chances run from 0 to 1, the spread level from 1 to the full level, and the tint strength from 0 to 1.
     * WorldSetting.COVERING_KEY_SOUND names the surface stepped on where it grows, in place of its host's. Bootstrap
     * only.
     */

    // Internal
    private CoveringManager coveringManager;
    private BlockManager blockManager;
    private TextureManager textureManager;
    private SoundCueManager soundCueManager;

    // Internal \\

    @Override
    protected void get() {

        this.coveringManager = get(CoveringManager.class);
        this.blockManager = get(BlockManager.class);
        this.textureManager = get(TextureManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    // Build \\

    CoveringHandle build(File file, String coveringName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        short coveringID = coveringManager.registerCoveringName(coveringName);

        // Hosts
        ShortOpenHashSet hostBlockIDs = parseHosts(arpg, coveringName);

        // Rendering
        TextureHandle topTextureHandle = textureManager.getTextureHandleFromTextureName(
                ArpgUtility.validateString(arpg, WorldSetting.COVERING_KEY_TOP_TEXTURE));

        validateHostTextures(hostBlockIDs, coveringName);

        int sideTileID = WorldSetting.BLOCK_TEXTURE_UNDEFINED;
        TextureRevealStruct sideTextureRevealStruct = null;
        String sideTextureName =
                ArpgUtility.getString(arpg, WorldSetting.COVERING_KEY_SIDE_TEXTURE, WorldSetting.COVERING_TEXTURE_NONE);

        if (!sideTextureName.equals(WorldSetting.COVERING_TEXTURE_NONE)) {
            TextureHandle sideTextureHandle = textureManager.getTextureHandleFromTextureName(sideTextureName);

            sideTileID = sideTextureHandle.getTileID();
            sideTextureRevealStruct = validateReveal(sideTextureHandle, coveringName);
        }

        float tintStrength = parseShare(
                arpg, WorldSetting.COVERING_KEY_TINT_STRENGTH, WorldSetting.DEFAULT_COVERING_TINT_STRENGTH,
                coveringName);

        // Growth
        float growthChance = parseShare(
                arpg, WorldSetting.COVERING_KEY_GROWTH_CHANCE, WorldSetting.DEFAULT_COVERING_GROWTH_CHANCE,
                coveringName);
        float spreadChance = parseShare(
                arpg, WorldSetting.COVERING_KEY_SPREAD_CHANCE, WorldSetting.DEFAULT_COVERING_SPREAD_CHANCE,
                coveringName);
        int spreadLevel = parseSpreadLevel(arpg, coveringName);
        boolean requiresOpenTop = ArpgUtility.getBoolean(
                arpg, WorldSetting.COVERING_KEY_REQUIRES_OPEN_TOP, WorldSetting.DEFAULT_COVERING_REQUIRES_OPEN_TOP);
        int moistureRadius = parseMoistureRadius(arpg, coveringName);

        // Drop
        String dropItemName =
                ArpgUtility.getString(arpg, WorldSetting.COVERING_KEY_DROP, WorldSetting.COVERING_DROP_NONE);

        CoveringData coveringData = new CoveringData(
                coveringName,
                coveringID,
                RegistryUtility.toNameSeed(coveringName),
                RegistryUtility.createIDMask(hostBlockIDs),
                topTextureHandle.getTileID(),
                sideTileID,
                validateReveal(topTextureHandle, coveringName),
                sideTextureRevealStruct,
                tintStrength,
                growthChance,
                spreadChance,
                spreadLevel,
                requiresOpenTop,
                moistureRadius,
                dropItemName,
                ArpgUtility.getString(arpg, WorldSetting.COVERING_KEY_GATHERS, WorldSetting.COVERING_GATHERS_NONE),
                soundCueManager.getSurfaceStruct(
                        ArpgUtility.getString(arpg, WorldSetting.COVERING_KEY_SOUND,
                        SoundSetting.SOUND_SURFACE_NONE)));

        CoveringHandle coveringHandle = create(CoveringHandle.class);

        coveringHandle.constructor(coveringData);

        return coveringHandle;
    }

    // Hosts \\

    private ShortOpenHashSet parseHosts(ArpgObjectStruct arpg, String coveringName) {

        ArpgArrayStruct hostArpg = ArpgUtility.validateArray(arpg, WorldSetting.COVERING_KEY_HOSTS);

        if (hostArpg.size() == 0)
            throwException("Covering \"" + coveringName
                    + "\" names no \"hosts\" — it must grow on at least one block.");

        ShortOpenHashSet hostBlockIDs = new ShortOpenHashSet(hostArpg.size());

        for (int i = 0; i < hostArpg.size(); i++) {

            String blockName = hostArpg.get(i).getAsString();
            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

            if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
                throwException("Covering \"" + coveringName + "\" names host \"" + blockName
                        + "\", which is not a FULL-geometry block — coverings grow only over whole cube faces.");

            if (!hostBlockIDs.add(blockHandle.getBlockID()))
                throwException("Covering \"" + coveringName + "\" names host \"" + blockName + "\" more than once.");
        }

        return hostBlockIDs;
    }

    // Rendering \\

    private void validateHostTextures(
            ShortOpenHashSet hostBlockIDs,
            String coveringName) {

        ShortIterator iterator = hostBlockIDs.iterator();

        while (iterator.hasNext()) {

            BlockHandle hostBlockHandle = blockManager.getBlockHandleFromBlockID(iterator.nextShort());
            int hostTileID = hostBlockHandle.getTextureForFace(Direction3Vector.UP);

            if (hostTileID == WorldSetting.BLOCK_TEXTURE_UNDEFINED)
                throwException("Covering \"" + coveringName + "\" names host \"" + hostBlockHandle.getBlockName()
                        + "\", which draws no texture to grow over.");
        }
    }

    private TextureRevealStruct validateReveal(TextureHandle textureHandle, String coveringName) {

        TextureRevealStruct textureRevealStruct = textureHandle.getReveal();

        if (textureRevealStruct == null)
            throwException("Covering \"" + coveringName + "\" texture \"" + textureHandle.getTileName()
                    + "\" carries no reveal — a covering's tiles must come from an image texture array.");

        return textureRevealStruct;
    }

    // Growth \\

    private float parseShare(ArpgObjectStruct arpg, String key, float fallback, String coveringName) {

        float share = ArpgUtility.getFloat(arpg, key, fallback);

        if (share < 0f || share > 1f)
            throwException("Covering \"" + coveringName + "\" has \"" + key + "\" " + share
                    + " — it must lie between 0 and 1.");

        return share;
    }

    private int parseSpreadLevel(ArpgObjectStruct arpg, String coveringName) {

        int spreadLevel = ArpgUtility.getInt(arpg, WorldSetting.COVERING_KEY_SPREAD_LEVEL,
                WorldSetting.DEFAULT_COVERING_SPREAD_LEVEL);

        if (spreadLevel < 1 || spreadLevel > WorldSetting.COVERAGE_LEVEL_MAX)
            throwException("Covering \"" + coveringName + "\" has \"spread_level\" " + spreadLevel
                    + " — it must lie between 1 and " + WorldSetting.COVERAGE_LEVEL_MAX + ".");

        return spreadLevel;
    }

    private int parseMoistureRadius(ArpgObjectStruct arpg, String coveringName) {

        int moistureRadius = ArpgUtility.getInt(
                arpg, WorldSetting.COVERING_KEY_MOISTURE_RADIUS, WorldSetting.DEFAULT_COVERING_MOISTURE_RADIUS);

        if (moistureRadius < 0 || moistureRadius >= EngineSetting.CHUNK_SIZE)
            throwException("Covering \"" + coveringName + "\" has \"moisture_radius\" " + moistureRadius
                    + " — it must lie between 0 and " + (EngineSetting.CHUNK_SIZE - 1) + " blocks.");

        return moistureRadius;
    }
}

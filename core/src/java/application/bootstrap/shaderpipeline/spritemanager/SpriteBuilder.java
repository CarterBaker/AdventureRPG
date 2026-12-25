package application.bootstrap.shaderpipeline.spritemanager;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

import application.bootstrap.shaderpipeline.ShaderSetting;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class SpriteBuilder extends BuilderPackage {

    /*
     * Reads a sprite's image and its companion file, read once per sprite, for SpriteLoader to build the sprite
     * from. The companion's border gives the nine-slice margins, and its stretch switch scales the sliced centre
     * instead of tiling it, for artwork whose gradient must span the whole element. Its repeat switch lets the
     * picture run on past its own edges, for artwork a shader lays along a border or slides over the screen.
     */

    // Load \\

    BufferedImage loadImage(File file) {
        try {
            BufferedImage image = ImageIO.read(file);

            if (image == null)
                throwException("Image file could not be read: " + file.getAbsolutePath());

            return image;
        } catch (Exception e) {
            throwException("Failed to load sprite image: " + file.getAbsolutePath(), e);
            return null;
        }
    }

    ArpgObjectStruct loadCompanionArpg(File imageFile) {

        File arpgFile = ArpgUtility.resolveCompanionFile(imageFile);

        return arpgFile.exists() ? ArpgUtility.loadObject(arpgFile) : null;
    }

    // Build \\

    float parseBorder(ArpgObjectStruct arpg, int side) {

        if (arpg == null || !arpg.has(ShaderSetting.SPRITE_KEY_BORDER))
            return 0f;

        return ArpgUtility.validateArray(arpg, ShaderSetting.SPRITE_KEY_BORDER, ShaderSetting.SPRITE_BORDER_COUNT)
                .get(side).getAsFloat();
    }

    boolean parseStretch(ArpgObjectStruct arpg) {
        return arpg != null && ArpgUtility.getBoolean(arpg, ShaderSetting.SPRITE_KEY_STRETCH, false);
    }

    boolean parseRepeat(ArpgObjectStruct arpg) {
        return arpg != null && ArpgUtility.getBoolean(arpg, ShaderSetting.SPRITE_KEY_REPEAT, false);
    }
}
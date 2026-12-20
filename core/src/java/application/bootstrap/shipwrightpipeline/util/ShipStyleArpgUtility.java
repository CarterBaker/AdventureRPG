package application.bootstrap.shipwrightpipeline.util;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleData;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public class ShipStyleArpgUtility extends EngineUtility {

    /*
     * The one reader of ship style files, shared by the loader at boot and a style saved while the game runs. A style
     * keeps its "display_name", the "band_height" in octants of the band painted along the waterline, and under every
     * slot's key (ShipStyleSlot) the material that slot is painted with, an empty name keeping the slot as built.
     * countMaterials() says how many different materials a style paints.
     */

    // Read \\

    public static ShipStyleData parse(ArpgObjectStruct arpg, String styleName, int styleID) {

        String[] textures = new String[ShipStyleSlot.VALUES.length];

        for (int i = 0; i < textures.length; i++)
            textures[i] = ArpgUtility.getString(arpg, ShipStyleSlot.VALUES[i].getKey(),
                    ShipwrightSetting.SHIP_STYLE_AS_BUILT);

        return new ShipStyleData(
                styleName,
                ArpgUtility.getString(arpg, ShipwrightSetting.SHIP_STYLE_KEY_DISPLAY_NAME, styleName),
                styleID,
                Math.clamp(ArpgUtility.getInt(arpg, ShipwrightSetting.SHIP_STYLE_KEY_BAND_HEIGHT,
                ShipwrightSetting.SHIP_STYLE_BAND_HEIGHT), 0,
                        ShipwrightSetting.SHIP_STYLE_BAND_MAX_HEIGHT),
                textures);
    }

    public static int countMaterials(ShipStyleData shipStyleData) {

        int count = 0;

        for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

            String texture = shipStyleData.getTexture(ShipStyleSlot.VALUES[i]);

            if (texture.equals(ShipwrightSetting.SHIP_STYLE_AS_BUILT))
                continue;

            boolean seen = false;

            for (int j = 0; j < i && !seen; j++)
                seen = texture.equals(shipStyleData.getTexture(ShipStyleSlot.VALUES[j]));

            if (!seen)
                count++;
        }

        return count;
    }
}

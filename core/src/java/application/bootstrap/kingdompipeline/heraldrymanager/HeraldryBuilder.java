package application.bootstrap.kingdompipeline.heraldrymanager;

import java.io.File;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.heraldry.HeraldryData;
import application.bootstrap.kingdompipeline.heraldry.HeraldryHandle;
import application.bootstrap.kingdompipeline.heraldry.HeraldryListStruct;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.WeightedTableUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

class HeraldryBuilder extends BuilderPackage {

    /*
     * Parses heraldry ARPG files and builds HeraldryHandle instances. A file lists its "metals" and "colors", each with
     * the "color" it is on a map, its "divisions", which may say that they cover the center, and its "charges". Every
     * entry has the name item patterns show it by and a weight. Bootstrap-only.
     */

    // Build \\

    HeraldryHandle build(File file, File root) {

        String heraldryName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ArpgObjectStruct heraldryArpg = ArpgUtility.loadObject(file);
        HeraldryHandle heraldryHandle = create(HeraldryHandle.class);

        heraldryHandle.constructor(new HeraldryData(
                heraldryName,
                parseList(heraldryArpg, KingdomSetting.HERALDRY_KEY_METALS, true, heraldryName),
                parseList(heraldryArpg, KingdomSetting.HERALDRY_KEY_COLORS, true, heraldryName),
                parseList(heraldryArpg, KingdomSetting.HERALDRY_KEY_DIVISIONS, false, heraldryName),
                parseList(heraldryArpg, KingdomSetting.HERALDRY_KEY_CHARGES, false, heraldryName)));

        return heraldryHandle;
    }

    // Parse \\

    private HeraldryListStruct parseList(
            ArpgObjectStruct heraldryArpg,
            String key,
            boolean painted,
            String heraldryName) {

        ArpgArrayStruct entryArray = ArpgUtility.validateArray(heraldryArpg, key);
        String[] names = new String[entryArray.size()];
        int[] values = new int[entryArray.size()];
        FloatArrayList weights = new FloatArrayList(entryArray.size());

        for (int i = 0; i < names.length; i++) {

            ArpgObjectStruct entryArpg = entryArray.get(i).getAsObject();

            names[i] = ArpgUtility.validateString(entryArpg, KingdomSetting.HERALDRY_KEY_NAME);
            values[i] = painted ? parseColor(entryArpg) : parseCover(entryArpg);
            weights.add(ArpgUtility.getFloat(
                    entryArpg, KingdomSetting.HERALDRY_KEY_WEIGHT, KingdomSetting.HERALDRY_WEIGHT_DEFAULT));
        }

        return new HeraldryListStruct(names, values, WeightedTableUtility.buildCumulative(
                weights, heraldryName + " " + key));
    }

    private int parseCover(ArpgObjectStruct entryArpg) {
        return ArpgUtility.getBoolean(entryArpg, KingdomSetting.HERALDRY_KEY_COVERS_CENTER, false) ? 1 : 0;
    }

    private int parseColor(ArpgObjectStruct entryArpg) {

        ArpgArrayStruct colorArray = ArpgUtility.validateArray(
                entryArpg, KingdomSetting.HERALDRY_KEY_COLOR, EngineSetting.COLOR_RGB_CHANNEL_COUNT);
        int color = 0;

        for (int i = 0; i < EngineSetting.COLOR_RGB_CHANNEL_COUNT; i++)
            color = color << Byte.SIZE
                    | Math.round(colorArray.get(i).getAsFloat() * EngineSetting.UNSIGNED_BYTE_MASK);

        return color;
    }
}

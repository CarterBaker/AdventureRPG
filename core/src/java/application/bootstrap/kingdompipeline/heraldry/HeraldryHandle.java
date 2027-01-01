package application.bootstrap.kingdompipeline.heraldry;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.HandlePackage;

public class HeraldryHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded heraldry, owned by HeraldryManager. drawArms() draws a coat of arms from a
     * seed, the same one for the same seed on every thread, and keeps to the oldest rule of heraldry: metal never lies
     * on metal nor color on color, so arms are always told apart from afar. A figure takes the color of whichever of
     * the two the middle of the field does not show.
     */

    // Internal
    private HeraldryData heraldryData;

    // Constructor \\

    public void constructor(HeraldryData heraldryData) {

        // Internal
        this.heraldryData = heraldryData;
    }

    // Draw \\

    public ArmsStruct drawArms(long seed) {

        HeraldryListStruct metalHeraldryListStruct = heraldryData.getMetals();
        HeraldryListStruct colorHeraldryListStruct = heraldryData.getColors();
        int metal = metalHeraldryListStruct.pick(roll(seed, KingdomSetting.HERALDRY_DRAW_METAL));
        int color = colorHeraldryListStruct.pick(roll(seed, KingdomSetting.HERALDRY_DRAW_COLOR));
        int division = heraldryData.getDivisions().pick(roll(seed, KingdomSetting.HERALDRY_DRAW_DIVISION));
        int charge = heraldryData.getCharges().pick(roll(seed, KingdomSetting.HERALDRY_DRAW_CHARGE));
        boolean metalField =
                roll(seed, KingdomSetting.HERALDRY_DRAW_GROUND) < KingdomSetting.HERALDRY_METAL_FIELD_CHANCE;
        boolean coversCenter = heraldryData.getDivisions().getValue(division) != 0;
        String fieldName = metalField ? metalHeraldryListStruct.getName(metal) : colorHeraldryListStruct.getName(color);
        String secondName =
                metalField ? colorHeraldryListStruct.getName(color) : metalHeraldryListStruct.getName(metal);

        return new ArmsStruct(
                fieldName,
                secondName,
                heraldryData.getDivisions().getName(division),
                heraldryData.getCharges().getName(charge),
                coversCenter ? fieldName : secondName,
                metalField ? metalHeraldryListStruct.getValue(metal) : colorHeraldryListStruct.getValue(color));
    }

    private float roll(long seed, int draw) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, draw, 0));
    }

    // Accessible \\

    public String getHeraldryName() {
        return heraldryData.getHeraldryName();
    }
}

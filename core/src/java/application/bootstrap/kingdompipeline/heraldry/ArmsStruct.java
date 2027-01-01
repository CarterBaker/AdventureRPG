package application.bootstrap.kingdompipeline.heraldry;

import engine.root.StructPackage;

public class ArmsStruct extends StructPackage {

    /*
     * One coat of arms: what each of its parts shows, by the name heraldry and item patterns know it by, and the packed
     * color of its field. Immutable, so one is shared by everything that bears it.
     */

    // Parts
    private final String[] partNames;

    // Colors
    private final int fieldColor;

    // Constructor \\

    public ArmsStruct(
            String fieldName,
            String secondName,
            String divisionName,
            String chargeName,
            String chargeColorName,
            int fieldColor) {

        // Parts
        this.partNames = new String[ArmsPart.VALUES.length];
        this.partNames[ArmsPart.FIELD.ordinal()] = fieldName;
        this.partNames[ArmsPart.SECOND.ordinal()] = secondName;
        this.partNames[ArmsPart.DIVISION.ordinal()] = divisionName;
        this.partNames[ArmsPart.CHARGE.ordinal()] = chargeName;
        this.partNames[ArmsPart.CHARGE_COLOR.ordinal()] = chargeColorName;

        // Colors
        this.fieldColor = fieldColor;
    }

    // Accessible \\

    public String getPartName(ArmsPart armsPart) {
        return partNames[armsPart.ordinal()];
    }

    public int getFieldColor() {
        return fieldColor;
    }
}

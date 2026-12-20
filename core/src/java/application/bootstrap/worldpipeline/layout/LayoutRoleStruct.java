package application.bootstrap.worldpipeline.layout;

import engine.root.StructPackage;

public class LayoutRoleStruct extends StructPackage {

    /*
     * One role a layout fills on its lots before any other, such as its
     * tavern or smithy, and how many lots of that role it raises.
     */

    // Role
    private final String role;
    private final LayoutRangeStruct countLayoutRangeStruct;

    // Constructor \\

    public LayoutRoleStruct(String role, LayoutRangeStruct countLayoutRangeStruct) {

        // Role
        this.role = role;
        this.countLayoutRangeStruct = countLayoutRangeStruct;
    }

    // Accessible \\

    public String getRole() {
        return role;
    }

    public LayoutRangeStruct getCount() {
        return countLayoutRangeStruct;
    }
}

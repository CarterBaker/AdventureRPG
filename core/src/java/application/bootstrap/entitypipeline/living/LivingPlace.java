package application.bootstrap.entitypipeline.living;

import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;

public enum LivingPlace {

    /*
     * Where a living takes one who has left the home it was born in, and the
     * place it then holds there. LODGE lives with another family in its home,
     * INN takes a room an inn lets, COMMONS sleeps rough where those without
     * a roof gather, SQUAT moves into a home standing empty, and ROAD is out
     * on the roads, travelling or adventuring, found in no town.
     */

    LODGE(NpcHouseholdRole.LODGER),
    INN(NpcHouseholdRole.GUEST),
    COMMONS(NpcHouseholdRole.VAGRANT),
    SQUAT(NpcHouseholdRole.SQUATTER),
    ROAD(null);

    // Values
    public static final LivingPlace[] VALUES = values();

    // Role
    private final NpcHouseholdRole role;

    // Constructor \\

    LivingPlace(NpcHouseholdRole role) {
        this.role = role;
    }

    // Accessible \\

    // The place held where it lives, none on the road
    public NpcHouseholdRole getRole() {
        return role;
    }

    public boolean isInTown() {
        return role != null;
    }
}

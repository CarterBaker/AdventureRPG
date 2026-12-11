package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcWanderBranch extends BranchPackage {

    /*
     * The wandering mind of an NPC for NpcManager. A being wandering about a
     * point walks, in every window of NPC_WANDER_WINDOW_SECONDS of game time,
     * to a point its identity and the window draw within its reach of that
     * point, along the way NpcSteerBranch finds it, and stands there until
     * the next window — or stands where it is once the walk has gone on
     * longer than any walk should, as it does when no way leads there — so
     * the same being wanders the same way at the same time whenever it is
     * watched. A calm resident with no day to keep wanders about its spot.
     * returnHome() walks a resident whose fight is over back to its spot,
     * and calms it there; one that cannot find its way home in
     * NPC_RETURN_MAX_SECONDS calms wherever it stands. Like every mind, it
     * only writes what the NPC wants into its input.
     */

    // Internal
    private NpcTableStruct residents;
    private NpcSteerBranch npcSteerBranch;
    private NpcLifeBranch npcLifeBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // Wander \\

    // About its own spot, as far as its NPC strays
    void wander(int resident, float deltaTime) {
        wanderAbout(
                resident,
                residents.getHomeX(resident),
                residents.getHomeY(resident),
                residents.getHomeZ(resident),
                residents.getNpcHandle(resident).getWanderBlocks(),
                deltaTime);
    }

    // About a point of its home chunk's frame within a reach, to the point each window of game time draws
    void wanderAbout(int resident, float x, float y, float z, float reach, float deltaTime) {

        long window = npcLifeBranch.resolveWindow(EngineSetting.NPC_WANDER_WINDOW_SECONDS);

        if (window != residents.getWanderWindow(resident)) {

            long identity = residents.getEntityInstance(resident).getConductHandle().getIdentity();
            double angle = npcLifeBranch.drawAt(identity, EngineSetting.NPC_WANDER_SALT, window) * Math.PI * 2.0;
            float radius = (float) Math.sqrt(npcLifeBranch.drawAt(
                    identity, EngineSetting.NPC_WANDER_SALT + 1, window)) * reach;

            residents.setWanderWindow(resident, window);
            residents.beginWalk(
                    resident, x + (float) Math.cos(angle) * radius, z + (float) Math.sin(angle) * radius);
        }

        walkTo(resident, y, EngineSetting.NPC_ARRIVE_DISTANCE_BLOCKS, deltaTime);
    }

    // The walk toward the resident's target carried on at a stroll, ended once there or once it has gone on too long
    void walkTo(int resident, float y, float arriveBlocks, float deltaTime) {

        if (!residents.isWalking(resident))
            return;

        residents.advanceWalk(resident, deltaTime);

        boolean walking = residents.getWalkSeconds(resident) < EngineSetting.NPC_WALK_MAX_SECONDS
                && npcSteerBranch.steer(
                        resident,
                        residents.getHomeChunkCoordinate(resident),
                        residents.getTargetX(resident),
                        y,
                        residents.getTargetZ(resident),
                        arriveBlocks,
                        deltaTime);

        if (!walking) {
            residents.endWalk(resident);
            return;
        }

        residents.getEntityInstance(resident).getEntityInputHandle().setWalk(true);
    }

    // A resident in talk stands where it is, turned to whoever talks with it
    void attend(int resident) {
        npcSteerBranch.face(residents.getEntityInstance(resident), residents.getTalker(resident));
    }

    // Return \\

    // Back to its spot at an even pace, calmed there — or wherever it stands once the way home has taken too long
    void returnHome(int resident, float deltaTime) {

        residents.advanceWalk(resident, deltaTime);

        if (residents.getWalkSeconds(resident) < EngineSetting.NPC_RETURN_MAX_SECONDS && npcSteerBranch.steer(
                resident,
                residents.getHomeChunkCoordinate(resident),
                residents.getHomeX(resident),
                residents.getHomeY(resident),
                residents.getHomeZ(resident),
                EngineSetting.NPC_ARRIVE_DISTANCE_BLOCKS,
                deltaTime))
            return;

        residents.setMind(resident, NpcMind.CALM);
        residents.endWalk(resident);
    }
}

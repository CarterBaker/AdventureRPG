package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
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
    private NpcTableStruct npcTableStruct;
    private NpcSteerBranch npcSteerBranch;
    private NpcLifeBranch npcLifeBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // Wander \\

    void wander(int resident, float deltaTime) {
        wanderAbout(
                resident,
                npcTableStruct.getHomeX(resident),
                npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident),
                npcTableStruct.getNpcHandle(resident).getWanderBlocks(),
                deltaTime);
    }

    void wanderAbout(int resident, float x, float y, float z, float reach, float deltaTime) {

        long window = npcLifeBranch.resolveWindow(EntitySetting.NPC_WANDER_WINDOW_SECONDS);

        if (window != npcTableStruct.getWanderWindow(resident)) {

            long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
            double angle = npcLifeBranch.drawAt(identity, EntitySetting.NPC_WANDER_SALT, window)
                    * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
            float radius = (float) Math.sqrt(npcLifeBranch.drawAt(
                    identity, EntitySetting.NPC_WANDER_SALT + 1, window)) * reach;

            npcTableStruct.setWanderWindow(resident, window);
            npcTableStruct.beginWalk(
                    resident, x + (float) Math.cos(angle) * radius, z + (float) Math.sin(angle) * radius);
        }

        walkTo(resident, y, EntitySetting.NPC_ARRIVE_DISTANCE_BLOCKS, deltaTime);
    }

    void walkTo(int resident, float y, float arriveBlocks, float deltaTime) {

        if (!npcTableStruct.isWalking(resident))
            return;

        npcTableStruct.advanceWalk(resident, deltaTime);

        boolean walking = npcTableStruct.getWalkSeconds(resident) < EntitySetting.NPC_WALK_MAX_SECONDS
                && npcSteerBranch.steer(
                        resident,
                        npcTableStruct.getHomeChunkCoordinate(resident),
                        npcTableStruct.getTargetX(resident),
                        y,
                        npcTableStruct.getTargetZ(resident),
                        arriveBlocks,
                        deltaTime);

        if (!walking) {
            npcTableStruct.endWalk(resident);
            return;
        }

        npcTableStruct.getEntityInstance(resident).getEntityInputHandle().setWalk(true);
    }

    void attend(int resident) {
        npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), npcTableStruct.getTalker(resident));
    }

    // Return \\

    void returnHome(int resident, float deltaTime) {

        npcTableStruct.advanceWalk(resident, deltaTime);

        if (npcTableStruct.getWalkSeconds(resident) < EntitySetting.NPC_RETURN_MAX_SECONDS && npcSteerBranch.steer(
                resident,
                npcTableStruct.getHomeChunkCoordinate(resident),
                npcTableStruct.getHomeX(resident),
                npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident),
                EntitySetting.NPC_ARRIVE_DISTANCE_BLOCKS,
                deltaTime))
            return;

        npcTableStruct.setMind(resident, NpcMind.CALM);
        npcTableStruct.endWalk(resident);
    }
}

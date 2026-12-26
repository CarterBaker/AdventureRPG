package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.savepipeline.worldmemory.RemainsRecordStruct;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RemainsArpgBranch extends BranchPackage {

    /*
     * Turns a dead body into the tree it is saved as and back again. A body is kept as how it looks, what is on it,
     * which of its slots are still worn, which parts of it are here and how each lies, on the world's own axes, so one
     * saved near the edge of a face comes back right whichever way the chunks about it were laid out. A tree that no
     * longer matches the game is dropped with an error rather than guessed at.
     */

    // Internal
    private EntityManager entityManager;
    private RemainsManager remainsManager;
    private PlayerSaveBranch playerSaveBranch;
    private PlayerRestoreBranch playerRestoreBranch;
    private ItemArpgBranch itemArpgBranch;

    // Scratch
    private Quaternion turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.turnScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.entityManager = get(EntityManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.playerSaveBranch = get(PlayerSaveBranch.class);
        this.playerRestoreBranch = get(PlayerRestoreBranch.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
    }

    // Build \\

    RemainsRecordStruct build(RemainsInstance remainsInstance, ChunkInstance chunkInstance) {

        ArpgObjectStruct remainsArpg = new ArpgObjectStruct();
        long chunkCoordinate = resolveChunk(chunkInstance);

        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_CHUNK_X, Coordinate2Long.unpackX(chunkCoordinate));
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_CHUNK_Z, Coordinate2Long.unpackY(chunkCoordinate));
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_CLEAR_DAY, remainsInstance.getClearDay());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_IDENTITY, remainsInstance.getIdentity());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_KILLER, remainsInstance.getKillerIdentity());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_LAWFUL, remainsInstance.isLawful());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_DIVISIBLE, remainsInstance.isDivisible());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_DAY, remainsInstance.getDay());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_LEVEL, remainsInstance.getLevel());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_HEALTH, remainsInstance.getHealth());
        remainsArpg.addProperty(SaveSetting.REMAINS_KEY_FOUND, remainsInstance.isFound());
        remainsArpg.addProperty(
                SaveSetting.REMAINS_KEY_TEMPLATE,
                entityManager.getTemplateName(remainsInstance.getFigure().getEntityData()));
        remainsArpg.add(SaveSetting.REMAINS_KEY_LOOK, playerSaveBranch.buildLook(remainsInstance.getFigure()));
        remainsArpg.add(SaveSetting.REMAINS_KEY_VESSEL, itemArpgBranch.buildItem(remainsInstance.getVessel()));
        remainsArpg.add(SaveSetting.REMAINS_KEY_WORN, buildWorn(remainsInstance));
        remainsArpg.add(SaveSetting.REMAINS_KEY_PARTS, buildParts(
                remainsInstance, chunkInstance.getFrame().getTurns()));

        return new RemainsRecordStruct(chunkCoordinate, remainsInstance.getClearDay(), remainsArpg);
    }

    long resolveChunk(ChunkInstance chunkInstance) {
        return WorldWrapUtility.wrapAroundWorld(
                chunkInstance.getWorldHandle(), chunkInstance.getFrame().getCanonicalCoordinate());
    }

    private ArpgArrayStruct buildWorn(RemainsInstance remainsInstance) {

        ArpgArrayStruct wornArpg = new ArpgArrayStruct();
        InventoryHandle inventoryHandle = remainsInstance.getFigure().getInventoryHandle();
        ObjectArrayList<ContainerSlotStruct> slots = remainsInstance.getVessel().getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++) {

            EquipmentBoxStruct equipmentBoxStruct = inventoryHandle.findBox(slots.get(i).getItemInstance());

            wornArpg.add(equipmentBoxStruct != null ? equipmentBoxStruct.getBoxName() : SaveSetting.REMAINS_BOX_NONE);
        }

        return wornArpg;
    }

    private ArpgArrayStruct buildParts(RemainsInstance remainsInstance, int turns) {

        ArpgArrayStruct partsArpg = new ArpgArrayStruct();
        RagdollStruct ragdollStruct = remainsInstance.getRagdoll();
        BodyPartStruct[] bodyParts = remainsInstance.getBodyParts();

        for (int i = 0; i < bodyParts.length; i++) {

            if (!remainsInstance.hasPart(i))
                continue;

            ArpgObjectStruct partArpg = new ArpgObjectStruct();
            int offset = i * EngineSetting.AXIS_COUNT;
            int turn = i * EngineSetting.VECTOR4_COMPONENT_COUNT;
            float[] positions = ragdollStruct.getPositions();
            float x = positions[offset + EngineSetting.AXIS_X];
            float z = positions[offset + EngineSetting.AXIS_Z];

            turnQuarters(ragdollStruct.getTurns(), turn, turns);
            partArpg.addProperty(SaveSetting.REMAINS_KEY_NAME, bodyParts[i].getPartName());
            partArpg.addProperty(SaveSetting.REMAINS_KEY_WOUND, remainsInstance.getWounds()[i]);
            partArpg.addProperty(SaveSetting.REMAINS_KEY_X, turnX(x, z, turns));
            partArpg.addProperty(SaveSetting.REMAINS_KEY_Y, positions[offset + EngineSetting.AXIS_Y]);
            partArpg.addProperty(SaveSetting.REMAINS_KEY_Z, turnZ(x, z, turns));
            partArpg.addProperty(SaveSetting.REMAINS_KEY_TURN_W, turnScratch.getW());
            partArpg.addProperty(SaveSetting.REMAINS_KEY_TURN_X, turnScratch.getX());
            partArpg.addProperty(SaveSetting.REMAINS_KEY_TURN_Y, turnScratch.getY());
            partArpg.addProperty(SaveSetting.REMAINS_KEY_TURN_Z, turnScratch.getZ());
            partsArpg.add(partArpg);
        }

        return partsArpg;
    }

    // Read \\

    RemainsRecordStruct read(ArpgObjectStruct remainsArpg) {

        if (!ArpgUtility.hasNumber(remainsArpg, SaveSetting.REMAINS_KEY_CHUNK_X)
                || !ArpgUtility.hasNumber(remainsArpg, SaveSetting.REMAINS_KEY_CHUNK_Z)
                || !ArpgUtility.hasNumber(remainsArpg, SaveSetting.REMAINS_KEY_CLEAR_DAY))
            return null;

        return new RemainsRecordStruct(
                Coordinate2Long.pack(
                        remainsArpg.get(SaveSetting.REMAINS_KEY_CHUNK_X).getAsInt(),
                        remainsArpg.get(SaveSetting.REMAINS_KEY_CHUNK_Z).getAsInt()),
                remainsArpg.get(SaveSetting.REMAINS_KEY_CLEAR_DAY).getAsDouble(),
                remainsArpg);
    }

    // Restore \\

    RemainsInstance restore(RemainsRecordStruct remainsRecordStruct, ChunkInstance chunkInstance) {

        ArpgObjectStruct remainsArpg = remainsRecordStruct.getArpg();
        String templateName = remainsArpg.get(SaveSetting.REMAINS_KEY_TEMPLATE).getAsString();

        if (!entityManager.hasTemplate(templateName)) {
            errorLog("A body kept in the world is of no kind the game knows and was left out: " + templateName);
            return null;
        }

        EntityInstance entityInstance = entityManager.createPuppet(
                entityManager.getEntityHandleFromTemplateName(templateName),
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                new Vector3());
        ItemInstance vesselItemInstance =
                itemArpgBranch.restoreItem(remainsArpg.getAsObject(SaveSetting.REMAINS_KEY_VESSEL));

        if (vesselItemInstance == null || !vesselItemInstance.hasContainer()
                || !playerRestoreBranch.restoreLook(
                        remainsArpg.getAsObject(SaveSetting.REMAINS_KEY_LOOK), entityInstance)) {
            errorLog("A body kept in the world no longer matches the game and was left out.");
            return null;
        }

        BodyPartStruct[] bodyParts = entityInstance.getRaceData().getBodyParts();
        boolean[] present = new boolean[bodyParts.length];
        float[] wounds = new float[bodyParts.length];
        float[] positions = new float[bodyParts.length * EngineSetting.AXIS_COUNT];
        float[] turns = new float[bodyParts.length * EngineSetting.VECTOR4_COMPONENT_COUNT];

        restoreParts(
                remainsArpg.getAsArray(SaveSetting.REMAINS_KEY_PARTS), bodyParts, present, wounds, positions, turns,
                -chunkInstance.getFrame().getTurns());

        RemainsInstance remainsInstance = remainsManager.restore(entityInstance, present, positions, turns);

        System.arraycopy(wounds, 0, remainsInstance.getWounds(), 0, wounds.length);
        restoreWorn(remainsArpg.getAsArray(SaveSetting.REMAINS_KEY_WORN), vesselItemInstance, entityInstance);
        remainsInstance.setVessel(vesselItemInstance);
        remainsInstance.remember(
                remainsArpg.get(SaveSetting.REMAINS_KEY_IDENTITY).getAsLong(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_KILLER).getAsLong(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_LAWFUL).getAsBoolean(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_DIVISIBLE).getAsBoolean(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_DAY).getAsDouble(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_LEVEL).getAsInt(),
                remainsArpg.get(SaveSetting.REMAINS_KEY_HEALTH).getAsFloat());
        remainsInstance.setFound(
                remainsArpg.get(SaveSetting.REMAINS_KEY_FOUND).getAsBoolean(), remainsRecordStruct.getClearDay());

        return remainsInstance;
    }

    private static void restoreWorn(
            ArpgArrayStruct wornArpg,
            ItemInstance vesselItemInstance,
            EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        ObjectArrayList<ContainerSlotStruct> slots = vesselItemInstance.getContainerInstance().getSlots();

        for (int i = 0; i < Math.min(slots.size(), wornArpg.size()); i++) {

            EquipmentBoxStruct equipmentBoxStruct = inventoryHandle.findBox(wornArpg.get(i).getAsString());

            if (equipmentBoxStruct == null)
                continue;

            inventoryHandle.unequip(equipmentBoxStruct);
            inventoryHandle.restore(equipmentBoxStruct, slots.get(i).getItemInstance());
        }
    }

    private void restoreParts(
            ArpgArrayStruct partsArpg,
            BodyPartStruct[] bodyParts,
            boolean[] present,
            float[] wounds,
            float[] positions,
            float[] turns,
            int quarters) {
        for (int i = 0; i < partsArpg.size(); i++) {

            ArpgObjectStruct partArpg = partsArpg.get(i).getAsObject();
            int part = findPart(bodyParts, partArpg.get(SaveSetting.REMAINS_KEY_NAME).getAsString());

            if (part == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int offset = part * EngineSetting.AXIS_COUNT;
            int turn = part * EngineSetting.VECTOR4_COMPONENT_COUNT;
            float x = partArpg.get(SaveSetting.REMAINS_KEY_X).getAsFloat();
            float z = partArpg.get(SaveSetting.REMAINS_KEY_Z).getAsFloat();

            present[part] = true;
            wounds[part] = partArpg.get(SaveSetting.REMAINS_KEY_WOUND).getAsFloat();
            positions[offset + EngineSetting.AXIS_X] = turnX(x, z, quarters);
            positions[offset + EngineSetting.AXIS_Y] = partArpg.get(SaveSetting.REMAINS_KEY_Y).getAsFloat();
            positions[offset + EngineSetting.AXIS_Z] = turnZ(x, z, quarters);
            turnScratch.set(
                    partArpg.get(SaveSetting.REMAINS_KEY_TURN_W).getAsFloat(),
                    partArpg.get(SaveSetting.REMAINS_KEY_TURN_X).getAsFloat(),
                    partArpg.get(SaveSetting.REMAINS_KEY_TURN_Y).getAsFloat(),
                    partArpg.get(SaveSetting.REMAINS_KEY_TURN_Z).getAsFloat());
            System.arraycopy(turnScratch.val, 0, turns, turn, EngineSetting.VECTOR4_COMPONENT_COUNT);
            turnQuarters(turns, turn, quarters);
            System.arraycopy(turnScratch.val, 0, turns, turn, EngineSetting.VECTOR4_COMPONENT_COUNT);
        }
    }

    private static int findPart(BodyPartStruct[] bodyParts, String partName) {

        for (int i = 0; i < bodyParts.length; i++)
            if (bodyParts[i].getPartName().equals(partName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Axes \\

    private static float turnX(float x, float z, int turns) {

        float center = EngineSetting.CHUNK_SIZE * EngineSetting.HALF;

        return (float) GlobeUtility.turnX((double) x - center, (double) z - center, turns) + center;
    }

    private static float turnZ(float x, float z, int turns) {

        float center = EngineSetting.CHUNK_SIZE * EngineSetting.HALF;

        return (float) GlobeUtility.turnZ((double) x - center, (double) z - center, turns) + center;
    }

    private void turnQuarters(float[] source, int offset, int turns) {
        turnScratch
                .setFromAxisAngle(0f, 1f, 0f, -turns * EngineSetting.QUARTER_TURN_RADIANS)
                .multiply(
                        source[offset],
                        source[offset + PhysicsSetting.RAGDOLL_TURN_X],
                        source[offset + PhysicsSetting.RAGDOLL_TURN_Y],
                        source[offset + PhysicsSetting.RAGDOLL_TURN_Z]);
    }
}

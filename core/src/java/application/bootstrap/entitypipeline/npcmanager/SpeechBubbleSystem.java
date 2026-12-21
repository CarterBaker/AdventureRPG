package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.SpeechLineUtility;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class SpeechBubbleSystem extends SystemPackage {

    /*
     * Shows every line hanging over a being's head as a comic speech bubble in
     * this window, as games show barks: one bubble menu to each of
     * NpcManager's speech slots, opened hidden once and shown while its slot
     * holds a line whose speaker stands in the player's world, within
     * SPEECH_BUBBLE_RANGE_BLOCKS of the camera, in front of it and seen from
     * it — a ray from the camera to the speaker's eye meeting no solid block,
     * so no bubble shows through a wall, floor or hill. Each frame
     * the speaker's head is placed relative to the player's chunk, the frame
     * the camera sees from, and projected through the camera; the bubble is
     * moved to the nearest of SPEECH_BUBBLE_POSITION_STEPS across and up the
     * screen, one nested element taking the step across and one the step up,
     * so every position it can take is made once and placing it allocates
     * nothing. A bubble's words are rewritten only when its slot's line changes.
     */

    // Internal
    private MenuManager menuManager;
    private NpcManager npcManager;
    private PlayerManager playerManager;
    private RaycastManager raycastManager;

    // Bubbles
    private MenuInstance[] bubbles;
    private int[] bubbleRevisions;
    private boolean[] bubbleShown;

    // Steps
    private DimensionVector2Struct[] acrossSteps;
    private DimensionVector2Struct[] upSteps;

    // Scratch
    private Vector3 headScratch;
    private Vector3 screenScratch;
    private Vector3 eyeScratch;
    private Vector3 directionScratch;
    private BlockCastStruct blockCastStruct;

    // Internal \\

    @Override
    protected void create() {

        int steps = EntitySetting.SPEECH_BUBBLE_POSITION_STEPS;
        DimensionValueStruct noneDimensionValueStruct = DimensionValueStruct.ofAbsolute(0f);

        // Steps
        this.acrossSteps = new DimensionVector2Struct[steps + 1];
        this.upSteps = new DimensionVector2Struct[steps + 1];

        for (int step = 0; step <= steps; step++) {

            DimensionValueStruct shareDimensionValueStruct =
                    DimensionValueStruct.ofPercent(step * EngineSetting.PERCENT_MAX / steps);

            acrossSteps[step] = new DimensionVector2Struct(shareDimensionValueStruct, noneDimensionValueStruct);
            upSteps[step] = new DimensionVector2Struct(noneDimensionValueStruct, shareDimensionValueStruct);
        }

        // Scratch
        this.headScratch = new Vector3();
        this.screenScratch = new Vector3();
        this.eyeScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.npcManager = get(NpcManager.class);
        this.playerManager = get(PlayerManager.class);
        this.raycastManager = get(RaycastManager.class);
    }

    @Override
    protected void awake() {

        int count = npcManager.getSpeeches().length;

        // Bubbles
        this.bubbles = new MenuInstance[count];
        this.bubbleRevisions = new int[count];
        this.bubbleShown = new boolean[count];

        for (int i = 0; i < count; i++) {
            bubbles[i] = menuManager.openMenu(EntitySetting.MENU_SPEECH_BUBBLE, context.getWindow());
            bubbles[i].hide();
            bubbleRevisions[i] = EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Update \\

    @Override
    protected void update() {

        int windowID = context.getWindow().getWindowID();
        NpcSpeechStruct[] speeches = npcManager.getSpeeches();
        boolean playing = playerManager.isPlayingForWindow(windowID);

        for (int i = 0; i < bubbles.length; i++)
            show(i, playing && place(i, speeches[i], windowID));
    }

    private boolean place(int bubble, NpcSpeechStruct npcSpeechStruct, int windowID) {

        EntityInstance speakerEntityInstance = npcSpeechStruct.getSpeaker();
        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        if (speakerEntityInstance == null
                || speakerEntityInstance.getWorldHandle() != playerEntityInstance.getWorldHandle())
            return false;

        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);
        long viewerChunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        Vector3 head = resolvePoint(speakerEntityInstance, viewerChunkCoordinate,
                speakerEntityInstance.getSize().y + EntitySetting.SPEECH_BUBBLE_HEAD_LIFT_BLOCKS, headScratch);
        Matrix4 viewProjection = cameraInstance.getViewProjection();
        float clipW = TransformUtility.resolveClipW(viewProjection, head.x, head.y, head.z);
        float range = EntitySetting.SPEECH_BUBBLE_RANGE_BLOCKS;

        if (clipW <= EngineSetting.DIVISION_EPSILON
                || resolveDistanceSquared(cameraInstance.getPosition(), head) > range * range
                || !isSeen(cameraInstance, speakerEntityInstance, viewerChunkCoordinate))
            return false;

        Vector3 screen = TransformUtility.transformProjected(viewProjection, head.x, head.y, head.z, screenScratch);
        MenuInstance menuInstance = bubbles[bubble];

        menuInstance.getEntryPoint(EntitySetting.ENTRY_SPEECH_BUBBLE_ACROSS)
                .setPositionOverride(acrossSteps[resolveStep(screen.x)]);
        menuInstance.getEntryPoint(EntitySetting.ENTRY_SPEECH_BUBBLE_UP)
                .setPositionOverride(upSteps[resolveStep(screen.y)]);

        if (npcSpeechStruct.getRevision() != bubbleRevisions[bubble]) {
            bubbleRevisions[bubble] = npcSpeechStruct.getRevision();
            SpeechLineUtility.showLines(
                    menuInstance,
                    EntitySetting.ENTRY_SPEECH_BUBBLE_LINE,
                    EntitySetting.SPEECH_BUBBLE_LINES,
                    EntitySetting.SPEECH_BUBBLE_LINE_LENGTH,
                    npcSpeechStruct.getText());
        }

        return true;
    }

    private Vector3 resolvePoint(
            EntityInstance speakerEntityInstance,
            long viewerChunkCoordinate,
            float height,
            Vector3 out) {

        Vector3 position = speakerEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = speakerEntityInstance.getSize();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                speakerEntityInstance.getWorldHandle(),
                viewerChunkCoordinate,
                speakerEntityInstance.getWorldPositionStruct().getChunkCoordinate());

        return out.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x + size.x * EngineSetting.HALF,
                position.y + speakerEntityInstance.getEntityStateHandle().getGroundOffset() + height,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z + size.z * EngineSetting.HALF);
    }

    private boolean isSeen(
            CameraInstance cameraInstance,
            EntityInstance speakerEntityInstance,
            long viewerChunkCoordinate) {

        Vector3 from = cameraInstance.getPosition();
        Vector3 eye = resolvePoint(
                speakerEntityInstance, viewerChunkCoordinate, speakerEntityInstance.getEyeHeight(), eyeScratch);
        float x = eye.x - from.x;
        float y = eye.y - from.y;
        float z = eye.z - from.z;
        float distance = (float) Math.sqrt(x * x + y * y + z * z);

        if (distance <= EngineSetting.DIVISION_EPSILON)
            return true;

        directionScratch.set(x / distance, y / distance, z / distance);
        raycastManager.castSolidBlock(viewerChunkCoordinate, from, directionScratch, distance, blockCastStruct);

        return !blockCastStruct.isHit() || blockCastStruct.getDistance() >= distance;
    }

    private float resolveDistanceSquared(Vector3 from, Vector3 to) {

        float x = to.x - from.x;
        float y = to.y - from.y;
        float z = to.z - from.z;

        return x * x + y * y + z * z;
    }

    private int resolveStep(float ndc) {

        int steps = EntitySetting.SPEECH_BUBBLE_POSITION_STEPS;

        return Math.clamp(Math.round((ndc * EngineSetting.HALF + EngineSetting.HALF) * steps), 0, steps);
    }

    private void show(int bubble, boolean shown) {

        if (shown == bubbleShown[bubble])
            return;

        bubbleShown[bubble] = shown;

        if (shown)
            bubbles[bubble].show();
        else
            bubbles[bubble].hide();
    }
}

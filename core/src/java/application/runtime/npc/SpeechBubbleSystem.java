package application.runtime.npc;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcSpeechStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.runtime.RuntimeSetting;
import application.runtime.menueventsmanager.util.SpeechLineUtility;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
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

    // Steps — every position across and up, as a share of the screen
    private DimensionVector2Struct[] acrossSteps;
    private DimensionVector2Struct[] upSteps;

    // Scratch
    private Vector3 headScratch;
    private Vector3 eyeScratch;
    private Vector3 directionScratch;
    private BlockCastStruct blockCast;

    // Base \\

    @Override
    protected void create() {

        int steps = RuntimeSetting.SPEECH_BUBBLE_POSITION_STEPS;
        DimensionValueStruct none = DimensionValueStruct.ofAbsolute(0f);

        // Steps
        this.acrossSteps = new DimensionVector2Struct[steps + 1];
        this.upSteps = new DimensionVector2Struct[steps + 1];

        for (int step = 0; step <= steps; step++) {

            DimensionValueStruct share = DimensionValueStruct.ofPercent(step * EngineSetting.PERCENT_MAX / steps);

            acrossSteps[step] = new DimensionVector2Struct(share, none);
            upSteps[step] = new DimensionVector2Struct(none, share);
        }

        // Scratch
        this.headScratch = new Vector3();
        this.eyeScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.blockCast = new BlockCastStruct();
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
            bubbles[i] = menuManager.openMenu(RuntimeSetting.MENU_SPEECH_BUBBLE, context.getWindow());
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

    // The bubble moved over its speaker's head, false when its slot holds no line it can show
    private boolean place(int bubble, NpcSpeechStruct speech, int windowID) {

        EntityInstance speaker = speech.getSpeaker();
        EntityInstance player = playerManager.getPlayerForWindow(windowID);

        if (speaker == null || speaker.getWorldHandle() != player.getWorldHandle())
            return false;

        CameraInstance camera = playerManager.getCameraForWindow(windowID);
        long viewerChunkCoordinate = player.getWorldPositionStruct().getChunkCoordinate();
        Vector3 head = resolvePoint(speaker, viewerChunkCoordinate,
                speaker.getSize().y + RuntimeSetting.SPEECH_BUBBLE_HEAD_LIFT_BLOCKS, headScratch);
        float[] matrix = camera.getViewProjection().val;
        float clipX = matrix[0] * head.x + matrix[4] * head.y + matrix[8] * head.z + matrix[12];
        float clipY = matrix[1] * head.x + matrix[5] * head.y + matrix[9] * head.z + matrix[13];
        float clipW = matrix[3] * head.x + matrix[7] * head.y + matrix[11] * head.z + matrix[15];
        float range = RuntimeSetting.SPEECH_BUBBLE_RANGE_BLOCKS;

        if (clipW <= EngineSetting.DIVISION_EPSILON || resolveDistanceSquared(camera.getPosition(), head) > range * range
                || !isSeen(camera, speaker, viewerChunkCoordinate))
            return false;

        MenuInstance menu = bubbles[bubble];

        menu.getEntryPoint(RuntimeSetting.ENTRY_SPEECH_BUBBLE_ACROSS)
                .setPositionOverride(acrossSteps[resolveStep(clipX / clipW)]);
        menu.getEntryPoint(RuntimeSetting.ENTRY_SPEECH_BUBBLE_UP)
                .setPositionOverride(upSteps[resolveStep(clipY / clipW)]);

        if (speech.getRevision() != bubbleRevisions[bubble]) {
            bubbleRevisions[bubble] = speech.getRevision();
            SpeechLineUtility.showLines(
                    menu,
                    RuntimeSetting.ENTRY_SPEECH_BUBBLE_LINE,
                    RuntimeSetting.SPEECH_BUBBLE_LINES,
                    RuntimeSetting.SPEECH_BUBBLE_LINE_LENGTH,
                    speech.getText());
        }

        return true;
    }

    // A point a height over the ground the speaker is drawn standing on, in the frame of the chunk the player stands
    // in, the frame the camera sees from
    private Vector3 resolvePoint(EntityInstance speaker, long viewerChunkCoordinate, float height, Vector3 out) {

        Vector3 position = speaker.getWorldPositionStruct().getPosition();
        Vector3 size = speaker.getSize();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                speaker.getWorldHandle(),
                viewerChunkCoordinate,
                speaker.getWorldPositionStruct().getChunkCoordinate());

        return out.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x + size.x * 0.5f,
                position.y + speaker.getEntityStateHandle().getGroundOffset() + height,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z + size.z * 0.5f);
    }

    // True when a ray from the camera to the speaker's eye meets no solid block first, so the speaker is seen
    private boolean isSeen(CameraInstance camera, EntityInstance speaker, long viewerChunkCoordinate) {

        Vector3 from = camera.getPosition();
        Vector3 eye = resolvePoint(speaker, viewerChunkCoordinate, speaker.getEyeHeight(), eyeScratch);
        float x = eye.x - from.x;
        float y = eye.y - from.y;
        float z = eye.z - from.z;
        float distance = (float) Math.sqrt(x * x + y * y + z * z);

        if (distance <= EngineSetting.DIVISION_EPSILON)
            return true;

        directionScratch.set(x / distance, y / distance, z / distance);
        raycastManager.castSolidBlock(viewerChunkCoordinate, from, directionScratch, distance, blockCast);

        return !blockCast.isHit() || blockCast.getDistance() >= distance;
    }

    private float resolveDistanceSquared(Vector3 from, Vector3 to) {

        float x = to.x - from.x;
        float y = to.y - from.y;
        float z = to.z - from.z;

        return x * x + y * y + z * z;
    }

    // The step nearest a point across the screen, from -1 at one edge to 1 at the other
    private int resolveStep(float ndc) {

        int steps = RuntimeSetting.SPEECH_BUBBLE_POSITION_STEPS;

        return Math.clamp(Math.round((ndc * 0.5f + 0.5f) * steps), 0, steps);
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

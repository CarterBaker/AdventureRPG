package editor.bootstrap.charactereditorpipeline.charactermesh;

import editor.bootstrap.stamppipeline.stamp.StampHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterPartPlacementStruct extends StructPackage {

    /*
     * Where one body part would join the character: the stamp, the point on
     * the body it joins at and the way the surface faces there, the hole's
     * radius, the bone its top bones hang from and the side its bones are
     * named for, whether it is mirrored across the body, and the matrix
     * carrying the stamp's space into the bind pose, its turn and scale kept
     * apart for the bones, with the one carrying the bind pose to where the
     * view poses it, the host bone's skinning, for the ghost. A part joins either an open loop already in the
     * body or a hole cut where it is aimed; a root part starts the body over.
     * A fur stamp's placement holds instead the cards it lays, each card's
     * frame in the bind pose and the face it roots on with where on it. The
     * refusal says why a placement cannot join, null when it can. One
     * placement is kept per viewport and filled again as the pointer moves;
     * its cards' storage only grows.
     */

    // Stamp
    private StampHandle stampHandle;

    // Target
    private final Vector3 point;
    private final Vector3 normal;
    private float radius;
    private String hostBoneName;
    private String side;
    private boolean onLoop;
    private boolean root;
    private boolean bound;
    private int attachPoint;

    // Transform
    private final Matrix4 transform;
    private final Matrix4 rotation;
    private float scale;
    private boolean mirrored;

    // Posed
    private final Matrix4 posed;

    // Fur
    private final ObjectArrayList<Matrix4> furFrames;
    private final IntArrayList furFaces;
    private final FloatArrayList furShares;
    private int furCount;

    // State
    private String refusal;
    private boolean shown;

    // Constructor \\

    public CharacterPartPlacementStruct() {

        // Target
        this.point = new Vector3();
        this.normal = new Vector3();
        this.side = "";
        this.attachPoint = EngineSetting.INDEX_NOT_FOUND;

        // Transform
        this.transform = new Matrix4();
        this.rotation = new Matrix4();
        this.scale = 1f;

        // Posed
        this.posed = new Matrix4(1f);

        // Fur
        this.furFrames = new ObjectArrayList<>();
        this.furFaces = new IntArrayList();
        this.furShares = new FloatArrayList();
    }

    // Management \\

    public void clear() {

        this.stampHandle = null;
        this.shown = false;
        this.refusal = null;
        this.onLoop = false;
        this.root = false;
        this.bound = false;
        this.mirrored = false;
        this.hostBoneName = null;
        this.side = "";
        this.attachPoint = EngineSetting.INDEX_NOT_FOUND;
        posed.set(1f);
        clearFur();
    }

    public void begin(StampHandle stampHandle, float scale) {

        clear();
        this.stampHandle = stampHandle;
        this.scale = scale;
        this.shown = true;
    }

    public void set(CharacterPartPlacementStruct otherCharacterPartPlacementStruct) {

        this.stampHandle = otherCharacterPartPlacementStruct.stampHandle;
        this.point.set(otherCharacterPartPlacementStruct.point);
        this.normal.set(otherCharacterPartPlacementStruct.normal);
        this.radius = otherCharacterPartPlacementStruct.radius;
        this.hostBoneName = otherCharacterPartPlacementStruct.hostBoneName;
        this.side = otherCharacterPartPlacementStruct.side;
        this.onLoop = otherCharacterPartPlacementStruct.onLoop;
        this.root = otherCharacterPartPlacementStruct.root;
        this.bound = otherCharacterPartPlacementStruct.bound;
        this.attachPoint = otherCharacterPartPlacementStruct.attachPoint;
        this.transform.set(otherCharacterPartPlacementStruct.transform);
        this.rotation.set(otherCharacterPartPlacementStruct.rotation);
        this.scale = otherCharacterPartPlacementStruct.scale;
        this.mirrored = otherCharacterPartPlacementStruct.mirrored;
        this.posed.set(otherCharacterPartPlacementStruct.posed);
        this.refusal = otherCharacterPartPlacementStruct.refusal;
        this.shown = otherCharacterPartPlacementStruct.shown;
    }

    public void setTarget(float x, float y, float z, float nx, float ny, float nz, float radius, boolean onLoop) {

        this.point.set(x, y, z);
        this.normal.set(nx, ny, nz);
        this.radius = radius;
        this.onLoop = onLoop;
    }

    public void setHost(String hostBoneName, String side, int attachPoint) {

        this.hostBoneName = hostBoneName;
        this.side = side;
        this.attachPoint = attachPoint;
    }

    public void setRoot(boolean root) {
        this.root = root;
    }

    public void setBound(boolean bound) {
        this.bound = bound;
    }

    public void setMirrored(boolean mirrored) {
        this.mirrored = mirrored;
    }

    public void refuse(String refusal) {
        if (this.refusal == null)
            this.refusal = refusal;
    }

    // Fur \\

    public void clearFur() {

        this.furCount = 0;
        furFaces.clear();
        furShares.clear();
    }

    public Matrix4 addFurCard(int faceIndex, float u, float v) {

        if (furFrames.size() == furCount)
            furFrames.add(new Matrix4());

        furFaces.add(faceIndex);
        furShares.add(u);
        furShares.add(v);

        return furFrames.get(furCount++);
    }

    public int getFurCount() {
        return furCount;
    }

    public Matrix4 getFurFrame(int card) {
        return furFrames.get(card);
    }

    public int getFurFace(int card) {
        return furFaces.getInt(card);
    }

    public float getFurU(int card) {
        return furShares.getFloat(card * EngineSetting.VECTOR2_COMPONENT_COUNT);
    }

    public float getFurV(int card) {
        return furShares.getFloat(card * EngineSetting.VECTOR2_COMPONENT_COUNT + 1);
    }

    // Accessible \\

    public StampHandle getStampHandle() {
        return stampHandle;
    }

    public Vector3 getPoint() {
        return point;
    }

    public Vector3 getNormal() {
        return normal;
    }

    public float getRadius() {
        return radius;
    }

    public String getHostBoneName() {
        return hostBoneName;
    }

    public String getSide() {
        return side;
    }

    public boolean isOnLoop() {
        return onLoop;
    }

    public boolean isRoot() {
        return root;
    }

    public boolean isBound() {
        return bound;
    }

    public int getAttachPoint() {
        return attachPoint;
    }

    public Matrix4 getTransform() {
        return transform;
    }

    public Matrix4 getRotation() {
        return rotation;
    }

    public float getScale() {
        return scale;
    }

    public boolean isMirrored() {
        return mirrored;
    }

    public Matrix4 getPosed() {
        return posed;
    }

    public String getRefusal() {
        return refusal;
    }

    public boolean isShown() {
        return shown;
    }

    public boolean isValid() {
        return shown && refusal == null;
    }

    public boolean joinsAtOnce() {
        return root || bound || stampHandle != null && stampHandle.hasFur();
    }
}

package editor.bootstrap.charactereditorpipeline.charactereditor;

import engine.util.mathematics.matrices.Matrix4;

public interface CharacterBoneSource {

    /*
     * The bones a character viewport draws, read the way the viewport's tool
     * poses them: a posed character's rig, or a rig being edited at its bind
     * joints. Bones are by their index in that rig, parents before children.
     */

    int getBoneCount();

    int getBoneParent(int boneIndex);

    String getBoneName(int boneIndex);

    Matrix4 getBoneWorldMatrix(int boneIndex);

    float getBoneSize(int boneIndex);

    boolean isBoneShown(int boneIndex);

    boolean isFacialPartBone(int boneIndex);

    int getSelectedBone();
}

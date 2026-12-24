package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColor;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class CharacterLookBranch extends BranchPackage {

    /*
     * Puts the character editor's preview look on an appearance: the gender
     * it is made as, with the body and features that gender wears, the tone
     * worn of every color, every slider, the blink, the build and the head
     * shape. Every viewport that shows the active character — the Character
     * Editor's on every layer, its Face layer's too — takes its look from
     * here, so all show one face. A neutral look holds every slider at
     * nothing and the eyes open, as the mesh is authored; a still face never
     * blinks on its own. The sliders are staged and taken up in the one
     * proportions pass the build sets off, the gear chosen for each slot is
     * worn as its model for the rig and gender, and the spring chains run as
     * the meshes worn now weigh onto them.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;

    // Internal \\

    @Override
    protected void get() {
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    // Look \\

    void apply(AppearanceHandle appearanceHandle, AppearanceData appearanceData, boolean neutral, boolean stillFace) {

        Vector3 headProportion = characterEditorManager.getHeadProportion();
        short genderID = characterEditorManager.getPreviewGenderID();
        float blink = characterEditorManager.getBlink();

        if (appearanceHandle.getGenderID() != genderID)
            appearanceHandle.setGender(genderID);

        for (CharacterEditorColor color : CharacterEditorColor.VALUES) {

            Color tone = resolveTone(
                    appearanceData.getPalette(color.getSkinnedColor()),
                    appearanceData.getColor(color.getSkinnedColor()),
                    characterEditorManager.getToneIndex(color));

            appearanceHandle.setColor(color.getSkinnedColor(), tone.r, tone.g, tone.b);
        }

        for (int i = 0; i < appearanceData.getShapeCount(); i++)
            appearanceHandle.stageShapeValue(i, neutral ? 0f : characterEditorManager.getShapeValue(i));

        appearanceHandle.setFaceAnimated(!neutral && !stillFace && blink <= 0f);
        appearanceHandle.setBlink(neutral ? 0f : blink);
        appearanceHandle.setWeightRatio(characterEditorManager.getWeightRatio());
        appearanceHandle.setHeadProportion(headProportion.x, headProportion.y, headProportion.z);

        EquipmentBoxStruct[] equipmentBoxes = characterEditorManager.getPreviewBoxes();
        int boxCount = Math.min(appearanceHandle.getWornModelCount(), equipmentBoxes.length);

        for (int i = 0; i < boxCount; i++)
            appearanceHandle.setWornModel(i, characterEditorManager.resolvePreviewWornModel(
                    equipmentBoxes[i], appearanceData.getRigHandle(), genderID));

        appearanceHandle.resolveWorn();
    }

    private Color resolveTone(Color[] palette, Color defaultColor, int toneIndex) {
        return toneIndex >= 0 && toneIndex < palette.length ? palette[toneIndex] : defaultColor;
    }
}

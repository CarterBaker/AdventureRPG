package editor.bootstrap.charactereditorpipeline.characterdocument;

import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.InstancePackage;
import engine.util.arpg.ArpgObjectStruct;

public class CharacterDocumentInstance extends InstancePackage {

    /*
     * One character open in the character editor: a race, by its name, whose
     * ARPG InfoManager owns; or a model from the workspace, a skinned mesh on
     * one of the game's rigs, by its name, previewed through a race built in
     * memory only (the template), which is null while the model is blank, its
     * body not yet started. The last preview built is kept, and the preview
     * revision moves every time a new one is built so viewports know to pose
     * it again; a refused rebuild keeps the last good preview and remembers
     * why it was refused.
     */

    // Identity
    private String raceName;

    // Model
    private String modelName;
    private RigHandle modelRigHandle;
    private ArpgObjectStruct templateArpg;

    // Preview
    private RaceHandle previewRaceHandle;
    private String previewError;
    private int previewRevision;

    // Constructor \\

    public void constructor(String raceName) {

        // Identity
        this.raceName = raceName;
    }

    public void constructModel(String raceName, String modelName, RigHandle modelRigHandle) {

        // Identity
        this.raceName = raceName;

        // Model
        this.modelName = modelName;
        this.modelRigHandle = modelRigHandle;
    }

    // Management \\

    public void setTemplate(ArpgObjectStruct templateArpg) {
        this.templateArpg = templateArpg;
    }

    public void setPreview(RaceHandle previewRaceHandle) {

        this.previewRaceHandle = previewRaceHandle;
        this.previewError = null;
        this.previewRevision++;
    }

    public void refusePreview(String previewError) {
        this.previewError = previewError;
    }

    // Accessible \\

    public String getRaceName() {
        return raceName;
    }

    public boolean isModel() {
        return modelName != null;
    }

    public boolean isBlank() {
        return isModel() && templateArpg == null;
    }

    public String getModelName() {
        return modelName;
    }

    public RigHandle getRigHandle() {
        return hasPreview() ? getPreviewData().getRigHandle() : modelRigHandle;
    }

    public ArpgObjectStruct getTemplateArpg() {
        return templateArpg;
    }

    public boolean hasPreview() {
        return previewRaceHandle != null;
    }

    public RaceData getPreviewData() {
        return previewRaceHandle.getRaceData();
    }

    public boolean hasPreviewError() {
        return previewError != null;
    }

    public String getPreviewError() {
        return previewError;
    }

    public int getPreviewRevision() {
        return previewRevision;
    }
}

package editor.bootstrap.constructeditorpipeline.connections;

import editor.bootstrap.layerspipeline.layers.LayersProvider;

public interface ConnectionsDropProvider extends LayersProvider {

    /*
     * A window a piece carried out of the Palette tab joins its assembly in.
     * Let go over the window, the piece joins at the layer picked; let go
     * over the Layers tab while it lists the window's stack, at the row
     * under the pointer. The first piece stands alone wherever it is let go.
     */

    boolean dropPiece(String constructName, String layerKey);
}

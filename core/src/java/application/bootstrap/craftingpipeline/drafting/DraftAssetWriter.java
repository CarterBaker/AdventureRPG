package application.bootstrap.craftingpipeline.drafting;

import engine.util.arpg.ArpgObjectStruct;

@FunctionalInterface
public interface DraftAssetWriter {

    /*
     * Writes what a drafting table keeps in the game's assets in place of
     * the table writing the file itself, as the editor writes every content
     * file through InfoManager; the reason it refused, empty once written.
     */

    String write(String resourceName, ArpgObjectStruct arpg);
}

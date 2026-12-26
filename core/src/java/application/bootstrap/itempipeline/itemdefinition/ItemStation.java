package application.bootstrap.itempipeline.itemdefinition;

public enum ItemStation {

    /*
     * The work an item standing in the world or aboard a vehicle is used for,
     * named in lower case by item data. Activating a station opens it in the
     * runtime, as activating a container opens its contents: a shipwright's
     * drafting table opens the table ships are drawn at, an architect's
     * table the table structures are drawn at, a builder's bench the map
     * structures are placed on, and a painter's easel the canvas the designs
     * ships fly are painted on. A WORKSHOP station is one things are made at
     * by hand, as an anvil or a workbench is: the kinds of work done there
     * are named by the work itself, and its container is its open top, where
     * what is worked on lies. NONE marks an item that is no station.
     */

    NONE,
    SHIPWRIGHT,
    PAINTER,
    ARCHITECT,
    BUILDER,
    WORKSHOP
}

package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import engine.root.StructPackage;

public class PassageTimberStruct extends StructPackage {

    /*
     * What is built of timber along a passage open to the sky, from its "timber": the blocks of its decks, rails
     * and posts, each laid in an architecture's slot, RESERVED for none, how wide its decks are, how far apart its
     * bridges cross from ledge to ledge, and how many boardwalks climb its walls.
     */

    // Blocks
    private final short deckBlockID;
    private final short deckSlotID;
    private final short railBlockID;
    private final short railSlotID;
    private final short postBlockID;
    private final short postSlotID;

    // Decks
    private final int widthBlocks;
    private final LayoutRangeStruct bridgeSpacingBlocksLayoutRangeStruct;
    private final LayoutRangeStruct boardwalkCountLayoutRangeStruct;

    // Constructor \\

    public PassageTimberStruct(
            short deckBlockID,
            short deckSlotID,
            short railBlockID,
            short railSlotID,
            short postBlockID,
            short postSlotID,
            int widthBlocks,
            LayoutRangeStruct bridgeSpacingBlocksLayoutRangeStruct,
            LayoutRangeStruct boardwalkCountLayoutRangeStruct) {

        // Blocks
        this.deckBlockID = deckBlockID;
        this.deckSlotID = deckSlotID;
        this.railBlockID = railBlockID;
        this.railSlotID = railSlotID;
        this.postBlockID = postBlockID;
        this.postSlotID = postSlotID;

        // Decks
        this.widthBlocks = widthBlocks;
        this.bridgeSpacingBlocksLayoutRangeStruct = bridgeSpacingBlocksLayoutRangeStruct;
        this.boardwalkCountLayoutRangeStruct = boardwalkCountLayoutRangeStruct;
    }

    // Accessible \\

    public short getDeckBlockID() {
        return deckBlockID;
    }

    public short getDeckSlotID() {
        return deckSlotID;
    }

    public short getRailBlockID() {
        return railBlockID;
    }

    public short getRailSlotID() {
        return railSlotID;
    }

    public short getPostBlockID() {
        return postBlockID;
    }

    public short getPostSlotID() {
        return postSlotID;
    }

    public int getWidthBlocks() {
        return widthBlocks;
    }

    public LayoutRangeStruct getBridgeSpacingBlocks() {
        return bridgeSpacingBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getBoardwalkCount() {
        return boardwalkCountLayoutRangeStruct;
    }
}

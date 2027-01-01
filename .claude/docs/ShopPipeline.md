# ShopPipeline

Code guide to `application.bootstrap.shoppipeline`: every kind of shop, every shop standing in the world, prices, money
and deals. The design is `Shop.md`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

A kind of shop is a file in `assets/shops/` (Shops schema). A construct lists the kinds it may be under `"shops"`, and
an NPC may name one it carries (`"shop"`, the peddler). `ShopPipeline` is created after the loot pipeline, whose way of
forging gear its stock shares, and ahead of the entity and world pipelines.

## Where everything lives

| Folder | Holds |
|---|---|
| `shopmanager/` | `ShopManager` (palette, the shops of the world, every outside call), `ShopLoader`, `ShopBuilder`, `ShopStockBranch` (what a shop has and its till), `ShopDisplayBranch` (goods on shelves), `ShopPriceBranch` (worth, asking and giving), `ShopPurseBranch` (coins, and money read from and put into words), `ShopDealBranch` (bill, offer, haggling) |
| `shop/` | `ShopData`, `ShopHandle`, `ShopInstance` (one shop in the world), `ShopLineStruct` (a line of stock), `ShopGoodStruct` (one good) |

Elsewhere: `NpcKeeperBranch` (`entitypipeline/npcmanager/`) puts shops in people's hands; `ShopBranch`
(`menupipeline/menueventsmanager/menus/shop/`) is the keeper's list; `DialogueMatter`, `DialogueMatterStruct` and
`DialogueValue` carry the business into a talk (`DialoguePipeline.md`); the till and sold goods are in the world's
memory (`SavePipeline.md`).

## Who owns each operation

- **A shop comes and goes with its place.** `NpcKeeperBranch.stand()` calls `ShopManager.stand()` once the household's
  things stand, and `close()` when the place leaves; a peddler's goes through `open()`. Which kind a building is, is
  drawn from its identity among the construct's `"shops"`.
- **Who keeps it:** `NpcKeeperBranch.appoint()`, the member at home with the lowest `NpcHouseholdRole`, ties settled by identity, so load order never matters.
- **Stock:** `ShopStockBranch` alone. A good's identity is the shop's, the place's and the span's, so it is the same
  for everyone until its days are over.
- **The province:** `ShopInstance.getProvinceID()`, set as the shop stands. `ShopPriceBranch.resolveLivingScale` and
  `ShopStockBranch.resolvePlenty` ask `KingdomManager.findLife` with it.
- **Shelves:** any furniture in the building whose item has `"surfaces"` marked `"goods"`
  (`ItemSurfaceStruct`). Goods are set out and
  put away only while nobody sees.
- **Whose an item is:** `ItemInstance.getOwnerIdentity()`, saved with the item, none for a thing nobody owns. A good on
  a shelf carries its shop's. Paying clears it.
- **What the player does in a shop:** `PlacementItemBranch` tells `takeGood()` of everything picked up and `setDown()`
  of everything set down. Both return at once for a thing with no shop around it.
- **Money:** `ShopPurseBranch` alone counts, takes, gives, says and reads it. A coin is an item with `"coin"`.
  `readMoney()` reads digits and number words (a word's `"number"` in `assets/words/`), "two gold five" as well as "15".
- **Deals:** `ShopDealBranch`, always through `ShopManager.pay`, `accept`, `refuse`, `haggle` and `buy`, each a deed
  (`item_bought`, `item_sold`, `haggled`).
- **A price on screen:** `ShopManager.appendPrice` for the note under the crosshair (`HUD/Note`), the list and speech.

## Recipes

- **A new shop:** a file in `assets/shops/`, then its name in the `"shops"` of each construct that may be one.
- **A shop in a new style:** a construct tagged `shop` with a `"household"` of `Shopkeeper`, its `"shops"`, a
  `shop/Counter` and at least two `shop/Shelf`; one tagged `smithy` the same with `Blacksmith` and `["Smith"]`. A
  construct with `"shops"` and no household fails at load.
- **A new item:** give it a `"value"`. A piece of furniture goods may stand on names its `"surfaces"`, marked `"goods"`.
- **A line of stock** names an `item`, or a `furnishing` table one is drawn from by the good's seed, so a bookseller's
  shelf changes its titles from one stocking to the next.
- **A new blueprint paper:** an item with `"blueprint"`: the `"library"` it is copied to, the `"source"` asset and the
  `"name"` it is kept under. **A recipe's paper** is an item with `"teaches"`.

## Traps

- **A shop is not saved, so never hold a `ShopInstance`** past the frame; find it again by identity (`findShop`). When
  the clock is set, every chunk goes and comes back and the shop with it.
- **Goods are world items the shop owns, not generated ones.** They leave no record in the region's saves; a sold one
  is remembered by its good's identity.
- **Prices are worked out for a customer.** Never cache one past the talk or the look it was made for.
- **A deal needs `brief()` first.** What the keeper may answer is read from the matters written before the turn.

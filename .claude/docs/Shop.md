# Shops, money and blueprints

The settled design (the owner agreed it on 2026-12-25). The code is in `ShopPipeline.md`.

---

## Principles

- **Real goods in a real building.** A shop is a house whose household keeps it. Its goods are real items standing on
  its shelves: look at one to read its price, pick it up, pay the keeper. The keeper also opens a list of everything,
  the back of the shop included, to buy from without looking for it. No vendor window without a shop around it.
- **Trade is talk.** Paying, haggling, selling and refusing are things said to the keeper, in the player's own words or
  a quick reply. The keeper answers from what stands between the two, never from a menu.
- **Nothing is simulated.** What a shop stocks, what its till holds and what its town is short of are formulas of the
  shop, the day and the seed (`Population.md`). Only what the player changed is saved: a good sold or taken, until
  the day it is replaced, and silver added to or taken from a till, until the till is filled again.

## Money

- Money is the coin items: silver, the unit everything is priced in, and gold, worth twenty. They are carried like any
  item, in hand, a pack or a pouch, stolen and dropped like any item. There is no purse number anywhere.
- Every item names its `value` in silver, for one of it. Gear is worth more by tier and level and less as it wears; a
  container is worth what it holds besides.

## Prices

- A shop asks its `mark_up` over an item's worth and gives its `buy_share` of it. Both move with how short the town is
  of that kind of thing, a need that drifts from season to season and differs from town to town, so carrying goods
  between towns pays. What the keeper thinks of the customer, and the customer's commerce, move them a little further.
- **The land sets the rest** (`Kingdom.md`). What people of the province live by is cheap there, what they lack is dear,
  the tax goes on top, and poor land asks more and pays less. How well off it was on the day a shelf or a till was
  filled says how full.
- **Haggling.** The keeper has a limit for this customer today, further off the better the customer's diplomacy. Each
  plea brings it part of the way; naming a price within the limit gets that price at once, and naming a worse one than
  is already asked never moves it. Past the limit it says so.

## Selling

- Set a thing down in a shop and its keeper comes over, looks at it, and names what it gives, or says it has no use for
  it. Take the offer, haggle or keep the thing. A keeper never gives more than its till holds, and buys only the kinds
  its shop deals in. What it buys stands for sale where it lies.

## Shops and keepers

- General store, outfitter, smith, draughtsman and luthier stand in towns and villages, each kept from its opening to
  its closing hour by the head of the household, or whoever is next in it. A peddler carries a shop in its pack.
- Every style builds its own shop and smithy; a new style needs both.
- **The bookseller** keeps stories, poems, children's, learned, devout and practical books, drawn anew with each
  stocking (`Books.md`), and blank books. A general store now and then has one book.

## Blueprints

- A blueprint is a paper found or bought, mostly at a draughtsman's. Reading one copies its design into the player's own
  library, where the drafting table, the bench or the shipwright's table opens it like a design of their own. It is not
  used up, so it can be lent or sold on; read again, it says the design is known.
- A recipe's paper teaches one of the finer recipes the same way (`Crafting.md`).

## Elsewhere

Buying the shop itself is `Rank.md`'s, and what happens to a good carried out unpaid `Law.md`'s.

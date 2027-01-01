# Books

Design of the library: what people read in the world, where the texts come from, and the rule on rights. Code:
`BookPipeline.md`.

---

## Owner's words

- "I want to take all public domain famous books and depending on legality have them in their entirety in my game for
  players to read, the full works of Shakespeare, Edgar Allan Poe etc." They replace books written for the game.
- "Not just Poe and William, all and I mean all public domain classics."
- Christie and the others still protected abroad: "Leave them out for now."
- The King James Bible and the Koran: "Yes the bibles in the game".
- Shelves are empty furniture; the generated world fills them (`Furnishing`, house fillings).

## Rules

- **Whole works.** A book is its entire text. Left out are only what belongs to the printed or scanned copy: contents
  lists, indexes, captions of pictures, and the archive's own notes and licence.
- **A book is a thing.** It stands on a shelf, is bought, carried, read in the hand and put down again. Its size follows
  its length and its cover its name, so a title always looks the same.
- **An open book looks like one.** Cover, page edges, two pages, and a leaf that bends over as it is turned. Every
  book's paper is its own, some whiter, some far yellower, and no two pages are alike, by the book's seed.
- **What lies where follows the seed.** A house draws from `house/Book`, by its identity like every other furnishing, so
  the same shelf always holds the same books until the player moves one.
- **Tables:** Stories, Children, Poetry, Scholarly, Devout and Practical. `house/Book` draws from all of them. The
  bookseller stocks each; a general store now and then has one.
- **The Blank Book** is the plain leather book, for writing and for recipes.

## Rights

Not legal advice: this is how the list was sorted, and a lawyer should look at it before the game is sold.

- **The rule:** a book goes in when its author and everybody credited with translating or editing it died in 1956 or
  earlier, and the work is free in the United States. That covers the United States, Britain, the European Union and
  every other country where copyright lasts 70 years after death.
- **Source:** the texts come from the largest public domain archive's mirror. Its name is a trademark and its licence
  text belongs to its copies only, so the game carries neither.
- **Recorded for each book** in `.claude/tools/Books.txt`: the archive's number, the author, translator and editor with the
  year each died, and what is unsure.

**Unsure:**

- **The King James Bible in the United Kingdom.** It is free everywhere else. There the Crown holds the right to print
  it, and Cambridge University Press gives the permission (its rights page says so). Whether a game's text counts as
  printing is a question for the lawyer, before selling there.
- The archive checks the United States only. The years of death are what the rule for other countries rests on, and they
  come from the archive's own catalogue.
- A few translators' years of death are not known. They are in only where the translation was printed before about 1900;
  the year of printing is in the note.
- Countries with longer terms are not covered for everybody: Mexico (100 years), Colombia and, for authors who died
  before 1987, Spain (80 years).
- Peter Pan: free, but in Britain the Great Ormond Street hospital has a lasting right to a royalty on it. Selling there
  with the book in may owe one.
- An introduction or note by somebody the catalogue does not credit could have slipped through.

## Waiting

In the list and marked `waiting`, so not in the game: authors still protected abroad (Christie until the end of 2046,
Wodehouse, Hemingway and others, each with its year), and translators nobody could be found for (Heidi). No free
translation was found for Kafka.

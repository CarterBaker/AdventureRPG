# BookPipeline

Code guide to `application.bootstrap.bookpipeline`: the whole books people can read, and how far each reader has come.
What belongs in the library and why is in `Books.md`. `.claude/CLAUDE.md` still applies in full.

---

## What it is

One file per book under `assets/books/<Author>/<Title>.arpg`, holding the entire text. An item is a book when its
`book` key names one, and its `cover` is the color of its boards when it lies open. Adding a book needs no code. Created
before the item pipeline, whose items name books.

## Where everything lives

| Place | Holds |
|---|---|
| `bookmanager/` | `BookManager` (palette, bookmarks by reader), `BookLoader` (scan, reading on a worker), `BookBuilder` |
| `book/` | `BookData`, `BookHandle`, `BookInstance` (one open copy), `BookmarkInstance` (one reader's places), `BookBuildStruct` |
| `util/BookTextUtility` | Inflates one section |
| `menupipeline/menueventsmanager/menus/book/` | `BookBranch` (the open book: which pages, contents, keys), `BookPageBranch` (shows the pages and turns the leaf), `BookSpreadStruct` (what two facing pages show) |
| `menupipeline/menueventsmanager/menus/notebook/NotebookBranch` | Writes a journal out as a book (`QuestPipeline.md`) |
| `menupipeline/element/PageTurnStruct` | The bent leaf: where a point of it stands on the screen |
| `assets/shaders/menus/book/BookSpreadShader`, `materials/menus/BookSpreadMaterial` | Draws cover, page edges, paper, leaf and shadow in one quad |
| `menupipeline/util/TypesetUtility`, `font/TextFlowStruct` | Sets any long text in lines over pages (`MenuPipeline.md`) |
| `savepipeline/savemanager/BookmarkArpgBranch` | Bookmarks in the character save |
| `assets/menus/BookMenu.arpg`, `assets/sprites/menus/book/Paper.png` | The reading menu, and its paper: grain in red, clouding in green, spots in blue, tiling |
| `assets/items/books/<Author>.arpg` | The items, one file an author |
| `assets/furnishings/house/Book.arpg`, `house/books/*.arpg` | Which books turn up where |
| `.claude/tools/Books.txt`, `BookConvert.py` | The list of the library, and the tool that makes all of the above from it |

Constants: `BookSetting`. The folder path is `EngineSetting`'s with the others.

## The file

`{title, author, credit, sections: [{title, length, text}]}`. `credit` names whoever put it into English, or is empty.
`text` is UTF-8, deflated, as a byte field; `length` its characters. Books have no content schema: they are made by the
tool alone, never by hand. The first character of a line says what the line is:

| Mark | Line |
|---|---|
| `#` | Heading, larger and centred |
| `^` | Centred |
| `@` | The name of whoever speaks next |
| tab, once or more | Verse, set in that far |
| none | A paragraph of prose |
| empty line | A gap |

`_` turns italics on and off.

## Who owns each operation

- **Memory:** every book is known by name at start and none is read. `BookManager.open` asks for one, a worker reads it,
  `createBook` gives the open copy on a later frame, and `releaseBook` drops the text on closing. Only the open section
  is held inflated.
- **Opening:** `PlacementManager` (the activate key with a book in hand; with Control it is set down) calls
  `BookManager.open` with the reader's identity and the item. `BookBranch` picks the item up from the bookmark.
- **The look of a book** is a formula: age, tint and, for every page, the place its paper is read from in the tile come
  from `RegistryUtility.toNameSeed` of the item's name (a journal's from its identity), the section and the page. The
  page edges at either side follow how far the reader is. Nothing of it is stored.
- **Turning:** a leaf is an arc of a circle seen from above. `PageTurnStruct` bends the words on it and
  `BookSpreadShader` the paper, by the same formula: change one and the other. Four page containers hold the words: left
  and right lie flat and are covered up to where the leaf has come (`setMaskInsets`, since all text is drawn after all
  sprites), front and back are the leaf. A turn asked for while another runs starts from where that one would have
  ended.
- **A written book:** `createWrittenBook` makes an open copy from titles and texts put together in the game. It has no
  ID, no bookmark and no file.
- **Setting:** a section is set in lines once, for the page's size on screen, and again only when that changes, staying
  at the same words.
- **Place kept:** every turn moves the bookmark: section and character, never a page number, so a place survives another
  window size. Saved by the book's name under `bookmarks`.

## Adding a book

1. Find a complete text whose author, translator and editor meet the rule in `Books.md`.
2. Add a line to `.claude/tools/Books.txt`: title, author, kind, the archive's numbers joined with `+`, options, rights,
   and a note, parted by ` | `. Options: `play`, `bare`, `level=` (the heading a section starts on), `from=`, `to=`,
   `drop=`, `clean=` (what to take out of headings), `lift=` (a heading that starts a section though it is a smaller
   one), `table=`. A note that starts with `waiting:` keeps the book out of the game and says why.
3. Put the HTML of each number in one folder as `<number>.html` and run
   `python3 -I .claude/tools/BookConvert.py <html folder> <work folder> [title or author ...]` (needs `lxml`, `fonttools`).
   It prints how much of the text it kept and what it left out: only contents lists, indexes, the archive's own notes
   and captions of pictures may be in that list.
4. Seal the work folder (`ARPG.md`, `convert`) and copy it into `assets/`. Run without a filter for the tables and the
   items of an author with several books, since those files are written whole.

## Traps

- The tool writes the item files and tables whole from the books it was given: a partial run makes partial tables.
- Needs and tables name books as items (`books/<Author>/<title>`): a book dropped from the list must leave them too.
- The font holds Latin with accents. Greek is written out in Latin letters by the tool; anything it cannot write is
  counted as unknown in its report.
- A section is cut at 80,000 characters at a chapter or a gap, since a section is set in one go.

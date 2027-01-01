# Language Pipeline — Instructions for Claude

The small language model people talk with: how it is stored, loaded, run and trained. What it may and may not decide in
a talk is in `.claude/docs/Dialogue.md` §2 and §10. `.claude/CLAUDE.md` still applies in full.

---

## What it is

- **A real transformer language model that runs offline** on the player's CPU, on one thread of its own. The network is
  SmolLM2 360M (Hugging Face, Apache 2.0, whose text must stay beside the weights as
  `assets/languages/License.txt`): 32 layers, 960 wide, 15 heads over 5 key heads, 49,152 tokens, trained by
  its makers on ordinary English and then trained further here on how people in this game are spoken to and speak.
- **Two jobs only:** to say which of a list of names a line comes under (`understand`), and to say a thing in words of
  its own (`speak`). It knows nothing of intents or replies: names and text go in, a choice or text comes out.
- **Standard technique.** A pretrained decoder-only transformer, fine-tuned, group-quantised to four bits (the format
  family of llama.cpp's Q4), with a quantised attention memory, a constrained choice over names and min-p sampling. What
  departs from the standard is that no inference library is used: the engine's rule is that native code is its own
  stateless kernels, so the forward pass is one kernel of about 300 lines and everything else is Java.

- **What it is taught inside the engine** lies beside the weights, never in them (below, *Learning in the engine*).

## Layout

- **`LanguagePipeline`** (`application/bootstrap/languagepipeline/`) is registered in `ApplicationBootstrapAssembly`
  just before `DialoguePipeline`. It creates `LanguageManager`. Every constant is `LanguageSetting`'s.
- **`language/`:**

| Class | Owns |
|---|---|
| `LanguageData`, `LanguageHandle` | One model: its shape, tokens, merges, the mapped weight files, the address of every matrix, the rotations |
| `LanguageTalkInstance` | One conversation: the attention memory, the tokens not yet read, the choice made, the speech so far, its roll stream, its state |
| `LanguageTalkState` | `IDLE`, `THINKING`, `UNDERSTOOD`, `SPEAKING`, `SPOKEN` |
| `LanguageMemoryStruct` | The attention memory of one run of words through the layers |
| `LanguageChoiceStruct` | A list of names cut into tokens once, to choose among |
| `LanguageLessonStruct`, `LanguageLessonTurnStruct` | One talk to learn from, and one turn of it |
| `LanguageAdapterStruct` | What a model was taught: a pair of thin matrices beside each one of its last layers |
| `LanguageLearningInstance`, `LanguageLearningState` | One course of learning: its talks in order, its progress, `stop()` |
| `LanguageLearnerInstance` | One of the learners going through the talks of a step side by side, and its memory |

- **`languagemanager/`:**

| Class | Owns |
|---|---|
| `LanguageManager` | The palette and the only public calls: `createTalk`, `createChoices`, `open`, `understand`, `reconsider`, `speak`, `recite`, `amend`, `close`, `learn`, `forget`, `getLanguageIDFromLanguageName` |
| `LanguageLoader`, `LanguageBuilder` | `assets/languages/*.arpg`, each model named for its file; the weight files beside it are mapped, never copied |
| `LanguageTokenBranch`, `LanguageTokenAsyncContainer` | A line cut into tokens as the model was trained to see them (byte-level pair merging) |
| `LanguagePassBranch`, `LanguageAsyncContainer` | The one way words go through a model, for thinking and learning alike; the kernel's scratch |
| `LanguageThinkBranch` | The language thread's side: reading in, choosing, drawing speech |
| `LanguageLearnBranch` | Laying out a course, going through it on the learning threads, moving the adapters after each step |
| `LanguageTaughtBranch` | The file of what each model was taught: kept, recalled at load, forgotten |

- **Kernels:** `LanguageForward`, called only by `LanguagePassBranch.pass`, and `LanguageLearn`, called only by
  `LanguageLearnBranch.learn`, both under `core/src/c/.../languagemanager/` over the shared matrix, norm and rotation
  arithmetic of `LanguageMatrixUtility`. `Kernel.md` §11 states where they depart from the kernel rules.
- **Loading:** the model loads with the bootstrap batch like everything else, and it is also essential, so nothing may
  assume it is there yet. `getLanguageIDFromLanguageName` loads one not reached yet there and then, and
  `DialogueVoiceBranch.awake` asks for the one people talk with before any talk can open. A missing file stops the
  game with its name. As soon as a model is loaded the language thread reads its weights in, so the first answer does
  not wait on the disk.
- **Thread:** the `Language` pool in `application/threads/ThreadPools.arpg`, one thread. Work runs in the order asked.
  Its `priority` is low, so the system gives the frame, the world and everybody's thinking the processor first. The
  `LanguageLearning` pool, four threads lower still, starts only when a model is trained.

## A conversation

1. `open(talk, card, seed)` reads in who the model speaks as. The memory after it is the *opening*.
2. `understand(talk, choices, line)` reads the line and walks the names token by token among those still open, so the
   answer is always one of them, with the share the model gave it.
3. `speak(talk, brief)` reads what is to be said and writes the speech a token at a time, a phrase already said in the
   talk by either of the two made far less likely (`LANGUAGE_PHRASE_*`), since a small model left alone says the same
   thing every turn or hands the speaker's own words back. The share the model gave each token it wrote is
   kept, and `getSpeechShare` says how sure of the whole speech it was, for whoever asked to take it or leave it.
4. Steps 2 and 3 repeat over the same memory, so what was said before is remembered. When a turn may not fit in
   `LANGUAGE_CONTEXT_TOKENS`, the talk goes back to its opening and forgets the turns. A turn longer still is read only
   as far as the memory goes, since the kernel checks no bounds, and the line built is shown.
5. `reconsider(talk, choices, choice)` takes back everything since the last choice and puts another there, for an answer
   turned down in the Dialogue Trainer: `speak` then answers the same line again.
6. A line said without the model is read in with `recite`, and one said in place of what it wrote with `amend`, which
   first goes back to where that speech began, so it remembers the talk as it was held.
7. `close(talk)` raises the talk's revision; whatever is still being worked on for it is dropped between two passes.

The text of a conversation is laid out in exactly this form, which the training data shares letter for letter:

```
<|im_start|>system\n{card}<|im_end|>\n
<|im_start|>user\n{line}<|im_end|>\n<|im_start|>assistant\n{intent}\n
[{mood}, {regard}, {hour}, {doing}, {moment}] {description}\nKnown: {facts}\nSay: {line built}\n
{reply}<|im_end|>\n
```

`{doing}` is there only while the one spoken for is busy ("sweeping the floor"), and `{moment}` is every name of
`DialogueSetting.DIALOGUE_MOMENT_NAMES` that is true just then ("they are bleeding, raining"), in that order, or
nothing. The `Known:` line is there only for a reply in the voice `known`.

## The model's file

`assets/languages/Village.arpg` (shape, tokens, merges, the weight files' names) and `Village_A/B/C.weights`, about 205
MB together, each kept under GitHub's 100 MB for one file. A matrix is one scale a row, then panels of sixteen rows cut
into blocks of thirty-two columns: a sixteen-bit share of the row's scale for each row, then the four-bit weights. The
same matrix serves to read tokens and to score them. The layout is described once, atop
`LanguageForwardUtility.h`, and `LANGUAGE_PANEL_*` and `LANGUAGE_GROUP_*` say it to Java.

## Learning in the engine

Train in the Language Trainer tab teaches the model without anything but the engine (`EditorMedia.md`).

- **Standard technique: low-rank adapters (LoRA).** The weights that ship never change. Beside each matrix of the last
  `LANGUAGE_TAUGHT_LAYERS` layers lies a pair of thin ones, `LANGUAGE_ADAPTER_RANK` wide, whose product is added to
  what the matrix gives. Only those are learned, so a course takes minutes on a processor and what was taught can be
  taken off again.
- **Every course starts from the model as it came** and learns every lesson there is, so what it was taught is exactly
  the lessons and marked talks of the moment, never a pile of old courses. A lesson taken back is gone at the next one.
- **A course:** `LANGUAGE_LESSON_ROUNDS` rounds, each going through every lesson once and through at least as many talks
  the model knows, so it forgets nothing. What the untaught layers make of a talk never changes, so it is worked out
  once and kept up to `LANGUAGE_KEPT_TOKENS_MAX`.
- **A step:** `LANGUAGE_STEP_TALKS` talks shared among `LANGUAGE_LEARNERS` learners. Each writes its talk out as a
  conversation is laid out, marks the words to learn (the name, and what was said), and has `LanguageLearn` add up how
  every adapter weight should change. The last learner to finish moves them by Adam's rule, the rate warming up and then
  falling to nothing, and opens the next step. No thread waits on another.
- **The file:** `taught/<Model>.arpg` in the assets, the adapters with a digest of the weights they were learned
  beside. When a delivery brings new weights the digest no longer fits: the model is used as it came, the log says so,
  and training again teaches the new one the same lessons. It is the owner's and never shipped in a delivery.
- **The talks the model was made from** are `assets/talks/` (schema `Talks`): `everyday` (life, moods, moments, trade),
  `known` (what people know of the world) and `heard` (lines on their own, for their meaning), a file for each meaning,
  and `telling` (the past and the world told surely, half remembered, as hearsay or kept back), a file for each manner.
  They are read anew for each course by `TalkManager`, never at bootstrap. A talk with `teach` on is taught like a
  lesson; the rest are rehearsed. A change to a talk only reaches the model once `teach` is on.

## Training from the ground

- The network in PyTorch and the scripts are not part of the game. They are kept in the project's shared files
  (`npc-language/training.tgz`), with a `README.md` saying how to run them; the talks are the same as `assets/talks/`.
- What it is trained on: short talks written for this game (what is said to it, which intent it is, the mood, regard,
  hour and moment, the line built, and how a person says it), the examples of every intent, and phrasings of the
  replies with every price, name and direction kept.
- **The owner's own talks.** Every answer that stood in the Dialogue Trainer is kept in `lessons/` with what the model
  was told and what was said in the end. `lessons.py` in the kit turns them into training talks, which count eight times
  over beside the others.
- **Never on a quick reply** (owner's rule). Players may rewrite those, and one is said exactly as if it had been typed,
  so the situations are trained and not the lines: `dataset4.py` leaves out every line that matches one, and no intent
  keeps one as an example. They then serve as a test of lines the model has never seen.
- **Never on a test line** (`heldout2.txt`, and the odd half of `heldout.txt`), or the numbers mean nothing.
- **The weights shipped are 85 parts trained and 15 parts the original,** averaged (`mix.py`). Talks written by the
  thousand make a small model sure of itself and narrow; a little of the original keeps its sentences whole. The low
  `LANGUAGE_TEMPERATURE` matters as much: at 0.5 it rambled, at 0.1 it stays on the line it was given.
- **How sure it was tells good speech from bad.** Read by hand, answers under a share of about 0.75 were often odd or
  made up and those over it nearly all good, so `DialogueSetting.DIALOGUE_SPEECH_SHARE_MIN` (0.75) falls back to the
  written line under it. Each training moves that line a little: read a few dozen answers again after one. Raise it for
  fewer odd answers, lower it for more of the model's own words.
- **Any change to the names of intents, to the card or to the brief means training again,** since the model was taught
  those very words. A new intent without training is still chosen by the linear model when that is sure
  (`Dialogue.md` §10).

## Traps

- **The mapped files must outlive every kernel call.** `LanguageData` holds the buffers; the tensor table holds only
  their addresses.
- **Adapters are only swapped on the language thread** (`LanguageTaughtBranch`), between two passes, and one table is
  always there: untaught, every address in it is nought.
- **A learner's memory is sized for `LANGUAGE_LESSON_TOKENS_MAX` tokens;** a longer talk is learned from only that far.
- **Only `LanguageThinkBranch` touches a talk's memory,** on the language thread. The main thread reads the state, the
  choice once `UNDERSTOOD` and the speech once `SPOKEN`.
- **What the model writes is never trusted with a fact.** Whoever shows it checks it first
  (`DialogueVoiceBranch.holdsFacts`), and what it writes never changes the game.
- **It can only write what the game's letters can draw** (`LANGUAGE_SAYABLE_FIRST` to `LANGUAGE_SAYABLE_LAST`).

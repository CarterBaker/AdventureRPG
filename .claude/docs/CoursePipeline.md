# CoursePipeline

Code guide to `application.bootstrap.coursepipeline`: what is taught at a university, and how the player takes a class.
`.claude/CLAUDE.md` still applies in full.

---

## What it is

Every large city has a university: a library and hall, six class rooms, six professors' homes and two halls where
students live. A professor teaches one course in one room, in the hours of its schedule. The player asks what it
teaches, pays for what is left of the term, and learns by being in the room while the lesson runs. Students are grown
children of the city who left home; they go to class by the same hours.

Nothing about a university is saved. Which courses a school holds, who teaches, who studies and where everybody is
follow from the place, the seed and the time. Only what the player did is kept: the money paid, the skills gained, and
the term paid for, as an honor in its `CareerHandle`.

## Where everything lives

| Where | Holds |
|---|---|
| `CourseSetting` | Keys of `assets/courses/`, `COURSE_TERM_DAYS` |
| `course/` | `CourseData`, `CourseHandle`: skills and trades taught, the limit, practice an hour, tuition a day |
| `coursemanager/` | `CourseManager` (which course a chair holds, terms, tuition, practice), its loader and builder |
| `entitypipeline/npcmanager/NpcClassBranch` | The bridge to people: the talk (`brief`, `enrol`) and the lesson (`advance`) |
| `ConstructDwellingStruct` | `students` (how many live there) and `teacher` (the number of the dwelling whose head teaches there) |
| `NpcPlaceKind.HALL`, `CLASS` | The places those dwellings become; `LivingPlace.HALL` takes a grown child to one as a `STUDENT` |
| `ActivityPlace.CLASS` | Where `Teach` and `Attend` send a being: a teacher to its own room, a student to one of its school's |
| Assets | `courses/Courses`, `constructs/shared/University`, `constructs/desert/University`, `npcs/Professor`, `schedules/Professor`, `livings/Student`, `activities/Teach`, `Attend`, `Study`, the profession `professor`, the landmark `university` |

## How it works

- **Courses of a school.** `resolveCourse(school, chair)` ranks every course by a draw of the school's identity and the
  course's name, and the chair (the class room's dwelling number) takes its place in that ranking. So no school teaches
  a course twice, and a new course in the data changes what schools teach.
- **Terms** are `COURSE_TERM_DAYS` long on one grid for the whole world. Tuition is the course's price a day times the
  days left, so joining late costs less. The honor kept holds the school, the course and the term, and is worth nothing
  once the term is over.
- **Lessons.** Every `NPC_CLASS_SECONDS`, each head that is teaching and has arrived gives every enrolled player inside
  its room that much practice in all the course names, until each reaches the course's limit. Learning goes on through
  `ProgressionManager`, so the learning stat, neglect and professions count as they always do.
- **Talk.** The matter `teaches` stands with a professor that has a room. With it, `owned` means enrolled, `proven` that
  the course has nothing left to teach, `dear` that the player cannot pay. The values are `<course>`, `<lessons>`,
  `<tuition>` and `<term>`, and the action is `enrol`.
- **A chair can stand empty.** When a professor's home has no head (the couple is old, or the home stands vacant), its
  room has no lesson until the next household moves in, and students go to the other rooms.

## Traps

- `DialogueMatter` is a 64-bit mask and `TEACHES` is the last bit. The next matter needs a second mask, or an old one
  freed.
- A class room is no home: `NpcPlaceKind.isLivedAt()` tells the two apart wherever places near a home are walked.
- Lesson hours are read from the blocks of the professor's schedule that admit it. The same schedule holds blocks for
  students, since a professor's own grown child may be one.

## Languages

A language is to be learned from a teacher here, never from a book. When languages exist, give a course a `languages`
list beside `skills` and `trades`, read it in `CourseBuilder`, and practice it in `CourseManager.attend()` and
`isMastered()`. Terms, tuition, rooms and talk need no change.

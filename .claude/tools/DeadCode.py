#!/usr/bin/env python3
"""
Lists what nothing uses: top-level classes, methods, private fields and Setting constants with no reference anywhere
in the Java, the shaders or the assets. Run from the project root:

    python3 .claude/tools/DeadCode.py [--kind class,method,field,constant] [--wide] [paths...]

Paths limit which declarations are reported (default: all Java); every reference in the project counts as use.
A reference is the name as a whole word anywhere outside comments: in code, in string literals (reflection, kernel
and callback names), in GLSL (ENGINE_<NAME> tokens and plain names) and in asset files (menu callbacks, class names).
Lifecycle overrides, @Override methods, main, constructors and enum constants are never reported. A name shared by
two declarations counts every declaration, so overloads and same-named methods keep each other alive: the list is
the sure cases, not every case. Read each one before removing it.

--wide also lists methods kept alive only by a same-named method elsewhere: a private method counts only calls in its
own file, any other only calls in a file that names its class or a subclass, or sits in its package. Names an interface
or abstract method declares are skipped. Some of these are called through a type the file never names: remove them,
compile, and put back each one the compiler reports.
"""

import os
import re
import sys
from collections import Counter, defaultdict

JAVA_ROOTS = ["core/src/java", "lwjgl3/src/java"]
ASSET_ROOTS = ["assets", "lwjgl3", "core/src/c", "."]
ASSET_EXTENSIONS = {".arpg", ".glsl", ".fsh", ".vsh", ".tes", ".tcs", ".txt", ".json", ".gradle", ".kts", ".bat",
                    ".sh", ".properties", ".c", ".h", ".xml", ".mf"}
LIFECYCLE = {"scan", "create", "get", "awake", "release", "start", "update", "fixedUpdate", "lateUpdate", "render",
             "draw", "dispose", "main", "constructor", "toString", "equals", "hashCode", "compareTo", "run", "close",
             "iterator", "values", "valueOf", "load", "onComplete", "request", "build", "describe"}
WORD = re.compile(r"[A-Za-z_][A-Za-z0-9_]*")
BLOCK_COMMENT = re.compile(r"/\*.*?\*/", re.S)
LINE_COMMENT = re.compile(r"//[^\n]*")
TOP_TYPE = re.compile(r"^(?:public |protected |private |abstract |final |sealed |static )*"
                      r"(?:class|interface|enum|record|@interface) (\w+)", re.M)
METHOD = re.compile(r"^    (?:(?:public|protected|private|static|final|synchronized|abstract|native|default) )*"
                    r"(?:<[^>]+> )?[\w.<>\[\]][\w.<>\[\], ?]* (\w+)\(")
FIELD = re.compile(r"^    private (?:static )?(?:final )?(?:transient )?(?:volatile )?[\w.<>\[\]][\w.<>\[\], ?]* (\w+)\s*(?:=|;)")
CONSTANT = re.compile(r"^    public static final [\w.<>\[\]][\w.<>\[\], ?]* (\w+)\s*=")
STRING = re.compile(r'"(?:\\.|[^"\\])*"')
INHERITS = re.compile(r"\b(?:class|interface|enum)\s+(\w+)(?:<[^{]*?>)?\s+(?:extends|implements)\s+([^{]+)\{")
KEYWORDS = {"if", "for", "while", "switch", "return", "new", "throw", "catch", "else", "synchronized", "try", "do"}


def strip_comments(text):
    return LINE_COMMENT.sub("", BLOCK_COMMENT.sub(lambda match: "\n" * match.group(0).count("\n"), text))


def read_java():
    files = {}

    for root in JAVA_ROOTS:
        for directory, _, names in os.walk(root):
            for name in names:
                if name.endswith(".java"):
                    path = os.path.join(directory, name)
                    files[path] = open(path, encoding="utf-8").read()

    return files


def count_assets(counter):
    for root in ASSET_ROOTS:
        for directory, subdirectories, names in os.walk(root):
            if root == ".":
                subdirectories.clear()

            for name in names:
                if os.path.splitext(name)[1].lower() in ASSET_EXTENSIONS:
                    text = open(os.path.join(directory, name), encoding="utf-8", errors="replace").read()

                    for word in WORD.findall(text):
                        counter[word] += 1

                        if word.startswith("ENGINE_"):
                            counter[word[len("ENGINE_"):]] += 1


def main():
    args = sys.argv[1:]
    kinds = {"class", "method", "field", "constant"}

    if "--kind" in args:
        index = args.index("--kind")
        kinds = set(args[index + 1].split(","))
        del args[index:index + 2]

    wide = "--wide" in args

    if wide:
        args.remove("--wide")

    scopes = [os.path.normpath(a) for a in args]
    java = read_java()
    code = {path: strip_comments(text) for path, text in java.items()}
    total = Counter()
    per_file = {}

    for path, text in code.items():
        words = Counter(WORD.findall(text))
        per_file[path] = words
        total.update(words)

    count_assets(total)
    literal_words = Counter()

    for text in code.values():
        for literal in STRING.findall(text):
            literal_words.update(WORD.findall(literal))

    method_declarations = Counter()
    found = []

    for path, text in code.items():
        lines = text.split("\n")

        for i, line in enumerate(lines):
            match = METHOD.match(line)

            if match and match.group(1) not in KEYWORDS and not line.rstrip().endswith(";"):
                method_declarations[match.group(1)] += 1

    for path, text in code.items():
        if scopes and not any(path == s or path.startswith(s + os.sep) for s in scopes):
            continue

        lines = text.split("\n")
        own = per_file[path]
        type_match = TOP_TYPE.search(text)
        type_name = type_match.group(1) if type_match else None

        if "public static void main(" in text:
            type_name = None

        if "class" in kinds and type_name and total[type_name] - own[type_name] == 0:
            found.append((path, 1, "class", type_name))
            continue

        for i, line in enumerate(lines):
            previous = lines[i - 1].strip() if i else ""

            if "method" in kinds:
                match = METHOD.match(line)

                if match and not line.rstrip().endswith(";"):
                    name = match.group(1)

                    if (name not in KEYWORDS and name not in LIFECYCLE and name != type_name
                            and not previous.startswith("@") and total[name] - method_declarations[name] <= 0):
                        found.append((path, i + 1, "method", name))

            if "field" in kinds:
                match = FIELD.match(line)

                if match:
                    name = match.group(1)
                    others = "\n".join(lines[:i] + lines[i + 1:])
                    reads = len(re.findall(r"\b" + name + r"\b(?!\s*=[^=])", others))

                    if reads <= 0 and literal_words[name] == 0:
                        found.append((path, i + 1, "field", name))

            if "constant" in kinds and path.endswith("Setting.java"):
                match = CONSTANT.match(line)

                if match and total[match.group(1)] <= 1:
                    found.append((path, i + 1, "constant", match.group(1)))

    if wide:
        found.extend(find_wide(code, per_file, scopes, {f[3] for f in found}))

    for path, line, kind, name in sorted(set(found)):
        print(f"{path}:{line} {kind} {name}")

    print(f"{len(found)} unused", file=sys.stderr)


def find_wide(code, per_file, scopes, already):
    strings = Counter()

    for text in code.values():
        for literal in STRING.findall(text):
            strings.update(WORD.findall(literal))

    count_assets(strings)
    declarations = {}
    abstract_names = set()
    children = defaultdict(set)

    for path, text in code.items():
        declared = Counter()

        for line in text.split("\n"):
            match = METHOD.match(line)

            if match and match.group(1) not in KEYWORDS:
                if line.rstrip().endswith(";"):
                    abstract_names.add(match.group(1))
                else:
                    declared[match.group(1)] += 1

        declarations[path] = declared

        for match in INHERITS.finditer(text):
            for parent in re.findall(r"\b([A-Z]\w*)\b", match.group(2)):
                children[parent].add(match.group(1))

    found = []

    for path, text in code.items():
        if scopes and not any(path == s or path.startswith(s + os.sep) for s in scopes):
            continue

        type_match = TOP_TYPE.search(text)

        if not type_match:
            continue

        family = {type_match.group(1)}
        pending = [type_match.group(1)]

        while pending:
            for child in children[pending.pop()]:
                if child not in family:
                    family.add(child)
                    pending.append(child)

        lines = text.split("\n")

        for i, line in enumerate(lines):
            match = METHOD.match(line)

            if not match or line.rstrip().endswith(";"):
                continue

            name = match.group(1)
            previous = lines[i - 1].strip() if i else ""

            if (name in KEYWORDS or name in LIFECYCLE or name in family or name in already or name in abstract_names
                    or previous.startswith("@") or strings[name] > 0):
                continue

            if "private " in line.split("(")[0]:
                used = per_file[path][name] - declarations[path][name] > 0
            else:
                used = any(words[name] - declarations[other][name] > 0
                           and (other == path or os.path.dirname(other) == os.path.dirname(path)
                                or any(words[k] > 0 for k in family))
                           for other, words in per_file.items())

            if not used:
                found.append((path, i + 1, "method", name))

    return found


if __name__ == "__main__":
    main()

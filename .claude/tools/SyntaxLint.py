#!/usr/bin/env python3
"""
Checks Java sources against .claude/docs/Syntax.md and the naming and constant rules of .claude/docs/Engine.md.
Usage, from the project root:
  python3 .claude/tools/SyntaxLint.py <file-or-dir>...            every finding, path:line CODE message
  python3 .claude/tools/SyntaxLint.py --summary <file-or-dir>...  counts per code and per pipeline
  python3 .claude/tools/SyntaxLint.py --only S,H <file-or-dir>...  only the codes starting with these letters
  python3 .claude/tools/SyntaxLint.py --fix <file-or-dir>...      apply every S and H fix, then list what is left
--fix only inserts or deletes blank lines and renames section headers, so it can never change what code does: run it
first on a pipeline being cleaned, then work through what remains by hand.
Exits non-zero when anything is found. A finding is a rule broken; fix the code, never the tool, unless the rule in
Syntax.md itself changed.
"""

import collections
import os
import re
import sys

INSERT_BEFORE = {"S03", "S04", "S07", "S08", "S09", "S10", "S12", "H01"}
REMOVE_LINE = {"S01", "S05"}
REMOVE_BEFORE = {"S02", "S06", "S11", "S13"}

# Master section order (Syntax.md, Sections). Domain sections sit between ON_DEMAND and UTILITY.
SECTIONS_BEFORE = ["Internal", "Constructor", "Management", "Load", "Build", "On-Demand"]
SECTIONS_AFTER = ["Utility", "Accessible"]
RENAMED_SECTIONS = {"Base": "Internal", "Constructors": "Constructor"}
ROOT_EXEMPT = re.compile(r"engine/root/\w+(Package|Engine)\.java$")

ROLE_SUFFIXES = ["Pipeline", "Manager", "Branch", "System", "Context", "Loader", "Builder", "Handle", "Instance",
                 "Data", "Struct", "Assembly", "Engine"]

CONTROL = re.compile(r"^(if|else|for|while|do|try|catch|finally|switch|synchronized)\b")
JUMP = re.compile(r"^(break|continue)\b")
DECL = re.compile(r"^(final\s+)?(?!return\b|throw\b|new\b|else\b)[A-Za-z_][\w.]*(<[^;=()]*>)?(\[\])*\s+[a-z_]\w*\s*(=|;)")
HEADER = re.compile(r"^\s*// (.+?) \\\\\s*$")
LABEL = re.compile(r"^\s*// [A-Z0-9][A-Za-z0-9-]*( [A-Za-z0-9&/-]+){0,5}\s*$")
HOT_METHODS = {"update", "fixedUpdate", "lateUpdate", "render", "draw"}
NUMBER = re.compile(r"(?<![\w.$])(0[xX][0-9a-fA-F_]+[lL]?|\d[\d_]*(\.\d+)?([eE][+-]?\d+)?[fFdDlL]?|\.\d+[fFdD]?)(?![\w.])")
FREE_NUMBERS = {"0", "1", "0.0", "1.0", "0f", "1f", "0.0f", "1.0f", "0L", "1L", "0d", "1d", "0.0d", "1.0d"}
MESSAGE_CALL = re.compile(r"throwException|InternalException|mismatch\(|\b(log|debug|warn|error|info|print|println|printf)\w*\(")


def strip_code(line, state):
    """Blank out string and char literals and comments, returning (code, strings, in_block_comment)."""
    out, strings, i, n = [], [], 0, len(line)
    in_block = state
    while i < n:
        c = line[i]
        if in_block:
            end = line.find("*/", i)
            if end < 0:
                return "".join(out), strings, True
            i = end + 2
            in_block = False
            continue
        if line.startswith("//", i):
            break
        if line.startswith("/*", i):
            in_block = True
            i += 2
            continue
        if c == '"' or c == "'":
            j = i + 1
            while j < n and line[j] != c:
                j += 2 if line[j] == "\\" else 1
            if c == '"':
                strings.append(line[i + 1:j])
            out.append(c + c)
            i = j + 1
            continue
        out.append(c)
        i += 1
    return "".join(out), strings, in_block


def kind_of(text):
    if text.startswith("//"):
        return "label"
    if CONTROL.match(text):
        return "control"
    if text.startswith("return"):
        return "return"
    if text.startswith("throw ") or text.startswith("throwException"):
        return "throw"
    if JUMP.match(text):
        return "jump"
    if DECL.match(text):
        return "decl"
    return "stmt"


class Linter:

    def __init__(self, only):
        self.only = only
        self.findings = []

    def report(self, path, line, code, message):
        if self.only and not any(code.startswith(o) for o in self.only):
            return
        self.findings.append((path, line, code, message))

    def lint(self, path):
        with open(path, encoding="utf-8") as handle:
            lines = handle.read().split("\n")
        rel = path.replace("\\", "/")
        is_setting = rel.endswith("Setting.java") or "engine/util/mathematics/" in rel
        self.lint_layout(rel, lines)
        self.lint_comments(rel, lines)
        self.lint_sections(rel, lines)
        self.lint_names(rel, lines)
        self.lint_bodies(rel, lines, is_setting)

    # Layout \\

    def lint_layout(self, path, lines):
        for i in range(1, len(lines) - 1):
            if not lines[i].strip() and not lines[i - 1].strip():
                self.report(path, i + 1, "S01", "two blank lines in a row")
            if lines[i].strip().startswith("}") and not lines[i - 1].strip() and i > 1:
                self.report(path, i + 1, "S02", "blank line before a closing brace")
            if LABEL.match(lines[i]) and lines[i].startswith("    // ") and not lines[i].startswith("     "):
                prev = lines[i - 1].strip()
                if prev and not prev.endswith("*/") and not prev.endswith("{"):
                    self.report(path, i + 1, "S03", "field group label without a blank line before it")

    # Comments \\

    def lint_comments(self, path, lines):
        block_comments, in_block = 0, False
        for i, raw in enumerate(lines):
            s = raw.strip()
            if s.startswith("/**"):
                self.report(path, i + 1, "C01", "Javadoc; only the one class comment is allowed")
            if s.startswith("/*") and not in_block:
                block_comments += 1
                if block_comments > 1 and not self.is_type_comment(lines, i):
                    self.report(path, i + 1, "C02", "block comment that is not a class comment")
            if "/*" in s and "*/" not in s:
                in_block = True
            elif "*/" in s:
                in_block = False
                continue
            if in_block:
                continue
            if s.startswith("//") and not HEADER.match(raw) and not LABEL.match(raw):
                self.report(path, i + 1, "C03", "explanatory comment; notes belong in the class comment")
            elif "//" in raw and not s.startswith("//"):
                code, _, _ = strip_code(raw, False)
                if len(code.rstrip()) < len(raw.rstrip()) and "//" in raw[len(code):]:
                    self.report(path, i + 1, "C04", "trailing comment")

    @staticmethod
    def is_type_comment(lines, index):
        j = index - 1
        while j >= 0 and not lines[j].strip():
            j -= 1
        return j >= 0 and re.search(r"\b(class|interface|enum|record)\b.*\{\s*$", lines[j]) is not None

    # Sections \\

    def lint_sections(self, path, lines):
        exempt = ROOT_EXEMPT.search(path) is not None
        seen, rank_seen = [], -1
        for i, raw in enumerate(lines):
            match = HEADER.match(raw)
            if not match:
                continue
            name = match.group(1)
            if i > 0 and lines[i - 1].strip():
                self.report(path, i + 1, "H01", "section header without a blank line before it")
            if i + 1 < len(lines) and lines[i + 1].strip():
                self.report(path, i + 1, "H02", "section header without a blank line after it")
            if name in RENAMED_SECTIONS:
                self.report(path, i + 1, "H03", f"section '{name}' is now '{RENAMED_SECTIONS[name]}'")
                name = RENAMED_SECTIONS[name]
            indent = len(raw) - len(raw.lstrip())
            key = (indent, name)
            if key in seen and indent == 4:
                self.report(path, i + 1, "H04", f"section '{name}' appears twice")
            seen.append(key)
            if exempt or indent != 4:
                continue
            rank = self.section_rank(name)
            if rank < rank_seen:
                self.report(path, i + 1, "H05", f"section '{name}' is out of the master order")
            rank_seen = max(rank_seen, rank)

    @staticmethod
    def section_rank(name):
        if name in SECTIONS_BEFORE:
            return SECTIONS_BEFORE.index(name)
        if name in SECTIONS_AFTER:
            return len(SECTIONS_BEFORE) + 1 + SECTIONS_AFTER.index(name)
        return len(SECTIONS_BEFORE)

    # Names \\

    def lint_names(self, path, lines):
        text = "\n".join(lines)
        for match in re.finditer(r"\bclass (\w+)(?:<[^>]*>)? extends (\w+)", text):
            name, base = match.group(1), match.group(2)
            suffix = base[:-len("Package")] if base.endswith("Package") else None
            if suffix and suffix in ROLE_SUFFIXES and not name.endswith(suffix) and not name.endswith("Package"):
                line = text[:match.start()].count("\n") + 1
                self.report(path, line, "N01", f"{name} extends {base} but is not named *{suffix}")
        decl = re.compile(r"^\s*(?:private |protected |public |static |final )*([A-Z]\w*(?:" + "|".join(ROLE_SUFFIXES)
                          + r"))\s+([a-z]\w*)\s*[;=]")
        for i, raw in enumerate(lines):
            match = decl.match(raw)
            if not match:
                continue
            type_name, var = match.group(1), match.group(2)
            if type_name.startswith("Arpg"):
                continue
            expected = type_name[0].lower() + type_name[1:]
            if not var.endswith(type_name) and var != expected and not var.lower().endswith(type_name.lower()):
                self.report(path, i + 1, "N02", f"{type_name} {var}: name it after its type ({expected})")

    # Bodies \\

    def lint_bodies(self, path, lines, is_setting):
        stack, header, in_block, prev_end, blank = [], "", False, "", False
        last = {}
        method_name, method_depth = None, None
        in_message = False
        for i, raw in enumerate(lines):
            code, strings, in_block_next = strip_code(raw, in_block)
            in_block = in_block_next
            s = raw.strip()
            if not s:
                blank = True
                continue
            indent = len(raw) - len(raw.lstrip())
            in_method = any(k in ("method", "lambda") for k, _ in stack)
            starts = prev_end.endswith((";", "{", "}")) or prev_end.startswith("//") or prev_end == "else" or (
                CONTROL.match(prev_end) is not None and prev_end.endswith(")"))
            if in_method and s.startswith("}"):
                for depth in [d for d in last if d >= indent + 4]:
                    del last[depth]
                if indent in last:
                    last[indent] = (last[indent][0], True)
            elif in_method and starts and not HEADER.match(raw) and not s.startswith(("@", ".", "+", "-", "*", "?", ":")):
                for depth in [d for d in last if d > indent]:
                    del last[depth]
                if prev_end.endswith("{"):
                    last.pop(indent, None)
                if re.match(r"(else|catch|finally)\b", s):
                    if blank:
                        self.report(path, i + 1, "S13", "blank line before else, catch or finally")
                    prev_end, blank = s, False
                    continue
                kind = kind_of(s)
                if indent in last:
                    self.check_pair(path, i + 1, last[indent], kind, blank, indent, method_depth)
                last[indent] = (kind, False)
            if method_name in HOT_METHODS and in_method:
                if re.search(r"\bnew [A-Z]\w*(<[^>]*>)?\s*[\[(]", code):
                    self.report(path, i + 1, "G01", f"allocation in {method_name}()")
                if "->" in code:
                    self.report(path, i + 1, "G02", f"lambda in {method_name}()")
            if not is_setting and in_method:
                message = in_message or method_name in ("toString", "describe") or MESSAGE_CALL.search(code) is not None
                self.check_constants(path, i + 1, code, strings, message)
                in_message = message and not code.rstrip().endswith((";", "{"))
            header = (header + " " + code.strip()).strip() if not prev_end.endswith((";", "{", "}")) else code.strip()
            for _ in range(code.count("{")):
                kind = self.block_kind(header, stack)
                stack.append((kind, indent))
                if kind == "method" and method_name is None:
                    name = re.search(r"(\w+)\s*\([^()]*(\([^()]*\))*[^()]*\)\s*(throws [\w., ]+)?\s*\{?\s*$", header)
                    method_name = name.group(1) if name else ""
                    method_depth = len(stack)
                    self.check_method_open(path, i, lines)
            for _ in range(code.count("}")):
                if stack:
                    stack.pop()
                if method_depth is not None and len(stack) < method_depth:
                    method_name, method_depth = None, None
                    last = {}
            prev_end, blank = (s if not s.startswith("//") else s), False

    @staticmethod
    def block_kind(header, stack):
        h = header.strip()
        if re.search(r"\b(class|interface|enum|record)\s+\w", h) or re.search(r"\bnew [\w.<>, ]+\([^)]*\)\s*\{$", h):
            return "type"
        if "->" in h:
            return "lambda"
        if CONTROL.match(h) or h.startswith(("case ", "default", "}")):
            return "control"
        if h.endswith("= {") or h == "{" or re.search(r"[=\],(]\s*\{$", h):
            return "init" if not stack or stack[-1][0] in ("type", "init") else "control"
        if stack and stack[-1][0] == "type" and "(" in h:
            return "method"
        if h.startswith("static"):
            return "method"
        return "control" if any(k in ("method", "lambda") for k, _ in stack) else "init"

    def check_method_open(self, path, index, lines):
        depth, body = 0, []
        for j in range(index, len(lines)):
            code, _, _ = strip_code(lines[j], False)
            depth += code.count("{") - code.count("}")
            if j > index:
                body.append(lines[j])
            if depth <= 0 and j > index or (j == index and depth == 0):
                break
        body = body[:-1]
        if not body:
            return
        base = len(lines[index]) - len(lines[index].lstrip())
        if lines[index].strip().startswith(")") or not lines[index].strip().endswith("{"):
            base = len(lines[index]) - len(lines[index].lstrip())
        first = next((b for b in body if b.strip()), "")
        step = len(first) - len(first.lstrip())
        top = [b for b in body if b.strip() and len(b) - len(b.lstrip()) == step
               and not b.strip().startswith(("}", "//", ".", "+", "-", "*", "?", ":", "&", "|"))
               and not b.strip().startswith(("else", "catch", "finally"))]
        opened = not body[0].strip()
        labelled = first.strip().startswith("//")
        if (len(top) > 1 or labelled) and not opened:
            self.report(path, index + 2, "S04", "method of more than one statement without a blank line after {")
        if len(top) <= 1 and not labelled and opened:
            self.report(path, index + 2, "S05", "method of one statement with a blank line after {")

    def check_pair(self, path, line, previous, kind, blank, indent, method_depth):
        prev_kind, closed_block = previous
        if prev_kind == "label":
            if blank:
                self.report(path, line, "S06", "blank line after a group label")
            return
        if kind == "label":
            if not blank:
                self.report(path, line, "S07", "group label without a blank line before it")
            return
        if kind in ("control",) or prev_kind == "control":
            if kind == "control" and blank is False and prev_kind != "control":
                self.report(path, line, "S08", "control block not set apart by a blank line before it")
            elif prev_kind == "control" and not blank and kind not in ("jump",):
                self.report(path, line, "S09", "control block not set apart by a blank line after it")
            elif kind == "control" and prev_kind == "control" and not blank:
                self.report(path, line, "S08", "control block not set apart by a blank line before it")
            return
        if kind in ("return", "throw", "jump"):
            nested = indent > 8 and method_depth is not None and indent > (method_depth * 4)
            if not nested and kind == "return" and not blank:
                self.report(path, line, "S10", "method's closing return not set apart by a blank line")
            if nested and blank and prev_kind == "stmt":
                self.report(path, line, "S11", "blank line before a nested block's closing statement")
            return
        if prev_kind == "decl" and kind == "stmt" and not blank:
            self.report(path, line, "S12", "declarations not set apart from the statements after them")
        if prev_kind == "stmt" and kind == "decl" and not blank:
            self.report(path, line, "S12", "declarations not set apart from the statements before them")

    # Constants \\

    def check_constants(self, path, line, code, strings, message):
        if "static final" in code:
            return
        for match in NUMBER.finditer(code):
            literal = match.group(1)
            if literal.lstrip("-") in FREE_NUMBERS:
                continue
            self.report(path, line, "K01", f"literal {literal}; constants live in a Setting file")
        if strings and not message and not code.lstrip().startswith("@"):
            for value in strings:
                if value and not re.search(r"\s", value):
                    self.report(path, line, "K02", f"string \"{value[:40]}\"; names, keys and paths live in a Setting file")


def apply_fixes(findings):
    by_path = collections.defaultdict(list)
    for path, line, code, message in findings:
        by_path[path].append((line, code, message))
    changed = 0
    for path, items in by_path.items():
        with open(path, encoding="utf-8") as handle:
            lines = handle.read().split("\n")
        inserts, removes = set(), set()
        for line, code, message in items:
            index = line - 1
            if code in INSERT_BEFORE:
                inserts.add(index)
            elif code == "H02":
                inserts.add(index + 1)
            elif code in REMOVE_LINE and 0 <= index < len(lines) and not lines[index].strip():
                removes.add(index)
            elif code in REMOVE_BEFORE and index > 0 and not lines[index - 1].strip():
                removes.add(index - 1)
            elif code == "H03":
                old, new = re.search(r"'(.+?)' is now '(.+?)'", message).groups()
                lines[index] = lines[index].replace("// " + old + " \\\\", "// " + new + " \\\\")
        out = []
        for index, text in enumerate(lines):
            if index in inserts and out and out[-1].strip():
                out.append("")
            if index not in removes:
                out.append(text)
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            handle.write("\n".join(out))
        changed += 1
    return changed


def collect(linter, targets):
    for target in targets or ["core/src/java", "lwjgl3/src/java"]:
        if os.path.isfile(target):
            linter.lint(target)
            continue
        for directory, _, files in os.walk(target):
            for name in sorted(files):
                if name.endswith(".java"):
                    linter.lint(os.path.join(directory, name))


def pipeline_of(path):
    parts = path.replace("\\", "/").split("/")
    for marker in ("bootstrap", "kernel", "runtime"):
        if marker in parts:
            index = parts.index(marker)
            if index + 1 < len(parts) and not parts[index + 1].endswith(".java"):
                return "/".join(parts[max(0, index - 1):index + 2])
            return "/".join(parts[max(0, index - 1):index + 1])
    if "java" in parts:
        index = parts.index("java")
        return "/".join(parts[index + 1:index + 3])
    return parts[0]


def main(argv):
    summary, only, fix, targets = False, None, False, []
    i = 0
    while i < len(argv):
        if argv[i] == "--summary":
            summary = True
        elif argv[i] == "--fix":
            fix = True
        elif argv[i] == "--only":
            only = argv[i + 1].split(",")
            i += 1
        else:
            targets.append(argv[i])
        i += 1
    if fix:
        for _ in range(6):
            fixer = Linter(["S", "H01", "H02", "H03"])
            collect(fixer, targets)
            fixable = [f for f in fixer.findings if f[2] in INSERT_BEFORE | REMOVE_LINE | REMOVE_BEFORE | {"H02", "H03"}]
            if not fixable or not apply_fixes(fixable):
                break
    linter = Linter(only)
    collect(linter, targets)
    if summary:
        codes = collections.Counter(code for _, _, code, _ in linter.findings)
        pipes = collections.Counter(pipeline_of(path) for path, _, _, _ in linter.findings)
        for code, count in sorted(codes.items()):
            print(f"{code} {count}")
        print()
        for pipe, count in pipes.most_common():
            print(f"{count:7d} {pipe}")
    else:
        for path, line, code, message in linter.findings:
            print(f"{path}:{line} {code} {message}")
    return 1 if linter.findings else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

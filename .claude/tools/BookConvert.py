#!/usr/bin/env python3
"""Turns the books of Books.txt into game files: one assets/books file for each, the items they are, and the tables
that homes and shops draw them from. docs/BookPipeline.md says how to add a book.

    BookConvert.py <html folder> <work folder> [title or author ...]

The HTML folder holds one <number>.html for each text Books.txt names. Everything is written as JSON into the work
folder, in the layout of assets/, for the ARPG tool to convert. Text is data here: nothing in it is ever run."""
import base64, json, os, re, sys, unicodedata, zlib
from lxml import html as lxml_html

HERE = os.path.dirname(os.path.abspath(__file__))

BLOCK = set('p div h1 h2 h3 h4 h5 h6 li tr pre blockquote table tbody thead tfoot ul ol dl dt dd hr section article '
            'center main body header footer figure aside address fieldset form nav caption'.split())
HEAD = {'h1': 1, 'h2': 2, 'h3': 3, 'h4': 4, 'h5': 5, 'h6': 6}
DROP_TAG = set('img script style svg head title figure figcaption nav map audio video colgroup noscript button'.split())
DROP_CLASS = re.compile(
    r'^(page-?(num|no|number|break)s?\w*|pg-?num\w*|pagenum\w*|pgno|newpage|linenum\w*|lineno|linenumber|lnum|ln\d?|'
    r't-?notes?\w*|trans-?note\w*|transcriber\w*|tn|tnbox|covernote|mynote|fig\w*|illus\w*|caption\w*|'
    r'toc\w*|contents|index\w*|pg-boilerplate|pgheader|pgfooter|hidden|x-ebookmaker-drop|covernote|coverpage|'
    r'ad|ads|advert\w*|bookad\w*|margin-?num\w*|sidenum)$', re.I)
DROP_ID = re.compile(r'^(pg-header|pg-footer|toc|contents|transcriber\w*|tnote\w*|transnote\w*)$', re.I)
VERSE_CLASS = re.compile(r'^(poem\w*|poetry\w*|stanza\w*|verse\w*|lg|linegroup\w*|canto|song\w*|line|lines|versicle|'
                         r'sonnet\w*|couplet|quatrain|tercet)$', re.I)
CENTER_CLASS = re.compile(r'^(center\w*|centre\w*|ctr|c|ac|tac|directcenter)$', re.I)
RIGHT_CLASS = re.compile(r'^(right\w*|signature\w*|author|r|ar|sig|attrib\w*)$', re.I)
ITALIC_CLASS = re.compile(r'^(italic\w*|i|ital|it)$', re.I)
SKIP_TITLE = re.compile(
    r"^(the )?((table of )?contents\b.*|list of (illustrations|plates|maps|figures)\b.*|(full-page )?illustrations|index\b.*|"
    r"general index\b.*|transcriber.*|advertise?ments?|(books|works|other books|novels|also|volumes|by the same)\b.*\bby\b.*|"
    r'by the same author.*|footnotes? .*transcri.*|colophon|errata|corrigenda|publisher.*note.*transcri.*|'
    r'the full project.*|table des mati.*)\.?$', re.I)
FOREIGN = re.compile(r'project gutenberg|gutenberg\.org|distributed proofread|pgdp\.net|transcriber|e-?text (was )?(prepared|produced)|'
                     r'this (e-?book|e-?text|etext|file) (was|is)|scanned by|HTML version|\bhtml\b', re.I)
IMPRINT = re.compile(r'copyright|published|publish|printed|press\b|london|new york|boston|edition|illustrat|translated|'
                     r'edited by|company|co\.|& sons|\b1[5-9]\d\d\b|^by\b|all rights', re.I)
NUMERAL = re.compile(r'^((the )?(chapter|book|part|canto|act|letter|section|volume|vol|scene|stave|chap|epistle|tale|story|'
                     r'adventure|lecture|essay|fit|idyll|satire|ode|sonnet|no)\b\.?\s*)?(the )?'
                     r'(\d+|[ivxlcdm]+|first|second|third|fourth|fifth|sixth|seventh|eighth|ninth|tenth|one|two|three|four|'
                     r'five|six|seven|eight|nine|ten|eleven|twelve|[a-z]+teen|(twenty|thirty|forty|fifty|sixty|seventy|'
                     r'eighty|ninety)[ -]?\w*)?[.:)—-]*$', re.I)
SMALL = set('a an and as at but by de del der des di du en et for from in into la le les of on or the to upon van von with'.split())
ROMAN = re.compile(r'^[IVXLCDM]+$')
NOT_ROMAN = set('MIX CIVIL DID LID MILD DIM MID ILL MILL VIVID LIVID'.split())
SPEAKER = re.compile(r"^[A-Z][A-Z .,’'&\-]{1,38}[.:]?$")
TOGGLE = '\x01'
SECTION_LONG = 80000
SECTION_PART = 40000
SECTION_MANY = 80
SECTION_SHORT = 1500
SECTION_GATHERED = 9000

GREEK = dict(zip('αβγδεζηθικλμνξοπρσςτυφχψωΑΒΓΔΕΖΗΘΙΚΛΜΝΞΟΠΡΣΤΥΦΧΨΩ',
                 'a b g d e z ē th i k l m n x o p r s s t u ph ch ps ō A B G D E Z Ē Th I K L M N X O P R S T U Ph Ch Ps Ō'
                 .split()))
GLYPHS = None
UNKNOWN = {}


# Characters

def fold(text):
    """Every character the book face can draw, with the nearest spelling for one it cannot."""
    out = []
    for c in unicodedata.normalize('NFC', text):
        if c in '\n\t' or c == TOGGLE or c in GLYPHS:
            out.append(c)
            continue
        if c in EXTRA:
            out.append(EXTRA[c])
            continue
        plain = []
        rough = False
        for d in unicodedata.normalize('NFKD', c):
            if d in GREEK:
                plain.append(GREEK[d])
            elif d == '\u0314':
                rough = True
            elif d in GLYPHS:
                plain.append(d)
            elif d in EXTRA:
                plain.append(EXTRA[d])
        word = ''.join(plain)
        if rough and word:
            word = 'r' + 'h' + word[1:] if word[0] == 'r' else 'h' + word
        word = ''.join(g if g in GLYPHS else unicodedata.normalize('NFKD', g)[0] for g in word)
        if not word and not unicodedata.combining(c) and unicodedata.category(c) not in ('Cf', 'Cc', 'Co', 'Mn'):
            UNKNOWN[c] = UNKNOWN.get(c, 0) + 1
        out.append(word)
    return ''.join(out)


EXTRA = {'\u00a0': ' ', '\u2003': ' ', '\u2002': ' ', '\u2009': ' ', '\u200a': '', '\u2007': ' ', '\u202f': ' ',
         '\u2010': '-', '\u2011': '-', '\u2012': '-', '\u2015': '—', '\u2212': '-', '\u2032': '’', '\u2033': '”',
         '\u2026': '...', 'ﬁ': 'fi', 'ﬂ': 'fl', 'ſ': 's', '\u2042': '* * *', '\u2217': '*', '⁂': '* * *', '☞': '', '☜': '',
         '\u201b': '‘', '\u02bc': '’', '\u02bb': '‘', '\u02bf': '‘', '\u02be': '’', 'Ʒ': 'Z', 'ʒ': 'z', 'ȝ': 'gh',
         'Ȝ': 'Gh', '\u2044': '/', '♦': '*', '●': '*', '•': '*', '·': '.', '♂': '', '♀': '', '\u25cf': '*', '│': '|',
         '\u201a': ',', '′': '’', '″': '”', '℞': 'Rx', '☉': '', '⅓': '1/3', '⅔': '2/3', '⅛': '1/8', '⅜': '3/8', '⅝': '5/8',
         '⅞': '7/8', '⅙': '1/6', '⅚': '5/6', '⅕': '1/5', '✠': '+', '☩': '+', '†': '*', '‡': '**', '§': 'Sect. ', '¶': '',
         '・': '.', 'ϐ': 'b', 'ϑ': 'th', 'ϕ': 'ph', 'ʼ': '’', 'ʿ': '‘', 'ʾ': '’', '_': ' '}


def smart(text):
    """Curly quotes and dashes for a text typed with straight ones."""
    text = re.sub(r'(?<!-)--(?!-)', '—', text)
    text = re.sub(r'-{3,}', lambda m: '—' * (len(m.group(0)) // 2), text)
    if '"' in text:
        text = re.sub(r'(^|[\s(\[—\-' + TOGGLE + r'‘\'])"', r'\1“', text)
        text = text.replace('"', '”')
    if "'" in text:
        text = re.sub(r"(^|[\s(\[—“" + TOGGLE + r"])'(?=\w)(?!(tis|twas|twere|twill|twould|em|ere|neath|gainst|tween|til)\b)",
                      r'\1‘', text, flags=re.I)
        text = text.replace("'", '’')
    return text


def title_case(text):
    """Headings set in capitals, in ordinary letters; Roman numbers stay as they are."""
    words = re.sub(r'(?<=\w)—(?=\w)', '— ', text).split(' ')
    shout = sum(c.isupper() for c in text) > 0.8 * max(1, sum(c.isalpha() for c in text))
    out = []
    for i, w in enumerate(words):
        bare = re.sub(r"[^\w’]", '', w)
        letters = sum(c.isalpha() for c in bare)
        if not bare.isupper() or (letters < 2 and not (shout and bare == 'A' and i)) or letters == 1 and bare != 'A' \
                or re.match(r'^([A-Z]\.){2,}', w) or ROMAN.match(bare) and bare not in NOT_ROMAN:
            out.append(w)
        elif i and bare.lower() in SMALL and not re.search(r'[.:—]$', words[i - 1]):
            out.append(w.lower())
        else:
            out.append(re.sub(r"[^\W\d_]+(’[^\W\d_]+)?", lambda m: m.group(0)[0].upper() + m.group(0)[1:].lower(), w))
    return re.sub(r'(?<=\w)— (?=\w)', '—', ' '.join(out))


# Reading

def classes(e):
    return (e.get('class') or '').split()


def dropped(e, options):
    if e.tag in DROP_TAG:
        return True
    if any(DROP_CLASS.match(c) for c in classes(e)):
        if e.tag in HEAD and len(''.join(e.itertext())) < 400:
            return bool(SKIP_TITLE.match(' '.join(''.join(e.itertext()).split())))
        text = ''.join(e.itertext())
        if any(re.match(r'(toc|contents|index)', c, re.I) for c in classes(e)):
            return linked(e, text)
        return len(text) < 6000 or any(re.match(r't-?note|trans|tn|ad', c, re.I) for c in classes(e))
    if e.get('id') and DROP_ID.match(e.get('id')):
        return True
    if options.get('bare') and any(re.match(r'(footnote|fnanchor|endnote)', c, re.I) for c in classes(e)):
        return True
    style = (e.get('style') or '').replace(' ', '')
    return 'display:none' in style or 'visibility:hidden' in style


def linked(e, text):
    """Whether a passage is a list of links into the book, as a table of contents is."""
    total = len(re.sub(r'[\W\d]', '', text))
    inside = sum(len(re.sub(r'[\W\d]', '', ''.join(a.itertext()))) for a in e.iter('a') if (a.get('href') or '').startswith('#'))
    return total < 40 or inside > 0.5 * total or sum(1 for _ in e.iter('a')) > total / 60


class Reader:
    """Walks one HTML body into blocks: (kind, level or indent, text)."""

    def __init__(self, options):
        self.options = options
        self.blocks = []

    def walk(self, e, verse, center, right, quote):
        run = []
        if e.text:
            run.append(e.text)
        for c in e:
            if not isinstance(c.tag, str) or dropped(c, self.options):
                if c.tag == 'img' and len((c.get('alt') or '').strip()) == 1 and (c.get('alt') or '').strip().isalpha():
                    run.append(c.get('alt').strip())
            elif c.tag in BLOCK or self.holds_block(c):
                self.flush(run, e, verse, center, right, quote)
                run = []
                self.block(c, verse, center, right, quote)
            else:
                self.inline(c, run, verse)
            if c.tail:
                run.append(c.tail)
        self.flush(run, e, verse, center, right, quote)

    def holds_block(self, e):
        return any(isinstance(d.tag, str) and d.tag in BLOCK for d in e.iterdescendants())

    def block(self, e, verse, center, right, quote):
        names = classes(e)
        style = (e.get('style') or '').replace(' ', '')
        if e.tag in HEAD:
            run = []
            self.inline_children(e, run, False)
            parts = [' '.join(t.split()) for t in ''.join(run).replace(TOGGLE, '').replace('\x03', '').split('\x02')]
            parts = [t for t in parts if t]
            text = ' '.join(t + '.' if i < len(parts) - 1 and t[-1].isalnum() and NUMERAL.match(t) else t
                            for i, t in enumerate(parts))
            if text:
                self.blocks.append(('head', HEAD[e.tag], text))
            return
        if e.tag == 'hr':
            if any(re.match(r'(tb|short|small|sm|thought|break|r5|r10|r15|r20)', c, re.I) for c in names):
                self.blocks.append(('break', 0, ''))
            return
        if e.tag in ('table', 'ul', 'ol', 'div', 'p', 'blockquote') and len(e) > 2:
            text = ''.join(e.itertext())
            links = [a for a in e.iter('a') if (a.get('href') or '').startswith('#') and len(''.join(a.itertext()).strip()) > 1
                     and not any('fn' in c.lower() or 'note' in c.lower() for c in classes(a))]
            letters = len(re.sub(r'[\W\d]', '', text))
            inside = sum(len(re.sub(r'[\W\d]', '', ''.join(a.itertext()))) for a in links)
            if len(links) > 3 and letters and inside > 0.6 * letters:
                return
        here = any(VERSE_CLASS.match(c) for c in names)
        if e.tag == 'tr':
            cells = []
            for d in e:
                if isinstance(d.tag, str) and not dropped(d, self.options):
                    run = []
                    self.inline_children(d, run, False)
                    lines = [' '.join(l.replace('\x03', '').split()) for l in ''.join(run).split('\x02')]
                    lines = [l for l in lines if l.replace(TOGGLE, '')]
                    if len(lines) > 2:
                        self.blocks += [('verse', 1 if cells else 0, l) for l in cells + lines]
                        cells = []
                        continue
                    cell = ' '.join(''.join(run).replace('\x02', ' ').replace('\x03', '').split())
                    if cell.replace(TOGGLE, ''):
                        cells.append(cell)
            if cells:
                self.blocks.append(('verse', 0, '  '.join(cells)))
            return
        if e.tag == 'pre':
            self.pre(''.join(e.itertext()))
            return
        center = center or e.tag == 'center' or 'text-align:center' in style or any(CENTER_CLASS.match(c) for c in names)
        right = right or 'text-align:right' in style or any(RIGHT_CLASS.match(c) for c in names)
        group = here and (self.holds_block(e) or e.find('.//br') is not None or len(e) > 1)
        if group or e.tag in ('table', 'blockquote'):
            self.blocks.append(('gap', 0, ''))
        self.walk(e, verse or here, center, right, quote or e.tag == 'blockquote')
        if group or e.tag in ('table', 'blockquote'):
            self.blocks.append(('gap', 0, ''))

    def inline_children(self, e, run, verse):
        if e.text:
            run.append(e.text)
        for c in e:
            if isinstance(c.tag, str) and not dropped(c, self.options):
                if c.tag in BLOCK:
                    run.append('\x02')
                self.inline(c, run, verse)
                if c.tag in BLOCK:
                    run.append('\x02')
            elif c.tag == 'img' and len((c.get('alt') or '').strip()) == 1 and (c.get('alt') or '').strip().isalpha():
                run.append(c.get('alt').strip())
            if c.tail:
                run.append(c.tail)

    def inline(self, e, run, verse):
        names = classes(e)
        if e.tag == 'br':
            run.append('\x02')
            return
        if e.tag in ('a', 'sup'):
            text = ''.join(e.itertext()).strip()
            target = e.get('href') or ''.join(a.get('href') or '' for a in e.iter('a'))
            if '#' in target and re.match(r'^[\[({]?\s*(\d{1,4}|[a-zA-Z]|\*+|[ivxl]+|note\s*\d+|footnote\s*\d+)\s*[\])}]?\.?$', text, re.I) \
                    and (e.tag == 'sup' or 'note' in target.lower() or 'fn' in target.lower() or 'foot' in target.lower()
                         or re.match(r'^\[\d', text)):
                if not self.options.get('bare'):
                    run.append('[' + re.sub(r'[^\w*]', '', re.sub(r'(?i)(foot)?note', '', text)) + ']')
                return
            if self.options.get('bare') and re.match(r'^\[\d+\]$', text):
                return
        line = verse and any(re.match(r'^(i\d+|line|l\d*|verse|v\d*)$', c, re.I) for c in names)
        if line:
            run.append('\x02' if run and ''.join(run).strip() and not ''.join(run).rstrip(' \n').endswith('\x02') else '')
            for c in names:
                m = re.match(r'^i(\d+)$', c)
                if m and int(m.group(1)):
                    run.append('\x03' * min(6, (int(m.group(1)) + 1) // 2))
        italic = e.tag in ('i', 'em', 'cite', 'dfn', 'var') or any(ITALIC_CLASS.match(c) for c in names) \
            or 'font-style:italic' in (e.get('style') or '').replace(' ', '')
        if italic:
            run.append(TOGGLE)
        self.inline_children(e, run, verse)
        if italic:
            run.append(TOGGLE)

    def pre(self, text):
        lines = text.expandtabs(4).split('\n')
        full = [l for l in lines if l.strip()]
        if not full:
            return
        least = min(len(l) - len(l.lstrip()) for l in full)
        self.blocks.append(('gap', 0, ''))
        for l in lines:
            if l.strip():
                self.blocks.append(('verse', min(6, (len(l) - len(l.lstrip()) - least) // 4), ' '.join(l.split())))
            else:
                self.blocks.append(('gap', 0, ''))

    def flush(self, run, e, verse, center, right, quote):
        text = ''.join(run)
        if not text.strip(' \n\t\r\x01\x02\x03\u00a0'):
            return
        lines = []
        for l in re.sub(r'[ \n\t\r]+', ' ', text).split('\x02'):
            lead = l.lstrip(' ')
            indent = lead.count('\x03')
            lead = lead.replace('\x03', '')
            pad = len(lead) - len(lead.lstrip('\u00a0 \u2003' + TOGGLE))
            indent += min(5, lead[:pad].count('\u00a0') // 4 + lead[:pad].count('\u2003') // 2)
            l = ' '.join(lead.replace('\u00a0', ' ').split())
            lines.append((indent, l))
        bare = [(i, l) for i, l in lines if l.replace(TOGGLE, '').strip()]
        if not bare:
            return
        for c in classes(e):
            m = re.match(r'^(?:i|indent)-?(\d+)$', c, re.I)
            if m and verse:
                bare = [(min(6, i + (int(m.group(1)) + 1) // 2), l) for i, l in bare]
        mean = sum(len(l) for _, l in bare) / len(bare)
        if e.tag == 'li' and len(bare) == 1:
            self.blocks.append(('prose', 0, bare[0][1]))
        elif center and mean < 120:
            self.blocks += [('center', 0, l) for _, l in bare]
        elif right and mean < 90:
            self.blocks += [('verse', 3, l) for _, l in bare]
        elif verse:
            if len(bare) > 1 and e.tag == 'p':
                self.blocks.append(('gap', 0, ''))
            self.blocks += [('verse', i, l) for i, l in bare]
            if len(bare) > 1 and e.tag == 'p':
                self.blocks.append(('gap', 0, ''))
        elif len(bare) == 1:
            self.blocks.append(('prose', 0, bare[0][1]))
        elif self.options.get('play') and SPEAKER.match(bare[0][1].replace(TOGGLE, '')):
            self.blocks.append(('speaker', 0, bare[0][1].replace(TOGGLE, '')))
            rest = bare[1:]
            if len(rest) == 1 or sum(len(l) for _, l in rest) / len(rest) > 62:
                self.blocks += [('prose', 0, l) for _, l in rest]
            else:
                self.blocks += [('verse', i, l) for i, l in rest]
        elif mean < 62:
            if len(bare) > 2:
                self.blocks.append(('gap', 0, ''))
            self.blocks += [('verse', i, l) for i, l in bare]
            if len(bare) > 2:
                self.blocks.append(('gap', 0, ''))
        elif mean < 82 and len(bare) > 3:
            self.blocks.append(('prose', 0, ' '.join(l for _, l in bare)))
        else:
            self.blocks += [('prose', 0, l) for _, l in bare]


# Sections

def sections_of(path, options):
    data = open(path, encoding='utf-8', errors='replace').read()
    data = re.sub(r'^\s*<\?xml[^>]*\?>', '', data)
    body = lxml_html.fromstring(data).find('body')
    for e in list(body):
        if isinstance(e.tag, str) and (e.get('id') or '') in ('pg-header', 'pg-footer'):
            body.remove(e)
    visible = len(re.sub(r'\s', '', ''.join(body.itertext())))
    reader = Reader(options)
    reader.walk(body, False, False, False, False)
    blocks = [b for b in reader.blocks if not (b[2] and FOREIGN.search(b[2]) and len(b[2]) < 1500)
              and not ('bare' in options and re.match(r'^\d+[.,].*\]', b[2]))]
    return blocks, visible


def split_level(blocks, options):
    if 'level' in options:
        return int(options['level'])
    total = sum(len(t) for k, _, t in blocks if k != 'head')
    for level in range(1, 7):
        count, run = 0, 0
        for k, l, t in blocks:
            if k == 'head':
                if l <= level:
                    count += 1 if run > 800 else 0
                    run = 0
            else:
                run += len(t)
        count += 1 if run > 800 else 0
        if count and total / count < 45000:
            return level
    return max([l for k, l, _ in blocks if k == 'head'] or [1])


def cut(blocks, options):
    """Sections as [headings, blocks]; headings with nothing under them go to the next one."""
    level = split_level(blocks, options)
    sections, heads, current = [], [], None
    for b in blocks:
        k, l, t = b
        if k == 'head' and l <= level:
            if current is not None and not any(x[0] != 'gap' for x in current[1]):
                current[0].append((l, t))
            else:
                current = [[(l, t)], []]
                sections.append(current)
        elif current is None:
            current = [[], [b]]
            sections.append(current)
        else:
            current[1].append(b)
    return sections


def deepen(sections, depth):
    """Sections too long to set at once, cut again at the headings inside them."""
    result = []
    for heads, blocks in sections:
        size = sum(len(t) for _, _, t in blocks)
        levels = sorted({l for k, l, _ in blocks if k == 'head'})
        if size < SECTION_LONG or not levels or sum(1 for k, l, _ in blocks if k == 'head' and l == levels[0]) < 3:
            result.append([heads, blocks])
            continue
        part = [heads, []]
        parts = [part]
        for b in blocks:
            if b[0] == 'head' and b[1] == levels[0]:
                if any(x[0] != 'gap' for x in part[1]):
                    part = [[(b[1], b[2])], []]
                    parts.append(part)
                else:
                    part[0].append((b[1], b[2]))
            else:
                part[1].append(b)
        result += deepen(parts, depth)
    return result


def gather(sections):
    """A book of very short pieces, several to a section."""
    total = sum(len(t) for _, blocks in sections for _, _, t in blocks)
    if len(sections) < SECTION_MANY or total > SECTION_SHORT * len(sections):
        return sections
    result, run = [], SECTION_GATHERED
    for heads, blocks in sections:
        if run >= SECTION_GATHERED:
            result.append([heads, list(blocks)])
            run = 0
        else:
            result[-1][1] += [('head', l, t) for l, t in heads] + blocks
        run += sum(len(t) for _, _, t in blocks)
    return result


def halve(title, text):
    """A section with no headings to cut at, in even parts that each end on a paragraph."""
    if len(text) < SECTION_LONG:
        return [(title, text)]
    count = len(text) // SECTION_PART + 1
    lines, parts, run = text.split('\n'), [[]], 0
    for l in lines:
        if run > len(text) / count and len(parts) < count:
            parts.append([])
            run = 0
        parts[-1].append(l)
        run += len(l) + 1
    return [(title + (', Part ' + str(i + 1) if i else ''), '\n'.join(p).strip('\n')) for i, p in enumerate(parts)]


def plain(text):
    return re.sub(r'[^a-z0-9]+', ' ', unicodedata.normalize('NFKD', text).encode('ascii', 'ignore').decode().lower()).strip()


def choose(sections, book, options):
    """Without the title page, the contents, the index, the advertisements; within the part of the file asked for."""
    title, author = plain(book['title']), plain(book['author'])
    kept, dropped_sections = [], []
    inside = 'from' not in options
    started = False
    for heads, blocks in sections:
        names = [' '.join(t.split()) for _, t in heads]
        size = sum(len(t) for k, _, t in blocks if k != 'gap')
        whole = ' '.join(names)
        if not inside and re.search(options['from'], whole):
            inside = True
        elif inside and 'to' in options and re.search(options['to'], whole):
            inside = False
            options = dict(options, **{'from': r'(?!)'})
        if not inside:
            continue
        if 'drop' in options and re.search(options['drop'], whole):
            dropped_sections.append((whole, size))
            continue
        skip = [n for n in names if SKIP_TITLE.match(n)]
        brief = size < 110 * max(1, sum(1 for k, _, _ in blocks if k != 'gap'))
        if skip and (size < 9000 or brief or re.match(r'(?i)(general )?index|transcrib|advert|books|works|list', skip[0])):
            if len(skip) == len(names) or names[-1] in skip:
                dropped_sections.append((whole, size))
                continue
            heads = [h for h, n in zip(heads, names) if n not in skip]
            names = [n for n in names if n not in skip]
        if not started:
            own = [n for n in names if not (plain(n) and (plain(n) in title or title in plain(n) or author.split(' ')[-1] in plain(n)
                                                         or IMPRINT.search(n) or plain(n) in ('by', 'a novel', 'complete', 'a tale')))]
            if not own or not names:
                body = [b for b in blocks if b[0] != 'gap' and not (IMPRINT.search(b[2]) and len(b[2]) < 250)
                        and plain(b[2]) not in title and len(plain(b[2])) > 2]
                if sum(len(b[2]) for b in body) < 2500:
                    words = [b for b in blocks if b[0] == 'gap' or b in body and (len(b[2]) > 90 or b[0] == 'verse')]
                    dropped_sections.append((whole or '(title page)', size))
                    if sum(len(b[2]) for b in words) > 150:
                        kept.append([[(2, 'Before the Book')], [b if b[0] != 'center' else ('center', 0, b[2]) for b in words]])
                    continue
                if names:
                    started = True
            else:
                started = True
                heads = [h for h, n in zip(heads, names) if n in own]
        kept.append([heads, blocks])
    return kept, dropped_sections


def name_of(heads, number):
    names = [title_case(smart(' '.join(t.split()))) for _, t in heads]
    names = [re.sub(r'(?<!\.)\.$', '', re.sub(r'\s*\[[\w*]+\]$', '', n)) for n in names if n]
    if not names:
        return 'Part ' + str(number)
    title = names[0].rstrip()
    for n in names[1:]:
        if len(title) + len(n) < 78 and not (NUMERAL.match(n) and not NUMERAL.match(title)):
            title += ('' if title[-1] in '.:;,—!?' else '.') + ' ' + n
    if len(title) > 84:
        title = title[:80].rsplit(' ', 1)[0].rstrip(',;:') + '...'
    return title


def write_text(heads, blocks, depth):
    """One section in the marks TypesetUtility sets."""
    lines = []
    for _, t in heads:
        lines.append('#' + title_case(smart(' '.join(t.split()))))
    gap = False
    for k, n, t in blocks:
        if k == 'gap':
            gap = bool(lines)
            continue
        if k == 'break' or (len(t) < 30 and re.match(r'^[*\s.·•—-]*\*[*\s.·•—-]*$', t.replace(TOGGLE, ''))):
            if lines and lines[-1] not in ('^* * *', ''):
                lines += ['', '^* * *', '']
            gap = False
            continue
        t = italics(smart(' '.join(t.split())))
        if not t.strip():
            continue
        if gap and lines and lines[-1]:
            lines.append('')
        gap = False
        if k == 'head':
            if lines and lines[-1]:
                lines.append('')
            lines.append(('#' if n <= depth + 1 else '^') + title_case(t.replace('_', '')))
        elif k == 'center':
            lines.append('^' + t)
        elif k == 'speaker':
            lines.append('@' + title_case(t))
        elif k == 'verse':
            lines.append('\t' * (n + 1) + t)
        else:
            lines.append(t.lstrip('#^@\t '))
    while lines and not lines[-1]:
        lines.pop()
    return '\n'.join(lines)


def italics(text):
    """Italic toggles as balanced underscores that never open or close on a space."""
    text = text.replace('_', ' ')
    depth, out = 0, []
    for part in re.split('(' + TOGGLE + ')', text):
        if part == TOGGLE:
            out.append(part)
        else:
            out.append(part)
    text = ''.join(out)
    text = re.sub(TOGGLE + r'(\s*)' + TOGGLE, r'\1', text)
    if text.count(TOGGLE) % 2:
        text += TOGGLE
    pieces = text.split(TOGGLE)
    result = []
    for i, p in enumerate(pieces):
        if i % 2:
            core = p.strip()
            if not core:
                result.append(p)
                continue
            result.append(p[:len(p) - len(p.lstrip())] + '_' + core + '_' + p[len(p.rstrip()):])
        else:
            result.append(p)
    return ' '.join(''.join(result).split())


def convert(book, folder):
    options = book['options']
    sections, report = [], {'visible': 0, 'dropped': []}
    for number in book['ids']:
        blocks, visible = sections_of(os.path.join(folder, number + '.html'), options)
        report['visible'] += visible
        if 'clean' in options:
            blocks = [(k, l, re.sub(options['clean'], ' ', t).strip() if k == 'head' else t) for k, l, t in blocks]
            blocks = [b for b in blocks if b[0] != 'head' or b[2]]
        depth = split_level(blocks, options)
        if 'lift' in options:
            blocks = [(k, depth if k == 'head' and re.search(options['lift'], t) else l, t) for k, l, t in blocks]
        kept, gone = choose(deepen(cut(blocks, options), depth), book, options)
        report['dropped'] += gone
        kept = gather(kept)
        for heads, body in kept:
            text = fold(write_text(heads, body, depth))
            if len(text) > sum(len(t) for _, t in heads) + 20 or text.count('\n') > len(heads):
                sections += [{'title': t, 'text': x} for t, x in halve(fold(name_of(heads, len(sections) + 1)), text)]
    report['kept'] = sum(len(re.sub(r'\s', '', s['text'])) for s in sections)
    return sections, report


# The library

def read_library(path):
    """Books.txt: title | author | kind | texts | options | rights | note, one book to a line."""
    books = []
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line or line.startswith('#'):
            continue
        parts = [p.strip() for p in line.split(' | ')] + [''] * 7
        options = {}
        for o in re.split(r' (?=(?:play|bare|level=|from=|to=|drop=|clean=|lift=|table=))', parts[4]):
            if o:
                key, _, value = o.partition('=')
                options[key] = value or '1'
        books.append({'title': parts[0], 'author': parts[1], 'kind': parts[2], 'ids': parts[3].split('+'),
                      'options': options, 'rights': parts[5], 'note': parts[6], 'waiting': parts[6].startswith('waiting')})
    return books


def glyphs_of(*fonts):
    from fontTools.ttLib import TTFont
    sets = [set(map(chr, TTFont(f).getBestCmap())) for f in fonts]
    return set.intersection(*sets)


# Items and tables

KINDS = {  # kind: (what the description calls it, the table it goes in, how often it is drawn there)
    'novel': ('A novel', 'Stories', 3), 'mystery': ('A tale of mystery', 'Stories', 3), 'stories': ('Stories', 'Stories', 3),
    'tales': ('Old tales', 'Stories', 3), 'childrens': ('A book for children', 'Children', 3), 'poems': ('Poems', 'Poetry', 2),
    'play': ('A play', 'Poetry', 2), 'comedy': ('A comedy', 'Poetry', 2), 'tragedy': ('A tragedy', 'Poetry', 2),
    'history play': ('A play of kings', 'Poetry', 2), 'philosophy': ('A work of philosophy', 'Scholarly', 1),
    'essays': ('Essays', 'Scholarly', 1), 'history': ('A history', 'Scholarly', 1), 'life': ('A life, set down', 'Scholarly', 1),
    'travels': ('An account of travels', 'Scholarly', 1), 'science': ('A study of nature', 'Scholarly', 1),
    'scripture': ('A devout book', 'Devout', 3), 'craft': ('A book of useful knowledge', 'Practical', 3)}
COVERS = {  # cover: the color its boards have when the book lies open
    'Leather': [0.36, 0.22, 0.13], 'Crimson': [0.42, 0.10, 0.10], 'Linen': [0.62, 0.55, 0.42],
    'Forest': [0.14, 0.27, 0.17], 'Navy': [0.12, 0.18, 0.32], 'Umber': [0.25, 0.17, 0.12]}
SIZES = ((200000, 'Thin', 0.3, 8), (700000, 'Middle', 0.6, 15), (1 << 40, 'Thick', 1.1, 26))  # length, mesh, kg, silver
ARTICLES = ('a', 'an', 'the')


def pascal(text):
    text = unicodedata.normalize('NFKD', text.replace('æ', 'ae').replace('ø', 'o').replace('œ', 'oe').replace('ß', 'ss'))
    words = re.findall(r'[A-Za-z0-9]+', re.sub(r"['’]", '', text.encode('ascii', 'ignore').decode()))
    return ''.join(w[0].upper() + w[1:] for w in words)


def credit_of(book):
    names = [re.sub(r' (BC )?(\d+|\?)$', '', r[len('translated by '):]) for r in book['rights'].split('; ')
             if r.startswith('translated by ')]
    return 'Translated by ' + listed(names) if names else ''


def listed(names):
    return names[0] if len(names) == 1 else ', '.join(names[:-1]) + ' and ' + names[-1]


def item_of(book, name, length):
    kind, _, _ = KINDS[book['kind']]
    _, size, weight, value = next(s for s in SIZES if length < s[0])
    words = [w for w in book['title'].split() if w.lower() not in ARTICLES]
    author = book['author']
    cover = list(COVERS)[zlib.crc32((author + book['title']).encode()) % len(COVERS)]
    return {'name': name[0].lower() + name[1:],
            'display_name': book['title'] + (', by ' + author if len(words) < 3 and author != 'Anonymous' else ''),
            'mesh': 'items/household/books/' + size + cover,
            'category': 'misc', 'weight': weight, 'made_of': {'Paper': 0.8, 'Leather': 0.2}, 'value': value,
            'book': pascal(author) + '/' + name, 'cover': COVERS[cover], 'spine': True,
            'description': kind + (' by ' + author if author != 'Anonymous' else ', by someone whose name is lost') + '.'}


def write(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as out:
        json.dump(value, out, ensure_ascii=False)


def make(job):
    book, folder, work, fonts = job
    global GLYPHS
    GLYPHS = GLYPHS or glyphs_of(*fonts)
    UNKNOWN.clear()
    sections, report = convert(book, folder)
    length = sum(len(s['text']) for s in sections)
    if length < 200:
        raise ValueError('no text in ' + book['title'])
    name = pascal(book['title'])
    write(os.path.join(work, 'books', pascal(book['author']), name + '.json'), {
        'title': fold(book['title']), 'author': fold(book['author']), 'credit': fold(credit_of(book)),
        'sections': [{'title': s['title'], 'length': len(s['text'].encode('utf-16-le')) // 2,
                      'text': '$bytes:' + base64.b64encode(zlib.compress(s['text'].encode('utf-8'), 9)).decode()}
                     for s in sections]})
    return book, item_of(book, name, length), report, dict(UNKNOWN), len(sections), length


def main(arguments):
    from multiprocessing import Pool
    folder, work, wanted = arguments[0], arguments[1], [a.lower() for a in arguments[2:]]
    fonts = [os.path.join(HERE, '..', '..', 'assets', 'fonts', f) for f in ('IMFellEnglish.ttf', 'IMFellEnglishItalic.ttf')]
    books = [b for b in read_library(os.path.join(HERE, 'Books.txt')) if not b['waiting']]
    if wanted:
        books = [b for b in books if any(w in (b['title'] + ' ' + b['author']).lower() for w in wanted)]
    with Pool() as pool:
        made = pool.map(make, [(b, folder, work, fonts) for b in books], chunksize=2)
    items, tables = {}, {}
    for book, item, report, unknown, count, length in made:
        items.setdefault(pascal(book['author']), []).append(item)
        entry = {'item': 'books/' + pascal(book['author']) + '/' + item['name'], 'weight': KINDS[book['kind']][2]}
        tables.setdefault(book['options'].get('table', KINDS[book['kind']][1]), []).append(entry)
        share = report['kept'] / max(1, report['visible'])
        lost = [d for d in report['dropped'] if d[1] > 3000]
        if share < 0.9 and 'from' not in book['options'] or lost or unknown:
            print('%s: kept %.0f%%, left out %s, unknown %s' % (book['title'], 100 * share, lost[:4], unknown))
    print(len(made), 'books,', sum(m[5] for m in made), 'characters')
    if wanted:
        return
    for author, list_of in items.items():
        write(os.path.join(work, 'items', 'books', author + '.json'), {'items': list_of})
    for table, entries in tables.items():
        write(os.path.join(work, 'furnishings', 'house', 'books', table + '.json'), {'items': entries})
    write(os.path.join(work, 'furnishings', 'house', 'Book.json'), {'items': [e for t in tables.values() for e in t]})


if __name__ == '__main__':
    main(sys.argv[1:])

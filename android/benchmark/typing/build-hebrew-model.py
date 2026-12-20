#!/usr/bin/env python3
"""Builds Hebrew's Spatial autocorrect model (he.hextm) and its validity list (he.valid) for Labs › Keyboard › Hebrew layout.

Words: the OpenSubtitles 2018 Hebrew frequency list (hermitdave/FrequencyWords, he_full.txt, CC BY-SA 4.0), which
is spoken, chat-like Hebrew, mixed 50/50 by share with the words of Hebrew Wikipedia (hewiki pages-articles dump,
CC BY-SA 4.0). Word pairs come from Wikipedia text only, rescaled so each P(second | first) keeps its Wikipedia value.
Hebrew has no spelling dictionary Hex may use, so a word is a word when either source uses it often enough.
Niqqud and cantillation are stripped, maqaf splits words, geresh (U+05F3) is ASCII ' and gershayim is dropped. Final
letters stay their own letters, as the keyboard has a key for each. Hebrew has no capitals, so no .capitals file.

    python3 build-hebrew-model.py he_full.txt hewiki-latest-pages-articles.xml.bz2 OUTDIR [workdir]

Writes OUTDIR/he.hextm and OUTDIR/he.valid (word<TAB>cost per line, sorted by UTF-8 bytes, as the other languages').
The wiki pass is cached in workdir/wiki-counts.pkl. Deterministic for the same inputs.
"""
import bz2, collections, importlib.util, math, os, pickle, re, sys, unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("typingmodel", os.path.join(HERE, "build-typing-model.py"))
typingmodel = importlib.util.module_from_spec(spec); spec.loader.exec_module(typingmodel)

MAX_WORDS = 100_000
CANDIDATES = 160_000
MIN_SUBTITLE, MIN_WIKI = 20, 40        # to be in the model
MIN_VALID_SUBTITLE, MIN_VALID_WIKI = 12, 40  # to be a word that stays as typed, though not suggested
MIN_PAIR_WIKI = 4
WORD = re.compile(r"^[\u05d0-\u05ea]+(?:'[\u05d0-\u05ea]+)?$")
NIQQUD = re.compile(r"[\u0591-\u05c7]")

def clean(token):
    token = NIQQUD.sub("", token.replace("\u05f3", "'").replace("\u05f4", "").replace("\u2019", "'"))
    return token if WORD.match(token) and len(token) <= 20 else None

def subtitles(path):
    out = {}
    for line in open(path, encoding="utf-8"):
        parts = line.split()
        if len(parts) != 2: continue
        word = clean(parts[0])
        if word: out[word] = out.get(word, 0) + int(parts[1])
    return out

TEMPLATE = re.compile(r"\{\{[^{}]*\}\}")
def plain(text):
    for _ in range(3): text = TEMPLATE.sub(" ", text)
    text = re.sub(r"<ref[^>]*?/>|<ref[^>]*>.*?</ref>|<!--.*?-->|<[^>]+>", " ", text, flags=re.S)
    text = re.sub(r"\[\[(?:קטגוריה|קובץ|Category|File|Image|תמונה):[^\]]*\]\]", " ", text)
    text = re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]", r"\1", text)
    text = re.sub(r"https?://\S+|\[https?:[^\]]*\]", " ", text)
    return re.sub(r"^[=|!{}*#:;].*$", " ", text, flags=re.M)

SPLIT = re.compile(r"[^\u05d0-\u05ea\u0591-\u05c7'\u05f3\s\-\u05be]+")
def wiki(path, work):
    cache = os.path.join(work, "wiki-counts.pkl")
    if os.path.exists(cache):
        return pickle.load(open(cache, "rb"))
    words, pairs, n = collections.Counter(), collections.Counter(), 0
    page = []
    with bz2.open(path, "rt", encoding="utf-8", errors="replace") as f:
        inside = False
        for line in f:
            if "<text" in line: inside = True; page = []
            if inside: page.append(line)
            if inside and "</text>" in line:
                inside = False
                body = "".join(page)
                body = body[body.find(">") + 1: body.rfind("</text>")]
                body = body.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").replace("&quot;", '"')
                if body.lstrip().lower().startswith("#redirect") or body.lstrip().startswith("#הפניה"): continue
                n += 1
                for segment in SPLIT.split(plain(body)):
                    prev = None
                    for raw in re.split(r"[\s\-\u05be]+", segment):
                        w = clean(raw) if raw else None
                        if w:
                            words[w] += 1
                            if prev: pairs[prev + " " + w] += 1
                        prev = w
                if n % 20000 == 0: print(f"wiki: {n} pages, {len(words)} words", file=sys.stderr, flush=True)
    pairs = {k: c for k, c in pairs.items() if c >= MIN_PAIR_WIKI}
    result = (dict(words), pairs)
    os.makedirs(work, exist_ok=True)
    pickle.dump(result, open(cache, "wb"))
    return result

def main(subs_path, wiki_path, outdir, work=None):
    work = work or os.path.join(outdir, ".work")
    subs = subtitles(subs_path)
    top = dict(sorted(subs.items(), key=lambda kv: -kv[1])[:CANDIDATES])
    wcount, wpairs = wiki(wiki_path, work)
    st, wt = sum(subs.values()), sum(wcount.values())
    share = lambda w: .5 * subs.get(w, 0) / st + .5 * wcount.get(w, 0) / wt
    pool = {w for w in set(top) | set(wcount) if subs.get(w, 0) >= MIN_VALID_SUBTITLE or wcount.get(w, 0) >= MIN_VALID_WIKI}
    inmodel = sorted((w for w in pool if subs.get(w, 0) >= MIN_SUBTITLE or wcount.get(w, 0) >= MIN_WIKI), key=lambda w: -share(w))[:MAX_WORDS]
    SCALE = 2_000_000_000
    vocab = {w: max(1, round(share(w) * SCALE)) for w in inmodel}
    total = sum(vocab.values())
    pairs = {}
    for k, c in wpairs.items():
        a, b = k.split(" ")
        if a in vocab and b in vocab and wcount.get(a):
            pairs[k.encode("utf-8")] = c * vocab[a] / wcount[a]
    typingmodel.MIN_PAIR = 0
    os.makedirs(outdir, exist_ok=True)
    typingmodel.write_model("he", vocab, total, pairs, os.path.join(outdir, "he.hextm"))
    extra = {w: max(1, round(share(w) * SCALE)) for w in pool if w not in vocab}
    with open(os.path.join(outdir, "he.valid"), "w", encoding="utf-8", newline="\n") as f:
        for w in sorted(extra, key=lambda w: w.encode("utf-8")):
            f.write(f"{w}\t{typingmodel.cost(extra[w] / total)}\n")
    print(f"he.valid: {len(extra)} more words")

if __name__ == "__main__":
    if len(sys.argv) not in (4, 5): sys.exit(__doc__)
    main(*sys.argv[1:])

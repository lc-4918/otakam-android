#!/usr/bin/env python3
"""Fabrique les pages de l'aide (docs/help) en HTML statique, une arborescence par langue.

    tools/help/build.py [dossier de sortie]

Les textes : docs/help/content/<langue>/<chapitre>.md. Les noms des boutons s'y ecrivent {{identifiant}} et sont lus
dans les traductions de l'application, pour rester les memes qu'a l'ecran. Les images : docs/help/images/<langue>,
preparees par tools/help/images.py.
"""
import html
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "docs/help"
# Les textes communs, puis ceux de la mise a jour, propres a la variante github.
RESOURCES = [ROOT / "app/src/main/res", ROOT / "app/src/github/res"]
RESOURCE_FOLDERS = {"fr": "values", "en": "values-en", "es": "values-es", "de": "values-de", "it": "values-it"}
LANGUAGE_NAMES = {"fr": "Français", "en": "English", "es": "Español", "de": "Deutsch", "it": "Italiano"}
CHAPTERS = [
    "start", "map", "library", "tracks", "editing", "planner", "outing", "maps", "places", "account", "settings", "support",
]
# Une video par chapitre dans ces langues. Les autres aides n'en parlent pas (Luc, 2026-12-28).
VIDEO_LANGUAGES = ("fr", "en", "es")
# Vu d'une page : les videos sont a cote de l'aide sur le serveur, envoyees par tools/help/publish_videos.sh.
VIDEO_FOLDER = "../../videos/android"
# Ce que la redaction s'interdit : tirets longs, guillemets et apostrophes typographiques, fleches, puces, emoji.
# La part de chaque capture que montre la page, du haut (0) au bas (1) de l'ecran. Sans mention : l'ecran entier.
FOCUS = json.loads((SOURCE / "images/focus.json").read_text())
FORBIDDEN = re.compile("[\u2010-\u2015\u2018-\u201f\u2022\u2026\u2190-\u21ff\u2500-\u27bf\u00ab\u00bb\u00b7\U0001f000-\U0001faff;]")


class SourceError(Exception):
    pass


def read_labels(language):
    labels = {}
    for file in [file for folder in RESOURCES for file in sorted((folder / RESOURCE_FOLDERS[language]).glob("*.xml"))]:
        for element in ElementTree.parse(file).getroot().iter("string"):
            text = "".join(element.itertext()).replace("\\'", "'").replace('\\"', '"').replace("\\n", " ")
            labels[element.get("name")] = text.replace("%%", "%")
    return labels


class Renderer:
    """Un sous-ensemble de Markdown : titres, paragraphes, listes, notes, tableaux, images."""

    def __init__(self, language, labels, marks, interface):
        self.language, self.labels, self.marks, self.interface = language, labels, marks, interface
        self.images, self.links = [], []
        self.chapter = "index"

    def inline(self, text):
        if FORBIDDEN.search(re.sub(r"\{\{\w+\}\}", "", text)):
            raise SourceError(f"caractere interdit : {FORBIDDEN.search(text).group()!r} dans : {text}")
        escaped = html.escape(text, quote=False)

        def label(match):
            if match.group(1) not in self.labels:
                raise SourceError(f"texte inconnu de l'application : {match.group(1)}")
            return f'<span class="label">{html.escape(self.labels[match.group(1)], quote=False)}</span>'

        def link(match):
            target = match.group(2)
            if not target.startswith("http"):
                # Un lien vers une section de la meme page s'ecrit sans chapitre.
                self.links.append(self.chapter + target if target.startswith("#") else target)
                chapter, _, section = target.partition("#")
                target = (f"{chapter}.html" if chapter else "") + (f"#{section}" if section else "")
            return f'<a href="{target}">{match.group(1)}</a>'

        escaped = re.sub(r"\{\{(\w+)\}\}", label, escaped)
        escaped = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", link, escaped)
        return re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", escaped)

    def figure(self, name, caption):
        self.images.append(name)
        numbers = "".join(
            f'<b style="left:{left * 100:.1f}%;top:{top * 100:.1f}%">{index}</b>'
            for index, (left, top) in enumerate(self.marks.get(name, []), 1))
        top, bottom = FOCUS.get(name, (0, 1))
        edges = "".join(edge for edge, whole in ((" from-top", top == 0), (" to-bottom", bottom == 1)) if whole)
        return (f'<figure><a class="plate{edges}" style="--from:{top};--to:{bottom}" href="images/{name}.webp"><span class="screen">'
                f'<img src="images/{name}.webp" alt="{html.escape(caption)}" width="540" height="1082" loading="lazy">{numbers}</span></a>'
                f'<figcaption>{self.inline(caption)}</figcaption></figure>')

    def blocks(self, lines):
        """Le texte d'un cote, les captures de l'autre."""
        text, figures, index = [], [], 0
        while index < len(lines):
            line = lines[index]
            if not line.strip():
                index += 1
            elif line.startswith("!["):
                match = re.fullmatch(r"!\[([^\]]+)\]\(([\w-]+)\)", line.strip())
                if not match:
                    raise SourceError(f"image mal ecrite : {line}")
                figures.append(self.figure(match.group(2), match.group(1)))
                index += 1
            else:
                kind = next((name for name, pattern in (("ol", r"\d+\. "), ("ul", r"- "), ("note", r"> "), ("table", r"\|"), ("h3", r"### "))
                             if re.match(pattern, line)), "p")
                group = []
                while index < len(lines) and lines[index].strip() and not lines[index].startswith("!["):
                    group.append(lines[index].strip())
                    index += 1
                    if kind == "h3":
                        break
                text.append(self.block(kind, group))
        return "".join(text), "".join(figures)

    def block(self, kind, group):
        if kind in ("ol", "ul"):
            items = [re.sub(r"^(\d+\.|-) ", "", line) for line in group]
            return f"<{kind}>" + "".join(f"<li>{self.inline(item)}</li>" for item in items) + f"</{kind}>"
        if kind == "note":
            return "<aside>" + self.inline(" ".join(line.lstrip("> ") for line in group)) + "</aside>"
        if kind == "h3":
            return f"<h3>{self.inline(group[0][4:])}</h3>"
        if kind == "table":
            rows = [[self.inline(cell.strip()) for cell in line.strip("|").split("|")] for line in group]
            head = "".join(f"<th>{cell}</th>" for cell in rows[0])
            body = "".join("<tr>" + "".join(f"<td>{cell}</td>" for cell in row) + "</tr>" for row in rows[1:])
            return f'<div class="table"><table><thead><tr>{head}</tr></thead><tbody>{body}</tbody></table></div>'
        return f"<p>{self.inline(' '.join(group))}</p>"


def parse_chapter(source, renderer):
    """Le titre, l'introduction et les sections (identifiant, titre, badges, texte, captures) d'un chapitre."""
    lines = source.splitlines()
    if not lines[0].startswith("# "):
        raise SourceError("le chapitre commence par son titre")
    starts = [index for index, line in enumerate(lines) if line.startswith("## ")]
    intro, intro_figures = renderer.blocks(lines[1:starts[0] if starts else len(lines)])
    sections = []
    for position, start in enumerate(starts):
        match = re.fullmatch(r"## (.+?) \{#([\w-]+)((?: (?:premium|expert))*)\}", lines[start])
        if not match:
            raise SourceError(f"section sans identifiant : {lines[start]}")
        end = starts[position + 1] if position + 1 < len(starts) else len(lines)
        text, figures = renderer.blocks(lines[start + 1:end])
        sections.append({"title": match.group(1), "id": match.group(2), "badges": match.group(3).split(), "text": text, "figures": figures})
    return {"title": lines[0][2:], "intro": intro, "introFigures": intro_figures, "sections": sections}


def plain(markup):
    # Un mot en gras ou un lien n'ajoute pas d'espace avant le point qui le suit, un paragraphe si.
    markup = re.sub(r"</?(?:span|a|strong)\b[^>]*>", "", markup)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", markup))).strip()


def render_section(section, interface):
    badges = "".join(f'<span class="badge {badge}">{interface[badge]}</span>' for badge in section["badges"])
    count = section["figures"].count("<figure>")
    arrangement = "plain" if count == 0 else "beside" if count == 1 else "below"
    figures = f'<div class="figures">{section["figures"]}</div>' if count else ""
    return (f'<section id="{section["id"]}" class="{arrangement}"><div class="text"><h2><a href="#{section["id"]}">'
            f'{html.escape(section["title"], quote=False)}</a>{badges}</h2>{section["text"]}</div>{figures}</section>')


def unbroken(title):
    """Un grand titre ne se coupe ni a un trait d'union, ni avant son point d'interrogation."""
    words = html.escape(title, quote=False).replace(" ?", "&nbsp;?").split(" ")
    return " ".join(f'<span class="word">{word}</span>' if "-" in word else word for word in words)


def render_video(language, slug, title, interface):
    """La video du chapitre. Rien n'en est charge avant l'appui sur lecture, sauf son image d'attente."""
    if language not in VIDEO_LANGUAGES:
        return ""
    name = html.escape(interface["video"].replace("{chapter}", title))
    address = f"{VIDEO_FOLDER}/{language}/{slug}.mp4"
    return (f'<figure class="video"><video controls playsinline muted preload="none" width="1920" height="1080" '
            f'poster="videos/{slug}.webp" aria-label="{name}" src="{address}"><a href="{address}">{name}</a></video>'
            f'<figcaption>{html.escape(interface["videoCaption"], quote=False)}</figcaption></figure>')


def render_search(interface):
    text = html.escape(interface["search"])
    return (f'<div class="search"><input id="help-search" type="search" placeholder="{text}" aria-label="{text}" autocomplete="off">'
            f'<div id="results" hidden data-nothing="{html.escape(interface["nothing"])}"></div></div>')


def render_home(overview, chapters, interface):
    """La question et la recherche, les chapitres, les taches (avant, pendant, apres la sortie), puis les fonctions."""
    uses, *others = overview["sections"]
    moments = re.findall(r"<h3>(.*?)</h3>(<ul>.*?</ul>)", uses["text"])
    if len(moments) != 3:
        raise SourceError("l'accueil attend trois moments : avant, pendant et apres la sortie")
    before, during, after = (f"<h2>{title}</h2>{tasks}" for title, tasks in moments)
    entries = "".join(
        f'<li><a href="{slug}.html">{html.escape(chapter["title"], quote=False)}</a></li>'
        for slug, chapter in chapters.items())
    return (f'<header class="opening"><div><h1>{unbroken(uses["title"])}</h1>{overview["intro"]}{render_search(interface)}</div>'
            f'{overview["introFigures"]}</header>'
            f'<nav class="chapters" aria-labelledby="chapters"><h2 id="chapters">{interface["contents"]}</h2><ul>{entries}</ul></nav>'
            f'<section class="moment">{before}</section><section class="moment during">{uses["figures"]}<div>{during}</div></section>'
            f'<section class="moment">{after}</section>'
            + "".join(render_section(section, interface) for section in others))


def render_page(language, slug, chapters, content, interface):
    template = (SOURCE / "theme/page.html").read_text()
    entries = []
    for name, chapter in chapters.items():
        current = ' aria-current="page"' if name == slug else ""
        inner = "".join(f'<li><a href="#{s["id"]}">{html.escape(s["title"], quote=False)}</a></li>' for s in chapter["sections"]) if name == slug else ""
        entries.append(f'<li><a href="{name}.html"{current}>{html.escape(chapter["title"], quote=False)}</a>{f"<ul>{inner}</ul>" if inner else ""}</li>')
    page = "index" if slug is None else slug
    file_name = "" if slug is None else f"{slug}.html"
    values = {
        "language": language,
        # Dans un onglet ou un moteur de recherche, le logo n'est pas la pour dire de quelle aide il s'agit.
        "title": f'{interface["title"]} - Otakam' if slug is None else f'{chapters[slug]["title"]} - {interface["title"]} Otakam',
        "description": interface["description"], "helpTitle": interface["title"], "search": "" if slug is None else render_search(interface),
        "contents": interface["contents"], "close": interface["close"], "languageLabel": interface["language"],
        "navigation": "".join(entries), "content": content, "page": page,
        "languages": "".join(f'<option value="../{code}/{file_name}"{" selected" if code == language else ""}>{name}</option>'
                             for code, name in LANGUAGE_NAMES.items()),
        "alternates": "".join(f'<link rel="alternate" hreflang="{code}" href="../{code}/{file_name}">' for code in LANGUAGE_NAMES),
    }
    return re.sub(r"\$\{(\w+)\}", lambda match: values[match.group(1)], template)


def shape(chapter):
    return [(s["id"], s["badges"], s["figures"].count("<figure>"), s["text"].count("<li>"), s["text"].count("<tr>")) for s in chapter["sections"]]


def build_language(language, output):
    interface = json.loads((SOURCE / "content" / language / "interface.json").read_text())
    for text in interface.values():
        if FORBIDDEN.search(text):
            raise SourceError(f"interface {language} : caractere interdit dans : {text}")
    marks_file = SOURCE / "images" / language / "marks.json"
    marks = json.loads(marks_file.read_text()) if marks_file.exists() else {}
    renderer = Renderer(language, read_labels(language), marks, interface)
    chapters = {}
    for slug in CHAPTERS:
        renderer.chapter = slug
        try:
            chapters[slug] = parse_chapter((SOURCE / "content" / language / f"{slug}.md").read_text(), renderer)
        except SourceError as error:
            raise SourceError(f"{language}/{slug} : {error}") from error
    renderer.chapter = "index"
    overview = parse_chapter((SOURCE / "content" / language / "index.md").read_text(), renderer)
    known = set(chapters) | {"index"} | {f'{slug}#{s["id"]}' for slug, chapter in chapters.items() for s in chapter["sections"]}
    broken = [link for link in renderer.links if link not in known]
    missing = [name for name in renderer.images if not (SOURCE / "images" / language / f"{name}.webp").exists()]
    posters = SOURCE / "videos" / language
    if language in VIDEO_LANGUAGES:
        missing += [f"videos/{slug}" for slug in CHAPTERS if not (posters / f"{slug}.webp").exists()]
    if broken or missing:
        raise SourceError(f"{language} : liens casses {broken}, images absentes {missing}")

    folder = output / language
    folder.mkdir(parents=True)
    home = render_home(overview, chapters, interface)
    (folder / "index.html").write_text(render_page(language, None, chapters, home, interface))
    for position, slug in enumerate(CHAPTERS):
        chapter = chapters[slug]
        around = "".join(
            f'<a class="{side}" href="{CHAPTERS[other]}.html"><small>{interface[side]}</small>{html.escape(chapters[CHAPTERS[other]]["title"], quote=False)}</a>'
            for side, other in (("previous", position - 1), ("next", position + 1)) if 0 <= other < len(CHAPTERS))
        content = (f'<header><h1>{html.escape(chapter["title"], quote=False)}</h1>{chapter["intro"]}'
                   f'{render_video(language, slug, chapter["title"], interface)}</header>'
                   + "".join(render_section(section, interface) for section in chapter["sections"]) + f'<nav class="around">{around}</nav>')
        (folder / f"{slug}.html").write_text(render_page(language, slug, chapters, content, interface))
    # Les taches de l'accueil sont ecrites avec les mots des gens : elles menent aussi la recherche a leur section.
    tasks = {}
    for target, words in re.findall(r'<a href="(\w+\.html(?:#[\w-]+)?)">(.*?)</a>', "".join(s["text"] for s in overview["sections"])):
        page, _, identifier = target.partition(".html")
        key = (page, identifier.lstrip("#") or chapters[page]["sections"][0]["id"])
        tasks[key] = f"{tasks.get(key, '')} {plain(words)}".strip()
    search = [{"page": slug, "id": s["id"], "chapter": chapter["title"], "title": s["title"], "text": plain(s["text"]),
               "tasks": tasks.get((slug, s["id"]), "")}
              for slug, chapter in chapters.items() for s in chapter["sections"]]
    # Un script et non un fichier a telecharger : la recherche marche aussi sur une page ouverte depuis le disque.
    (folder / "search-data.js").write_text(f"const helpSections = {json.dumps(search, ensure_ascii=False)};\n")
    shutil.copytree(SOURCE / "images" / language, folder / "images", ignore=shutil.ignore_patterns("*.json"))
    if language in VIDEO_LANGUAGES:
        shutil.copytree(posters, folder / "videos")
    unused = {file.stem for file in (SOURCE / "images" / language).glob("*.webp")} - set(renderer.images)
    if unused:
        print(f"{language} : images sans texte {sorted(unused)}")
    return {"index": shape(overview), **{slug: shape(chapter) for slug, chapter in chapters.items()}}


def build(output, languages=tuple(LANGUAGE_NAMES)):
    if output.exists():
        # Ne vider que ce que ce script a ecrit.
        if any(output.iterdir()) and not (output / "theme/help.css").exists():
            raise SourceError(f"{output} contient autre chose que l'aide")
        shutil.rmtree(output)
    shapes = {language: build_language(language, output) for language in languages}
    for language in languages[1:]:
        for slug, expected in shapes[languages[0]].items():
            if shapes[language][slug] != expected:
                raise SourceError(f"{language}/{slug} n'a pas la structure de {languages[0]} :\n{shapes[language][slug]}\n{expected}")
    shutil.copytree(SOURCE / "theme", output / "theme", ignore=shutil.ignore_patterns("page.html"))
    (output / "index.html").write_text('<!doctype html><meta charset="utf-8"><title>Otakam</title><script>'
                                       'var wanted=(navigator.language||"").slice(0,2);'
                                       f'location.replace(({json.dumps(list(languages))}.includes(wanted)?wanted:"en")+"/")</script>'
                                       '<p><a href="fr/">Français</a> <a href="en/">English</a> <a href="es/">Español</a> '
                                       '<a href="de/">Deutsch</a> <a href="it/">Italiano</a></p>')
    print(f"{len(languages)} langues, {sum(1 for _ in output.rglob('*.html'))} pages, "
          f"{sum(file.stat().st_size for file in output.rglob('*') if file.is_file()) / 1e6:.1f} Mo")


if __name__ == "__main__":
    arguments = sys.argv[1:]
    chosen = tuple(arguments.pop(0).split("=")[1].split(",")) if arguments and arguments[0].startswith("--languages=") else tuple(LANGUAGE_NAMES)
    try:
        build(Path(arguments[0]) if arguments else ROOT / "build/help", chosen)
    except SourceError as error:
        sys.exit(str(error))

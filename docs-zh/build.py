#!/usr/bin/env python3
"""Build the offline Chinese documentation. No dependencies or network I/O."""
from __future__ import annotations
import argparse
from collections import defaultdict
from dataclasses import dataclass
from html import escape
from html.parser import HTMLParser
import json
import hashlib
import posixpath
from pathlib import Path, PurePosixPath
import re
import shutil
import tempfile
from urllib.parse import quote, unquote, urlsplit

ROOT = Path(__file__).resolve().parent
GUIDE = ROOT / "guide"
OUT = ROOT / "site"
MARKER = ".atlantafx-docs-output"
GROUPS = {
    "start": "开始使用", "scaffold": "快速开发脚手架", "base": "AtlantaFX 原版", "plus": "PLUS 扩展",
    "spins": "加载动画", "extras": "其他原版模块", "recipes": "实战案例", "reference": "API 与参考", "architecture": "架构与贡献",
}
ORDER = {"index": 0, "intro": 1, "introduction": 1, "install": 2, "quickstart": 3, "first-app": 4,
         "dependencies": 5, "themes": 6, "troubleshooting": 7, "overview": 8}
HEADING = re.compile(r"^(#{1,6})\s+(.+?)\s*#*\s*$")
FENCE = re.compile(r"^(\x60{3,}|~{3,})\s*([\w+.-]*)\s*$")
INLINE = re.compile(r"(\x60[^\x60]+\x60)|(!?\[[^\]\n]*\]\([^\s)]+(?:\([^\s)]*\)[^\s)]*)?\))|(\*\*[^*]+\*\*)|(\*[^*]+\*)|(~~[^~]+~~)")
DIVIDER = re.compile(r"^\s*:?-{3,}:?\s*$")
LIST = re.compile(r"^(\s*)([-*+]|\d+[.)])\s+(.*)$")
def route(p: PurePosixPath) -> str:
    return p.with_suffix(".html").as_posix()

def slug(raw: str) -> str:
    return re.sub(r"[^\w\-]+", "-", raw.casefold()).strip("-") or "section"

def plain(raw: str) -> str:
    return re.sub(r"[\x60*_~]", "", re.sub(r"!?\[([^\]]+)\]\([^)]*\)", r"\1", raw)).strip()

def cells(s: str) -> list[str]:
    return [x.replace("\\|", "|").strip() for x in re.split(r"(?<!\\)\|", s.strip().strip("|"))]

def rel(from_page: str, path: str) -> str:
    return quote(posixpath.relpath(path, PurePosixPath(from_page).parent.as_posix()), safe="/-._~")

def split_index(lines):
    anchors, counts, fence = [], defaultdict(int), None
    used = set()
    for line in lines:
        m = FENCE.match(line.strip())
        if m:
            fence = m[1] if fence is None else None if not m[2] and m[1][0] == fence[0] and len(m[1]) >= len(fence) else fence
            continue
        m = HEADING.match(line) if fence is None else None
        if not m:
            continue
        heading = plain(m[2])
        key = slug(heading)
        counts[key] += 1
        candidate = key if counts[key] == 1 else f"{key}-{counts[key]}"
        while candidate in used:
            counts[key] += 1
            candidate = f"{key}-{counts[key]}"
        used.add(candidate)
        anchors.append((len(m[1]), heading, candidate))
    return anchors

@dataclass
class Page:
    path: PurePosixPath
    lines: list[str]
    headings: list[tuple[int, str, str]]
    title: str
    summary: str
    group: str

    @property
    def html(self):
        return route(self.path)

def load_pages():
    pages = {}
    for f in sorted(GUIDE.rglob("*.md")):
        if f.is_symlink():
            raise ValueError(f"不读取符号链接：{f}")
        p = PurePosixPath(f.relative_to(GUIDE).as_posix())
        lines = f.read_text(encoding="utf-8-sig").splitlines()
        heads = split_index(lines)
        title = next((h[1] for h in heads if h[0] == 1), plain(f.stem))
        sumline = next((plain(x)[:140] for x in lines if x.strip() and not x.lstrip().startswith(("#", ">", "|", "`", "---", "!", "- "))), "")
        pages[p] = Page(p, lines, heads, title, sumline, p.parts[0] if len(p.parts) > 1 else "")
    if PurePosixPath("index.md") not in pages:
        raise ValueError("缺少 guide/index.md")
    return pages

class Builder:
    def __init__(self, pages, output):
        self.pages, self.output = pages, output
        self.warnings = set()
        self.groups = defaultdict(list)
        for p in self.pages.values():
            self.groups[p.group].append(p)
        for group in self.groups.values():
            group.sort(key=lambda p: (ORDER.get(p.path.stem, 30), p.path.as_posix()))
        self.sequence = [p for g in [*GROUPS, *[g for g in self.groups if g not in GROUPS]] if g for p in self.groups[g]]
        self.assets = set()

    def link(self, raw, page, image=False):
        # Only recognized schemes survive. Markdown is never raw HTML.
        u = urlsplit(raw)
        if u.scheme:
            if u.scheme.lower() in ("http", "https", "mailto"):
                return raw
            self.warnings.add(f"{page.path}: 不支持的链接协议 {raw}")
            return "#"
        if u.netloc or raw.startswith("/"):
            self.warnings.add(f"{page.path}: 相对路径不得以 / 开头 {raw}")
            return "#"
        decoded = unquote(u.path)
        base = page.path.parent.as_posix()
        path = PurePosixPath(posixpath.normpath(f"{base}/{decoded}")) if decoded else page.path
        if path.parts and path.parts[0] == "..":
            self.warnings.add(f"{page.path}: 路径超出 guide/：{raw}；源码位置请用反引号标示")
            return "#"
        if path.suffix in (".md",".html"):
            source = self.pages.get(path.with_suffix(".md"))
            if source is None:
                self.warnings.add(f"{page.path}: 未找到页面 {raw}")
                return "#"
            target = rel(page.html, source.html) if decoded else ""
            if u.fragment:
                anchor = unquote(u.fragment)
                available = {meta[-1] for meta in source.headings}
                if anchor not in available:
                    alternate = slug(anchor)
                    if alternate in available:
                        anchor = alternate
                    else:
                        self.warnings.add(f"{page.path}: 未找到标题锚点 {raw}")
                target += "#" + quote(anchor, safe="-._~")
            return target or "#"
        target = GUIDE / path
        if target.is_file() and target.resolve().is_relative_to(GUIDE):
            self.assets.add(path)
            return rel(page.html, path.as_posix())
        self.warnings.add(f"{page.path}: 未找到资源 {raw}")
        return "#"

    def inline(self, raw, page, nesting=0):
        if nesting > 3:
            return escape(raw)
        result, start = [], 0
        for match in INLINE.finditer(raw):
            result.append(escape(raw[start:match.start()]))
            token = match.group()
            if match[1]:
                result.append(f"<code>{escape(token[1:-1])}</code>")
            elif match[2]:
                pix, text, link = re.fullmatch(r"(!?)\[([^\]]*)\]\((.*)\)", token).groups()
                target = escape(self.link(link, page, bool(pix)), quote=True)
                if pix:
                    result.append(f'<img src="{target}" alt="{escape(text,quote=True)}" loading="lazy">')
                else:
                    result.append(f'<a href="{target}">{self.inline(text,page,nesting+1)}</a>')
            else:
                width, tag = (2, "strong") if match[3] else (1, "em") if match[4] else (2, "del")
                result.append(f"<{tag}>{self.inline(token[width:-width],page,nesting+1)}</{tag}>")
            start = match.end()
        result.append(escape(raw[start:]))
        return "".join(result)

    def list_block(self, lines, index, inline):
        markup, stack = [], []
        first = len(LIST.match(lines[index])[1].expandtabs(4))
        while index < len(lines):
            m = LIST.match(lines[index])
            if not m:
                break
            indent = len(m[1].expandtabs(4))
            if indent < first:
                break
            tag = "ol" if m[2][0].isdigit() else "ul"
            while stack and indent < stack[-1][0]:
                markup.append("</li></" + stack.pop()[1] + ">")
            if stack and indent == stack[-1][0]:
                if tag == stack[-1][1]:
                    markup.append("</li><li>")
                else:
                    markup.append("</li></" + stack.pop()[1] + ">")
                    stack.append((indent, tag))
                    markup.append(f"<{tag}><li>")
            else:
                stack.append((indent, tag))
                markup.append(f"<{tag}><li>")
            markup.append(inline(m[3]))
            index += 1
        while stack:
            markup.append("</li></" + stack.pop()[1] + ">")
        return "".join(markup), index

    def blocks(self, page):
        out, i, ix, lines = [], 0, 0, page.lines
        inline = lambda x: self.inline(x, page)
        while i < len(lines):
            line = lines[i]
            if not line.strip():
                i += 1
                continue
            m = FENCE.match(line.strip())
            if m:
                tag, language, code = m[1], m[2], []
                i += 1
                while i < len(lines):
                    end = FENCE.match(lines[i].strip())
                    if end and not end[2] and end[1][0] == tag[0] and len(end[1]) >= len(tag):
                        break
                    code.append(lines[i]); i += 1
                if i == len(lines):
                    self.warnings.add(f"{page.path}: 代码围栏未闭合")
                else:
                    i += 1
                if language == "mermaid":
                    language = "mermaid 源码"
                escaped = escape("\n".join(code))
                out.append(f'<div class="code-block"><div class="code-bar"><span>{escape(language or "代码")}</span>'
                           f'<button type="button" data-copy>复制</button></div><pre><code>{escaped}</code></pre></div>')
                continue
            # A standalone Markdown preview is keyboard-accessible and opens its original
            # pixels as a plain local link. Inline images still behave as before.
            if (image := re.fullmatch(r"!\[([^\]\n]+)\]\(([^\s)]+)\)", line.strip())):
                alt, raw = image.groups()
                resolved = self.link(raw, page, image=True)
                target = escape(resolved, quote=True)
                dimensions = ""
                u = urlsplit(raw)
                if not u.scheme and not u.netloc and u.path.lower().endswith(".png") and target != "#":
                    image_file = GUIDE / page.path.parent / unquote(u.path)
                    if image_file.is_file() and image_file.resolve().is_relative_to(GUIDE):
                        with image_file.open("rb") as stream:
                            header = stream.read(24)
                        if header.startswith(b"\x89PNG\r\n\x1a\n") and len(header) == 24:
                            width, height = int.from_bytes(header[16:20], "big"), int.from_bytes(header[20:24], "big")
                            dimensions = f' width="{width}" height="{height}"'
                out.append(
                    f'<figure class="doc-figure"><a href="{target}" aria-label="打开原图：{escape(alt, quote=True)}">'
                    f'<img src="{target}" alt="{escape(alt, quote=True)}" loading="lazy" decoding="async"{dimensions}></a>'
                    f'<figcaption>{escape(alt)}<span aria-hidden="true">点击图片打开原图</span></figcaption></figure>'
                )
                i += 1
                continue
            if (m := HEADING.match(line)):
                n, _, key = page.headings[ix]; ix += 1
                body = inline(m[2])
                mark = f'<a class="anchor" aria-label="此标题的链接" href="#{quote(key)}">#</a>' if n != 1 else ""
                out.append(f'<h{n} id="{escape(key)}">{body}{mark}</h{n}>')
                i += 1
                continue
            if i+1 < len(lines) and "|" in line and all(DIVIDER.match(c) for c in cells(lines[i+1])):
                headings = cells(line)
                out.append('<div class="table-wrap" tabindex="0" role="region" aria-label="数据表"><table><thead><tr>'
                           + "".join(f'<th scope="col">{inline(x)}</th>' for x in headings) + "</tr></thead><tbody>")
                i += 2
                while i < len(lines) and "|" in lines[i] and lines[i].strip():
                    row = (cells(lines[i]) + [""] * len(headings))[:len(headings)]
                    out.append("<tr>" + "".join(f"<td>{inline(x)}</td>" for x in row) + "</tr>")
                    i += 1
                out.append("</tbody></table></div>")
                continue
            if line.lstrip().startswith(">"):
                quote_lines = []
                while i < len(lines) and lines[i].lstrip().startswith(">"):
                    quote_lines.append(lines[i].lstrip()[1:].strip()); i += 1
                out.append("<blockquote>" + "<br>".join(inline(x) for x in quote_lines) + "</blockquote>")
                continue
            if re.fullmatch(r"\s*(?:---+|\*\*\*+)\s*", line):
                out.append("<hr>"); i += 1; continue
            if LIST.match(line):
                rendered, i = self.list_block(lines, i, inline)
                out.append(rendered)
                continue
            paragraph = [line.strip()]; i += 1
            while i < len(lines) and lines[i].strip() and not HEADING.match(lines[i]) and not FENCE.match(lines[i].strip()) and not LIST.match(lines[i]) and not lines[i].lstrip().startswith((">", "|")):
                paragraph.append(lines[i].strip()); i += 1
            out.append("<p>" + inline(" ".join(paragraph)) + "</p>")
        return "\n".join(out)

    def nav(self, current):
        out = [f'<a class="nav-home" href="{rel(current.html,"index.html")}">文档首页</a>']
        for k in [*GROUPS, *[k for k in self.groups if k not in GROUPS]]:
            if not k or not self.groups[k]:
                continue
            opened = " open" if current.group == k else ""
            label = escape(GROUPS.get(k,k))
            children = []
            for p in self.groups[k]:
                now = ' aria-current="page"' if p == current else ""
                children.append(f'<li><a href="{rel(current.html,p.html)}"{now}>{escape(p.title)}</a></li>')
            out.append(f'<details{opened}><summary>{label} <span>{len(children)}</span></summary><ul>{"".join(children)}</ul></details>')
        return "".join(out)

    def cards(self, p):
        if p.path.as_posix() != "index.md":
            return ""
        out = []
        for key, label in GROUPS.items():
            if key not in self.groups or not self.groups[key]:
                continue
            options = self.groups[key]
            first = options[0]
            out.append(f'<a class="doc-card" href="{rel(p.html,first.html)}"><span>{escape(label)}<span aria-hidden="true"> →</span></span>'
                       f'<strong>{escape(first.title)}</strong><small>收录 {len(options)} 篇</small></a>')
        return f'<div class="doc-cards" aria-label="文档学习路径">{"".join(out)}</div>'

    def pager(self,page):
        if page not in self.sequence:
            return ""
        n=self.sequence.index(page)
        return '<nav class="pagination" aria-label="文档上一页下一页">' + "".join(
            f'<a href="{rel(page.html,self.sequence[i].html)}"><small>{label}</small><br>{escape(self.sequence[i].title)}</a>'
            for i,label in [(n-1,"← 上一页"),(n+1,"下一页 →")] if 0<=i<len(self.sequence)) + "</nav>"

    def emit(self,p):
        name=escape(p.title)
        home=rel(p.html,"index.html")
        prefix=home[:-len("index.html")]
        outline="".join(f'<li class="toc-{n}"><a href="#{quote(k)}">{escape(t)}</a></li>' for n,t,k in p.headings if n in (2,3,4))
        group=escape(GROUPS.get(p.group,p.group) or "文档")
        css=rel(p.html,"_assets/site.css")
        js=rel(p.html,"_assets/site.js")
        index=rel(p.html,"_assets/search-index.js")
        content=self.blocks(p)
        return f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{name} · AtlantaFX PLUS 中文文档</title><meta name="description" content="{escape(p.summary,quote=True)}">
<link rel="stylesheet" href="{css}"><script src="{index}" defer></script><script src="{js}" defer></script></head>
<body data-site-prefix="{escape(prefix,quote=True)}">
<a class="skip" href="#main">跳到正文</a>
<header class="masthead"><button type="button" class="menu-toggle" id="menu-toggle" aria-controls="sidebar" aria-expanded="false">目录</button>
<a class="brand" href="{home}"><b aria-hidden="true">A+</b><span>AtlantaFX PLUS</span></a>
<span class="brand-caption">中文开发指南</span>
<button type="button" class="search-button" id="search-open">搜索文档 <kbd>/</kbd></button>
<button type="button" class="theme-toggle" id="theme-toggle" aria-label="切换亮暗主题" aria-pressed="false">深色</button></header>
<div class="shell"><aside class="sidebar" id="sidebar"><nav class="side-nav" aria-label="文档导航">{self.nav(p)}</nav></aside>
<main id="main" tabindex="-1"><div class="breadcrumbs"><a href="{home}">文档首页</a> <span aria-hidden="true">/</span> {group}</div>
<article>{content}{self.cards(p)}</article>{self.pager(p)}
<footer>AtlantaFX PLUS · 原版 AtlantaFX 与 PLUS 扩展 · 项目内置中文文档</footer>
</main><aside class="outline" aria-label="本页目录"><p>本页目录</p><ol>{outline}</ol><a href="#main">回到页首 ↑</a></aside></div>
<dialog id="search" aria-labelledby="search-title"><div class="search-head"><strong id="search-title">搜索 AtlantaFX PLUS 文档</strong>
<button type="button" id="search-close" aria-label="关闭搜索">关闭</button></div><label class="search-label" for="search-input">中文名称、类名或方法</label>
<input type="search" id="search-input" placeholder="例如：PulsChart、安装、十字线" autocomplete="off">
<p id="search-count" role="status"></p><ol id="search-results" aria-label="搜索结果"></ol></dialog>
</body></html>"""

    def run(self):
        for p in self.pages.values():
            dst=self.output/p.html
            dst.parent.mkdir(parents=True,exist_ok=True)
            dst.write_text(self.emit(p), encoding="utf-8", newline="\n")
        for path in sorted(self.assets):
            dst=self.output/path
            dst.parent.mkdir(parents=True,exist_ok=True)
            shutil.copyfile(GUIDE/path,dst)
        assets=self.output/"_assets"
        shutil.copytree(ROOT/"assets",assets)
        search=[]
        for p in self.pages.values():
            search.append({
                "url": quote(p.html,safe="/-._~"), "title": p.title, "summary": p.summary,
                "group": GROUPS.get(p.group,p.group), "body": "\n".join(p.lines)[:24000]})
        (assets/"search-index.js").write_text("window.ATLANTAFX_DOCS_SEARCH = " +
            json.dumps(search, ensure_ascii=True, separators=(",",":")) + ";\n", encoding="utf-8", newline="\n")
        if self.warnings:
            raise ValueError(f"{len(self.warnings)} 个文档问题：\n" + "\n".join(sorted(self.warnings)))
        print(f"HTML 已生成：{len(self.pages)} 页，{len(self.assets)} 个文档资源。")

class Audit(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids=set(); self.links=[]; self.duplicates=set()
    def handle_starttag(self,tag,attrs):
        for k,v in attrs:
            if k=="id" and v:
                if v in self.ids: self.duplicates.add(v)
                self.ids.add(v)
            elif k in ("href","src") and v:
                self.links.append(v)
    handle_startendtag=handle_starttag

def check(output):
    pages={}
    for f in sorted(output.rglob("*.html")):
        a=Audit(); a.feed(f.read_text(encoding="utf-8")); pages[f.resolve()]=a
    errors=set(); count=0
    if not pages or not (output/"index.html").is_file():
        raise ValueError("输出缺少 index.html")
    for f,a in pages.items():
        origin=f.relative_to(output)
        for v in a.duplicates:
            errors.add(f"{origin} : 重复 ID {v}")
        for v in a.links:
            u=urlsplit(v)
            if u.scheme or u.netloc: continue
            count += 1
            dst=(f.parent/unquote(u.path)).resolve() if u.path else f
            if not dst.is_relative_to(output.resolve()) or not dst.is_file():
                errors.add(f"{origin} : {v}")
            elif dst in pages and u.fragment and unquote(u.fragment) not in pages[dst].ids:
                errors.add(f"{origin} : 锚点不存在 {v}")
    if errors:
        raise ValueError(f"{len(errors)} 项链接/锚点未通过:\n"+"\n".join(sorted(errors)))
    print(f"验证通过：{len(pages)} 页、{count} 个本地链接与锚点。")

def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def current_manifest(output):
    source = [ROOT/"build.py"]
    for directory in (ROOT/"assets", GUIDE):
        source.extend(f for f in directory.rglob("*") if f.is_file())
    emitted = (f for f in output.rglob("*") if f.is_file()
               and f.name not in (MARKER, ".build-manifest.json"))
    keyed = lambda values, base: {f.relative_to(base).as_posix(): digest(f) for f in sorted(values)}
    return {"source": keyed(source,ROOT), "output": keyed(emitted,output)}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check",action="store_true",help="只验证现有静态站点和本地链接")
    args=parser.parse_args()
    if args.check:
        check(OUT)
        manifest=OUT/".build-manifest.json"
        if not manifest.is_file() or json.loads(manifest.read_text(encoding="utf-8")) != current_manifest(OUT):
            raise ValueError("静态文档与当前源文件/构建结果不同步；运行 python docs-zh/build.py 更新。")
        print("Markdown、资产与已生成 HTML 的构建清单一致。")
        return
    if OUT.is_symlink() or OUT.exists() and (not (OUT/MARKER).is_file() or (OUT/MARKER).is_symlink()):
        raise ValueError("现有 site/ 不是受管理的构建输出，请先备份或移动；不会覆盖它。")
    with tempfile.TemporaryDirectory(prefix=".docs-build-",dir=ROOT) as d:
        output=Path(d)/"site"; output.mkdir()
        Builder(load_pages(),output).run()
        check(output)
        (output/".build-manifest.json").write_text(json.dumps(current_manifest(output),ensure_ascii=True,sort_keys=True,indent=2)+"\n",encoding="utf-8", newline="\n")
        (output/MARKER).write_text("AtlantaFX PLUS docs — generated output\n",encoding="utf-8", newline="\n")
        old=Path(d)/"previous"
        if OUT.exists(): OUT.rename(old)
        try:
            output.rename(OUT)
        except OSError:
            if old.exists(): old.rename(OUT)
            raise

if __name__=="__main__":
    try:
        main()
    except (ValueError,OSError) as exc:
        raise SystemExit(str(exc)) from exc

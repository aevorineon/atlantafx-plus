#!/usr/bin/env python3
"""Audit scope, local preview images, and byte parity with the offline site."""
from __future__ import annotations

import argparse
import collections
from hashlib import sha256
from html.parser import HTMLParser
import json
from pathlib import Path, PurePosixPath
import re
import struct
from urllib.parse import unquote, urlsplit
import zlib

ROOT = Path(__file__).resolve().parent
GUIDE, SITE = ROOT / "guide", ROOT / "site"
SCOPE = ("base", "spins", "extras", "plus")
PNG_HEADER = b"\x89PNG\r\n\x1a\n"
MAX_PNG_BYTES = 8_000_000
MAX_PIXELS = 8_000_000
IMAGE = re.compile(r'^!\[([^\]]+)\]\(([^)\s]+)\)\s*$', re.M)
MODES = {"native", "native-composite", "integration", "upstream", "system-bridge", "nonvisual", "index", "guide"}


def png(data: bytes, *, pixel_check: bool) -> tuple[int, int]:
    if data[:8] != PNG_HEADER or len(data) > MAX_PNG_BYTES:
        raise ValueError("不是 PNG，或超过 8 MB 图片上限")
    start, header, payload, ended = 8, None, bytearray(), False
    while start + 12 <= len(data):
        length, chunk = struct.unpack_from(">I4s", data, start)
        end = start + 12 + length
        if end > len(data):
            raise ValueError("PNG 区块截断")
        raw = data[start + 8:end - 4]
        if (zlib.crc32(raw, zlib.crc32(chunk)) & 0xffffffff) != struct.unpack_from(">I", data, end - 4)[0]:
            raise ValueError("PNG CRC 有误")
        if chunk == b"IHDR":
            if start != 8 or length != 13:
                raise ValueError("PNG IHDR 有误")
            header = struct.unpack(">IIBBBBB", raw)
        elif chunk == b"IDAT":
            payload.extend(raw)
        elif chunk == b"IEND":
            ended = length == 0 and end == len(data)
            break
        start = end
    if not header or not payload or not ended:
        raise ValueError("PNG 没有完整的头、像素与结束码")
    w, h, depth, colour, method, filter_type, interlace = header
    if w < 100 or h < 55 or w * h > MAX_PIXELS or method or filter_type:
        raise ValueError(f"无效或不适合阅读的像素尺寸：{w}×{h}")
    if not pixel_check:
        return w, h
    stride = {0: 1, 2: 3, 4: 2, 6: 4}.get(colour)
    if depth != 8 or stride is None or interlace:
        raise ValueError("自制截图请用非隔行 8 位 PNG（灰度、RGB 或 RGBA）")
    scan = w * stride
    total = h * (1 + scan)
    # Bounded inflate and filter decode: validates pixels rather than just a PNG filename.
    dec = zlib.decompressobj()
    values = dec.decompress(payload, total + 1)
    if len(values) != total or not dec.eof or dec.unused_data:
        raise ValueError("PNG 像素长度无效")
    old = bytearray(scan)
    colours = set()
    for number in range(h):
        at = number * (scan + 1)
        kind, row = values[at], bytearray(values[at + 1:at + 1 + scan])
        if kind == 1:
            for j in range(stride, scan):
                row[j] = (row[j] + row[j - stride]) & 255
        elif kind == 2:
            for j in range(scan):
                row[j] = (row[j] + old[j]) & 255
        elif kind == 3:
            for j in range(scan):
                avg = ((row[j - stride] if j >= stride else 0) + old[j]) // 2
                row[j] = (row[j] + avg) & 255
        elif kind == 4:
            for j in range(scan):
                a, b, c = (row[j - stride], old[j], old[j - stride]) if j >= stride else (0, old[j], 0)
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                row[j] = (row[j] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        elif kind != 0:
            raise ValueError("PNG 使用未知像素过滤器")
        if number % 3 == 0:
            colours.update(bytes(row[j:j+stride]) for j in range(0, scan, stride * 3))
            if len(colours) > 8:
                # Once sample has consistent variety, reconstructing further rows is unnecessary.
                return w, h
        old = row
    if len(colours) < 4:
        raise ValueError("图片像素近似空白，未看到有效组件画面")
    return w, h


class PreviewMarkup(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.images = []

    def handle_starttag(self, name, attrs):
        if name == "img":
            self.images.append(dict(attrs))


def run(source_only: bool):
    entries = json.loads((ROOT / "illustration-coverage.json").read_text(encoding="utf-8"))
    if entries.get("schema") != 1:
        raise ValueError("未知的插图清单版本")
    pages = entries["pages"]
    expected = {p.relative_to(GUIDE).as_posix() for group in SCOPE for p in (GUIDE / group).glob("*.md")}
    if expected != set(pages):
        raise ValueError(f"清单有缺页 {sorted(expected - pages.keys())} 或多页 {sorted(pages.keys() - expected)}")
    counts = collections.Counter()
    errors, hashes, validated = [], {}, {}
    for name, item in pages.items():
        try:
            mode, note = item["mode"], item["note"]
            if mode not in MODES or len(note.strip()) < 6:
                raise ValueError("缺少有效口径说明")
            page = GUIDE / name
            text = page.read_text(encoding="utf-8")
            if not text.startswith("# "):
                raise ValueError("页面缺少一级标题")
            counts[mode] += 1
            if mode in {"nonvisual", "index", "guide"} and not item.get("image"):
                continue
            asset_name = item["image"]
            asset_rel = PurePosixPath(asset_name)
            if asset_rel.suffix.lower() != ".png" or asset_rel.parts[:2] != ("assets", "components") or ".." in asset_rel.parts:
                raise ValueError("主预览必须位于 guide/assets/components/ 下")
            asset = GUIDE / asset_rel
            if asset.is_symlink() or not asset.resolve().is_relative_to(GUIDE):
                raise ValueError("图片超出文档目录")
            matches = []
            for alt, raw in IMAGE.findall(text):
                parsed = urlsplit(raw)
                if not parsed.scheme and not parsed.netloc and (page.parent / unquote(parsed.path)).resolve() == asset:
                    matches.append(alt.strip())
            if not matches or len(matches[0]) < 6 or matches[0] in {"组件展示图片", "组件演示截图"}:
                raise ValueError("Markdown 未嵌入该图或缺少可识别的具体替代文字")
            if asset_name not in validated:
                content = asset.read_bytes()
                w, h = png(content, pixel_check=mode != "upstream")
                validated[asset_name] = (sha256(content).hexdigest(), w, h)
            digest, _, _ = validated[asset_name]
            if mode in {"native", "native-composite"}:
                other = hashes.setdefault(digest, name)
                if other != name:
                    raise ValueError(f"与 {other} 使用完全相同的主图；若为组合或辅助画面，请显式分类")
            if not source_only:
                site_asset = SITE / asset_rel
                if sha256(site_asset.read_bytes()).hexdigest() != digest:
                    raise ValueError("离线站图片不是当前 Markdown 引用的同一版本")
                html_file = (SITE / name).with_suffix(".html")
                rendered = PreviewMarkup()
                rendered.feed(html_file.read_text(encoding="utf-8"))
                if not any((html_file.parent / unquote(urlsplit(i.get("src", "")).path)).resolve() == site_asset and i.get("alt") == matches[0] for i in rendered.images):
                    raise ValueError("HTML 页面不包含该预览或缺少相同的替代文字")
        except (OSError, KeyError, TypeError, ValueError, zlib.error) as exc:
            errors.append(f"{name}: {exc}")
    # Validate secondary captures too, including the separate charts and themed comparisons.
    for asset in (GUIDE / "assets" / "components").rglob("*.png"):
        key = asset.relative_to(GUIDE).as_posix()
        if key in validated:
            continue
        try:
            data = asset.read_bytes()
            w, h = png(data, pixel_check=True)
            digest = sha256(data).hexdigest()
            if not source_only and sha256((SITE/key).read_bytes()).hexdigest() != digest:
                raise ValueError("补充截图在离线站缺失或不同步")
            validated[key] = (digest, w, h)
            counts["supplemental"] += 1
        except (OSError, ValueError, zlib.error) as exc:
            errors.append(f"{key}: {exc}")
    for error in errors:
        print(error)
    if errors:
        raise SystemExit(f"插图检查失败：{len(errors)} 页")
    print(f"插图检查通过：{len(pages)} 个分类页，{len(validated)} 张主图和附图；"
          + "、".join(f"{key}={value}" for key, value in sorted(counts.items())))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-only", action="store_true", help="只验证 Markdown 和源图片")
    run(parser.parse_args().source_only)

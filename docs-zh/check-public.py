"""Verify that the user docs and generated Pages output contain no maintainer material."""
from html import unescape
from pathlib import Path
import re
import sys
from urllib.parse import unquote
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs-zh"
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
pom = ElementTree.parse(ROOT / "pom.xml")
owner = pom.findtext("m:properties/m:atlantafx.repository.owner", namespaces=NS)
repo = pom.findtext("m:properties/m:atlantafx.repository.name", namespaces=NS)
group = pom.findtext("m:groupId", namespaces=NS)
if not (owner and repo and group):
    raise SystemExit("Cannot determine public project identifiers from the project POM.")
owner_pattern = re.compile(rf"\b{re.escape(owner)}\b", re.I)
publisher_aliases = {
    node.text.strip() for node in pom.findall(".//m:publishingServerId", NS)
    if node.text and node.text.strip() and "$" not in node.text
}
publisher_marker = (re.compile(
    r"\b(?:" + "|".join(re.escape(v) for v in sorted(publisher_aliases)) + r")\b", re.I,
) if publisher_aliases else None)
# Leave working Java/Maven identifiers, project links and mandatory upstream
# attribution intact. A stand-alone person/profile mention is not needed here.
project_url = re.compile(
    rf"https://(?:github\.com/{re.escape(owner)}/{re.escape(repo)}|"
    rf"{re.escape(owner)}\.github\.io/{re.escape(repo)})(?=/|\.git\b|[\s)\"'<>,]|$)",
    re.I,
)
release = re.compile(
    r"publish-central|中央仓库发布|发布到\s*Maven\s*中央仓库|"
    r"central\.(?:release|skipupload)|central[_-]token[_-]|"
    r"maven_gpg_passphrase|central\s+portal|\bgpg\s+--(?:send-keys|list-secret-keys)|"
    r"\bprivate\s+maintenance\s+guide\b|私有维护与发布手册|"
    r"central\.sonatype\.(?:com|org)/(?:publish|register)",
    re.I,
)
email = re.compile(r"\b[A-Z0-9._%+-]+@([A-Z0-9.-]+\.[A-Z]{2,})\b", re.I)
secret = re.compile(
    r"-----BEGIN (?:[A-Z ]+ )?PRIVATE KEY-----|"
    r"\b(?:ghp_|gho_|github_pat_)[A-Za-z0-9_]{20,}\b|"
    r"https?://chatgpt\.com/library|\blibfile_[A-Za-z0-9_-]{15,}|\bsandbox:/",
)
home = re.compile(r"(?:/workspace/(?:scratch|shared)/|/home/[^/\s]+/|\b[A-Z]:[\\/]Users[\\/][^\\/\s]+[\\/])", re.I)
text_suffixes = {".md", ".html", ".htm", ".js", ".json", ".css", ".svg", ".txt", ".xml", ".yaml", ".yml"}
files = [
    ROOT / "README.md", ROOT / "sampler/README.md", ROOT / "order-management/README.md",
    ROOT / ".github/workflows/tagged-release.yml",
    *[f for d in (DOCS / "guide", DOCS / "site", DOCS / "assets") for f in d.rglob("*")
      if f.is_file() and (f.suffix.lower() in text_suffixes or f.name == ".atlantafx-docs-output")],
]
bad = []
for f in sorted(set(files)):
    rel = f.relative_to(ROOT)
    s = unquote(unescape(f.read_text(encoding="utf-8")))
    if release.search(s) or release.search(str(rel)) or (publisher_marker and publisher_marker.search(s)):
        bad.append((rel, "maintainer material"))
    if secret.search(s) or home.search(s):
        bad.append((rel, "credential or local path"))
    for addr in email.finditer(s):
        domain = addr.group(1).lower()
        if domain not in {"example.com", "example.org", "example.net"} and not domain.endswith((".test", ".example", ".invalid")):
            bad.append((rel, "non-example address"))
            break
    public_only = project_url.sub("", s)
    public_only = re.sub(re.escape(group), "", public_only, flags=re.I)
    if owner_pattern.search(public_only):
        bad.append((rel, "personal account reference"))
if bad:
    for path, category in sorted(set(bad)):
        print(f"{path}: {category}", file=sys.stderr)
    raise SystemExit(1)
print(f"Public-docs privacy check passed ({len(set(files))} text files).")

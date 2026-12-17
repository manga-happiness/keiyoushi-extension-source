"""Checks that every file adapted from Keiyoushi keeps its Apache-2.0 terms and the pinned revision.

Files under the adapted roots must state, in their first lines, `SPDX-License-Identifier: Apache-2.0`,
`Adapted from Keiyoushi extensions-source, <their path>, <pinned revision>;` and a `Changes:` line, or be listed
in an Apache-2.0 annotation of `REUSE.toml` when their format has no comments. Any other file that says it was
adapted from Keiyoushi must cite the pinned revision too.

Usage: python -I scripts/provenance.py [repository root]
"""

import re
import sys
import tomllib
from pathlib import Path

# Mirrors of upstream paths: each file keeps the path it has in Keiyoushi extensions-source.
ADAPTED_ROOTS = ("core", "stub", "compiler", "lint-rules", "common", "gradle")
ADAPTED_FILES = (
    ".editorconfig",
    ".gitattributes",
    "build.gradle.kts",
    "gradle.properties",
    "gradlew",
    "gradlew.bat",
    "settings.gradle.kts",
)
# Generated or local state inside the adapted roots, never part of the repository.
SKIPPED_DIRS = {"build", ".gradle", ".kotlin", "node_modules", "__pycache__"}
HEADER_LINES = 12
ADAPTED = re.compile(r"Adapted from Keiyoushi extensions-source, (?P<path>[^,]+), (?P<revision>[0-9a-f]{40});")


def pinned_revision(root: Path) -> str:
    for line in (root / "upstream.properties").read_text(encoding="utf-8").splitlines():
        if line.startswith("keiyoushi.revision="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("upstream.properties has no keiyoushi.revision")


def reuse_paths(root: Path, revision: str, problems: list[str]) -> set[str]:
    file = root / "REUSE.toml"
    if not file.exists():
        return set()
    text = file.read_text(encoding="utf-8")
    for match in ADAPTED.finditer(text):
        if match["revision"] != revision:
            problems.append(f"REUSE.toml: cites revision {match['revision']}, not {revision}")
    paths: set[str] = set()
    for annotation in tomllib.loads(text).get("annotations", []):
        if annotation.get("SPDX-License-Identifier") != "Apache-2.0":
            continue
        for path in annotation.get("path", []):
            if not (root / path).is_file():
                problems.append(f"REUSE.toml: {path} does not exist")
            paths.add(path)
    return paths


def walk(directory: Path):
    for entry in sorted(directory.iterdir()):
        if entry.is_dir():
            if entry.name not in SKIPPED_DIRS:
                yield from walk(entry)
        elif entry.is_file():
            yield entry


COMMENT_MARKERS = re.compile(r"^\s*(//|#|@rem|<!--|-->|/?\*+/?)?\s*")


def head(file: Path) -> str:
    """The first lines without comment markers, joined by spaces, so a header a formatter wrapped still reads whole."""
    try:
        with file.open(encoding="utf-8") as stream:
            lines = [stream.readline() for _ in range(HEADER_LINES)]
    except UnicodeDecodeError:
        return ""
    return " ".join(COMMENT_MARKERS.sub("", line).strip() for line in lines if line.strip())


def check_header(relative: str, text: str, revision: str, problems: list[str]) -> None:
    if "SPDX-License-Identifier: Apache-2.0" not in text:
        problems.append(f"{relative}: no SPDX-License-Identifier: Apache-2.0 header")
        return
    match = ADAPTED.search(text)
    if match is None:
        problems.append(f"{relative}: the header does not say what it was adapted from")
        return
    if match["path"] != relative:
        problems.append(f"{relative}: the header names {match['path']} as its upstream path")
    if match["revision"] != revision:
        problems.append(f"{relative}: cites revision {match['revision']}, not {revision}")
    if "Changes:" not in text:
        problems.append(f"{relative}: the header has no Changes: line")


def check(root: Path) -> list[str]:
    revision = pinned_revision(root)
    problems: list[str] = []
    annotated = reuse_paths(root, revision, problems)

    adapted: list[Path] = []
    for name in ADAPTED_ROOTS:
        if (root / name).is_dir():
            adapted.extend(walk(root / name))
    adapted.extend(root / name for name in ADAPTED_FILES if (root / name).is_file())

    seen: set[str] = set()
    for file in adapted:
        relative = file.relative_to(root).as_posix()
        seen.add(relative)
        if relative in annotated:
            continue
        check_header(relative, head(file), revision, problems)

    # Adapted files elsewhere (scripts, workflows) may live under another path, but must cite the pinned revision.
    for file in walk(root):
        relative = file.relative_to(root).as_posix()
        if relative in seen or relative.startswith((".git/", "openspec/")) or relative == "REUSE.toml":
            continue
        for match in ADAPTED.finditer(head(file)):
            if match["revision"] != revision:
                problems.append(f"{relative}: cites revision {match['revision']}, not {revision}")
            if "SPDX-License-Identifier: Apache-2.0" not in head(file):
                problems.append(f"{relative}: no SPDX-License-Identifier: Apache-2.0 header")
    return problems


def main() -> int:
    root = Path(sys.argv[1] if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent)
    problems = check(root)
    for problem in problems:
        print(problem, file=sys.stderr)
    if problems:
        print(f"provenance: {len(problems)} problem(s)", file=sys.stderr)
        return 1
    print("provenance: every adapted file keeps its Apache-2.0 terms and the pinned revision")
    return 0


if __name__ == "__main__":
    sys.exit(main())

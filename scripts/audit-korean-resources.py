#!/usr/bin/env python3
"""Compare Android string resources across commits and report Korean gaps."""
import argparse
import re
import subprocess
import xml.etree.ElementTree as ET


RESOURCE_PATH = re.compile(r"(.+/src/[^/]+/res)/values(-ko)?/[^/]+\.xml")
TEXT_TYPES = {"string", "plurals", "string-array"}
KOTLIN_SOURCE = tuple(f":(glob)**/src/{source_set}/**/*.kt" for source_set in ("main", "standalone", "store"))
DISPLAY_LITERAL = re.compile(
    r'\b(?:Text\(\s*(?:text\s*=\s*)?|setContent(?:Title|Text)\(\s*|'
    r'(?:text|contentDescription|title|subtitle|message)\s*=\s*)"([^\n]+)'
)


def git(*args):
    return subprocess.check_output(["git", *args])


def collect(ref):
    entries = {"default": {}, "ko": {}}
    files = git("ls-tree", "-rz", "--name-only", ref).decode().split("\0")
    for path in files:
        matched = RESOURCE_PATH.fullmatch(path)
        if not matched:
            continue
        bucket = entries["ko" if matched[2] else "default"]
        root = ET.fromstring(git("show", f"{ref}:{path}"))
        for item in root:
            kind = item.tag if item.tag != "item" else item.get("type")
            if kind not in TEXT_TYPES or item.get("translatable") == "false":
                continue
            name = item.get("name")
            if not name:
                continue
            key = (matched[1], kind, name)
            if key in bucket:
                raise ValueError(f"Duplicate Android resource {key}: {path}")
            value = ET.canonicalize(ET.tostring(item, encoding="unicode"), strip_text=True)
            bucket[key] = value
    return entries["default"], entries["ko"]


def collect_display_literals(ref):
    """Find likely display text without relying on line numbers for comparisons."""
    search = subprocess.run(
        ["git", "grep", "-lzIE", r"Text\(|setContent(Title|Text)\(|(text|contentDescription|title|subtitle|message)[[:space:]]*=", ref, "--", *KOTLIN_SOURCE],
        capture_output=True,
        check=False,
    )
    if search.returncode == 1:
        return set()
    search.check_returncode()

    literals = set()
    for entry in search.stdout.decode().split("\0"):
        if not entry:
            continue
        path = entry.split(":", 1)[1]
        source = git("show", f"{ref}:{path}").decode()
        for match in DISPLAY_LITERAL.finditer(source):
            start = source.rfind("\n", 0, match.start()) + 1
            if source[start:match.start()].lstrip().startswith(("//", "*", "/*")):
                continue
            raw = match[1].strip()
            if re.match(r'[^"$]*[A-Za-z]', raw):
                literals.add((path, raw))
    return literals


def literal_section(title, literals, include_source):
    print(f"\n### {title} ({len(literals)})\n")
    if not literals:
        print("없음")
    for path, raw in sorted(literals):
        print(f"- `{path}`")
        if include_source:
            print(f"\n    {raw}")



def section(title, keys, values=None):
    print(f"\n### {title} ({len(keys)})\n")
    if not keys:
        print("없음")
    for module, kind, name in sorted(keys):
        print(f"- `{module} · {kind}/{name}`")
        if values is not None:
            print()
            print("    " + values[module, kind, name].replace("\n", "\n    "))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("before")
    parser.add_argument("after")
    parser.add_argument("--include-source", action="store_true", help="Include source XML for offline translation")
    args = parser.parse_args()
    before, before_ko = collect(args.before)
    after, after_ko = collect(args.after)
    added = after.keys() - before.keys()
    removed = before.keys() - after.keys()
    changed = {key for key in before.keys() & after.keys() if before[key] != after[key]}
    missing = after.keys() - after_ko.keys()
    stale = {key for key in changed & after_ko.keys() if before_ko.get(key) == after_ko[key]}
    print("## 한국어 리소스 점검")
    section("추가된 기본 문자열", added)
    section("수정된 기본 문자열", changed)
    section("삭제된 기본 문자열", removed)
    section("한국어 누락", missing, after if args.include_source else None)
    section("한국어 재검토 필요", stale, after if args.include_source else None)
    section("기본 리소스가 없는 한국어 항목", after_ko.keys() - after.keys())
    old_literals = collect_display_literals(args.before)
    new_literals = collect_display_literals(args.after)
    literal_section("새 Kotlin 표시 문구 후보", new_literals - old_literals, args.include_source)
    literal_section("제거된 Kotlin 표시 문구 후보", old_literals - new_literals, False)
    if args.include_source:
        literal_section("현재 Kotlin 표시 문구 후보", new_literals, True)
    print(
        f"\n현재 Kotlin 후보는 {len(new_literals)}개입니다. "
        "구문 패턴으로 찾은 후보이므로 정확한 번역 범위는 화면과 코드를 함께 점검해야 합니다."
    )


if __name__ == "__main__":
    main()

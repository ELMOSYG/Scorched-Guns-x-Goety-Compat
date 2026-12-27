"""Check CurseForge changelog files for backticks (inline code gets reordered by CurseForge).

Usage: python tools/check_changelog_style.py
"""
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FILES = ["CHANGELOG.md", "CHANGELOG-en.md"]


def main():
    problems = []
    for name in FILES:
        path = ROOT / name
        if not path.exists():
            problems.append("%s: missing" % name)
            continue
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if "`" in line:
                problems.append("%s:%d contains a backtick (CurseForge moves inline code to the end)" % (name, number))
            elif line.startswith("- ") and len(line) > 800:
                problems.append("%s:%d bullet is very long (%d chars); keep CurseForge entries short" % (name, number, len(line)))
    for problem in problems:
        print("PROBLEM:", problem)
    print("%d problem(s)" % len(problems))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())

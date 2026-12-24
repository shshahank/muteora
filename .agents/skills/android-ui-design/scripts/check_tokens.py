#!/usr/bin/env python3
"""List hard-coded ARGB/hex colours that are not in the design system."""
import re, sys, pathlib
ref = pathlib.Path(__file__).resolve().parent.parent / "references/UI_DESIGN_SYSTEM.md"
allowed = {c.upper() for c in re.findall(r"#([0-9A-Fa-f]{6})\b", ref.read_text(encoding="utf-8"))}
if len(sys.argv) != 2 or not pathlib.Path(sys.argv[1]).is_dir():
    sys.exit("usage: check_tokens.py <source-dir>")
pat = re.compile(r"0x[Ff]{2}([0-9A-Fa-f]{6})\b|#([0-9A-Fa-f]{6})\b")
skip = {"build", "node_modules", ".git"}
found = 0
for p in pathlib.Path(sys.argv[1]).rglob("*"):
    if p.suffix not in {".kt", ".xml", ".ts", ".tsx", ".js", ".jsx", ".css", ".dart"} or skip & set(p.parts) or not p.is_file():
        continue
    for n, line in enumerate(p.read_text(errors="ignore").splitlines(), 1):
        for m in pat.finditer(line):
            c = (m.group(1) or m.group(2)).upper()
            if c not in allowed:
                found += 1
                print(f"{p}:{n}: #{c}")
print(f"{found} colour(s) outside the design system")

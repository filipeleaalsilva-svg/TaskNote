#!/usr/bin/env python3
"""Inventory registry names in a Minecraft 1.12.2 mod and print a test matrix.

Usage:
  python feature_inventory.py <project-root> [--modid ID] [--out FILE]

It scans src/main/java for registry names (heuristic regexes) and checks, per name,
whether the matching blockstate, model, texture, lang key, recipe, and loot table exist.
The result is a starting point: entities, packets, mixins, commands, capabilities,
and config still need to be added by reading the code.
"""
import argparse
import re
import sys
from pathlib import Path

REG_PATTERNS = [
    re.compile(r'setRegistryName\(\s*(?:[A-Za-z_][\w.]*\s*,\s*)?"([a-z0-9_]+)"\s*\)'),
    re.compile(r'new\s+ResourceLocation\(\s*[A-Za-z_][\w.]*\s*,\s*"([a-z0-9_]+)"\s*\)'),
]
MODID_PATTERNS = [
    re.compile(r'modid\s*=\s*"([^"]+)"'),
    re.compile(r'MOD_?ID\s*=\s*"([^"]+)"'),
]
KIND_HINTS = [
    ("tile", "tile entity"),
    ("entity", "entity"),
    ("block", "block"),
    ("item", "item"),
    ("sound", "sound"),
    ("potion", "potion"),
    ("recipe", "recipe"),
]


def detect_modid(java_files, root):
    for f in java_files:
        text = f.read_text(encoding="utf-8", errors="ignore")
        for pat in MODID_PATTERNS:
            m = pat.search(text)
            if m:
                return m.group(1)
    info = root / "src/main/resources/mcmod.info"
    if info.exists():
        m = re.search(r'"modid"\s*:\s*"([^"]+)"', info.read_text(encoding="utf-8", errors="ignore"))
        if m:
            return m.group(1)
    return None


def guess_kind_from_file(path: Path) -> str:
    stem = path.stem.lower()
    for hint, kind in KIND_HINTS:
        if hint in stem:
            return kind
    return "unknown"


def lang_keys(text: str):
    keys = []
    for line in text.splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            keys.append(line.split("=", 1)[0].strip())
    return keys


def lang_has(keys, modid: str, name: str) -> bool:
    """True if some lang key refers to `name` (ignoring the modid segment and the type prefix)."""
    for key in keys:
        toks = key.split(".")
        core = toks[1:-1] if len(toks) >= 3 else toks
        if len(core) > 1 and core[0] == modid:
            core = core[1:]
        if any(t == name or t == f"{modid}_{name}" for t in core):
            return True
    return False


def mark(value):
    return "yes" if value else "NO"


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("root")
    ap.add_argument("--modid")
    ap.add_argument("--out")
    args = ap.parse_args()

    root = Path(args.root)
    java_dir = root / "src/main/java"
    if not java_dir.is_dir():
        sys.exit(f"no src/main/java under {root}")

    java_files = sorted(java_dir.rglob("*.java"))
    modid = args.modid or detect_modid(java_files, root)
    if not modid:
        sys.exit("could not detect the modid; pass --modid")

    assets = root / "src/main/resources/assets" / modid
    found = {}  # name -> (kind_from_source, file)
    for f in java_files:
        text = f.read_text(encoding="utf-8", errors="ignore")
        for pat in REG_PATTERNS:
            for m in pat.finditer(text):
                name = m.group(1)
                kind = guess_kind_from_file(f)
                if name not in found or (found[name][0] == "unknown" and kind != "unknown"):
                    found[name] = (kind, f.relative_to(root).as_posix())

    lang_text = ""
    for lf in (assets / "lang").glob("*.lang") if (assets / "lang").is_dir() else []:
        if lf.name.lower() == "en_us.lang":
            lang_text = lf.read_text(encoding="utf-8", errors="ignore")

    keys = lang_keys(lang_text)

    recipes_text = ""
    if (assets / "recipes").is_dir():
        recipes_text = "\n".join(
            p.read_text(encoding="utf-8", errors="ignore") for p in (assets / "recipes").rglob("*.json")
        )

    rows = []
    for name in sorted(found):
        kind, src = found[name]
        has_state = (assets / "blockstates" / f"{name}.json").exists()
        has_model = (assets / "models/block" / f"{name}.json").exists() or (assets / "models/item" / f"{name}.json").exists()
        has_tex = any((assets / "textures").rglob(f"{name}.png")) if (assets / "textures").is_dir() else False
        has_lang = lang_has(keys, modid, name)
        has_recipe = f'"{modid}:{name}"' in recipes_text
        has_loot = (assets / "loot_tables/blocks" / f"{name}.json").exists()
        if kind == "unknown":
            kind = "block" if has_state else ("item" if has_model else "unknown")
        rows.append((name, kind, src, has_state, has_model, has_tex, has_lang, has_recipe, has_loot))

    lines = [
        f"# Test matrix for `{modid}` (generated; heuristic)",
        "",
        "| Feature | Kind | Source | Blockstate | Model | Texture | Lang | Recipe | Loot | Tests | Status |",
        "|---|---|---|---|---|---|---|---|---|---|---|",
    ]
    for name, kind, src, st, mo, tx, lg, rc, lt in rows:
        state_col = mark(st) if kind == "block" else "-"
        loot_col = mark(lt) if kind == "block" else "-"
        lines.append(f"| {name} | {kind} | {src} | {state_col} | {mark(mo)} | {mark(tx)} | {mark(lg)} | {mark(rc)} | {loot_col} |  | todo |")
    lines += [
        "",
        "NO means the file or entry was not found by this heuristic (it may live under a different name).",
        "Add by hand: entities, tile entities, GUIs, packets, capabilities, commands, config, mixins, and addon integrations.",
    ]
    output = "\n".join(lines) + "\n"

    if args.out:
        out = Path(args.out)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(output, encoding="utf-8")
        print(f"wrote {out} ({len(rows)} features)")
    else:
        print(output)


if __name__ == "__main__":
    main()

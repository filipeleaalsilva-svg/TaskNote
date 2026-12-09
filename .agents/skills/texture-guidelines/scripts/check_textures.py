#!/usr/bin/env python3
"""Validate Minecraft 1.12.2 textures in a folder.

Usage: python check_textures.py <folder> [--max-colors N]

Errors (exit code 1): invalid file names, bad block/item sizes, bad animation strips.
Warnings: non-RGBA mode, semi-transparent pixels, many unique colors.
Requires Pillow.
"""
import argparse
import re
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError:
    sys.exit("Pillow is required: pip install pillow")

NAME_RE = re.compile(r"^[a-z0-9_\-./]+$")
STRICT_DIRS = {"blocks", "items"}


def is_pow2(n: int) -> bool:
    return n > 0 and (n & (n - 1)) == 0


def check(path: Path, root: Path, max_colors: int):
    errors, warnings = [], []
    rel = path.relative_to(root).as_posix()

    if not NAME_RE.match(rel):
        errors.append("name must be lowercase a-z, 0-9, _ - . /")

    strict = any(part in STRICT_DIRS for part in path.relative_to(root).parts[:-1])
    animated = path.with_name(path.name + ".mcmeta").exists()

    try:
        with Image.open(path) as im:
            width, height = im.size
            mode = im.mode
            rgba = im.convert("RGBA")
    except Exception as exc:  # unreadable or corrupt file
        return [f"cannot open image: {exc}"], []

    if mode != "RGBA":
        warnings.append(f"mode is {mode}, expected RGBA")

    if strict:
        if animated:
            if height % width != 0:
                errors.append(f"animation strip {width}x{height}: height must be a multiple of width")
            if not is_pow2(width):
                errors.append(f"frame width {width} is not a power of two")
        else:
            if width != height:
                errors.append(f"not square: {width}x{height}")
            if not is_pow2(width):
                errors.append(f"size {width} is not a power of two")
    elif animated and height % width != 0:
        errors.append(f"animation strip {width}x{height}: height must be a multiple of width")

    raw = rgba.tobytes()
    pixels = [tuple(raw[i:i + 4]) for i in range(0, len(raw), 4)]
    semi = sum(1 for p in pixels if 0 < p[3] < 255)
    if semi:
        warnings.append(f"{semi} semi-transparent pixels (fine only for glass/ice-like materials)")

    colors = len({p for p in pixels if p[3] > 0})
    if colors > max_colors:
        warnings.append(f"{colors} unique colors (> {max_colors}); check for noise or smoothing")

    return errors, warnings


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder")
    parser.add_argument("--max-colors", type=int, default=48)
    args = parser.parse_args()

    root = Path(args.folder)
    if not root.is_dir():
        sys.exit(f"not a folder: {root}")

    files = sorted(root.rglob("*.png"))
    if not files:
        sys.exit("no .png files found")

    n_err = n_warn = 0
    for f in files:
        errors, warnings = check(f, root, args.max_colors)
        rel = f.relative_to(root).as_posix()
        for e in errors:
            print(f"ERROR   {rel}: {e}")
        for w in warnings:
            print(f"WARNING {rel}: {w}")
        n_err += len(errors)
        n_warn += len(warnings)

    print(f"\n{len(files)} files checked: {n_err} errors, {n_warn} warnings")
    sys.exit(1 if n_err else 0)


if __name__ == "__main__":
    main()

---
name: texture-guidelines
description: Guidelines for creating, editing, and validating Minecraft 1.12.2 textures, models, and resource packs (16x pixel art, animated textures, .mcmeta, block/item JSON models, Blockbench UVs, retexturing mod assets). Use whenever the user asks for or works on textures, pixel art, a resource pack, texture packs, retexturing a mod, animated textures, Blockbench models, UV mapping, or fixing purple/black missing textures, even if they do not mention "guidelines".
---

# Minecraft 1.12.2 texture guidelines

Rules and workflow for textures used by mods and resource packs on 1.12.2. They apply to both new mod textures and resource packs that retexture existing mods.

## Step 0: settle the target first

Before drawing or generating anything, know:
- **Style**: vanilla-like, a named pack style, or something custom. If the user names a reference style, follow it instead of the defaults below.
- **Resolution**: default 16x16. HD packs use multiples of 16 (32, 64, 128...) and must be consistent across the whole pack.
- **Destination**: a mod's own `assets/<modid>/textures/` or a resource pack overriding another mod or vanilla.
- **Renderer constraints**: ask whether shaders or OptiFine-style features (connected textures, emissive, PBR) are in use, because that decides which extra files are needed. Do not assume.

If something is missing, state the assumption in one line and continue.

## Technical rules (1.12.2)

- **Format**: PNG, 8-bit RGBA. No interlacing needed.
- **Size**: square, power of two for block and item textures (16, 32, 64...). Entity, GUI, and armor textures follow their own layouts; keep the original canvas size when replacing them.
- **Folders (1.12.2 uses plural)**: `textures/blocks`, `textures/items`, `textures/entity`, `textures/gui`, `textures/models/armor`. The singular `block`/`item` folders are from newer versions and do not work in 1.12.2.
- **Names**: lowercase, only `a-z`, `0-9`, `_`, `-`, `.`, and `/`. Use `snake_case`.
- **Mod textures** live in `assets/<modid>/textures/...`. A resource pack overrides one by using the **same namespace, path, and file name**.
- **Resource pack metadata**: `pack.mcmeta` at the pack root, for 1.12.x with `"pack_format": 3`.

```json
{
  "pack": {
    "pack_format": 3,
    "description": "Pack name and short description"
  }
}
```

- **Animation**: a vertical strip of square frames (image height is a multiple of its width), plus `<name>.png.mcmeta`:

```json
{
  "animation": {
    "frametime": 2,
    "interpolate": false,
    "frames": [0, 1, 2, 1]
  }
}
```

`frames` is optional (default is all frames in order). When retexturing an animated texture, keep the same frame count and frame size unless the `.mcmeta` is changed too.

## Pixel-art guidelines (16x default)

- **Palette**: keep it small and shared. About 3 to 5 tones per material, ramped from dark to light, with a slight hue shift (cooler shadows, warmer highlights) instead of only changing brightness.
- **Light direction**: top-left, consistently across the whole set.
- **No pure black** for outlines or shadows unless the style calls for it; use a dark tinted color from the material's own ramp.
- **No anti-aliasing, blur, or smooth gradients**. Hard pixel edges. Avoid noisy random dithering; use deliberate clusters.
- **Tileability**: block textures must repeat without visible seams or an obvious pattern. Check by tiling the texture 3x3.
- **Readability**: an item must be recognizable as a silhouette at 16x16. Keep strong value contrast between the shape and the background.
- **Set consistency**: textures from the same mod or tier share a palette, outline rule, and level of detail.
- **Transparency**: use fully opaque or fully transparent pixels for normal blocks and items. Semi-transparent pixels are only for glass, ice, and similar translucent materials, and the block must use the matching render layer (`CUTOUT`, `CUTOUT_MIPPED`, `TRANSLUCENT`) in code.
- **Transparent pixel color bleed**: set the RGB of fully transparent pixels to a nearby visible color, so mipmapping does not create dark or light halos.
- **Scaling**: always nearest-neighbor, never bilinear or bicubic. This includes previews.

## Models and UVs (Blockbench and JSON)

- **Texel density**: 16 texture pixels per 16 model units, the same across a model, so pixels look the same size.
- **Element rotation** in 1.12.2 JSON models: one axis per element, only in 22.5-degree steps from -45 to 45.
- **Required pieces**: a `particle` texture for blocks, a `parent` where it makes sense, and `display` transforms for items shown in the GUI, hand, and ground.
- **Flat items**: `builtin/generated`-based parents such as `item/generated` and `item/handheld`.
- **Blockstates**: variants and rotations go in `blockstates/*.json`; the model files live in `models/block` and `models/item`.
- Keep the Blockbench project file (`.bbmodel`) next to the exported JSON when the user wants to keep editing.

## Optional extras (only if the renderer supports them)

Shader and renderer-specific files, such as `_n` (normal) and `_s` (specular) maps for PBR packs, emissive masks, or connected-texture rules, depend on the specific shader pack and renderer. Ask which one is used and check its documentation before creating them.

## Workflow: retexturing a mod

1. Extract the mod's `assets/` from the `.jar` (a `.jar` is a zip) and list its textures.
2. Preserve each texture's **path, name, size, alpha layout, and animation `.mcmeta`**.
3. Retexture file by file following the target style; keep a shared palette file for the set.
4. Respect the mod's license: only distribute your own derived work, credit the original authors when required, and do not redistribute the untouched originals.
5. Validate (below), then test in game.

## Validation

Run the checker on a texture folder (requires Pillow):

```
python scripts/check_textures.py path/to/assets/<modid>/textures
```

It reports invalid names, non-square or non-power-of-two block/item textures, bad animation strips, non-RGBA modes, semi-transparent pixels, and unusually high color counts. Errors make it exit with code 1; warnings do not.

In game: reload resources with `F3 + T`, then search `logs/latest.log` for lines about missing or unparsable textures, models, or `.mcmeta` files. A purple-and-black texture almost always means a wrong path, name, or model reference.

## Deliverables checklist

- [ ] Files in the correct 1.12.2 folders, with correct names
- [ ] Sizes, animation strips, and `.mcmeta` files verified
- [ ] Palette consistent across the set; light from the top-left
- [ ] Tiling checked for block textures
- [ ] `pack.mcmeta` present with `pack_format: 3` for resource packs
- [ ] Checker run clean of errors; tested in game
- [ ] Licenses and credits handled for any derived assets

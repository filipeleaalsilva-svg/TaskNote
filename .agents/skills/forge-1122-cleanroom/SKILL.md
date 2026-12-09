---
name: forge-1122-cleanroom
description: Developing from-scratch mods and addons (compat with other mods) for Minecraft 1.12.2 on Forge and the Cleanroom Loader. Use whenever the user mentions 1.12.2 mods, Forge 1.12.2, Cleanroom, RetroFuturaGradle, MixinBooter or mixins on 1.12.2, registering blocks/items/entities/sounds, addons for an existing mod (CraftTweaker, JEI, another mod's API), or crashes and classloading errors in 1.12.2 modpacks, even if they do not say "skill" or "Cleanroom" explicitly.
---

# Mods and addons for Minecraft 1.12.2 (Forge + Cleanroom)

Use this skill to write new mods and addons for 1.12.2. The runtime target is the **Cleanroom Loader** (a modernized fork of Forge 1.12.2), but the mod code should stay compatible with original Forge (14.23.5.2860) whenever possible.

## Rule zero: verify before asserting

Versions, Maven coordinates, and Cleanroom behavior change over time. Before giving version numbers, artifact names, or claiming "Cleanroom does X", confirm with a web search (Cleanroom docs, the GTNH 1.12.2 template, CurseMaven) or say clearly that it was not verified. Never invent dependency coordinates or class names from other mods: read the target mod's real code or API.

## Workflow

1. **Identify the project type**: new mod (own content) or addon (depends on another mod).
2. **Set up the environment** (see Toolchain).
3. **Implement in small steps**: register one thing, run `runClient`, confirm, continue.
4. **Test**: singleplayer, dedicated server (`runServer`), and with the target or conflicting mods installed.
5. **Read the logs** (`logs/latest.log`, `logs/debug.log`, `crash-reports/`) before theorizing about errors.

## Toolchain

- **Template**: start from a RetroFuturaGradle (RFG) based 1.12.2 template, for example GTNewHorizons' ExampleMod1.12, and check the Cleanroom documentation for the setup they currently recommend.
- **Java**: Cleanroom runs on modern Java (verify the current minimum); the mod bytecode is usually compiled for Java 8 to stay compatible with original Forge. If modern syntax is used through Jabel, tell the user.
- **Mappings**: MCP `stable_39` for 1.12.2. In stack traces, remember production uses SRG names (`func_xxxx`, `field_xxxx`).
- **Metadata**: 1.12.2 uses `mcmod.info` (not `mods.toml`). `@Mod` takes `modid`, `name`, `version`, `acceptedMinecraftVersions = "[1.12.2]"`, and `dependencies`.

## Structure of a from-scratch mod

```
src/main/java/<package>/
  MyMod.java             // @Mod, FML events, proxy
  proxy/CommonProxy.java, ClientProxy.java
  init/ModBlocks.java, ModItems.java, ModSounds.java ...
src/main/resources/
  mcmod.info
  assets/<modid>/
    lang/en_us.lang      // 1.12.2 uses .lang files, lowercase name
    blockstates/*.json
    models/block|item/*.json
    textures/blocks|items/*.png
    recipes/*.json
    loot_tables/**/*.json
    sounds.json, sounds/*.ogg
```

### FML lifecycle
`FMLPreInitializationEvent` (config, capability registration, proxies) → `FMLInitializationEvent` (smelting recipes, networking, light integrations) → `FMLPostInitializationEvent` (cross-mod compat, final tweaks). Do not touch client classes outside `ClientProxy` or `@SideOnly(Side.CLIENT)` code.

### Registration (1.12.2 pattern)
- Use `@Mod.EventBusSubscriber(modid = ...)` with `@SubscribeEvent` handlers for `RegistryEvent.Register<Block>`, `<Item>`, `<SoundEvent>`, `<EntityEntry>`, `<Potion>`, etc.
- Set `setRegistryName` and the translation key (older mappings expose it as `setUnlocalizedName`; check what the project's mappings provide).
- Every block needs its own `ItemBlock`, registered separately.
- Models: register in `ModelRegistryEvent` with `ModelLoader.setCustomModelResourceLocation` (client only).
- Recipes: prefer JSON under `assets/<modid>/recipes` (with `_factories.json` when needed) over `GameRegistry.addShapedRecipe`.

### Common systems
- **Networking**: `SimpleNetworkWrapper` + `IMessage`/`IMessageHandler`. Never touch the world or entities directly from the network thread; use `IThreadListener.addScheduledTask`.
- **Capabilities**: `CapabilityManager.INSTANCE.register`, `ICapabilityProvider`, attach via `AttachCapabilitiesEvent`.
- **Config**: Forge `@Config` or classic `Configuration`; sync in `ConfigChangedEvent.OnConfigChangedEvent` when needed.
- **TileEntity/GUI**: `IGuiHandler` + `NetworkRegistry.INSTANCE.registerGuiHandler`.
- **Sounds**: a registered `SoundEvent` plus an entry in `sounds.json`; use mono `.ogg` for positional sounds.

## Mixins

- Mixins on 1.12.2 need a mixin loader. Check the current Cleanroom documentation for what is built in and whether MixinBooter is still needed to stay compatible with original Forge.
- A `mixins.<modid>.json` config with `package`, `compatibilityLevel` (JAVA_8), the `mixins`/`client`/`server` lists, and a `refmap` when using the annotation processor.
- Prefer `@Inject` (with `cancellable`/`CallbackInfo`); use `@Redirect`/`@ModifyVariable` only when needed; avoid `@Overwrite`.
- For other mods' classes use `@Pseudo` + `targets`, and late mixins for mods that have not loaded yet.
- Mixin failures show up in `latest.log` (search for `Mixin apply failed`, `InvalidInjectionException`).

## Addons (depend on another mod)

1. **Compile dependency**: usually via CurseMaven or the mod's own Maven, as `compileOnly`/`implementation` depending on the template; also add it to the `runClient` classpath to test for real. Confirm the real coordinates before writing them.
2. **Declare in `@Mod`**: `dependencies = "required-after:othermod@[1.0,)"` for a hard dependency, `after:othermod` for an optional one.
3. **Optional compat without crashes**: isolate all code that references the other mod's classes in separate classes that are only loaded after `Loader.isModLoaded("othermod")`. Use `@Optional.Interface`/`@Optional.Method` carefully.
4. **Common integrations**:
   - CraftTweaker/ZenScript: `@ZenClass`, `@ZenMethod`, apply actions via `CraftTweakerAPI.apply` (check the CT version used by the pack).
   - JEI: `@JEIPlugin` implementing `IModPlugin`.
   - IMC (`FMLInterModComms`) when the target mod exposes messages.
   - The target mod's public API: use only its `api` package when one exists.
5. **Changing behavior without an API**: mixins or Forge events; document the choice to ease maintenance.

## Cleanroom compatibility

- Code that uses `LaunchClassLoader`, `sun.misc.*`, reflection into JDK internals, or classloader hacks is the number one suspect for breakage. Prefer public Forge/Mixin APIs.
- Cleanroom moves to LWJGL3 (verify in the current docs); client code that depends on LWJGL2 classes can break, so always test on Cleanroom.
- Old coremods (`IFMLLoadingPlugin`) may need adjustment; see the current Cleanroom compatibility documentation.
- Test the mod on Cleanroom **and** on Forge 14.23.5.2860 before declaring compatibility.
- When diagnosing a crash, ask for or read: Cleanroom version, Java version, mod list, and whether it still happens without the other mods.

## Quick diagnosis

| Symptom | First place to look |
|---|---|
| `NoClassDefFoundError` at startup | missing dependency, load order, client class on a server |
| Purple/black texture | path in `blockstates`/`models`, name in `ModelLoader` |
| Item shows `item.xxx.name` | key in `en_us.lang` vs. the translation key |
| Mixin does not apply | `mixins.json` listed/loaded, refmap, target name (SRG vs. mapped) |
| Crash only on dedicated server | use of `Minecraft`/`@SideOnly(CLIENT)` classes in common code |
| Crash only with another mod | bisect (half of the mods at a time) |

## Working conventions

- Keep changes small and surgical; explain why each change is needed when working with old mods.
- Show the complete file when creating a new class, and only the changed snippet when editing.
- If key information is missing (Cleanroom version, template, target mod), state the most likely assumption in one line and continue.

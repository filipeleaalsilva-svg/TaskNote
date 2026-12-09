# Test templates for Minecraft 1.12.2 mods

Contents: build setup, asset/data tests, network message round-trip, NBT round-trip, plain-logic tests, in-game test command, server smoke test, manual checklist.

All snippets target 1.12.2 / MCP `stable_39` names. Verify coordinates and versions before copying them into a build.

## 1. Build setup

Typical `build.gradle` additions (verify the current JUnit 5 version first):

```groovy
dependencies {
    testImplementation 'org.junit.jupiter:junit-jupiter:<verified-version>'
}

test {
    useJUnitPlatform()
}
```

Tests that import Minecraft classes depend on how the template wires the Minecraft jar into the test classpath. If a test fails with `ExceptionInInitializerError` or registry-related `NullPointerException`s while constructing a Minecraft class, the class needs the game bootstrap: extract the logic into a plain class instead of fighting the bootstrap.

## 2. Asset and data tests (no game needed)

Gson shipped with 1.12.2 is old: use `new JsonParser().parse(reader)`.

```java
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.*;
import java.util.stream.Stream;

class AssetJsonTest {
    private static final Path ASSETS = Paths.get("src/main/resources/assets");

    @Test
    void everyJsonAssetParses() throws IOException {
        try (Stream<Path> files = Files.walk(ASSETS)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".json"))::iterator) {
                try (Reader r = Files.newBufferedReader(p)) {
                    new JsonParser().parse(r); // throws on invalid JSON
                } catch (Exception e) {
                    throw new AssertionError("Invalid JSON: " + p, e);
                }
            }
        }
    }
}
```

Further asset tests worth writing per feature:
- Each blockstate variant points to a model file that exists.
- Each model's `textures` entries resolve to a PNG under `textures/` (remember 1.12.2 uses `blocks`/`items`).
- Each registry name has a lang key in `en_us.lang`.
- Each recipe's result and ingredients are real items (the mod's own names, or vanilla names).
- `mcmod.info` parses and its `modid` matches the `@Mod` annotation.

`scripts/feature_inventory.py` already reports missing blockstates, models, textures, lang keys, recipes, and loot tables, so use it to decide which of these tests each feature needs.

## 3. Network message round-trip

`IMessage` serialization only needs Netty's `ByteBuf`, so it is a cheap, valuable unit test.

```java
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SyncEnergyMessageTest {
    @Test
    void roundTripKeepsAllFields() {
        SyncEnergyMessage in = new SyncEnergyMessage(1234, 5000);
        ByteBuf buf = Unpooled.buffer();
        in.toBytes(buf);

        SyncEnergyMessage out = new SyncEnergyMessage();
        out.fromBytes(buf);

        assertEquals(1234, out.energy);
        assertEquals(5000, out.capacity);
        assertEquals(0, buf.readableBytes(), "message must consume exactly what it wrote");
    }
}
```

Also check by review (or an in-game test) that the handler does world access inside `IThreadListener.addScheduledTask` and not on the network thread.

## 4. NBT round-trip

```java
@Test
void nbtRoundTrip() {
    MachineState original = new MachineState();
    original.setProgress(42);

    NBTTagCompound tag = original.writeToNBT(new NBTTagCompound());
    MachineState copy = new MachineState();
    copy.readFromNBT(tag);

    assertEquals(42, copy.getProgress());
}
```

`NBTTagCompound` usually works in a plain test. A real `TileEntity` subclass often does not (it can need the game bootstrap), which is why the state is best kept in a plain class like `MachineState` that the tile entity delegates to.

## 5. Plain-logic tests

Anything calculable should be tested without Minecraft: energy transfer, recipe matching logic, progress/ticking rules, config clamping, name or ID mapping. Use parameterized tests for edge cases (zero, negative, max, overflow).

## 6. In-game test command (dev only)

Used for behavior that needs a real world. Enable it only with a system property so it never ships active: run the game with `-Dmymod.tests=true` (for example through the `runClient`/`runServer` JVM args).

```java
public class CommandModTest extends CommandBase {
    private static final Map<String, Supplier<String>> TESTS = new LinkedHashMap<>(); // name -> returns null on pass, message on fail

    static {
        TESTS.put("ruby_block_drops", () -> /* build state, break block, inspect drops */ null);
    }

    public static boolean enabled() { return Boolean.getBoolean("mymod.tests"); }

    @Override public String getName() { return "modtest"; }
    @Override public String getUsage(ICommandSender sender) { return "/modtest <list|all|name>"; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0 || args[0].equals("list")) {
            sender.sendMessage(new TextComponentString(String.join(", ", TESTS.keySet())));
            return;
        }
        for (Map.Entry<String, Supplier<String>> e : TESTS.entrySet()) {
            if (args[0].equals("all") || args[0].equals(e.getKey())) {
                String failure = e.getValue().get();
                sender.sendMessage(new TextComponentString((failure == null ? "PASS " : "FAIL ") + e.getKey()
                        + (failure == null ? "" : ": " + failure)));
            }
        }
    }
}
```

Register it in the `FMLServerStartingEvent` handler only when `CommandModTest.enabled()` is true. Each in-game test should place what it needs, assert, and clean up after itself (remove placed blocks, kill spawned entities).

## 7. Dedicated server smoke test

Catches client-class leaks, registry errors, mixin apply failures, and startup crashes.

1. Run the server task (for example `./gradlew runServer`), after accepting the EULA in the run folder.
2. Wait until the log shows the server finished starting (a line starting with `Done (`).
3. Stop it with the `stop` command.
4. Scan `logs/latest.log` for `Exception`, `ERROR`, `Mixin apply failed`, `NoClassDefFoundError`, and `Missing` lines. Anything unexpected is a failure.

In CI, run the same steps with a timeout and fail the job if `Done (` never appears or if any of those markers show up.

## 8. Manual checklist (rendering, sound, feel)

Write one short checklist per feature that cannot be automated, for example:
- [ ] Block renders with the right texture on all six faces; no purple/black.
- [ ] Item appears correctly in the inventory, in hand, and when dropped.
- [ ] Sounds play at the expected volume and position.
- [ ] Animation timing looks right.
- [ ] Works in singleplayer and on a dedicated server.
- [ ] Works with and without shaders (if the pack uses them).

Mark each as manual in the test matrix and never report it as passed unless the user confirms.

---
name: minecraft-1122-testing
description: Designs and implements automated tests for Minecraft 1.12.2 mods (Forge and Cleanroom, RetroFuturaGradle templates) and Bukkit/Spigot 1.12.2 plugins, using JUnit, Mockito, MockBukkit where available, dedicated-server smoke tests, and dev-only in-game test commands. Use for test code, test setup, and test execution or CI jobs, not for implementing gameplay features, textures, or release pipelines.
---

# Minecraft 1.12.2 Testing Skill

## Testing strategies overview

| Approach | Best for | Requires game? |
|----------|----------|----------------|
| **JUnit Jupiter** (pure unit tests) | Logic, data structures, NBT and `ByteBuf` serialization | No |
| **JUnit + game bootstrap** | Classes that touch vanilla registries or items | No window, but needs the Minecraft classes on the test classpath |
| **Asset/data tests** | JSON models, blockstates, recipes, lang keys, `mcmod.info` | No |
| **Mockito or MockBukkit** | Bukkit/Spigot plugin events, commands, inventory | No (mocked server) |
| **Dedicated-server smoke test** (`runServer`) | Mod loads, registries fill, no client class leaks, mixins apply | Yes (server only) |
| **Dev-only in-game test command** | Block/entity/world behavior inside a real world | Yes |

There is **no built-in Game Test framework in Forge 1.12.2**. NeoForge and Fabric Game Tests (data-driven test instances, `@GameTest`, `runGameTestServer`) belong to much newer versions and do not apply here. The in-game command and smoke-test sections below are the 1.12.2 replacement.

### Version rules

- 1.12.2 mod code is Java 8 source and bytecode (Forge 14.23.5.2860). Some templates allow newer syntax through Jabel while still targeting Java 8; check the project's build before using `var`, `List.of`, records, or other post-Java-8 features in tests or main code.
- Cleanroom and modern RFG templates run Gradle and the game on newer Java (templates exist for Java 21 and 25). Verify what the project's template requires, and do not assume the test JVM is Java 8.
- Library versions depend on the test JVM. As far as I know, Mockito 5 needs Java 11 or newer and JUnit 6 needs Java 17 or newer; use Mockito 4.x and JUnit 5.x if tests run on Java 8, and verify before pinning.
- Do not mix in newer APIs. `DeferredRegister`, `@GameTestHolder`, `PersistentDataContainer`, `Component`, and data-driven recipes from newer versions do not exist in 1.12.2.

### Routing boundaries

- Use when: the task is designing or implementing automated tests (unit, mock, smoke, in-game command, CI test jobs) for 1.12.2 mods or plugins.
- Do not use when: the task is implementing the gameplay feature itself (use a 1.12.2 mod-development skill), creating textures, or release and publishing automation.

---

## Unit testing (JUnit Jupiter, no Minecraft)

Many 1.12.2 templates already wire JUnit 5 (for example the GregTechCEu shared buildscripts add it automatically). If the project does not, add it:

```groovy
dependencies {
    testImplementation 'org.junit.jupiter:junit-jupiter:<verified-version>'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

test {
    useJUnitPlatform()
    testLogging {
        events 'passed', 'skipped', 'failed'
    }
}
```

### Example pure unit test (Java 8 syntax)

```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CooldownManagerTest {

    @Test
    void cooldown_tracksPlayersIndependently() {
        CooldownManager manager = new CooldownManager(500L); // 500 ms cooldown
        manager.startCooldown("steve");
        assertTrue(manager.isOnCooldown("steve"));
        assertFalse(manager.isOnCooldown("notExisting"));
    }

    @Test
    void cooldown_throwsIllegalArgument_onNegativeDuration() {
        assertThrows(IllegalArgumentException.class,
            () -> new CooldownManager(-1L));
    }
}
```

### Classes that need vanilla registries

Plain Java classes are easy to test. Classes such as `Item`, `Block`, or `ItemStack` often fail with `ExceptionInInitializerError` or `NullPointerException` because vanilla registries are not populated. If a test must use them, initialize the bootstrap once in test setup:

```java
import net.minecraft.init.Bootstrap;
import org.junit.jupiter.api.BeforeAll;

class ItemStackLogicTest {
    @BeforeAll
    static void bootstrap() {
        Bootstrap.register(); // 1.12.2 name; populates vanilla registries
    }
}
```

This needs the deobfuscated Minecraft classes on the test classpath, which depends on the template. It does not initialize Forge's mod loading, `Loader` state, or client classes, so code that depends on those still needs the smoke test or the in-game command. If bootstrap becomes a fight, extract the logic into a plain class instead and test that.

### NBT and network serialization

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

@Test
void messageRoundTrip() {
    SyncEnergyMessage in = new SyncEnergyMessage(1234, 5000);
    ByteBuf buf = Unpooled.buffer();
    in.toBytes(buf);

    SyncEnergyMessage out = new SyncEnergyMessage();
    out.fromBytes(buf);

    assertEquals(1234, out.energy);
    assertEquals(0, buf.readableBytes());
}
```

Keep the state in a plain class (`MachineState`) that the `TileEntity` delegates to; a real `TileEntity` subclass often needs the bootstrap just to be constructed.

### Asset and data tests

The Gson bundled with 1.12.2 is old, so use `new JsonParser().parse(reader)`.

```java
@Test
void everyJsonAssetParses() throws IOException {
    Path assets = Paths.get("src/main/resources/assets");
    try (Stream<Path> files = Files.walk(assets)) {
        for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".json"))::iterator) {
            try (Reader r = Files.newBufferedReader(p)) {
                new JsonParser().parse(r);
            } catch (Exception e) {
                throw new AssertionError("Invalid JSON: " + p, e);
            }
        }
    }
}
```

Also check that blockstate variants point to existing models, model textures resolve under `textures/blocks` or `textures/items`, each registry name has a lang key, and recipe ingredients exist.

---

## Dedicated-server smoke test (Forge/Cleanroom)

Catches client-class leaks, registry errors, mixin apply failures, and startup crashes. This is the closest 1.12.2 equivalent to running Game Tests on a server.

1. Accept the EULA in the run folder (`eula=true`) and run the template's server task, normally `./gradlew runServer`.
2. Wait for the log line that starts with `Done (`.
3. Send `stop`. A dedicated server does not exit on its own.
4. Scan `logs/latest.log` for `Exception`, `ERROR`, `Mixin apply failed`, `NoClassDefFoundError`, and `Missing`.

For CI, run it with a timeout, feed `stop` after the `Done (` line appears, and fail the job if that line never shows up or if any marker is found.

## Dev-only in-game test command

For behavior that needs a real world (placing and breaking blocks, drops, right-click handling, entity spawning). Enable it only through a system property, for example `-Dmymod.tests=true`, so it never runs in a released build.

```java
public class CommandModTest extends CommandBase {
    // name -> returns null on pass, a message on failure
    private static final Map<String, Supplier<String>> TESTS = new LinkedHashMap<>();

    static {
        TESTS.put("ruby_block_drops", () -> /* set up, act, inspect, clean up */ null);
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
                sender.sendMessage(new TextComponentString(
                    (failure == null ? "PASS " : "FAIL ") + e.getKey() + (failure == null ? "" : ": " + failure)));
            }
        }
    }
}
```

Register it in the `FMLServerStartingEvent` handler only when `CommandModTest.enabled()` is true. Each test sets up what it needs, asserts, and cleans up (remove placed blocks, kill spawned entities).

## Mixin testing

Mixin classes are transformed into their targets at load time, so they cannot be unit-tested like ordinary classes. Keep mixin bodies thin by delegating to plain helper classes that JUnit can test, and cover the mixin itself with the server smoke test (no apply-failure lines) plus an in-game test that exercises the changed behavior.

---

## Bukkit/Spigot 1.12.2 plugin tests

Differences from newer plugin APIs to keep in mind: there is no `PersistentDataContainer` (added later), no `DamageSource` API, and no `ItemStack.editMeta`; use `getItemMeta()`/`setItemMeta()`, plugin config files, or metadata instead.

### MockBukkit availability

MockBukkit publishes one artifact per Minecraft line (for example `mockbukkit-v1.21`), and its group id and package names changed between generations (older releases used `com.github.seeseemelk` and `be.seeseemelk.mockbukkit`; the 4.x line uses `org.mockbukkit.mockbukkit`). I could not confirm that a published MockBukkit artifact exists for 1.12.2. Check Maven Central and the MockBukkit docs before depending on it. If none exists, use the fallback below.

### Fallback that works on any version: thin glue plus Mockito

Put the decisions in plain classes, keep the Bukkit listener or command thin, and mock only the few Bukkit interfaces you touch.

```java
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class KitServiceTest {
    @Test
    void nonOp_cannotClaimAdminKit() {
        Player player = mock(Player.class);
        when(player.hasPermission("myplugin.kit.admin")).thenReturn(false);

        KitService service = new KitService();
        assertFalse(service.canClaim(player, "admin"));
        verify(player, never()).getInventory();
    }
}
```

### If a 1.12.2 MockBukkit artifact exists

The usual setup and teardown pattern (adjust imports to the artifact's package):

```java
private ServerMock server;
private MyPlugin plugin;

@BeforeEach
void setUp() {
    server = MockBukkit.mock();
    plugin = MockBukkit.load(MyPlugin.class);
}

@AfterEach
void tearDown() {
    MockBukkit.unmock();
}

@Test
void playerJoin_getsWelcomeMessage() {
    PlayerMock player = server.addPlayer("Steve"); // fires PlayerJoinEvent
    player.assertSaid("Welcome, Steve!");
}

@Test
void infoCommand_returnsVersion() {
    PlayerMock player = server.addPlayer("Admin");
    player.setOp(true);

    assertTrue(server.dispatchCommand(player, "myplugin info"));
    player.assertSaid("Version: " + plugin.getDescription().getVersion());
}

@Test
void repeatingTask_firesAfterDelay() {
    server.getScheduler().performTicks(40L);
    assertEquals(2, plugin.getTaskCount());
}
```

MockBukkit throws `UnimplementedOperationException` (which skips the test) for APIs it has not implemented. A skipped test is not a passed test, so report skips explicitly.

### Real-server check

Mocks do not prove real server bootstrap. Run a real Spigot or Paper 1.12.2 server with the plugin jar, then scan the log for the plugin's enable line and for exceptions, the same way as the Forge smoke test.

---

## CI

- Keep fast unit and asset tests in the normal `test` task, separate from the server smoke job.
- Select the Java version the project's template requires for the build, and remember the mod bytecode still targets Java 8 unless the project says otherwise.
- Do not assume task names from other loaders. For Forge 1.12.2 templates the server task is normally `runServer`; there is no `runGameTestServer`.
- Upload `logs/latest.log` and test reports when a runtime-facing job fails.
- Mock-based tests do not prove real server bootstrap, Forge registry correctness, or mixin application.

## Reporting results

State exactly which tests were run and their outcome. Anything that needs the game and was not run (in-game command, rendering, sounds) is reported as manual or not run, never as passed.

## References

- MockBukkit: https://github.com/MockBukkit/MockBukkit
- MockBukkit docs: https://docs.mockbukkit.org/
- GregTechCEu 1.12.2 buildscripts (RFG, Jabel, JUnit 5): https://github.com/GregTechCEu/Buildscripts
- JUnit Jupiter user guide: https://junit.org/junit5/docs/current/user-guide/

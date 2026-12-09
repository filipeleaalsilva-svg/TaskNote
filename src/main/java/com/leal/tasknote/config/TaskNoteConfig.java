package com.leal.tasknote.config;

import com.leal.tasknote.TaskNoteMod;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = TaskNoteMod.MOD_ID)
@Config.LangKey("tasknote.config.title")
public class TaskNoteConfig {

    public static General general = new General();
    public static Appearance appearance = new Appearance();
    public static Hud hud = new Hud();

    public static class General {
        @Config.Comment("Read items inside Shulker Boxes and IItemHandler backpacks in inventory.")
        public boolean enableBackpackCounting = true;

        @Config.RangeInt(min = 1, max = 100)
        @Config.Comment("Interval in ticks between inventory item count scans.")
        public int inventoryScanIntervalTicks = 5;

        @Config.RangeInt(min = 1, max = 64)
        public int maxPages = 16;

        @Config.RangeInt(min = 1, max = 256)
        public int maxTasksPerPage = 64;

        @Config.RangeInt(min = 1, max = 128)
        public int maxSubtasksPerTask = 32;
    }

    public static class Appearance {
        @Config.Comment("Clipboard GUI theme: LIGHT or DARK.")
        public GuiTheme guiTheme = GuiTheme.LIGHT;

        @Config.RangeInt(min = 240, max = 520)
        @Config.Comment("Clipboard GUI width in scaled pixels.")
        public int boardWidth = 300;

        @Config.RangeInt(min = 190, max = 380)
        @Config.Comment("Clipboard GUI height in scaled pixels.")
        public int boardHeight = 224;
    }

    public static class Hud {
        public int hudX = 8;
        public int hudY = 8;

        @Config.RangeInt(min = 110, max = 380)
        @Config.Comment("Pinned HUD card width in local pixels.")
        public int hudWidth = 170;

        @Config.RangeDouble(min = 0.5, max = 2.0)
        public double hudScale = 1.0;

        @Config.RangeDouble(min = 0.1, max = 1.0)
        public double hudOpacity = 0.75;

        public boolean hudShowCompleted = false;

        @Config.RangeInt(min = 1, max = 30)
        public int hudMaxVisibleTasks = 8;

        public boolean hudInteractWithChat = true;
    }

    public enum GuiTheme {
        LIGHT,
        DARK
    }

    @Mod.EventBusSubscriber(modid = TaskNoteMod.MOD_ID)
    public static class EventHandler {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(TaskNoteMod.MOD_ID)) {
                ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
            }
        }
    }
}

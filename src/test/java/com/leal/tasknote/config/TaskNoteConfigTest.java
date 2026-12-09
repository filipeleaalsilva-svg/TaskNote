package com.leal.tasknote.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskNoteConfigTest {

    @Test
    void config_defaultsAreValid() {
        assertTrue(TaskNoteConfig.general.inventoryScanIntervalTicks >= 1);
        assertTrue(TaskNoteConfig.general.maxPages >= 1);
        assertTrue(TaskNoteConfig.general.maxTasksPerPage >= 1);
        assertTrue(TaskNoteConfig.general.maxSubtasksPerTask >= 1);
        assertEquals(TaskNoteConfig.GuiTheme.LIGHT, TaskNoteConfig.appearance.guiTheme);
    }

    @Test
    void config_hudScaleAndOpacityInRange() {
        assertTrue(TaskNoteConfig.hud.hudScale >= 0.5 && TaskNoteConfig.hud.hudScale <= 2.0);
        assertTrue(TaskNoteConfig.hud.hudOpacity >= 0.1 && TaskNoteConfig.hud.hudOpacity <= 1.0);
        assertTrue(TaskNoteConfig.hud.hudMaxVisibleTasks >= 1);
    }
}

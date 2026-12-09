package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipboardTextFormatTest {

    @Test
    void importAndExport_preservesTasksSubtasksAndCheckStates() {
        String pasted = "# Checklist\n"
            + "- [x] Build Smeltery\n"
            + "  - [x] Seared Bricks\n"
            + "  - [ ] Lava Tank\n"
            + "- [ ] Craft Jetpack\n"
            + "Plain line task\n";

        TaskPage page = new TaskPage("p1", "Tinkers");
        int added = ClipboardTextFormat.importTextToPage(page, pasted, 64, 32);

        assertEquals(5, added);
        assertEquals(3, page.getTasks().size());

        TaskEntry first = page.getTasks().get(0);
        assertEquals("Build Smeltery", first.getTitle());
        assertTrue(first.isChecked());
        assertEquals(2, first.getSubtasks().size());
        assertEquals("Seared Bricks", first.getSubtasks().get(0).getTitle());
        assertTrue(first.getSubtasks().get(0).isChecked());
        assertEquals("Lava Tank", first.getSubtasks().get(1).getTitle());
        assertFalse(first.getSubtasks().get(1).isChecked());

        assertEquals("Craft Jetpack", page.getTasks().get(1).getTitle());
        assertFalse(page.getTasks().get(1).isChecked());
        assertEquals("Plain line task", page.getTasks().get(2).getTitle());

        String exported = ClipboardTextFormat.exportPageToText(page);
        assertTrue(exported.contains("# Tinkers"));
        assertTrue(exported.contains("- [x] Build Smeltery"));
        assertTrue(exported.contains("  - [ ] Lava Tank"));
        assertTrue(exported.contains("- [ ] Plain line task"));
    }
}

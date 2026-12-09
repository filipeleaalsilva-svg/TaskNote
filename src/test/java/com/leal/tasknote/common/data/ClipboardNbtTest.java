package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipboardNbtTest {

    @Test
    void nbtRoundTrip_preservesPagesTasksAndSubtasks() {
        ClipboardData original = new ClipboardData();
        TaskPage page = original.addPage("Mekanism", ClipboardData.DEFAULT_MAX_PAGES);
        original.setActivePageId(page.getId());
        original.setPinnedPageId(page.getId());
        original.setHudPinned(true);
        original.setShowCompleted(false);
        original.setAccentColorIndex(3);
        original.setPaperStyle(2);
        original.setTextColorIndex(4);

        TaskPage deleted = new TaskPage("del-1", "Trash Backup");
        deleted.addTask(new TaskEntry("dt1", "Saved Task"), 10);
        original.setLastDeletedPage(deleted);

        TaskEntry parent = new TaskEntry("t1", "Metallurgic Infuser");
        parent.setMultiplier(2);
        parent.setAutoCheck(true);

        TaskEntry sub = new TaskEntry("s1", "Iron Ingot");
        sub.setRequiredCount(4);
        sub.setChecked(true);
        parent.addSubtask(sub, ClipboardData.DEFAULT_MAX_SUBTASKS);
        page.addTask(parent, ClipboardData.DEFAULT_MAX_TASKS);

        NBTTagCompound tag = ClipboardNbt.toNbt(original);
        ClipboardData restored = ClipboardNbt.fromNbt(tag);

        assertEquals(1, restored.getPages().size());
        assertEquals(page.getId(), restored.getPages().get(0).getId());
        assertEquals(page.getId(), restored.getActivePageId());
        assertEquals(page.getId(), restored.getPinnedPageId());
        assertEquals("Mekanism", restored.getPages().get(0).getTitle());
        assertTrue(restored.isHudPinned());
        assertFalse(restored.isShowCompleted());
        assertEquals(3, restored.getAccentColorIndex());
        assertEquals(2, restored.getPaperStyle());
        assertEquals(4, restored.getTextColorIndex());
        assertTrue(restored.hasDeletedPage());
        assertEquals("Trash Backup", restored.getLastDeletedPage().getTitle());
        assertEquals(1, restored.getLastDeletedPage().getTasks().size());

        TaskEntry restoredParent = restored.getPages().get(0).getTasks().get(0);
        assertEquals("Metallurgic Infuser", restoredParent.getTitle());
        assertEquals(2, restoredParent.getMultiplier());
        assertTrue(restoredParent.isAutoCheck());
        assertEquals(1, restoredParent.getSubtasks().size());
        assertEquals(4, restoredParent.getSubtasks().get(0).getRequiredCount());
        assertTrue(restoredParent.getSubtasks().get(0).isChecked());
    }

    @Test
    void nbtRead_handlesNullSafelyWithDefaultPage() {
        ClipboardData restored = ClipboardNbt.fromNbt(null);
        assertEquals(1, restored.getPages().size());
        assertEquals("Tasks", restored.getPages().get(0).getTitle());
    }

    @Test
    void nbtWrite_truncatesOverlongTitles() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 250; i++) {
            sb.append('A');
        }
        ClipboardData data = new ClipboardData();
        TaskPage page = data.addPage(sb.toString(), ClipboardData.DEFAULT_MAX_PAGES);
        assertEquals(ClipboardData.MAX_TITLE_LENGTH, page.getTitle().length());
    }
}

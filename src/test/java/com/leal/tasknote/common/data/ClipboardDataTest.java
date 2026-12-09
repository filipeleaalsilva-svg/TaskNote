package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipboardDataTest {

    @Test
    void addPage_enforcesMaxPagesLimit() {
        ClipboardData data = new ClipboardData();
        assertNotNull(data.addPage("P1", 2));
        assertNotNull(data.addPage("P2", 2));
        assertNull(data.addPage("P3", 2));
        assertEquals(2, data.getPages().size());
    }

    @Test
    void addTask_enforcesMaxTasksLimit() {
        TaskPage page = new TaskPage("p1", "Base");
        assertNotNull(page.addTask(new TaskEntry("t1", "A"), 1));
        assertNull(page.addTask(new TaskEntry("t2", "B"), 1));
        assertEquals(1, page.getTasks().size());
    }

    @Test
    void addSubtask_enforcesMaxSubtasksLimit() {
        TaskEntry parent = new TaskEntry("t1", "Craft Furnace");
        assertNotNull(parent.addSubtask(new TaskEntry("s1", "Cobblestone"), 1));
        assertNull(parent.addSubtask(new TaskEntry("s2", "Extra"), 1));
        assertEquals(1, parent.getSubtasks().size());
    }

    @Test
    void multiplier_scalesSubtaskRequiredCount() {
        TaskEntry sub = new TaskEntry("s1", "Cobblestone");
        sub.setRequiredCount(8);
        assertEquals(32, sub.getEffectiveRequiredCount(4));
    }

    @Test
    void clearCompleted_removesOnlyCheckedTasksAndSubtasks() {
        TaskPage page = new TaskPage("p1", "Base");
        TaskEntry done = new TaskEntry("t1", "Done");
        done.setChecked(true);

        TaskEntry open = new TaskEntry("t2", "Open");
        TaskEntry subDone = new TaskEntry("s1", "SubDone");
        subDone.setChecked(true);
        TaskEntry subOpen = new TaskEntry("s2", "SubOpen");
        open.addSubtask(subDone, 10);
        open.addSubtask(subOpen, 10);

        page.addTask(done, 10);
        page.addTask(open, 10);

        int removed = page.clearCompleted();
        assertEquals(2, removed);
        assertEquals(1, page.getTasks().size());
        assertEquals("t2", page.getTasks().get(0).getId());
        assertEquals(1, open.getSubtasks().size());
        assertTrue(!open.getSubtasks().get(0).isChecked());
    }

    @Test
    void removeAndRestorePage_recoversLastDeletedPageWithTasks() {
        ClipboardData data = new ClipboardData();
        TaskPage p1 = data.addPage("Main", 10);
        TaskPage p2 = data.addPage("Accidental Delete", 10);
        p2.addTask(new TaskEntry("t1", "Important Task"), 10);

        assertTrue(data.removePage(p2.getId()));
        assertEquals(1, data.getPages().size());
        assertTrue(data.hasDeletedPage());

        TaskPage restored = data.restoreLastDeletedPage(10);
        assertNotNull(restored);
        assertEquals(2, data.getPages().size());
        assertEquals("Accidental Delete", restored.getTitle());
        assertEquals(1, restored.getTasks().size());
        assertEquals(restored.getId(), data.getActivePageId());
        assertTrue(!data.hasDeletedPage());
    }
}

package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardViewHelper.VisibleRow;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipboardViewHelperTest {

    @Test
    void buildVisibleRows_respectsShowCompletedAndExpandedFlags() {
        TaskPage page = new TaskPage("p1", "Base");
        TaskEntry t1 = new TaskEntry("t1", "Build Quarry");
        t1.setMultiplier(3);
        TaskEntry s1 = new TaskEntry("s1", "Diamond Gear");
        s1.setRequiredCount(2);
        TaskEntry s2 = new TaskEntry("s2", "Iron Gear");
        s2.setChecked(true);
        t1.addSubtask(s1, 10);
        t1.addSubtask(s2, 10);

        TaskEntry t2 = new TaskEntry("t2", "Completed Parent");
        t2.setChecked(true);

        page.addTask(t1, 10);
        page.addTask(t2, 10);

        // showCompleted = true -> t1, s1, s2, t2 (4 rows)
        List<VisibleRow> all = ClipboardViewHelper.buildVisibleRows(page, true);
        assertEquals(4, all.size());
        assertEquals(6, all.get(1).getEffectiveRequiredCount());

        // showCompleted = false -> t1, s1 (2 rows)
        List<VisibleRow> openOnly = ClipboardViewHelper.buildVisibleRows(page, false);
        assertEquals(2, openOnly.size());
        assertEquals("t1", openOnly.get(0).getEntry().getId());
        assertEquals("s1", openOnly.get(1).getEntry().getId());

        // collapsed parent -> only t1 (1 row)
        t1.setExpanded(false);
        List<VisibleRow> collapsed = ClipboardViewHelper.buildVisibleRows(page, false);
        assertEquals(1, collapsed.size());
    }

    @Test
    void removeRow_removesSubtaskOrParentCleanly() {
        TaskPage page = new TaskPage("p1", "Base");
        TaskEntry parent = new TaskEntry("t1", "Parent");
        TaskEntry sub = new TaskEntry("s1", "Sub");
        parent.addSubtask(sub, 10);
        page.addTask(parent, 10);

        List<VisibleRow> rows = ClipboardViewHelper.buildVisibleRows(page, true);
        assertEquals(2, rows.size());

        assertTrue(ClipboardViewHelper.removeRow(page, rows.get(1)));
        assertEquals(0, parent.getSubtasks().size());
        assertEquals(1, page.getTasks().size());

        assertTrue(ClipboardViewHelper.removeRow(page, rows.get(0)));
        assertEquals(0, page.getTasks().size());
    }

    @Test
    void togglePinActivePage_switchesBetweenPagesAndUnpins() {
        ClipboardData data = new ClipboardData();
        TaskPage p1 = data.addPage("Page 1", 10);
        TaskPage p2 = data.addPage("Page 2", 10);
        data.setActivePageId(p1.getId());

        assertFalse(ClipboardViewHelper.isActivePagePinned(data));

        ClipboardViewHelper.togglePinActivePage(data);
        assertTrue(ClipboardViewHelper.isActivePagePinned(data));
        assertEquals(p1.getId(), data.getPinnedPageId());

        data.setActivePageId(p2.getId());
        assertFalse(ClipboardViewHelper.isActivePagePinned(data));
        ClipboardViewHelper.togglePinActivePage(data);
        assertTrue(ClipboardViewHelper.isActivePagePinned(data));
        assertEquals(p2.getId(), data.getPinnedPageId());

        ClipboardViewHelper.togglePinActivePage(data);
        assertFalse(data.isHudPinned());
        assertEquals("", data.getPinnedPageId());
    }
}

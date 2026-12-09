package com.leal.tasknote.common.network;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.util.ClipboardLocation;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CPacketToggleTaskTest {

    @Test
    void roundTrip_keepsTaskIdPageIdAndState() {
        CPacketToggleTask out = new CPacketToggleTask(
            new ClipboardLocation(ClipboardLocation.Source.OFF_HAND, -1),
            "page-abc",
            "task-xyz",
            true
        );

        ByteBuf buf = Unpooled.buffer();
        out.toBytes(buf);

        CPacketToggleTask in = new CPacketToggleTask();
        in.fromBytes(buf);

        assertEquals(ClipboardLocation.Source.OFF_HAND, in.getLocation().getSource());
        assertEquals(-1, in.getLocation().getSlotIndex());
        assertEquals("page-abc", in.getPageId());
        assertEquals("task-xyz", in.getTaskId());
        assertTrue(in.isChecked());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void applyTaskToggle_togglesOnlyTargetAndDisablesAutoCheck() {
        ClipboardData data = new ClipboardData();
        TaskPage page = data.addPage("P1", 10);
        TaskEntry parent = new TaskEntry("t1", "Parent");
        TaskEntry sub1 = new TaskEntry("s1", "Sub 1");
        sub1.setAutoCheck(true);
        TaskEntry sub2 = new TaskEntry("s2", "Sub 2");
        parent.addSubtask(sub1, 10);
        parent.addSubtask(sub2, 10);
        page.addTask(parent, 10);

        assertTrue(ClipboardViewHelper.applyTaskToggle(data, page.getId(), "s1", true));
        assertTrue(sub1.isChecked());
        assertFalse(sub1.isAutoCheck());
        assertFalse(parent.isChecked());
        assertFalse(sub2.isChecked());
    }

    @Test
    void applyTaskToggle_ignoresInvalidIds() {
        ClipboardData data = ClipboardData.createDefault();
        String validPageId = data.getPages().get(0).getId();

        assertFalse(ClipboardViewHelper.applyTaskToggle(data, "wrong-page", "t1", true));
        assertFalse(ClipboardViewHelper.applyTaskToggle(data, validPageId, "missing-task", true));
    }
}

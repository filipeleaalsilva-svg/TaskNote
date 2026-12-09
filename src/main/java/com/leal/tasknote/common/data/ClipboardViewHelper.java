package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logica pura de visualizacao e manipulacao da UI da prancheta,
 * mantida fora de GuiScreen para permitir testes unitarios rapidos.
 */
public final class ClipboardViewHelper {

    private ClipboardViewHelper() {
    }

    public static final class VisibleRow {
        private final TaskEntry entry;
        private final TaskEntry parent;
        private final int depth;

        public VisibleRow(TaskEntry entry, TaskEntry parent, int depth) {
            this.entry = entry;
            this.parent = parent;
            this.depth = depth;
        }

        public TaskEntry getEntry() {
            return entry;
        }

        public TaskEntry getParent() {
            return parent;
        }

        public int getDepth() {
            return depth;
        }

        public boolean isSubtask() {
            return depth > 0 && parent != null;
        }

        public int getEffectiveRequiredCount() {
            int mult = (parent != null) ? parent.getMultiplier() : entry.getMultiplier();
            return entry.getEffectiveRequiredCount(mult);
        }

        public boolean isEffectivelyChecked(int availableCount) {
            int req = getEffectiveRequiredCount();
            if (entry.isAutoCheck() && req > 0 && !entry.getItemSerializedNbt().isEmpty()) {
                return availableCount >= req;
            }
            return entry.isChecked();
        }
    }

    public static List<VisibleRow> buildVisibleRows(TaskPage page, boolean showCompleted) {
        return buildVisibleRows(page, showCompleted, null);
    }

    public static List<VisibleRow> buildVisibleRows(TaskPage page, boolean showCompleted, com.leal.tasknote.common.util.InventoryCounter.Snapshot snapshot) {
        if (page == null) {
            return Collections.emptyList();
        }
        List<VisibleRow> rows = new ArrayList<VisibleRow>();
        for (TaskEntry task : page.getTasks()) {
            VisibleRow parentRow = new VisibleRow(task, null, 0);
            int parentAvail = (snapshot != null && !task.getItemSerializedNbt().isEmpty())
                ? snapshot.countMatching(task.getItemSerializedNbt())
                : 0;
            if (!showCompleted && parentRow.isEffectivelyChecked(parentAvail)) {
                continue;
            }
            rows.add(parentRow);
            if (task.isExpanded()) {
                for (TaskEntry sub : task.getSubtasks()) {
                    VisibleRow subRow = new VisibleRow(sub, task, 1);
                    int subAvail = (snapshot != null && !sub.getItemSerializedNbt().isEmpty())
                        ? snapshot.countMatching(sub.getItemSerializedNbt())
                        : 0;
                    if (!showCompleted && subRow.isEffectivelyChecked(subAvail)) {
                        continue;
                    }
                    rows.add(subRow);
                }
            }
        }
        return rows;
    }

    public static boolean removeRow(TaskPage page, VisibleRow row) {
        if (page == null || row == null) {
            return false;
        }
        if (row.isSubtask()) {
            return row.getParent().removeSubtask(row.getEntry().getId());
        }
        return page.removeTask(row.getEntry().getId());
    }

    public static boolean isActivePagePinned(ClipboardData data) {
        if (data == null || !data.isHudPinned()) {
            return false;
        }
        TaskPage active = data.getActivePage();
        return active != null && active.getId().equals(data.getPinnedPageId());
    }

    public static void togglePinActivePage(ClipboardData data) {
        if (data == null) {
            return;
        }
        TaskPage active = data.getActivePage();
        if (active == null) {
            data.setHudPinned(false);
            data.setPinnedPageId("");
            return;
        }
        if (data.isHudPinned() && active.getId().equals(data.getPinnedPageId())) {
            data.setHudPinned(false);
            data.setPinnedPageId("");
        } else {
            data.setPinnedPageId(active.getId());
            data.setHudPinned(true);
        }
    }

    /**
     * Aplica toggle manual em uma tarefa ou subtarefa pelo ID dentro da pagina informada.
     * Desativa AutoCheck na entrada alvo para respeitar a escolha manual do jogador.
     */
    public static boolean applyTaskToggle(ClipboardData data, String pageId, String taskId, boolean checked) {
        if (data == null || pageId == null || taskId == null || taskId.isEmpty()) {
            return false;
        }
        TaskPage page = data.findPage(pageId);
        if (page == null) {
            return false;
        }
        for (TaskEntry task : page.getTasks()) {
            if (task.getId().equals(taskId)) {
                task.setAutoCheck(false);
                task.setChecked(checked);
                return true;
            }
            for (TaskEntry sub : task.getSubtasks()) {
                if (sub.getId().equals(taskId)) {
                    sub.setAutoCheck(false);
                    sub.setChecked(checked);
                    return true;
                }
            }
        }
        return false;
    }
}

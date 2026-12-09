package com.leal.tasknote.common.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Modelo de dados puro (independente do Minecraft) para a prancheta.
 * Permite testes unitarios rapidos sem bootstrap do jogo.
 */
public class ClipboardData {

    public static final int CURRENT_VERSION = 1;
    public static final int DEFAULT_MAX_PAGES = 16;
    public static final int DEFAULT_MAX_TASKS = 64;
    public static final int DEFAULT_MAX_SUBTASKS = 32;
    public static final int MAX_TITLE_LENGTH = 180;
    public static final int MAX_PAGE_TITLE_LENGTH = 48;

    private int version = CURRENT_VERSION;
    private String activePageId = "";
    private String pinnedPageId = "";
    private boolean hudPinned = false;
    private boolean showCompleted = true;
    private int accentColorIndex = 0;
    private int paperStyle = 0;
    private int textColorIndex = 0;
    private TaskPage lastDeletedPage = null;
    private final List<TaskPage> pages = new ArrayList<TaskPage>();

    public ClipboardData() {
    }

    public static ClipboardData createDefault() {
        ClipboardData data = new ClipboardData();
        TaskPage defaultPage = new TaskPage(UUID.randomUUID().toString(), "Tasks");
        data.pages.add(defaultPage);
        data.activePageId = defaultPage.getId();
        return data;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public String getActivePageId() {
        return activePageId;
    }

    public void setActivePageId(String activePageId) {
        this.activePageId = activePageId != null ? activePageId : "";
    }

    public String getPinnedPageId() {
        return pinnedPageId;
    }

    public void setPinnedPageId(String pinnedPageId) {
        this.pinnedPageId = pinnedPageId != null ? pinnedPageId : "";
    }

    public boolean isHudPinned() {
        return hudPinned;
    }

    public void setHudPinned(boolean hudPinned) {
        this.hudPinned = hudPinned;
    }

    public boolean isShowCompleted() {
        return showCompleted;
    }

    public void setShowCompleted(boolean showCompleted) {
        this.showCompleted = showCompleted;
    }

    public int getAccentColorIndex() {
        return accentColorIndex;
    }

    public void setAccentColorIndex(int accentColorIndex) {
        this.accentColorIndex = ClipboardPalette.clampAccent(accentColorIndex);
    }

    public int getPaperStyle() {
        return paperStyle;
    }

    public void setPaperStyle(int paperStyle) {
        this.paperStyle = ClipboardPalette.clampPaperStyle(paperStyle);
    }

    public int getTextColorIndex() {
        return textColorIndex;
    }

    public void setTextColorIndex(int textColorIndex) {
        this.textColorIndex = ClipboardPalette.clampTextColor(textColorIndex);
    }

    public TaskPage getLastDeletedPage() {
        return lastDeletedPage;
    }

    public void setLastDeletedPage(TaskPage lastDeletedPage) {
        this.lastDeletedPage = lastDeletedPage;
    }

    public boolean hasDeletedPage() {
        return lastDeletedPage != null;
    }

    public TaskPage restoreLastDeletedPage(int maxPages) {
        if (lastDeletedPage == null || pages.size() >= maxPages) {
            return null;
        }
        TaskPage toRestore = lastDeletedPage;
        // Evita colisao caso exista pagina com mesmo ID
        if (findPage(toRestore.getId()) != null) {
            TaskPage cloned = new TaskPage(UUID.randomUUID().toString(), toRestore.getTitle());
            for (TaskEntry t : toRestore.getTasks()) {
                cloned.addTask(t, DEFAULT_MAX_TASKS);
            }
            toRestore = cloned;
        }
        pages.add(toRestore);
        activePageId = toRestore.getId();
        lastDeletedPage = null;
        return toRestore;
    }

    public List<TaskPage> getPages() {
        return Collections.unmodifiableList(pages);
    }

    public TaskPage addPage(String title, int maxPages) {
        return addPage(new TaskPage(UUID.randomUUID().toString(), truncateTitle(title)), maxPages);
    }

    public TaskPage addPage(TaskPage page, int maxPages) {
        if (page == null || pages.size() >= maxPages) {
            return null;
        }
        pages.add(page);
        if (activePageId.isEmpty()) {
            activePageId = page.getId();
        }
        return page;
    }

    public boolean removePage(String pageId) {
        Iterator<TaskPage> it = pages.iterator();
        while (it.hasNext()) {
            TaskPage page = it.next();
            if (page.getId().equals(pageId)) {
                this.lastDeletedPage = page;
                it.remove();
                if (activePageId.equals(pageId)) {
                    activePageId = pages.isEmpty() ? "" : pages.get(0).getId();
                }
                if (pinnedPageId.equals(pageId)) {
                    pinnedPageId = "";
                    hudPinned = false;
                }
                return true;
            }
        }
        return false;
    }

    public TaskPage findPage(String pageId) {
        for (TaskPage page : pages) {
            if (page.getId().equals(pageId)) {
                return page;
            }
        }
        return null;
    }

    public TaskPage getActivePage() {
        TaskPage found = findPage(activePageId);
        if (found != null) {
            return found;
        }
        return pages.isEmpty() ? null : pages.get(0);
    }

    public static String truncateTitle(String title) {
        if (title == null) {
            return "";
        }
        String trimmed = title.trim();
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            return trimmed.substring(0, MAX_TITLE_LENGTH);
        }
        return trimmed;
    }

    public static class TaskPage {
        private final String id;
        private String title;
        private final List<TaskEntry> tasks = new ArrayList<TaskEntry>();

        public TaskPage(String id, String title) {
            this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
            this.title = truncateTitle(title);
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = truncateTitle(title);
        }

        public List<TaskEntry> getTasks() {
            return Collections.unmodifiableList(tasks);
        }

        public TaskEntry addTask(TaskEntry entry, int maxTasks) {
            if (entry == null || tasks.size() >= maxTasks) {
                return null;
            }
            tasks.add(entry);
            return entry;
        }

        public boolean removeTask(String taskId) {
            Iterator<TaskEntry> it = tasks.iterator();
            while (it.hasNext()) {
                if (it.next().getId().equals(taskId)) {
                    it.remove();
                    return true;
                }
            }
            return false;
        }

        public int clearCompleted() {
            int removed = 0;
            Iterator<TaskEntry> it = tasks.iterator();
            while (it.hasNext()) {
                TaskEntry task = it.next();
                if (task.isChecked()) {
                    it.remove();
                    removed++;
                } else {
                    removed += task.clearCompletedSubtasks();
                }
            }
            return removed;
        }
    }

    public static class TaskEntry {
        private final String id;
        private String title;
        private boolean checked = false;
        private boolean autoCheck = false;
        private boolean expanded = true;
        private int multiplier = 1;
        private int requiredCount = 0;
        private String itemSerializedNbt = "";
        private final List<TaskEntry> subtasks = new ArrayList<TaskEntry>();

        public TaskEntry(String id, String title) {
            this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
            this.title = truncateTitle(title);
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = truncateTitle(title);
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean checked) {
            this.checked = checked;
        }

        public boolean isAutoCheck() {
            return autoCheck;
        }

        public void setAutoCheck(boolean autoCheck) {
            this.autoCheck = autoCheck;
        }

        public boolean isExpanded() {
            return expanded;
        }

        public void setExpanded(boolean expanded) {
            this.expanded = expanded;
        }

        public int getMultiplier() {
            return multiplier;
        }

        public void setMultiplier(int multiplier) {
            this.multiplier = Math.max(1, multiplier);
        }

        public int getRequiredCount() {
            return requiredCount;
        }

        public void setRequiredCount(int requiredCount) {
            this.requiredCount = Math.max(0, requiredCount);
        }

        public int getEffectiveRequiredCount(int parentMultiplier) {
            return requiredCount * Math.max(1, parentMultiplier);
        }

        public String getItemSerializedNbt() {
            return itemSerializedNbt;
        }

        public void setItemSerializedNbt(String itemSerializedNbt) {
            this.itemSerializedNbt = itemSerializedNbt != null ? itemSerializedNbt : "";
        }

        public List<TaskEntry> getSubtasks() {
            return Collections.unmodifiableList(subtasks);
        }

        public TaskEntry addSubtask(TaskEntry subtask, int maxSubtasks) {
            if (subtask == null || subtasks.size() >= maxSubtasks) {
                return null;
            }
            subtasks.add(subtask);
            return subtask;
        }

        public boolean removeSubtask(String subtaskId) {
            Iterator<TaskEntry> it = subtasks.iterator();
            while (it.hasNext()) {
                if (it.next().getId().equals(subtaskId)) {
                    it.remove();
                    return true;
                }
            }
            return false;
        }

        public int clearCompletedSubtasks() {
            int removed = 0;
            Iterator<TaskEntry> it = subtasks.iterator();
            while (it.hasNext()) {
                if (it.next().isChecked()) {
                    it.remove();
                    removed++;
                }
            }
            return removed;
        }
    }
}

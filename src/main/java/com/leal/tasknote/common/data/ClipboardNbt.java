package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

public final class ClipboardNbt {

    public static final String ROOT_KEY = "TaskNoteData";

    private ClipboardNbt() {
    }

    public static ClipboardData read(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound()) {
            return ClipboardData.createDefault();
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(ROOT_KEY, Constants.NBT.TAG_COMPOUND)) {
            return ClipboardData.createDefault();
        }
        return fromNbt(root.getCompoundTag(ROOT_KEY));
    }

    public static void write(ItemStack stack, ClipboardData data) {
        if (stack.isEmpty()) {
            return;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
        }
        root.setTag(ROOT_KEY, toNbt(data));
        stack.setTagCompound(root);
    }

    public static NBTTagCompound toNbt(ClipboardData data) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Version", data.getVersion());
        tag.setString("ActivePageId", data.getActivePageId());
        tag.setString("PinnedPageId", data.getPinnedPageId());
        tag.setBoolean("HudPinned", data.isHudPinned());
        tag.setBoolean("ShowCompleted", data.isShowCompleted());
        tag.setInteger("AccentColor", data.getAccentColorIndex());
        tag.setInteger("PaperStyle", data.getPaperStyle());
        tag.setInteger("TextColor", data.getTextColorIndex());
        if (data.getLastDeletedPage() != null) {
            tag.setTag("LastDeletedPage", pageToNbt(data.getLastDeletedPage()));
        }

        NBTTagList pagesList = new NBTTagList();
        for (TaskPage page : data.getPages()) {
            pagesList.appendTag(pageToNbt(page));
        }
        tag.setTag("Pages", pagesList);
        return tag;
    }

    private static NBTTagCompound pageToNbt(TaskPage page) {
        NBTTagCompound pageTag = new NBTTagCompound();
        pageTag.setString("Id", page.getId());
        pageTag.setString("Title", page.getTitle());

        NBTTagList tasksList = new NBTTagList();
        for (TaskEntry task : page.getTasks()) {
            tasksList.appendTag(taskToNbt(task));
        }
        pageTag.setTag("Tasks", tasksList);
        return pageTag;
    }

    public static ClipboardData fromNbt(NBTTagCompound tag) {
        ClipboardData data = new ClipboardData();
        if (tag == null) {
            return ClipboardData.createDefault();
        }
        data.setVersion(tag.hasKey("Version") ? tag.getInteger("Version") : ClipboardData.CURRENT_VERSION);
        data.setActivePageId(tag.getString("ActivePageId"));
        data.setPinnedPageId(tag.getString("PinnedPageId"));
        data.setHudPinned(tag.getBoolean("HudPinned"));
        data.setShowCompleted(!tag.hasKey("ShowCompleted") || tag.getBoolean("ShowCompleted"));
        data.setAccentColorIndex(tag.getInteger("AccentColor"));
        data.setPaperStyle(tag.getInteger("PaperStyle"));
        data.setTextColorIndex(tag.getInteger("TextColor"));
        if (tag.hasKey("LastDeletedPage", Constants.NBT.TAG_COMPOUND)) {
            data.setLastDeletedPage(pageFromNbt(tag.getCompoundTag("LastDeletedPage")));
        }

        NBTTagList pagesList = tag.getTagList("Pages", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < pagesList.tagCount(); i++) {
            TaskPage page = data.addPage(pageFromNbt(pagesList.getCompoundTagAt(i)), ClipboardData.DEFAULT_MAX_PAGES);
            if (page == null) {
                break;
            }
        }

        if (data.getPages().isEmpty()) {
            return ClipboardData.createDefault();
        }
        return data;
    }

    private static TaskPage pageFromNbt(NBTTagCompound pageTag) {
        TaskPage page = new TaskPage(pageTag.getString("Id"), pageTag.getString("Title"));
        NBTTagList tasksList = pageTag.getTagList("Tasks", Constants.NBT.TAG_COMPOUND);
        for (int j = 0; j < tasksList.tagCount(); j++) {
            TaskEntry task = taskFromNbt(tasksList.getCompoundTagAt(j), true);
            page.addTask(task, ClipboardData.DEFAULT_MAX_TASKS);
        }
        return page;
    }

    private static NBTTagCompound taskToNbt(TaskEntry task) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Id", task.getId());
        tag.setString("Title", task.getTitle());
        tag.setBoolean("Checked", task.isChecked());
        tag.setBoolean("AutoCheck", task.isAutoCheck());
        tag.setBoolean("Expanded", task.isExpanded());
        tag.setInteger("Multiplier", task.getMultiplier());
        tag.setInteger("RequiredCount", task.getRequiredCount());
        if (!task.getItemSerializedNbt().isEmpty()) {
            tag.setString("Item", task.getItemSerializedNbt());
        }

        NBTTagList subtasksList = new NBTTagList();
        for (TaskEntry sub : task.getSubtasks()) {
            subtasksList.appendTag(taskToNbt(sub));
        }
        tag.setTag("Subtasks", subtasksList);
        return tag;
    }

    private static TaskEntry taskFromNbt(NBTTagCompound tag, boolean allowSubtasks) {
        TaskEntry entry = new TaskEntry(tag.getString("Id"), tag.getString("Title"));
        entry.setChecked(tag.getBoolean("Checked"));
        entry.setAutoCheck(tag.getBoolean("AutoCheck"));
        entry.setExpanded(!tag.hasKey("Expanded") || tag.getBoolean("Expanded"));
        entry.setMultiplier(tag.hasKey("Multiplier") ? tag.getInteger("Multiplier") : 1);
        entry.setRequiredCount(tag.getInteger("RequiredCount"));
        if (tag.hasKey("Item", Constants.NBT.TAG_STRING)) {
            entry.setItemSerializedNbt(tag.getString("Item"));
        }

        if (allowSubtasks && tag.hasKey("Subtasks", Constants.NBT.TAG_LIST)) {
            NBTTagList subtasksList = tag.getTagList("Subtasks", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < subtasksList.tagCount(); i++) {
                entry.addSubtask(taskFromNbt(subtasksList.getCompoundTagAt(i), false), ClipboardData.DEFAULT_MAX_SUBTASKS);
            }
        }
        return entry;
    }

    public static ItemStack deserializeItem(String serializedNbt) {
        if (serializedNbt == null || serializedNbt.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try {
            return new ItemStack(JsonToNBT.getTagFromJson(serializedNbt));
        } catch (NBTException e) {
            return ItemStack.EMPTY;
        }
    }

    public static String serializeItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        return stack.writeToNBT(new NBTTagCompound()).toString();
    }
}

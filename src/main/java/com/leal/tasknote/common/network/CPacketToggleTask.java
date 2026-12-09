package com.leal.tasknote.common.network;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class CPacketToggleTask implements IMessage {

    private ClipboardLocation location;
    private String pageId;
    private String taskId;
    private boolean checked;

    public CPacketToggleTask() {
    }

    public CPacketToggleTask(ClipboardLocation location, String pageId, String taskId, boolean checked) {
        this.location = location;
        this.pageId = pageId != null ? pageId : "";
        this.taskId = taskId != null ? taskId : "";
        this.checked = checked;
    }

    public ClipboardLocation getLocation() {
        return location;
    }

    public String getPageId() {
        return pageId;
    }

    public String getTaskId() {
        return taskId;
    }

    public boolean isChecked() {
        return checked;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.location = ClipboardLocation.fromBytes(buf);
        this.pageId = ByteBufUtils.readUTF8String(buf);
        this.taskId = ByteBufUtils.readUTF8String(buf);
        this.checked = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        this.location.toBytes(buf);
        ByteBufUtils.writeUTF8String(buf, this.pageId);
        ByteBufUtils.writeUTF8String(buf, this.taskId);
        buf.writeBoolean(this.checked);
    }

    public static class Handler implements IMessageHandler<CPacketToggleTask, IMessage> {
        @Override
        public IMessage onMessage(final CPacketToggleTask message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    ItemStack stack = ClipboardLocator.resolve(player, message.location);
                    if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                        ClipboardData data = ClipboardNbt.read(stack);
                        if (ClipboardViewHelper.applyTaskToggle(data, message.pageId, message.taskId, message.checked)) {
                            ClipboardNbt.write(stack, data);
                            ClipboardLocator.markDirty(player, message.location);
                        }
                    }
                }
            });
            return null;
        }
    }
}

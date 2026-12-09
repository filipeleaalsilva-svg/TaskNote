package com.leal.tasknote.common.network;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.common.util.ClipboardLocation;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class CPacketSyncClipboard implements IMessage {

    private ClipboardLocation location;
    private NBTTagCompound dataTag;

    public CPacketSyncClipboard() {
    }

    public CPacketSyncClipboard(ClipboardLocation location, NBTTagCompound dataTag) {
        this.location = location;
        this.dataTag = dataTag;
    }

    public ClipboardLocation getLocation() {
        return location;
    }

    public NBTTagCompound getDataTag() {
        return dataTag;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.location = ClipboardLocation.fromBytes(buf);
        this.dataTag = ByteBufUtils.readTag(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        this.location.toBytes(buf);
        ByteBufUtils.writeTag(buf, this.dataTag);
    }

    public static class Handler implements IMessageHandler<CPacketSyncClipboard, IMessage> {
        @Override
        public IMessage onMessage(final CPacketSyncClipboard message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    ItemStack stack = ClipboardLocator.resolve(player, message.location);
                    if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                        ClipboardData sanitized = ClipboardNbt.fromNbt(message.dataTag);
                        ClipboardNbt.write(stack, sanitized);
                        ClipboardLocator.markDirty(player, message.location);
                    }
                }
            });
            return null;
        }
    }
}

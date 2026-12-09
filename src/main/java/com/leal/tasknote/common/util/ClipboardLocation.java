package com.leal.tasknote.common.util;

import io.netty.buffer.ByteBuf;

public class ClipboardLocation {

    public enum Source {
        MAIN_HAND,
        OFF_HAND,
        INVENTORY_SLOT,
        BAUBLES_SLOT
    }

    private final Source source;
    private final int slotIndex;

    public ClipboardLocation(Source source, int slotIndex) {
        this.source = source != null ? source : Source.MAIN_HAND;
        this.slotIndex = slotIndex;
    }

    public Source getSource() {
        return source;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public void toBytes(ByteBuf buf) {
        buf.writeByte(source.ordinal());
        buf.writeInt(slotIndex);
    }

    public static ClipboardLocation fromBytes(ByteBuf buf) {
        int ordinal = buf.readByte();
        Source[] values = Source.values();
        Source resolved = (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : Source.MAIN_HAND;
        int slot = buf.readInt();
        return new ClipboardLocation(resolved, slot);
    }
}

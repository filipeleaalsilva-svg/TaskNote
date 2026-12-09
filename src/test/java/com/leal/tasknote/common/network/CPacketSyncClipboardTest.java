package com.leal.tasknote.common.network;

import com.leal.tasknote.common.util.ClipboardLocation;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CPacketSyncClipboardTest {

    @Test
    void roundTrip_keepsLocationAndNbtPayload() {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setString("ActivePageId", "page-123");
        payload.setBoolean("HudPinned", true);

        CPacketSyncClipboard out = new CPacketSyncClipboard(
            new ClipboardLocation(ClipboardLocation.Source.INVENTORY_SLOT, 5),
            payload
        );

        ByteBuf buf = Unpooled.buffer();
        out.toBytes(buf);

        CPacketSyncClipboard in = new CPacketSyncClipboard();
        in.fromBytes(buf);

        assertEquals(ClipboardLocation.Source.INVENTORY_SLOT, in.getLocation().getSource());
        assertEquals(5, in.getLocation().getSlotIndex());
        assertNotNull(in.getDataTag());
        assertEquals("page-123", in.getDataTag().getString("ActivePageId"));
        assertEquals(0, buf.readableBytes());
    }
}

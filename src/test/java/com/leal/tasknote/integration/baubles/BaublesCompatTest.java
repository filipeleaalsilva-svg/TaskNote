package com.leal.tasknote.integration.baubles;

import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.common.util.ClipboardLocator.Candidate;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BaublesCompatTest {

    @Test
    void mod_handlesAbsentBaublesWithoutLoadingOptionalClasses() {
        assertFalse(BaublesCompat.isLoaded());
        assertNull(BaublesCompat.createClipboardCapabilityProvider());
        assertEquals(0, BaublesCompat.getSlotCount(null));
        BaublesCompat.markSlotDirty(null, 0);
    }

    @Test
    void baublesLocation_roundTripsSlotAndSelectsBeforeMainInventory() {
        ClipboardLocation out = new ClipboardLocation(ClipboardLocation.Source.BAUBLES_SLOT, 3);
        ByteBuf buf = Unpooled.buffer();
        out.toBytes(buf);

        ClipboardLocation in = ClipboardLocation.fromBytes(buf);
        assertEquals(ClipboardLocation.Source.BAUBLES_SLOT, in.getSource());
        assertEquals(3, in.getSlotIndex());
        assertEquals(0, buf.readableBytes());

        List<Candidate> ordered = Arrays.asList(
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.BAUBLES_SLOT, 2), true),
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.INVENTORY_SLOT, 0), true)
        );
        ClipboardLocation selected = ClipboardLocator.selectFirstPinned(ordered);
        assertNotNull(selected);
        assertEquals(ClipboardLocation.Source.BAUBLES_SLOT, selected.getSource());
        assertEquals(2, selected.getSlotIndex());
    }
}

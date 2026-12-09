package com.leal.tasknote.common.util;

import com.leal.tasknote.common.util.ClipboardLocator.Candidate;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClipboardLocatorTest {

    @Test
    void locator_prefersMainHandOverOffhandAndInventory() {
        List<Candidate> ordered = Arrays.asList(
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1), false),
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.OFF_HAND, -1), true),
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.INVENTORY_SLOT, 2), true)
        );

        ClipboardLocation first = ClipboardLocator.selectFirst(ordered);
        assertNotNull(first);
        assertEquals(ClipboardLocation.Source.MAIN_HAND, first.getSource());
    }

    @Test
    void locator_findsPinnedClipboardByPriority() {
        List<Candidate> ordered = Arrays.asList(
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1), false),
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.OFF_HAND, -1), true),
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.INVENTORY_SLOT, 0), true)
        );

        ClipboardLocation pinned = ClipboardLocator.selectFirstPinned(ordered);
        assertNotNull(pinned);
        assertEquals(ClipboardLocation.Source.OFF_HAND, pinned.getSource());
    }

    @Test
    void locator_returnsNullWhenAbsent() {
        assertNull(ClipboardLocator.selectFirst(Collections.<Candidate>emptyList()));
        assertNull(ClipboardLocator.selectFirstPinned(Collections.singletonList(
            new Candidate(new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1), false)
        )));
    }
}

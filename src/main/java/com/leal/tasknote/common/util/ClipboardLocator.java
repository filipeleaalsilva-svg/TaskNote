package com.leal.tasknote.common.util;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.integration.baubles.BaublesCompat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

import java.util.ArrayList;
import java.util.List;

public final class ClipboardLocator {

    private ClipboardLocator() {
    }

    /**
     * Candidato desacoplado para selecao prioritaria (testavel sem EntityPlayer).
     */
    public static final class Candidate {
        private final ClipboardLocation location;
        private final boolean pinnedWithValidPage;

        public Candidate(ClipboardLocation location, boolean pinnedWithValidPage) {
            this.location = location;
            this.pinnedWithValidPage = pinnedWithValidPage;
        }

        public ClipboardLocation getLocation() {
            return location;
        }

        public boolean isPinnedWithValidPage() {
            return pinnedWithValidPage;
        }
    }

    public static ClipboardLocation selectFirst(List<Candidate> orderedCandidates) {
        if (orderedCandidates == null || orderedCandidates.isEmpty()) {
            return null;
        }
        return orderedCandidates.get(0).getLocation();
    }

    public static ClipboardLocation selectFirstPinned(List<Candidate> orderedCandidates) {
        if (orderedCandidates == null) {
            return null;
        }
        for (Candidate candidate : orderedCandidates) {
            if (candidate.isPinnedWithValidPage()) {
                return candidate.getLocation();
            }
        }
        return null;
    }

    public static ItemStack resolve(EntityPlayer player, ClipboardLocation location) {
        if (player == null || location == null) {
            return ItemStack.EMPTY;
        }
        switch (location.getSource()) {
            case MAIN_HAND:
                return player.getHeldItem(EnumHand.MAIN_HAND);
            case OFF_HAND:
                return player.getHeldItem(EnumHand.OFF_HAND);
            case INVENTORY_SLOT:
                int slot = location.getSlotIndex();
                if (slot >= 0 && slot < player.inventory.mainInventory.size()) {
                    return player.inventory.mainInventory.get(slot);
                }
                return ItemStack.EMPTY;
            case BAUBLES_SLOT:
                return BaublesCompat.getStackInSlot(player, location.getSlotIndex());
            default:
                return ItemStack.EMPTY;
        }
    }

    public static void markDirty(EntityPlayer player, ClipboardLocation location) {
        if (player == null) {
            return;
        }
        player.inventory.markDirty();
        if (location != null && location.getSource() == ClipboardLocation.Source.BAUBLES_SLOT) {
            BaublesCompat.markSlotDirty(player, location.getSlotIndex());
        }
    }

    public static ClipboardLocation findFirst(EntityPlayer player) {
        return selectFirst(collectCandidates(player));
    }

    public static ClipboardLocation findFirstPinned(EntityPlayer player) {
        return selectFirstPinned(collectCandidates(player));
    }

    private static List<Candidate> collectCandidates(EntityPlayer player) {
        List<Candidate> list = new ArrayList<Candidate>();
        if (player == null) {
            return list;
        }

        ItemStack main = player.getHeldItemMainhand();
        if (main.getItem() instanceof ItemClipboard) {
            list.add(toCandidate(new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1), main));
        }

        ItemStack off = player.getHeldItemOffhand();
        if (off.getItem() instanceof ItemClipboard) {
            list.add(toCandidate(new ClipboardLocation(ClipboardLocation.Source.OFF_HAND, -1), off));
        }

        int baubleSlots = BaublesCompat.getSlotCount(player);
        for (int b = 0; b < baubleSlots; b++) {
            ItemStack baubleStack = BaublesCompat.getStackInSlot(player, b);
            if (!baubleStack.isEmpty() && baubleStack.getItem() instanceof ItemClipboard) {
                list.add(toCandidate(new ClipboardLocation(ClipboardLocation.Source.BAUBLES_SLOT, b), baubleStack));
            }
        }

        int heldSlot = player.inventory.currentItem;
        for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
            if (i == heldSlot) {
                continue; // ja verificado em MAIN_HAND
            }
            ItemStack stack = player.inventory.mainInventory.get(i);
            if (stack.getItem() instanceof ItemClipboard) {
                list.add(toCandidate(new ClipboardLocation(ClipboardLocation.Source.INVENTORY_SLOT, i), stack));
            }
        }
        return list;
    }

    private static Candidate toCandidate(ClipboardLocation location, ItemStack stack) {
        ClipboardData data = ClipboardNbt.read(stack);
        boolean validPin = data.isHudPinned() && data.findPage(data.getPinnedPageId()) != null;
        return new Candidate(location, validPin);
    }
}

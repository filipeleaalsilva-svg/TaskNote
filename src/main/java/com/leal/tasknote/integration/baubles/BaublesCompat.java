package com.leal.tasknote.integration.baubles;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.common.Loader;

/**
 * Ponte segura para integracao opcional com o mod Baubles.
 * Nao importa nenhuma classe baubles.api.* para funcionar sem o Baubles instalado
 * e em testes unitarios JUnit.
 */
public final class BaublesCompat {

    public static final String MOD_ID = "baubles";

    private BaublesCompat() {
    }

    public static boolean isLoaded() {
        try {
            return Loader.isModLoaded(MOD_ID);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static ICapabilityProvider createClipboardCapabilityProvider() {
        if (!isLoaded()) {
            return null;
        }
        return BaublesInternal.createTrinketProvider();
    }

    public static int getSlotCount(EntityPlayer player) {
        if (!isLoaded() || player == null) {
            return 0;
        }
        return BaublesInternal.getSlotCount(player);
    }

    public static ItemStack getStackInSlot(EntityPlayer player, int slot) {
        if (!isLoaded() || player == null) {
            return ItemStack.EMPTY;
        }
        return BaublesInternal.getStackInSlot(player, slot);
    }

    public static void markSlotDirty(EntityPlayer player, int slot) {
        if (isLoaded() && player != null) {
            BaublesInternal.markSlotDirty(player, slot);
        }
    }
}

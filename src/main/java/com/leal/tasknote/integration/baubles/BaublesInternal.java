package com.leal.tasknote.integration.baubles;

import baubles.api.BaubleType;
import baubles.api.BaublesApi;
import baubles.api.IBauble;
import baubles.api.cap.BaublesCapabilities;
import baubles.api.cap.IBaublesItemHandler;
import baubles.api.render.IRenderBauble;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Isola todas as referencias diretas a baubles.api.*.
 * So deve ser carregada quando Loader.isModLoaded("baubles") for verdadeiro.
 */
final class BaublesInternal {

    private static final class ClipboardBauble implements IBauble, IRenderBauble {
        @Override
        public BaubleType getBaubleType(ItemStack itemstack) {
            return BaubleType.TRINKET;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void onPlayerBaubleRender(ItemStack stack, EntityPlayer player, RenderType type, float partialTicks) {
            if (type == RenderType.BODY) {
                BaublesRenderHelper.renderClipboardOnWaist(stack, player);
            }
        }
    }

    private static final IBauble CLIPBOARD_BAUBLE = new ClipboardBauble();

    private BaublesInternal() {
    }

    static ICapabilityProvider createTrinketProvider() {
        return new ICapabilityProvider() {
            @Override
            public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
                return capability == BaublesCapabilities.CAPABILITY_ITEM_BAUBLE;
            }

            @Nullable
            @Override
            @SuppressWarnings("unchecked")
            public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
                if (capability == BaublesCapabilities.CAPABILITY_ITEM_BAUBLE) {
                    return (T) CLIPBOARD_BAUBLE;
                }
                return null;
            }
        };
    }

    static int getSlotCount(EntityPlayer player) {
        IBaublesItemHandler handler = BaublesApi.getBaublesHandler(player);
        return handler != null ? handler.getSlots() : 0;
    }

    static ItemStack getStackInSlot(EntityPlayer player, int slot) {
        IBaublesItemHandler handler = BaublesApi.getBaublesHandler(player);
        if (handler != null && slot >= 0 && slot < handler.getSlots()) {
            return handler.getStackInSlot(slot);
        }
        return ItemStack.EMPTY;
    }

    static void markSlotDirty(EntityPlayer player, int slot) {
        IBaublesItemHandler handler = BaublesApi.getBaublesHandler(player);
        if (handler != null && slot >= 0 && slot < handler.getSlots()) {
            handler.setChanged(slot, true);
        }
    }
}

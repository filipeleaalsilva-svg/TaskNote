package com.leal.tasknote.integration.baubles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renderizacao client-only da Prancheta presa na lateral da cintura do jogador
 * quando equipada em um slot do Baubles.
 */
@SideOnly(Side.CLIENT)
final class BaublesRenderHelper {

    private BaublesRenderHelper() {
    }

    static void renderClipboardOnWaist(ItemStack stack, EntityPlayer player) {
        if (stack == null || stack.isEmpty() || player == null) {
            return;
        }
        GlStateManager.pushMatrix();
        try {
            // Posiciona na lateral direita da cintura (quadril), respeitando sneaking
            if (player.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
                GlStateManager.rotate(28.64789F, 1.0F, 0.0F, 0.0F);
            }
            // Coordenada relativa ao tronco/cintura no RenderPlayer
            GlStateManager.translate(0.28F, 0.62F, 0.02F);
            GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(0.36F, 0.36F, 0.36F);

            Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        } finally {
            GlStateManager.popMatrix();
        }
    }
}

package com.leal.tasknote.common.item;

import com.leal.tasknote.TaskNoteMod;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.integration.baubles.BaublesCompat;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

public class ItemClipboard extends Item {

    public ItemClipboard() {
        setRegistryName(TaskNoteMod.MOD_ID, "clipboard");
        setTranslationKey(TaskNoteMod.MOD_ID + ".clipboard");
        setCreativeTab(CreativeTabs.TOOLS);
        setMaxStackSize(1);
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        return BaublesCompat.createClipboardCapabilityProvider();
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack stack = playerIn.getHeldItem(handIn);
        if (worldIn.isRemote) {
            ClipboardLocation.Source source = (handIn == EnumHand.OFF_HAND)
                ? ClipboardLocation.Source.OFF_HAND
                : ClipboardLocation.Source.MAIN_HAND;
            TaskNoteMod.proxy.openClipboardGui(playerIn, new ClipboardLocation(source, -1));
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        tooltip.add(I18n.format("tooltip.tasknote.clipboard.hint"));
        ClipboardData data = ClipboardNbt.read(stack);
        tooltip.add(I18n.format("tooltip.tasknote.clipboard.pages", data.getPages().size()));
    }
}

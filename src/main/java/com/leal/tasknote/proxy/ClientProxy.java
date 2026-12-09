package com.leal.tasknote.proxy;

import com.leal.tasknote.client.Keybinds;
import com.leal.tasknote.client.gui.GuiClipboard;
import com.leal.tasknote.common.util.ClipboardLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        Keybinds.register();
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
    }

    @Override
    public void openClipboardGui(EntityPlayer player, ClipboardLocation location) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiClipboard(player, location));
    }
}

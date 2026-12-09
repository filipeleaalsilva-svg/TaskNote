package com.leal.tasknote.proxy;

import com.leal.tasknote.common.util.ClipboardLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    public void openClipboardGui(EntityPlayer player, ClipboardLocation location) {
        // No-op no servidor; implementado em ClientProxy.
    }
}

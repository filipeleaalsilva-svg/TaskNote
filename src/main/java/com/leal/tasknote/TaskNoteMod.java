package com.leal.tasknote;

import com.leal.tasknote.common.network.PacketHandler;
import com.leal.tasknote.proxy.CommonProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.Logger;

@Mod(
    modid = TaskNoteMod.MOD_ID,
    name = TaskNoteMod.NAME,
    version = TaskNoteMod.VERSION,
    dependencies = "after:jei;after:baubles",
    acceptedMinecraftVersions = "[1.12.2]"
)
public class TaskNoteMod {
    public static final String MOD_ID = "tasknote";
    public static final String NAME = "TaskNote";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MOD_ID)
    public static TaskNoteMod instance;

    @SidedProxy(
        clientSide = "com.leal.tasknote.proxy.ClientProxy",
        serverSide = "com.leal.tasknote.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    public static Logger logger;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        PacketHandler.init();
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }
}

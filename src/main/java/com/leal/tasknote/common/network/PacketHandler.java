package com.leal.tasknote.common.network;

import com.leal.tasknote.TaskNoteMod;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class PacketHandler {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(TaskNoteMod.MOD_ID);
    private static int nextId = 0;

    private PacketHandler() {
    }

    public static void init() {
        INSTANCE.registerMessage(CPacketSyncClipboard.Handler.class, CPacketSyncClipboard.class, nextId++, Side.SERVER);
        INSTANCE.registerMessage(CPacketToggleTask.Handler.class, CPacketToggleTask.class, nextId++, Side.SERVER);
        INSTANCE.registerMessage(CPacketImportJeiRecipe.Handler.class, CPacketImportJeiRecipe.class, nextId++, Side.SERVER);
    }
}

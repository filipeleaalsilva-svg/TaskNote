package com.leal.tasknote.client;

import com.leal.tasknote.TaskNoteMod;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.network.CPacketSyncClipboard;
import com.leal.tasknote.common.network.PacketHandler;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = TaskNoteMod.MOD_ID, value = Side.CLIENT)
public final class Keybinds {

    public static final String CATEGORY = "key.categories.tasknote";

    public static final KeyBinding OPEN_CLIPBOARD = new KeyBinding(
        "key.tasknote.open",
        Keyboard.KEY_N,
        CATEGORY
    );

    public static final KeyBinding TOGGLE_HUD = new KeyBinding(
        "key.tasknote.toggle_hud",
        Keyboard.KEY_H,
        CATEGORY
    );

    public static final KeyBinding HUD_INTERACT = new KeyBinding(
        "key.tasknote.hud_interact",
        Keyboard.KEY_LMENU,
        CATEGORY
    );

    public static final KeyBinding JEI_IMPORT = new KeyBinding(
        "key.tasknote.jei_import",
        Keyboard.KEY_C,
        CATEGORY
    );

    private Keybinds() {
    }

    public static void register() {
        ClientRegistry.registerKeyBinding(OPEN_CLIPBOARD);
        ClientRegistry.registerKeyBinding(TOGGLE_HUD);
        ClientRegistry.registerKeyBinding(HUD_INTERACT);
        ClientRegistry.registerKeyBinding(JEI_IMPORT);
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null) {
            return;
        }

        if (OPEN_CLIPBOARD.isPressed()) {
            ClipboardLocation location = ClipboardLocator.findFirst(mc.player);
            if (location != null) {
                TaskNoteMod.proxy.openClipboardGui(mc.player, location);
            } else {
                mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.no_clipboard"), true);
            }
        } else if (TOGGLE_HUD.isPressed()) {
            ClipboardLocation location = ClipboardLocator.findFirst(mc.player);
            if (location != null) {
                ItemStack stack = ClipboardLocator.resolve(mc.player, location);
                if (!stack.isEmpty()) {
                    ClipboardData data = ClipboardNbt.read(stack);
                    ClipboardViewHelper.togglePinActivePage(data);
                    ClipboardNbt.write(stack, data);
                    PacketHandler.INSTANCE.sendToServer(new CPacketSyncClipboard(location, ClipboardNbt.toNbt(data)));
                    String msgKey = data.isHudPinned() ? "msg.tasknote.hud_pinned" : "msg.tasknote.hud_unpinned";
                    mc.player.sendStatusMessage(new TextComponentTranslation(msgKey), true);
                }
            } else {
                mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.no_clipboard"), true);
            }
        }
    }
}

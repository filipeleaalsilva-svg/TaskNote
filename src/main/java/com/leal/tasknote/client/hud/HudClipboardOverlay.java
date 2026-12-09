package com.leal.tasknote.client.hud;

import com.leal.tasknote.TaskNoteMod;
import com.leal.tasknote.client.Keybinds;
import com.leal.tasknote.client.gui.GuiClipboard;
import com.leal.tasknote.client.gui.GuiHudEditor;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.ClipboardPalette;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.data.ClipboardViewHelper.VisibleRow;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.network.CPacketToggleTask;
import com.leal.tasknote.common.network.PacketHandler;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.common.util.InventoryCounter;
import com.leal.tasknote.config.TaskNoteConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = TaskNoteMod.MOD_ID, value = Side.CLIENT)
public final class HudClipboardOverlay {

    public static final int MIN_CARD_WIDTH = 110;
    public static final int MAX_CARD_WIDTH = 380;
    public static final int HEADER_HEIGHT = 15;
    public static final int ROW_HEIGHT = 12;

    private static final class CheckboxHit {
        final int localX;
        final int localY;
        final int localW;
        final int localH;
        final String taskId;
        final boolean targetCheckedState;

        CheckboxHit(int localX, int localY, int localW, int localH, String taskId, boolean targetCheckedState) {
            this.localX = localX;
            this.localY = localY;
            this.localW = localW;
            this.localH = localH;
            this.taskId = taskId;
            this.targetCheckedState = targetCheckedState;
        }

        boolean containsLocal(double lx, double ly) {
            return lx >= localX && lx < (localX + localW) && ly >= localY && ly < (localY + localH);
        }
    }

    private static final List<CheckboxHit> activeHits = new ArrayList<CheckboxHit>();
    private static ClipboardLocation activeLocation = null;
    private static String activePageId = "";

    private static boolean cursorUngrabbed = false;
    private static boolean prevLeftMouseDown = false;

    private HudClipboardOverlay() {
    }

    public static int clampHudWidth(int width) {
        return Math.max(MIN_CARD_WIDTH, Math.min(MAX_CARD_WIDTH, width));
    }

    public static boolean isModifierHeld() {
        int keyCode = Keybinds.HUD_INTERACT.getKeyCode();
        return keyCode > 0 && keyCode < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(keyCode);
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null
            || mc.gameSettings.showDebugInfo
            || mc.currentScreen instanceof GuiClipboard
            || mc.currentScreen instanceof GuiHudEditor) {
            activeHits.clear();
            activeLocation = null;
            return;
        }

        ClipboardLocation loc = ClipboardLocator.findFirstPinned(mc.player);
        if (loc == null) {
            activeHits.clear();
            activeLocation = null;
            return;
        }

        ItemStack stack = ClipboardLocator.resolve(mc.player, loc);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemClipboard)) {
            activeHits.clear();
            activeLocation = null;
            return;
        }

        ClipboardData data = ClipboardNbt.read(stack);
        TaskPage page = data.findPage(data.getPinnedPageId());
        if (!data.isHudPinned() || page == null) {
            activeHits.clear();
            activeLocation = null;
            return;
        }

        InventoryCounter.Snapshot snap = InventoryCounter.getCachedPlayerSnapshot(
            mc.player,
            TaskNoteConfig.general.enableBackpackCounting,
            TaskNoteConfig.general.inventoryScanIntervalTicks
        );

        boolean interactive = (mc.currentScreen instanceof GuiChat && TaskNoteConfig.hud.hudInteractWithChat)
            || (mc.currentScreen == null && isModifierHeld());

        activeHits.clear();
        activeLocation = loc;
        activePageId = page.getId();

        renderCard(
            mc,
            page,
            data.getAccentColorIndex(),
            data.getTextColorIndex(),
            snap,
            TaskNoteConfig.hud.hudX,
            TaskNoteConfig.hud.hudY,
            clampHudWidth(TaskNoteConfig.hud.hudWidth),
            TaskNoteConfig.hud.hudScale,
            TaskNoteConfig.hud.hudOpacity,
            TaskNoteConfig.hud.hudShowCompleted,
            TaskNoteConfig.hud.hudMaxVisibleTasks,
            interactive,
            false,
            activeHits
        );
    }

    /**
     * Renderiza um preview do card do HUD (usado pelo GuiHudEditor) e retorna a altura local.
     */
    public static int renderPreviewCard(
        Minecraft mc,
        TaskPage page,
        int accentIndex,
        int textColorIndex,
        InventoryCounter.Snapshot snapshot,
        int hudX,
        int hudY,
        int cardWidth,
        double scale,
        double opacity,
        boolean showCompleted,
        int maxVisibleTasks
    ) {
        return renderCard(
            mc,
            page,
            accentIndex,
            textColorIndex,
            snapshot,
            hudX,
            hudY,
            clampHudWidth(cardWidth),
            scale,
            opacity,
            showCompleted,
            maxVisibleTasks,
            true,
            true,
            null
        );
    }

    private static int renderCard(
        Minecraft mc,
        TaskPage page,
        int accentIndex,
        int textColorIndex,
        InventoryCounter.Snapshot snapshot,
        int hudX,
        int hudY,
        int cardWidth,
        double scale,
        double opacity,
        boolean showCompleted,
        int maxVisibleTasks,
        boolean highlightInteractive,
        boolean editorMode,
        List<CheckboxHit> outHits
    ) {
        FontRenderer fr = mc.fontRenderer;
        List<VisibleRow> allRows = ClipboardViewHelper.buildVisibleRows(page, showCompleted, snapshot);
        int limit = Math.max(1, maxVisibleTasks);
        int shownCount = Math.min(limit, allRows.size());
        int hiddenCount = Math.max(0, allRows.size() - shownCount);

        // No modo editor, mostra a altura real correspondente ao limite vertical configurado
        int bodyRows = editorMode ? limit : Math.max(1, shownCount);
        int footerExtra = (hiddenCount > 0) ? 10 : 0;
        int cardHeight = HEADER_HEIGHT + (bodyRows * ROW_HEIGHT) + footerExtra + 4;

        int alpha = Math.max(25, Math.min(255, (int) (opacity * 255.0)));
        int bgColor = (alpha << 24) | 0x181C22;
        int headerColor = (Math.min(255, alpha + 25) << 24) | 0x222831;
        int accentCol = highlightInteractive
            ? ClipboardPalette.getAccentLight(accentIndex)
            : ClipboardPalette.getAccentPrimary(accentIndex);
        int textCol = ClipboardPalette.getTextColor(textColorIndex, true);

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.translate(hudX, hudY, 0.0F);
        GlStateManager.scale(scale, scale, 1.0);

        Gui.drawRect(0, 0, cardWidth, cardHeight, bgColor);
        Gui.drawRect(0, 0, cardWidth, HEADER_HEIGHT, headerColor);
        Gui.drawRect(0, 0, cardWidth, 2, accentCol);
        if (highlightInteractive) {
            Gui.drawRect(0, cardHeight - 1, cardWidth, cardHeight, accentCol);
            Gui.drawRect(0, 0, 1, cardHeight, accentCol);
            Gui.drawRect(cardWidth - 1, 0, cardWidth, cardHeight, accentCol);
        }

        // Alca visual de redimensionamento no canto inferior direito quando no editor
        if (editorMode) {
            Gui.drawRect(cardWidth - 7, cardHeight - 7, cardWidth - 1, cardHeight - 1, accentCol);
        }

        String headerTitle = fr.trimStringToWidth(page.getTitle(), cardWidth - 12);
        fr.drawStringWithShadow(headerTitle, 5, 4, 0xFFE6E9EF);

        if (allRows.isEmpty()) {
            String doneMsg = fr.trimStringToWidth(I18n.format("hud.tasknote.all_done"), cardWidth - 10);
            fr.drawStringWithShadow(doneMsg, 5, HEADER_HEIGHT + 3, 0xFF7F8C8D);
        } else {
            for (int i = 0; i < shownCount; i++) {
                VisibleRow row = allRows.get(i);
                TaskEntry entry = row.getEntry();
                int req = row.getEffectiveRequiredCount();
                boolean hasItem = !entry.getItemSerializedNbt().isEmpty();
                int avail = (hasItem && snapshot != null) ? snapshot.countMatching(entry.getItemSerializedNbt()) : 0;
                boolean checked = row.isEffectivelyChecked(avail);

                int rowY = HEADER_HEIGHT + 2 + (i * ROW_HEIGHT);
                int curX = 5 + (row.getDepth() * 8);

                int cbY = rowY + 1;
                Gui.drawRect(curX, cbY, curX + 8, cbY + 8, checked ? 0xFF27AE60 : accentCol);
                Gui.drawRect(curX + 1, cbY + 1, curX + 7, cbY + 7, checked ? 0xFF2ECC71 : 0xFF14181D);

                if (outHits != null) {
                    outHits.add(new CheckboxHit(curX - 1, cbY - 1, 10, 10, entry.getId(), !checked));
                }
                curX += 11;

                if (hasItem) {
                    ItemStack icon = ClipboardNbt.deserializeItem(entry.getItemSerializedNbt());
                    if (!icon.isEmpty()) {
                        GlStateManager.pushMatrix();
                        RenderHelper.enableGUIStandardItemLighting();
                        GlStateManager.translate(curX, rowY, 0.0F);
                        GlStateManager.scale(0.55F, 0.55F, 1.0F);
                        mc.getRenderItem().renderItemAndEffectIntoGUI(icon, 0, 0);
                        RenderHelper.disableStandardItemLighting();
                        GlStateManager.popMatrix();
                        curX += 11;
                    }
                }

                int rightLimit = cardWidth - 4;
                if (hasItem && req > 0) {
                    String countStr = avail + "/" + req;
                    int cw = fr.getStringWidth(countStr);
                    rightLimit -= (cw + 3);
                    int countCol = (avail >= req) ? 0xFF2ECC71 : 0xFFAEB6BF;
                    fr.drawStringWithShadow(countStr, rightLimit + 2, rowY + 1, countCol);
                } else if (req > 0) {
                    String countStr = "x" + req;
                    int cw = fr.getStringWidth(countStr);
                    rightLimit -= (cw + 3);
                    fr.drawStringWithShadow(countStr, rightLimit + 2, rowY + 1, 0xFFAEB6BF);
                }

                String title = checked ? (TextFormatting.STRIKETHROUGH + entry.getTitle()) : entry.getTitle();
                String trimmed = fr.trimStringToWidth(title, Math.max(16, rightLimit - curX));
                fr.drawStringWithShadow(trimmed, curX, rowY + 1, checked ? 0xFF7F8C8D : textCol);
            }

            if (hiddenCount > 0) {
                String more = I18n.format("hud.tasknote.more", hiddenCount);
                fr.drawStringWithShadow(more, 5, HEADER_HEIGHT + 2 + (shownCount * ROW_HEIGHT), accentCol);
            }
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        return cardHeight;
    }

    @SubscribeEvent
    public static void onChatMouseInput(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiChat) || !TaskNoteConfig.hud.hudInteractWithChat) {
            return;
        }
        if (Mouse.getEventButton() == 0 && Mouse.getEventButtonState()) {
            Minecraft mc = Minecraft.getMinecraft();
            ScaledResolution sr = new ScaledResolution(mc);
            int mx = Mouse.getX() * sr.getScaledWidth() / mc.displayWidth;
            int my = sr.getScaledHeight() - Mouse.getY() * sr.getScaledHeight() / mc.displayHeight - 1;
            if (tryClickHudCheckbox(mc, mx, my)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        boolean shouldInteract = mc.player != null
            && mc.currentScreen == null
            && isModifierHeld()
            && activeLocation != null
            && !activeHits.isEmpty();

        if (shouldInteract) {
            if (!cursorUngrabbed) {
                mc.mouseHelper.ungrabMouseCursor();
                cursorUngrabbed = true;
                prevLeftMouseDown = Mouse.isButtonDown(0);
            }
            boolean down = Mouse.isButtonDown(0);
            if (down && !prevLeftMouseDown) {
                ScaledResolution sr = new ScaledResolution(mc);
                int mx = Mouse.getX() * sr.getScaledWidth() / mc.displayWidth;
                int my = sr.getScaledHeight() - Mouse.getY() * sr.getScaledHeight() / mc.displayHeight - 1;
                tryClickHudCheckbox(mc, mx, my);
            }
            prevLeftMouseDown = down;
        } else {
            prevLeftMouseDown = false;
            if (cursorUngrabbed) {
                cursorUngrabbed = false;
                if (mc.currentScreen == null && mc.inGameHasFocus) {
                    mc.mouseHelper.grabMouseCursor();
                }
            }
        }
    }

    private static boolean tryClickHudCheckbox(Minecraft mc, int screenMouseX, int screenMouseY) {
        if (mc.player == null || activeLocation == null || activePageId.isEmpty() || activeHits.isEmpty()) {
            return false;
        }
        double scale = Math.max(0.5, TaskNoteConfig.hud.hudScale);
        double localX = (screenMouseX - TaskNoteConfig.hud.hudX) / scale;
        double localY = (screenMouseY - TaskNoteConfig.hud.hudY) / scale;

        for (CheckboxHit hit : activeHits) {
            if (hit.containsLocal(localX, localY)) {
                ItemStack stack = ClipboardLocator.resolve(mc.player, activeLocation);
                if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                    ClipboardData data = ClipboardNbt.read(stack);
                    if (ClipboardViewHelper.applyTaskToggle(data, activePageId, hit.taskId, hit.targetCheckedState)) {
                        ClipboardNbt.write(stack, data);
                    }
                }
                PacketHandler.INSTANCE.sendToServer(
                    new CPacketToggleTask(activeLocation, activePageId, hit.taskId, hit.targetCheckedState)
                );
                return true;
            }
        }
        return false;
    }
}
